package com.example.ui.apps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BookmarkItem
import com.example.data.DownloadItem
import com.example.data.HistoryItem
import com.example.data.formatBytesSimple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ManageLibraryTab(val label: String) {
    HISTORY("History"),
    SAVED("Saved"),
    BOOKMARKS("Bookmarks")
}

@Composable
fun ManageLibraryScreen(
    initialTab: ManageLibraryTab,
    history: List<HistoryItem>,
    savedItems: List<DownloadItem>,
    bookmarks: List<BookmarkItem>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onRemoveBookmark: (url: String) -> Unit,
    onResetBookmarks: () -> Unit,
    onRemoveHistoryItem: (url: String, visitedAtMs: Long) -> Unit,
    onClearHistory: () -> Unit,
    onSaveDownloadToDevice: (DownloadItem) -> Unit,
    onCopyDownloadToVault: (DownloadItem) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenDownloadsApp: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val clipboard = LocalClipboardManager.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddBookmark by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    val filteredHistory = remember(history, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) history
        else history.filter { it.title.lowercase(Locale.US).contains(q) || it.url.lowercase(Locale.US).contains(q) }
    }
    val filteredSaved = remember(savedItems, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) savedItems
        else savedItems.filter { it.fileName.lowercase(Locale.US).contains(q) || it.sourceUrl.lowercase(Locale.US).contains(q) }
    }
    val filteredBookmarks = remember(bookmarks, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) bookmarks
        else bookmarks.filter { it.title.lowercase(Locale.US).contains(q) || it.url.lowercase(Locale.US).contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("manage_library_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Manage Library", style = MaterialTheme.typography.titleLarge)
            }
            if (activeTab == ManageLibraryTab.BOOKMARKS) {
                IconButton(
                    onClick = {
                        newTitle = ""
                        newUrl = ""
                        showAddBookmark = true
                    },
                    modifier = Modifier.testTag("manage_add_bookmark")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add bookmark")
                }
            } else if (activeTab == ManageLibraryTab.SAVED) {
                IconButton(onClick = onOpenDownloadsApp) {
                    Icon(Icons.Rounded.Download, contentDescription = "Open Downloads")
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Tabs
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ManageLibraryTab.entries.forEach { tab ->
                val count = when (tab) {
                    ManageLibraryTab.HISTORY -> history.size
                    ManageLibraryTab.SAVED -> savedItems.size
                    ManageLibraryTab.BOOKMARKS -> bookmarks.size
                }
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text("${tab.label} ($count)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f).testTag("manage_tab_${tab.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color.White,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("manage_library_search"),
            placeholder = { Text("Search ${activeTab.label.lowercase(Locale.US)}…", style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(99.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            ManageLibraryTab.HISTORY -> {
                if (filteredHistory.isEmpty()) {
                    EmptyLibraryState(Icons.Rounded.History, "No History Found", "Pages you visit in the browser will appear here.")
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onClearHistory, modifier = Modifier.testTag("manage_clear_all_history")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear All")
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredHistory, key = { "${it.url}_${it.visitedAtMs}" }) { item ->
                            val alreadyBookmarked = bookmarks.any { it.url == item.url }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenUrl(item.url) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(timeFmt.format(Date(item.visitedAtMs)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        if (alreadyBookmarked) onRemoveBookmark(item.url)
                                        else onAddBookmark(item.title, item.url)
                                    }) {
                                        Icon(
                                            if (alreadyBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (alreadyBookmarked) "Remove bookmark" else "Bookmark",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(item.url))
                                        onShowMessage("Link copied")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onRemoveHistoryItem(item.url, item.visitedAtMs) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ManageLibraryTab.SAVED -> {
                if (filteredSaved.isEmpty()) {
                    EmptyLibraryState(Icons.Rounded.SaveAlt, "No Saved Pages or Files", "Downloaded files and saved page snapshots appear here.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredSaved, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenDownloadsApp() },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(
                                            imageVector = when {
                                                item.mimeType.startsWith("image/") -> Icons.Rounded.Image
                                                item.mimeType.startsWith("video/") -> Icons.Rounded.Videocam
                                                item.mimeType.startsWith("text/") -> Icons.Rounded.Description
                                                else -> Icons.Rounded.InsertDriveFile
                                            },
                                            contentDescription = null
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${formatBytesSimple(item.sizeBytes)} • ${item.mimeType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        IconButton(onClick = { onSaveDownloadToDevice(item) }) {
                                            Icon(Icons.Rounded.SaveAlt, contentDescription = "Save to device", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onCopyDownloadToVault(item) }) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "Save to Store", modifier = Modifier.size(18.dp))
                                        }
                                        if (item.sourceUrl.isNotBlank()) {
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(item.sourceUrl))
                                                onShowMessage("Source link copied")
                                            }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy source link", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(onClick = { onDeleteDownload(item.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete saved item", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ManageLibraryTab.BOOKMARKS -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        newTitle = ""
                        newUrl = ""
                        showAddBookmark = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Bookmark")
                    }
                    TextButton(onClick = onResetBookmarks) {
                        Text("Reset Defaults")
                    }
                }
                if (filteredBookmarks.isEmpty()) {
                    EmptyLibraryState(Icons.Rounded.Bookmark, "No Bookmarks Found", "Tap + to add your favorite sites.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredBookmarks, key = { it.url }) { bm ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenUrl(bm.url) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(bm.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onOpenUrl(bm.url) }) {
                                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open bookmark", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(bm.url))
                                        onShowMessage("Link copied")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onRemoveBookmark(bm.url) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBookmark) {
        AlertDialog(
            onDismissRequest = { showAddBookmark = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Add Bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val url = newUrl.trim()
                    showAddBookmark = false
                    if (url.isNotBlank()) onAddBookmark(newTitle.trim(), url)
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmark = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyLibraryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
