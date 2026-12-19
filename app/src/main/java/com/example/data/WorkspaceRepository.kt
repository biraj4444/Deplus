package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorkspaceRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readDeviceStatus(): DeviceStatusInfo {
        val now = Date()
        val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val date = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)

        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val pct = if (level >= 0) ((level * 100f) / scale).toInt() else 100
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Eth"
            else -> "Online"
        }

        return DeviceStatusInfo(
            clockText = clock,
            dateText = date,
            batteryPercent = pct,
            isCharging = charging,
            isOnline = online,
            networkLabel = netLabel
        )
    }

    fun queryInstalledApps(): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .distinctBy { it.activityInfo.packageName }
                .map { info ->
                    InstalledAppInfo(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        icon = try { info.loadIcon(pm) } catch (_: Exception) { null }
                    )
                }
                .sortedBy { it.label.lowercase(Locale.US) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchAppOrBrowser(packageName: String, fallbackUrl: String): String {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            return try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                "Launched app"
            } catch (_: Exception) {
                openInSystemBrowser(fallbackUrl)
            }
        }
        return openInSystemBrowser(fallbackUrl)
    }

    fun openInSystemBrowser(url: String): String {
        val safeUrl = normalizeUrl(url)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "Opened in system browser"
        } catch (_: ActivityNotFoundException) {
            "No browser app installed"
        }
    }

    fun composeExternalEmail(to: String = "", subject: String = ""): String {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(to)}")).apply {
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "Opening email composer"
        } catch (_: ActivityNotFoundException) {
            openInSystemBrowser("https://mail.google.com")
        }
    }

    // Persistent frame mode preference
    fun isFramedMode(): Boolean = prefs.getBoolean(KEY_FRAMED, false)
    fun setFramedMode(framed: Boolean) = prefs.edit().putBoolean(KEY_FRAMED, framed).apply()

    // Persistent Notes
    fun loadNotes(): List<NoteItem> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return listOf(
            NoteItem(
                title = "Welcome to PocketScreen",
                content = "Use the bottom navigation bar to switch apps, tap Recents (□) to jump between open windows, or tap the status bar for Quick Settings.",
                pinned = true
            )
        )
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        NoteItem(
                            id = o.getString("id"),
                            title = o.optString("title"),
                            content = o.optString("content"),
                            pinned = o.optBoolean("pinned", false),
                            updatedAtMs = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<NoteItem>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("pinned", n.pinned)
                    .put("updatedAt", n.updatedAtMs)
            )
        }
        prefs.edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    // Persistent Browser History
    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        HistoryItem(
                            title = o.optString("title", "Page"),
                            url = o.getString("url"),
                            visitedAtMs = o.optLong("visitedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(items: List<HistoryItem>) {
        val arr = JSONArray()
        items.take(40).forEach { h ->
            arr.put(
                JSONObject()
                    .put("title", h.title)
                    .put("url", h.url)
                    .put("visitedAt", h.visitedAtMs)
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    // Persistent Bookmarks
    fun loadBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(BookmarkItem(o.getString("title"), o.getString("url"), o.optString("tag", "Web")))
                }
            }.ifEmpty { defaultBookmarks() }
        } catch (_: Exception) {
            defaultBookmarks()
        }
    }

    fun saveBookmarks(items: List<BookmarkItem>) {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(JSONObject().put("title", b.title).put("url", b.url).put("tag", b.tag))
        }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    // Persistent SAF folders
    fun loadSafRoots(): List<SafFolderRoot> {
        val raw = prefs.getString(KEY_SAF_ROOTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(SafFolderRoot(o.getString("uri"), o.getString("name")))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSafRoot(uri: Uri): SafFolderRoot {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // Keep temporary grant
            }
        }
        val docId = DocumentsContract.getTreeDocumentId(uri)
        val name = docId.substringAfter(':', "").substringAfterLast('/').ifBlank {
            if (docId.startsWith("primary", true)) "Internal Storage" else docId
        }
        val root = SafFolderRoot(uri.toString(), name)
        val updated = listOf(root) + loadSafRoots().filterNot { it.uriString == root.uriString }
        val arr = JSONArray()
        updated.forEach { r -> arr.put(JSONObject().put("uri", r.uriString).put("name", r.displayName)) }
        prefs.edit().putString(KEY_SAF_ROOTS, arr.toString()).apply()
        return root
    }

    fun listSafChildren(treeUri: Uri, parentDocId: String): List<SafFileItem> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val items = mutableListOf<SafFileItem>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
            val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (c.moveToNext()) {
                val id = if (idIdx >= 0) c.getString(idIdx) ?: continue else continue
                val name = if (nameIdx >= 0) c.getString(nameIdx) ?: "Unnamed" else "Unnamed"
                val mime = if (mimeIdx >= 0) c.getString(mimeIdx) ?: "*/*" else "*/*"
                val size = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx) else 0L
                val mod = if (modIdx >= 0 && !c.isNull(modIdx)) c.getLong(modIdx) else 0L
                items.add(
                    SafFileItem(
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id),
                        documentId = id,
                        name = name,
                        mimeType = mime,
                        isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                        sizeBytes = size,
                        lastModifiedMs = mod
                    )
                )
            }
        }
        return items.sortedWith(compareByDescending<SafFileItem> { it.isDirectory }.thenBy { it.name.lowercase(Locale.US) })
    }

    fun deleteSafFile(uri: Uri): Boolean = try {
        DocumentsContract.deleteDocument(context.contentResolver, uri)
    } catch (_: Exception) {
        false
    }

    companion object {
        private const val PREFS_NAME = "pocket_screen_prefs"
        private const val KEY_FRAMED = "display_framed_mode"
        private const val KEY_NOTES = "workspace_notes_json"
        private const val KEY_HISTORY = "browser_history_json"
        private const val KEY_BOOKMARKS = "browser_bookmarks_json"
        private const val KEY_SAF_ROOTS = "saf_folder_roots_json"
    }
}
