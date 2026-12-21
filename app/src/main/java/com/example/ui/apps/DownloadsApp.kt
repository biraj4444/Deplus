package com.example.ui.apps

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DownloadItem
import com.example.data.formatBytesSimple
import java.io.File

@Composable
fun DownloadsInScreenApp(
    downloads: List<DownloadItem>,
    isDownloading: Boolean,
    onStartDownload: (String) -> Unit,
    onSaveToDevice: (DownloadItem) -> Unit,
    onCopyToVault: (DownloadItem) -> Unit,
    onDelete: (String) -> Unit,
    onBuildOpenIntent: (DownloadItem) -> Intent?,
    onShowMessage: (String) -> Unit,
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showUrlDialog by remember { mutableStateOf(false) }
    var urlText by remember { mutableStateOf("") }
    var previewItem by remember { mutableStateOf<DownloadItem?>(null) }

    BackHandler {
        if (previewItem != null) previewItem = null else onExitHome()
    }

    previewItem?.let { item ->
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = { previewItem = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(item.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    IconButton(onClick = { onSaveToDevice(item) }) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = "Save to device")
                    }
                    IconButton(onClick = { onCopyToVault(item) }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Copy to Store")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            when {
                item.mimeType.startsWith("image/") -> {
                    val bmp = rememberFileBitmap(item.localPath, 1440)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = item.fileName, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                item.mimeType.startsWith("text/") -> {
                    val text = remember(item.localPath) {
                        try { File(item.localPath).readText(Charsets.UTF_8).take(16_000) } catch (_: Exception) { "Unable to read file." }
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)
                    ) {
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Preview unavailable for ${item.mimeType}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = {
                            val intent = onBuildOpenIntent(item)
                            if (intent != null) {
                                try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                    onShowMessage("No app found to open this file")
                                }
                            }
                        }) { Text("Open with App") }
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitHome) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Downloads (${downloads.size})", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(onClick = { showUrlDialog = true }, modifier = Modifier.testTag("downloads_add_url_button")) {
                Icon(Icons.Rounded.Add, contentDescription = "Download from URL")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        if (isDownloading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }

        if (downloads.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("No Downloads Yet", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Download files from the browser, save pages, or tap + to download from any direct link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(onClick = { showUrlDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Download URL")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    var menuOpen by remember { mutableStateOf(false) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (item.mimeType.startsWith("image/") || item.mimeType.startsWith("text/")) {
                                    previewItem = item
                                } else {
                                    val intent = onBuildOpenIntent(item)
                                    if (intent != null) {
                                        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                            onShowMessage("No app found to open this file")
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        item.mimeType.startsWith("image/") -> Icons.Rounded.Image
                                        item.mimeType.startsWith("video/") -> Icons.Rounded.Videocam
                                        item.mimeType.startsWith("text/") -> Icons.Rounded.Description
                                        else -> Icons.Rounded.InsertDriveFile
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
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
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Download options")
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Save to Device") },
                                        leadingIcon = { Icon(Icons.Rounded.SaveAlt, contentDescription = null) },
                                        onClick = { menuOpen = false; onSaveToDevice(item) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Save to Store (PIN)") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        onClick = { menuOpen = false; onCopyToVault(item) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Open with App") },
                                        leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            val intent = onBuildOpenIntent(item)
                                            if (intent != null) {
                                                try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                                    onShowMessage("No app found to open this file")
                                                }
                                            }
                                        }
                                    )
                                    if (item.sourceUrl.isNotBlank()) {
                                        DropdownMenuItem(
                                            text = { Text("Copy Source Link") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                clipboard.setText(AnnotatedString(item.sourceUrl))
                                                onShowMessage("Source link copied")
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Delete") },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                        onClick = { menuOpen = false; onDelete(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Download from URL") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://example.com/file.pdf") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = urlText.trim()
                    showUrlDialog = false
                    urlText = ""
                    if (target.isNotBlank()) onStartDownload(target)
                }) { Text("Download") }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") }
            }
        )
    }
}
