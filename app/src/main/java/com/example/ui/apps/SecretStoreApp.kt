package com.example.ui.apps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.VaultItem
import com.example.data.VaultItemType
import com.example.data.formatBytesSimple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SecretStoreInScreenApp(
    hasPin: Boolean,
    unlocked: Boolean,
    items: List<VaultItem>,
    onSetupPin: (String) -> Boolean,
    onUnlock: (String) -> Boolean,
    onLock: () -> Unit,
    onSaveNote: (existingId: String?, title: String, content: String) -> Unit,
    onAddMedia: (List<Uri>, VaultItemType) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSaveToDevice: (VaultItem) -> Unit,
    onShowMessage: (String) -> Unit,
    onExitHome: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf<VaultItemType?>(null) }
    var activeItem by remember { mutableStateOf<VaultItem?>(null) }
    var creatingNote by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var showAddMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var changingPin by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) onAddMedia(uris, VaultItemType.IMAGE)
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) onAddMedia(uris, VaultItemType.VIDEO)
    }

    BackHandler {
        when {
            changingPin -> changingPin = false
            creatingNote || activeItem != null -> {
                creatingNote = false
                activeItem = null
            }
            else -> onExitHome()
        }
    }

    // PIN Setup / Unlock Gate
    if (!hasPin || changingPin) {
        PinEntryScreen(
            title = if (changingPin) "Change 4-Digit PIN" else "Create Store PIN",
            subtitle = "Protect private notes, images, and videos with a 4-digit passcode.",
            confirmMode = true,
            onPinConfirmed = { pin ->
                val ok = onSetupPin(pin)
                if (ok) changingPin = false
                ok
            },
            onBack = {
                if (changingPin) changingPin = false else onExitHome()
            }
        )
        return
    }

    if (!unlocked) {
        PinEntryScreen(
            title = "Store Locked",
            subtitle = "Enter your 4-digit PIN to open your secret album.",
            confirmMode = false,
            onVerifyPin = onUnlock,
            onBack = onExitHome
        )
        return
    }

    // Note Editor View
    if (creatingNote || activeItem?.type == VaultItemType.NOTE) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { creatingNote = false; activeItem = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Store")
                    }
                    Text(
                        if (creatingNote) "New Secret Note" else "Secret Note",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(listOf(noteTitle, noteBody).filter { it.isNotBlank() }.joinToString("\n\n")))
                        onShowMessage("Copied note text")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy text")
                    }
                    activeItem?.let { current ->
                        IconButton(onClick = { onSaveToDevice(current) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Save to device")
                        }
                        IconButton(onClick = {
                            onDeleteItem(current.id)
                            activeItem = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note")
                        }
                    }
                    TextButton(onClick = {
                        onSaveNote(activeItem?.id, noteTitle, noteBody)
                        creatingNote = false
                        activeItem = null
                    }) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    placeholder = { Text("Write private note…") },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
        return
    }

    // Secret Image / Video Viewer
    activeItem?.let { item ->
        if (item.type == VaultItemType.IMAGE || item.type == VaultItemType.VIDEO) {
            Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { activeItem = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = { onSaveToDevice(item) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Save to device", tint = Color.White)
                        }
                        IconButton(onClick = {
                            onDeleteItem(item.id)
                            activeItem = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color.White)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                val path = item.localPath
                if (path != null && File(path).exists()) {
                    if (item.type == VaultItemType.IMAGE) {
                        VaultZoomableImage(path = path, modifier = Modifier.weight(1f).fillMaxWidth())
                    } else {
                        VaultVideoPlayer(path = path, modifier = Modifier.weight(1f).fillMaxWidth())
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("File unavailable", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            return
        }
    }

    // Main Unlocked Store List
    val filtered = remember(items, selectedFilter) {
        if (selectedFilter == null) items else items.filter { it.type == selectedFilter }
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
                Column {
                    Text("Store", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${items.size} private item(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(onClick = { showAddMenu = true }, modifier = Modifier.testTag("store_add_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add to Store")
                    }
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("New Secret Note") },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                noteTitle = ""
                                noteBody = ""
                                creatingNote = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Images") },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Videos") },
                            leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                        )
                    }
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("store_more_menu")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Store options")
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Change 4-Digit PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Password, contentDescription = null) },
                            onClick = { showMoreMenu = false; changingPin = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Lock Store Now") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            onClick = { showMoreMenu = false; onLock() }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Filter row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(null to "All", VaultItemType.NOTE to "Notes", VaultItemType.IMAGE to "Images", VaultItemType.VIDEO to "Videos")
                .forEach { (type, label) ->
                    val selected = selectedFilter == type
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = type },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("Secret Album Is Empty", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Store private notes, images, and videos inside this PIN-locked space.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { noteTitle = ""; noteBody = ""; creatingNote = true }) {
                        Text("Note")
                    }
                    OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text("Image")
                    }
                    OutlinedButton(onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                        Text("Video")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    VaultItemRow(
                        item = item,
                        onOpen = {
                            if (item.type == VaultItemType.NOTE) {
                                noteTitle = item.title
                                noteBody = item.content
                            }
                            activeItem = item
                        },
                        onCopyText = {
                            clipboard.setText(AnnotatedString(item.content.ifBlank { item.title }))
                            onShowMessage("Copied text")
                        },
                        onSaveToDevice = { onSaveToDevice(item) },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultItemRow(
    item: VaultItem,
    onOpen: () -> Unit,
    onCopyText: () -> Unit,
    onSaveToDevice: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val thumb = if (item.type == VaultItemType.IMAGE && item.localPath != null) {
        rememberFileBitmap(item.localPath, 240)
    } else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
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
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when (item.type) {
                            VaultItemType.NOTE -> Icons.Rounded.Description
                            VaultItemType.IMAGE -> Icons.Rounded.Image
                            VaultItemType.VIDEO -> Icons.Rounded.PlayCircleOutline
                        },
                        contentDescription = item.type.label,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (item.type == VaultItemType.NOTE) {
                        item.content.ifBlank { "Empty note" }.replace('\n', ' ')
                    } else {
                        "${item.type.label} • ${formatBytesSimple(item.sizeBytes)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Item actions")
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    if (item.type == VaultItemType.NOTE) {
                        DropdownMenuItem(
                            text = { Text("Copy Text") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = { menuOpen = false; onCopyText() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Save to Device") },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        onClick = { menuOpen = false; onSaveToDevice() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = { menuOpen = false; confirmDelete = true }
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete from Store?") },
            text = { Text("\"${item.title}\" will be permanently removed from your secret album.") },
            confirmButton = {
                Button(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PinEntryScreen(
    title: String,
    subtitle: String,
    confirmMode: Boolean,
    onPinConfirmed: (String) -> Boolean = { false },
    onVerifyPin: (String) -> Boolean = { false },
    onBack: () -> Unit
) {
    var entry by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val displayTitle = when {
        confirmMode && firstPin != null -> "Confirm 4-Digit PIN"
        else -> title
    }

    fun handleDigit(digit: String) {
        if (entry.length >= 4) return
        errorMsg = null
        val next = entry + digit
        entry = next
        if (next.length == 4) {
            if (confirmMode) {
                if (firstPin == null) {
                    firstPin = next
                    entry = ""
                } else if (firstPin == next) {
                    if (!onPinConfirmed(next)) {
                        errorMsg = "Could not save PIN"
                        firstPin = null
                    }
                    entry = ""
                } else {
                    errorMsg = "PINs do not match. Try again."
                    firstPin = null
                    entry = ""
                }
            } else {
                if (!onVerifyPin(next)) {
                    errorMsg = "Incorrect PIN"
                    entry = ""
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Store", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(displayTitle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                val filled = i < entry.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) Color.White else Color.Transparent)
                        .border(1.5.dp, if (filled) Color.White else MaterialTheme.colorScheme.outline, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = errorMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.height(18.dp)
        )
        Spacer(Modifier.height(24.dp))
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "⌫")
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.size(72.dp))
                        } else {
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (key == "⌫") {
                                            if (entry.isNotEmpty()) entry = entry.dropLast(1)
                                            errorMsg = null
                                        } else {
                                            handleDigit(key)
                                        }
                                    }
                                    .testTag("pin_key_$key"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                                    } else {
                                        Text(key, style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1.2f))
    }
}

@Composable
private fun VaultZoomableImage(path: String, modifier: Modifier = Modifier) {
    val bmp = rememberFileBitmap(path, 1440)
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offset by remember(path) { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(path) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val next = (scale * zoom).coerceIn(1f, 5f)
                    scale = next
                    offset = if (next > 1f) offset + pan else Offset.Zero
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Secret image",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
            )
        } else {
            Text("Loading image…", color = Color.White)
        }
    }
}

@Composable
private fun VaultVideoPlayer(path: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoPath(path)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                }
            }
        )
    }
}

@Composable
fun rememberFileBitmap(path: String, maxDim: Int): Bitmap? {
    var bmp by remember(path, maxDim) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path, maxDim) {
        bmp = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            } catch (_: Exception) {
                null
            }
        }
    }
    return bmp
}
