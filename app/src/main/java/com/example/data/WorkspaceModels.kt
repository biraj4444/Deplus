package com.example.data

import android.graphics.drawable.Drawable
import android.net.Uri
import java.net.URLEncoder
import java.util.UUID

enum class ScreenAppId(val title: String) {
    BROWSER("Browser"),
    YOUTUBE("YouTube"),
    GMAIL("Gmail"),
    PHOTOS("Photos"),
    STORE("Store"),
    DOWNLOADS("Downloads"),
    FILES("Files"),
    NOTES("Notes"),
    CALCULATOR("Calculator"),
    CLOCK("Clock"),
    NETWORK("Network"),
    SETTINGS("Settings"),
    APPS("All Apps")
}

enum class WallpaperMode(val label: String) {
    BLACK("Pure Black"),
    MONO_ART("Mono Art"),
    MINIMAL_GRID("Grid"),
    CUSTOM("Photo")
}

enum class DisplayFramePreset(val label: String) {
    FULL("Full"),
    PHONE("Compact"),
    WIDE("Wide")
}

data class PrivacySettings(
    val privacyShieldEnabled: Boolean = true,
    val blockTrackers: Boolean = true,
    val httpsOnly: Boolean = true,
    val maskDeviceInfo: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val sendDntHeader: Boolean = true,
    val dataSaverImagesOff: Boolean = false,
    val textZoomPercent: Int = 100
)

data class NetworkStatusInfo(
    val transport: String = "Checking…",
    val isOnline: Boolean = true,
    val isValidated: Boolean = false,
    val isVpnActive: Boolean = false,
    val isPrivateDnsActive: Boolean = false,
    val privateDnsServer: String? = null,
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val isMetered: Boolean = false
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://www.google.com",
    val isDesktopMode: Boolean = false
)

data class BookmarkItem(
    val title: String,
    val url: String,
    val tag: String
)

data class HistoryItem(
    val title: String,
    val url: String,
    val visitedAtMs: Long
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val pinned: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable?
)

data class DeviceStatusInfo(
    val clockText: String = "12:00",
    val dateText: String = "",
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isOnline: Boolean = true,
    val isVpnActive: Boolean = false,
    val networkLabel: String = "Wi-Fi"
)

data class SafFileItem(
    val uri: Uri,
    val documentId: String,
    val name: String,
    val mimeType: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

data class SafFolderRoot(
    val uriString: String,
    val displayName: String
)

data class SafCrumb(
    val documentId: String,
    val name: String
)

data class DownloadItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sourceUrl: String,
    val localPath: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class VaultItemType(val label: String) {
    NOTE("Note"),
    IMAGE("Image"),
    VIDEO("Video")
}

data class VaultItem(
    val id: String = UUID.randomUUID().toString(),
    val type: VaultItemType,
    val title: String,
    val content: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val localPath: String? = null,
    val sizeBytes: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class WorkspaceUiState(
    val activeApp: ScreenAppId? = null,
    val openApps: List<ScreenAppId> = emptyList(),
    val showRecents: Boolean = false,
    val showQuickSettings: Boolean = false,
    val showEditHomeApps: Boolean = false,
    val wallpaperMode: WallpaperMode = WallpaperMode.BLACK,
    val customWallpaperPath: String? = null,
    val homeApps: List<ScreenAppId> = defaultHomeApps(),
    val framePreset: DisplayFramePreset = DisplayFramePreset.FULL,
    val deviceStatus: DeviceStatusInfo = DeviceStatusInfo(),
    val networkStatus: NetworkStatusInfo = NetworkStatusInfo(),
    val privacySettings: PrivacySettings = PrivacySettings(),
    val blockedTrackersCount: Int = 0,
    val selectedDohProvider: com.example.vpn.DohProvider = com.example.vpn.DohProvider.CLOUDFLARE,
    val dnsVpnBlockTrackers: Boolean = true,
    val dnsVpnLive: com.example.vpn.DnsVpnLiveState = com.example.vpn.DnsVpnLiveState(),
    // Multi-tab browser state
    val browserTabs: List<BrowserTab> = listOf(BrowserTab(title = "Google", url = "https://www.google.com")),
    val activeBrowserTabId: String = "",
    val bookmarks: List<BookmarkItem> = defaultBookmarks(),
    val history: List<HistoryItem> = emptyList(),
    // Downloads
    val downloads: List<DownloadItem> = emptyList(),
    val isDownloading: Boolean = false,
    // Secret Store / Vault (4-digit PIN)
    val vaultHasPin: Boolean = false,
    val vaultUnlocked: Boolean = false,
    val vaultItems: List<VaultItem> = emptyList(),
    // Photos inside display
    val selectedPhotos: List<Uri> = emptyList(),
    // Notes
    val notes: List<NoteItem> = emptyList(),
    // Files (SAF)
    val safRoots: List<SafFolderRoot> = emptyList(),
    val activeSafRoot: SafFolderRoot? = null,
    val safCrumbs: List<SafCrumb> = emptyList(),
    val safFiles: List<SafFileItem> = emptyList(),
    val safLoading: Boolean = false,
    // Installed apps
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val snackbarMessage: String? = null
)

fun defaultHomeApps(): List<ScreenAppId> = listOf(
    ScreenAppId.BROWSER,
    ScreenAppId.YOUTUBE,
    ScreenAppId.GMAIL,
    ScreenAppId.PHOTOS,
    ScreenAppId.STORE,
    ScreenAppId.DOWNLOADS,
    ScreenAppId.NETWORK,
    ScreenAppId.FILES,
    ScreenAppId.NOTES,
    ScreenAppId.CALCULATOR,
    ScreenAppId.CLOCK,
    ScreenAppId.SETTINGS
)

fun defaultBookmarks(): List<BookmarkItem> = listOf(
    BookmarkItem("Google", "https://www.google.com", "Search"),
    BookmarkItem("DuckDuckGo", "https://duckduckgo.com", "Private"),
    BookmarkItem("YouTube", "https://m.youtube.com", "Video"),
    BookmarkItem("Wikipedia", "https://en.m.wikipedia.org", "Wiki"),
    BookmarkItem("BBC News", "https://www.bbc.com/news", "News"),
    BookmarkItem("GitHub", "https://github.com", "Code"),
    BookmarkItem("Weather", "https://www.weather.com", "Live"),
    BookmarkItem("Maps Web", "https://maps.google.com", "Maps")
)

fun normalizeUrl(input: String, httpsOnly: Boolean = false): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (trimmed.startsWith("http://", ignoreCase = true)) {
        return if (httpsOnly) "https://" + trimmed.substring(7) else trimmed
    }
    val isDomain = !trimmed.contains(' ') && trimmed.contains('.')
    return if (isDomain) {
        "https://$trimmed"
    } else {
        "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
    }
}

fun formatBytesSimple(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
    return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
}

fun formatBandwidth(kbps: Int): String {
    if (kbps <= 0) return "—"
    return if (kbps >= 1000) {
        String.format(java.util.Locale.US, "%.1f Mbps", kbps / 1000.0)
    } else {
        "$kbps Kbps"
    }
}
