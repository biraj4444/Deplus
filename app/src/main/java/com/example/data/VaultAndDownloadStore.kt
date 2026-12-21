package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class VaultAndDownloadStore(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val downloadsDir: File get() = File(context.filesDir, "downloads").apply { mkdirs() }
    private val vaultDir: File get() = File(context.filesDir, "vault").apply { mkdirs() }
    private val wallpaperFile: File get() = File(context.filesDir, "custom_wallpaper.jpg")

    // -------------------- PIN SECURITY (Salted SHA-256) --------------------

    fun hasVaultPin(): Boolean =
        !prefs.getString(KEY_VAULT_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_VAULT_PIN_SALT, null).isNullOrBlank()

    fun setVaultPin(pin: String): Boolean {
        if (!pin.matches(Regex("^\\d{4}$"))) return false
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hashHex = sha256Hex(saltHex, pin)
        prefs.edit()
            .putString(KEY_VAULT_PIN_SALT, saltHex)
            .putString(KEY_VAULT_PIN_HASH, hashHex)
            .apply()
        return true
    }

    fun verifyVaultPin(pin: String): Boolean {
        if (!pin.matches(Regex("^\\d{4}$"))) return false
        val salt = prefs.getString(KEY_VAULT_PIN_SALT, null) ?: return false
        val expectedHex = prefs.getString(KEY_VAULT_PIN_HASH, null) ?: return false
        val actualHex = sha256Hex(salt, pin)
        return MessageDigest.isEqual(
            expectedHex.toByteArray(Charsets.UTF_8),
            actualHex.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256Hex(salt: String, pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // -------------------- WALLPAPER --------------------

    fun loadWallpaperMode(): WallpaperMode {
        val name = prefs.getString(KEY_WALLPAPER_MODE, WallpaperMode.BLACK.name)
        return WallpaperMode.entries.firstOrNull { it.name == name } ?: WallpaperMode.BLACK
    }

    fun saveWallpaperMode(mode: WallpaperMode) {
        prefs.edit().putString(KEY_WALLPAPER_MODE, mode.name).apply()
    }

    fun getCustomWallpaperPath(): String? =
        wallpaperFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath

    fun saveCustomWallpaper(sourceUri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(wallpaperFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (wallpaperFile.exists() && wallpaperFile.length() > 0L) {
                saveWallpaperMode(WallpaperMode.CUSTOM)
                wallpaperFile.absolutePath
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    // -------------------- HOME APPS CONFIG --------------------

    fun loadHomeApps(): List<ScreenAppId> {
        val raw = prefs.getString(KEY_HOME_APPS, null) ?: return defaultHomeApps()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val id = ScreenAppId.entries.firstOrNull { it.name == arr.optString(i) }
                    if (id != null && !contains(id)) add(id)
                }
            }.ifEmpty { defaultHomeApps() }
        } catch (_: Exception) {
            defaultHomeApps()
        }
    }

    fun saveHomeApps(apps: List<ScreenAppId>) {
        val arr = JSONArray()
        apps.distinct().forEach { arr.put(it.name) }
        prefs.edit().putString(KEY_HOME_APPS, arr.toString()).apply()
    }

    // -------------------- DOWNLOADS --------------------

    fun loadDownloads(): List<DownloadItem> {
        val raw = prefs.getString(KEY_DOWNLOADS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("localPath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            DownloadItem(
                                id = o.getString("id"),
                                fileName = o.optString("fileName", "download"),
                                mimeType = o.optString("mimeType", "application/octet-stream"),
                                sizeBytes = o.optLong("sizeBytes", File(path).length()),
                                sourceUrl = o.optString("sourceUrl", ""),
                                localPath = path,
                                createdAtMs = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveDownloads(items: List<DownloadItem>) {
        val arr = JSONArray()
        items.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("fileName", d.fileName)
                    .put("mimeType", d.mimeType)
                    .put("sizeBytes", d.sizeBytes)
                    .put("sourceUrl", d.sourceUrl)
                    .put("localPath", d.localPath)
                    .put("createdAt", d.createdAtMs)
            )
        }
        prefs.edit().putString(KEY_DOWNLOADS, arr.toString()).apply()
    }

    fun downloadUrlToInternal(
        rawUrl: String,
        contentDisposition: String? = null,
        hintMimeType: String? = null
    ): Result<DownloadItem> {
        val safeUrl = normalizeUrl(rawUrl, httpsOnly = false)
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(safeUrl)
            if (url.protocol != "http" && url.protocol != "https") {
                return Result.failure(IllegalArgumentException("Only http/https downloads are supported"))
            }
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IllegalStateException("Server returned HTTP $code"))
            }
            val mime = conn.contentType?.substringBefore(';')?.trim()?.ifBlank { null }
                ?: hintMimeType?.ifBlank { null }
                ?: guessMimeFromUrl(safeUrl)
            val disp = contentDisposition ?: conn.getHeaderField("Content-Disposition")
            val guessed = URLUtil.guessFileName(safeUrl, disp, mime)
            val safeName = uniqueFileName(downloadsDir, sanitizeFileName(guessed, fallbackExtFromMime(mime)))
            val target = File(downloadsDir, safeName)
            if (!target.canonicalPath.startsWith(downloadsDir.canonicalPath)) {
                return Result.failure(SecurityException("Invalid target filename"))
            }
            conn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            val item = DownloadItem(
                fileName = target.name,
                mimeType = mime,
                sizeBytes = target.length(),
                sourceUrl = safeUrl,
                localPath = target.absolutePath
            )
            saveDownloads(listOf(item) + loadDownloads())
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun saveTextFileToDownloads(title: String, body: String, extension: String = "txt"): Result<DownloadItem> {
        return try {
            val base = sanitizeFileName(title.ifBlank { "saved_page" }, extension)
            val finalName = uniqueFileName(
                downloadsDir,
                if (base.endsWith(".$extension", true)) base else "$base.$extension"
            )
            val target = File(downloadsDir, finalName)
            target.writeText(body, Charsets.UTF_8)
            val mime = if (extension.equals("html", true)) "text/html" else "text/plain"
            val item = DownloadItem(
                fileName = target.name,
                mimeType = mime,
                sizeBytes = target.length(),
                sourceUrl = "",
                localPath = target.absolutePath
            )
            saveDownloads(listOf(item) + loadDownloads())
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteDownload(id: String): List<DownloadItem> {
        val current = loadDownloads()
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            safeDeleteFile(downloadsDir, target.localPath)
        }
        val updated = current.filterNot { it.id == id }
        saveDownloads(updated)
        return updated
    }

    // -------------------- SECRET VAULT ("STORE") --------------------

    fun loadVaultItems(): List<VaultItem> {
        val raw = prefs.getString(KEY_VAULT_ITEMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val type = VaultItemType.entries.firstOrNull { it.name == o.optString("type") }
                        ?: continue
                    val path = o.optString("localPath").ifBlank { null }
                    if (type != VaultItemType.NOTE && (path == null || !File(path).exists())) {
                        continue
                    }
                    add(
                        VaultItem(
                            id = o.getString("id"),
                            type = type,
                            title = o.optString("title", "Item"),
                            content = o.optString("content", ""),
                            fileName = o.optString("fileName", ""),
                            mimeType = o.optString("mimeType", ""),
                            localPath = path,
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            createdAtMs = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveVaultItems(items: List<VaultItem>) {
        val arr = JSONArray()
        items.forEach { v ->
            arr.put(
                JSONObject()
                    .put("id", v.id)
                    .put("type", v.type.name)
                    .put("title", v.title)
                    .put("content", v.content)
                    .put("fileName", v.fileName)
                    .put("mimeType", v.mimeType)
                    .put("localPath", v.localPath.orEmpty())
                    .put("sizeBytes", v.sizeBytes)
                    .put("createdAt", v.createdAtMs)
            )
        }
        prefs.edit().putString(KEY_VAULT_ITEMS, arr.toString()).apply()
    }

    fun saveVaultNote(existingId: String?, title: String, content: String): List<VaultItem> {
        val cleanTitle = title.ifBlank { "Secret Note" }
        val current = loadVaultItems()
        val updated = if (existingId == null) {
            val note = VaultItem(
                type = VaultItemType.NOTE,
                title = cleanTitle,
                content = content,
                mimeType = "text/plain",
                sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong()
            )
            listOf(note) + current
        } else {
            current.map {
                if (it.id == existingId) {
                    it.copy(
                        title = cleanTitle,
                        content = content,
                        sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
                        createdAtMs = System.currentTimeMillis()
                    )
                } else it
            }
        }
        saveVaultItems(updated)
        return updated
    }

    fun importUriIntoVault(uri: Uri, type: VaultItemType): Result<VaultItem> {
        return try {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)
                ?: if (type == VaultItemType.VIDEO) "video/mp4" else "image/jpeg"
            val displayName = queryDisplayName(uri) ?: "secret_${System.currentTimeMillis()}"
            val ext = fallbackExtFromMime(mime)
            val safeName = uniqueFileName(vaultDir, "${UUID.randomUUID().toString().take(6)}_${sanitizeFileName(displayName, ext)}")
            val target = File(vaultDir, safeName)
            if (!target.canonicalPath.startsWith(vaultDir.canonicalPath)) {
                return Result.failure(SecurityException("Invalid vault filename"))
            }
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Unable to read selected file"))

            val item = VaultItem(
                type = type,
                title = displayName,
                fileName = target.name,
                mimeType = mime,
                localPath = target.absolutePath,
                sizeBytes = target.length()
            )
            saveVaultItems(listOf(item) + loadVaultItems())
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyDownloadToVault(download: DownloadItem): Result<VaultItem> {
        return try {
            val src = File(download.localPath)
            if (!src.exists()) return Result.failure(IllegalStateException("File missing"))
            val type = when {
                download.mimeType.startsWith("video/") -> VaultItemType.VIDEO
                download.mimeType.startsWith("image/") -> VaultItemType.IMAGE
                download.mimeType.startsWith("text/") -> VaultItemType.NOTE
                else -> VaultItemType.IMAGE
            }
            if (type == VaultItemType.NOTE) {
                val text = src.readText(Charsets.UTF_8)
                val updated = saveVaultNote(null, download.fileName, text)
                return Result.success(updated.first())
            }
            val safeName = uniqueFileName(vaultDir, sanitizeFileName(download.fileName, fallbackExtFromMime(download.mimeType)))
            val target = File(vaultDir, safeName)
            FileInputStream(src).use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            val item = VaultItem(
                type = type,
                title = download.fileName,
                fileName = target.name,
                mimeType = download.mimeType,
                localPath = target.absolutePath,
                sizeBytes = target.length()
            )
            saveVaultItems(listOf(item) + loadVaultItems())
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteVaultItem(id: String): List<VaultItem> {
        val current = loadVaultItems()
        val target = current.firstOrNull { it.id == id }
        if (target?.localPath != null) {
            safeDeleteFile(vaultDir, target.localPath)
        }
        val updated = current.filterNot { it.id == id }
        saveVaultItems(updated)
        return updated
    }

    // -------------------- EXPORT / SAVE TO DEVICE (Zero Permission on API 29+) --------------------

    fun saveLocalFileToDevice(localPath: String, fileName: String, mimeType: String): Result<String> {
        val src = File(localPath)
        if (!src.exists()) return Result.failure(IllegalStateException("Source file not found"))
        return saveBytesToDeviceMediaStore(fileName, mimeType) { output ->
            FileInputStream(src).use { it.copyTo(output) }
        }
    }

    fun saveUriToDevice(sourceUri: Uri, fileName: String, mimeType: String): Result<String> {
        return saveBytesToDeviceMediaStore(fileName, mimeType) { output ->
            context.contentResolver.openInputStream(sourceUri)?.use { it.copyTo(output) }
                ?: throw IllegalStateException("Cannot read selected media")
        }
    }

    fun saveTextToDeviceDownloads(fileName: String, text: String): Result<String> {
        val cleanName = if (fileName.endsWith(".txt", true)) fileName else "$fileName.txt"
        return saveBytesToDeviceMediaStore(cleanName, "text/plain") { output ->
            output.write(text.toByteArray(Charsets.UTF_8))
        }
    }

    private fun saveBytesToDeviceMediaStore(
        rawName: String,
        mimeType: String,
        writer: (java.io.OutputStream) -> Unit
    ): Result<String> {
        return try {
            val cleanName = sanitizeFileName(rawName, fallbackExtFromMime(mimeType))
            val resolver = context.contentResolver
            val collection: Uri
            val relPath: String
            when {
                mimeType.startsWith("image/") -> {
                    collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    relPath = Environment.DIRECTORY_PICTURES + "/PocketScreen"
                }
                mimeType.startsWith("video/") -> {
                    collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    relPath = Environment.DIRECTORY_MOVIES + "/PocketScreen"
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                    relPath = Environment.DIRECTORY_DOWNLOADS + "/PocketScreen"
                }
                else -> {
                    return Result.failure(UnsupportedOperationException("Use file picker to save on Android 9 and below"))
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val outUri = resolver.insert(collection, values)
                ?: return Result.failure(IllegalStateException("Could not create device file"))
            resolver.openOutputStream(outUri)?.use(writer)
                ?: throw IllegalStateException("Could not write to device file")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
            }
            Result.success("Saved $cleanName to $relPath")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openFileIntent(localPath: String, mimeType: String): Intent? {
        val file = File(localPath)
        if (!file.exists()) return null
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            null
        }
    }

    // -------------------- UTILITIES --------------------

    private fun queryDisplayName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private fun sanitizeFileName(raw: String, fallbackExt: String): String {
        val cleaned = raw
            .replace(Regex("[/\\\\:*?\"<>|\\r\\n]"), "_")
            .replace("..", "_")
            .trim('.', ' ')
            .take(80)
        return if (cleaned.isBlank()) "file_${System.currentTimeMillis()}.$fallbackExt" else cleaned
    }

    private fun uniqueFileName(dir: File, name: String): String {
        var candidate = File(dir, name)
        if (!candidate.exists()) return name
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var counter = 1
        while (candidate.exists() && counter < 500) {
            candidate = File(dir, "${stem}_$counter$ext")
            counter++
        }
        return candidate.name
    }

    private fun safeDeleteFile(baseDir: File, path: String) {
        try {
            val f = File(path)
            if (f.canonicalPath.startsWith(baseDir.canonicalPath) && f.exists()) {
                f.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup failure
        }
    }

    private fun guessMimeFromUrl(url: String): String {
        val ext = MimeTypeMap.getFileExtensionFromUrl(url).lowercase()
        if (ext.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
        }
        return "application/octet-stream"
    }

    private fun fallbackExtFromMime(mime: String): String {
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mime.lowercase()) ?: "bin"
    }

    companion object {
        private const val PREFS_NAME = "pocket_screen_store_prefs"
        private const val KEY_VAULT_PIN_SALT = "vault_pin_salt"
        private const val KEY_VAULT_PIN_HASH = "vault_pin_hash"
        private const val KEY_VAULT_ITEMS = "vault_items_json"
        private const val KEY_DOWNLOADS = "downloads_json"
        private const val KEY_WALLPAPER_MODE = "wallpaper_mode"
        private const val KEY_HOME_APPS = "home_apps_json"
    }
}
