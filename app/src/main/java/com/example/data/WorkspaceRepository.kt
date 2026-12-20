package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.DocumentsContract
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorkspaceRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readNetworkStatus(): NetworkStatusInfo {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = network?.let { cm.getNetworkCapabilities(it) }
            val lp = network?.let { cm.getLinkProperties(it) }

            val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            val transport = when {
                caps == null -> "Offline"
                isVpn && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi + VPN"
                isVpn && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile + VPN"
                isVpn -> "VPN Active"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Online"
            }

            val privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lp?.isPrivateDnsActive == true
            } else {
                false
            }
            val privateDnsServer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lp?.privateDnsServerName
            } else {
                null
            }

            NetworkStatusInfo(
                transport = transport,
                isOnline = online,
                isValidated = validated,
                isVpnActive = isVpn,
                isPrivateDnsActive = privateDnsActive,
                privateDnsServer = privateDnsServer,
                downstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
                upstreamKbps = caps?.linkUpstreamBandwidthKbps ?: 0,
                isMetered = cm.isActiveNetworkMetered
            )
        } catch (_: Exception) {
            NetworkStatusInfo(transport = "Unknown", isOnline = false)
        }
    }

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

        val net = readNetworkStatus()
        return DeviceStatusInfo(
            clockText = clock,
            dateText = date,
            batteryPercent = pct,
            isCharging = charging,
            isOnline = net.isOnline,
            isVpnActive = net.isVpnActive,
            networkLabel = net.transport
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
        val safeUrl = normalizeUrl(url, httpsOnly = false)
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

    fun openSystemVpnSettings(): String {
        val vpnIntent = Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(vpnIntent)
            "Opened System VPN Settings"
        } catch (_: Exception) {
            openSystemNetworkSettings()
        }
    }

    fun openSystemNetworkSettings(): String {
        val netIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(netIntent)
            "Opened Network & Private DNS Settings"
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Opened System Settings"
            } catch (_: Exception) {
                "Settings unavailable"
            }
        }
    }

    // Persistent display frame preset
    fun loadFramePreset(): DisplayFramePreset {
        val name = prefs.getString(KEY_FRAME_PRESET, DisplayFramePreset.FULL.name)
        return DisplayFramePreset.entries.firstOrNull { it.name == name } ?: DisplayFramePreset.FULL
    }

    fun saveFramePreset(preset: DisplayFramePreset) {
        prefs.edit().putString(KEY_FRAME_PRESET, preset.name).apply()
    }

    // Persistent Built-in DNS Privacy VPN preferences
    fun loadDohProvider(): com.example.vpn.DohProvider {
        val name = prefs.getString(KEY_DOH_PROVIDER, com.example.vpn.DohProvider.CLOUDFLARE.name)
        return com.example.vpn.DohProvider.entries.firstOrNull { it.name == name }
            ?: com.example.vpn.DohProvider.CLOUDFLARE
    }

    fun saveDohProvider(provider: com.example.vpn.DohProvider) {
        prefs.edit().putString(KEY_DOH_PROVIDER, provider.name).apply()
    }

    fun loadDnsVpnBlockTrackers(): Boolean = prefs.getBoolean(KEY_DNS_VPN_BLOCK, true)

    fun saveDnsVpnBlockTrackers(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DNS_VPN_BLOCK, enabled).apply()
    }

    // Persistent Privacy Shield Settings
    fun loadPrivacySettings(): PrivacySettings {
        return PrivacySettings(
            privacyShieldEnabled = prefs.getBoolean(KEY_PRIV_SHIELD, true),
            blockTrackers = prefs.getBoolean(KEY_PRIV_TRACKERS, true),
            httpsOnly = prefs.getBoolean(KEY_PRIV_HTTPS, true),
            maskDeviceInfo = prefs.getBoolean(KEY_PRIV_MASK_DEVICE, true),
            blockThirdPartyCookies = prefs.getBoolean(KEY_PRIV_3P_COOKIES, true),
            sendDntHeader = prefs.getBoolean(KEY_PRIV_DNT, true),
            dataSaverImagesOff = prefs.getBoolean(KEY_PRIV_DATA_SAVER, false),
            textZoomPercent = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(75, 160)
        )
    }

    fun savePrivacySettings(s: PrivacySettings) {
        prefs.edit()
            .putBoolean(KEY_PRIV_SHIELD, s.privacyShieldEnabled)
            .putBoolean(KEY_PRIV_TRACKERS, s.blockTrackers)
            .putBoolean(KEY_PRIV_HTTPS, s.httpsOnly)
            .putBoolean(KEY_PRIV_MASK_DEVICE, s.maskDeviceInfo)
            .putBoolean(KEY_PRIV_3P_COOKIES, s.blockThirdPartyCookies)
            .putBoolean(KEY_PRIV_DNT, s.sendDntHeader)
            .putBoolean(KEY_PRIV_DATA_SAVER, s.dataSaverImagesOff)
            .putInt(KEY_TEXT_ZOOM, s.textZoomPercent.coerceIn(75, 160))
            .apply()
    }

    // Persistent Notes
    fun loadNotes(): List<NoteItem> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return listOf(
            NoteItem(
                title = "Welcome to PocketScreen",
                content = "Tap the status bar for Quick Controls, Network & Frame Presets. Use Browser Privacy Shield to block trackers and mask your exact device model.",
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
        private const val KEY_FRAME_PRESET = "display_frame_preset"
        private const val KEY_DOH_PROVIDER = "dns_vpn_doh_provider"
        private const val KEY_DNS_VPN_BLOCK = "dns_vpn_block_trackers"
        private const val KEY_PRIV_SHIELD = "privacy_shield_enabled"
        private const val KEY_PRIV_TRACKERS = "privacy_block_trackers"
        private const val KEY_PRIV_HTTPS = "privacy_https_only"
        private const val KEY_PRIV_MASK_DEVICE = "privacy_mask_device"
        private const val KEY_PRIV_3P_COOKIES = "privacy_block_3p_cookies"
        private const val KEY_PRIV_DNT = "privacy_send_dnt"
        private const val KEY_PRIV_DATA_SAVER = "privacy_data_saver"
        private const val KEY_TEXT_ZOOM = "browser_text_zoom_pct"
        private const val KEY_NOTES = "workspace_notes_json"
        private const val KEY_HISTORY = "browser_history_json"
        private const val KEY_BOOKMARKS = "browser_bookmarks_json"
        private const val KEY_SAF_ROOTS = "saf_folder_roots_json"
    }
}
