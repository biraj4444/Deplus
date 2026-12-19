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
    FILES("Files"),
    NOTES("Notes"),
    CALCULATOR("Calculator"),
    CLOCK("Clock"),
    APPS("All Apps")
}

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

data class WorkspaceUiState(
    val activeApp: ScreenAppId? = null,
    val openApps: List<ScreenAppId> = emptyList(),
    val showRecents: Boolean = false,
    val showQuickSettings: Boolean = false,
    val isFramedMode: Boolean = false,
    val deviceStatus: DeviceStatusInfo = DeviceStatusInfo(),
    // Multi-tab browser state
    val browserTabs: List<BrowserTab> = listOf(BrowserTab(title = "Google", url = "https://www.google.com")),
    val activeBrowserTabId: String = "",
    val youtubeUrl: String = "https://m.youtube.com",
    val bookmarks: List<BookmarkItem> = defaultBookmarks(),
    val history: List<HistoryItem> = emptyList(),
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

fun defaultBookmarks(): List<BookmarkItem> = listOf(
    BookmarkItem("Google", "https://www.google.com", "Search"),
    BookmarkItem("YouTube", "https://m.youtube.com", "Video"),
    BookmarkItem("Wikipedia", "https://en.m.wikipedia.org", "Wiki"),
    BookmarkItem("BBC News", "https://www.bbc.com/news", "News"),
    BookmarkItem("GitHub", "https://github.com", "Code"),
    BookmarkItem("Weather", "https://www.weather.com", "Live"),
    BookmarkItem("Drive Web", "https://drive.google.com", "Cloud"),
    BookmarkItem("Maps Web", "https://maps.google.com", "Maps")
)

fun normalizeUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return trimmed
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
