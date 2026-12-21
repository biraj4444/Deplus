package com.example.ui.apps

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InstalledAppInfo
import com.example.data.NoteItem
import com.example.data.SafCrumb
import com.example.data.SafFileItem
import com.example.data.SafFolderRoot
import com.example.data.formatBytesSimple
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun FilesInScreenApp(
    roots: List<SafFolderRoot>,
    activeRoot: SafFolderRoot?,
    crumbs: List<SafCrumb>,
    files: List<SafFileItem>,
    isLoading: Boolean,
    onTreePicked: (Uri) -> Unit,
    onOpenRoot: (SafFolderRoot) -> Unit,
    onOpenDir: (SafFileItem) -> Unit,
    onNavigateUp: () -> Boolean,
    onDeleteItem: (SafFileItem) -> Unit,
    onOpenIntent: (SafFileItem) -> Intent,
    onExitHome: () -> Unit
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<SafFileItem?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(onTreePicked)
    }

    BackHandler {
        if (!onNavigateUp()) onExitHome()
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (!onNavigateUp()) onExitHome() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Files", style = MaterialTheme.typography.titleMedium)
                    crumbs.lastOrNull()?.let {
                        Text(it.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = { picker.launch(null) }) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Add folder")
            }
        }

        if (roots.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("Browse Device Folders", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text("Link any internal or SD card folder with zero-permission Storage Access Framework.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Button(onClick = { picker.launch(null) }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("Select Folder")
                }
            }
        } else if (isLoading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (roots.size > 1) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            roots.forEach { r ->
                                FilterChip(
                                    selected = r.uriString == activeRoot?.uriString,
                                    onClick = { onOpenRoot(r) },
                                    label = { Text(r.displayName) }
                                )
                            }
                        }
                    }
                }
                items(files, key = { it.documentId }) { f ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (f.isDirectory) onOpenDir(f)
                                else try { context.startActivity(onOpenIntent(f)) } catch (_: ActivityNotFoundException) {}
                            },
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                if (f.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                contentDescription = null,
                                tint = if (f.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (f.isDirectory) "Folder" else formatBytesSimple(f.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { pendingDelete = f }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${f.name}", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${item.name}?") },
            text = { Text("This permanently removes the file from storage.") },
            confirmButton = {
                Button(onClick = { onDeleteItem(item); pendingDelete = null }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun NotesInScreenApp(
    notes: List<NoteItem>,
    onSaveNote: (id: String?, title: String, content: String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSaveNoteToDevice: (NoteItem) -> Unit,
    onCopyNoteToVault: (NoteItem) -> Unit,
    onShowMessage: (String) -> Unit,
    onExitHome: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var isCreating by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }

    BackHandler {
        if (isCreating || editingNote != null) {
            isCreating = false; editingNote = null
        } else {
            onExitHome()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (isCreating || editingNote != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { isCreating = false; editingNote = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to notes")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(listOf(titleInput, bodyInput).filter { it.isNotBlank() }.joinToString("\n\n")))
                            onShowMessage("Note copied")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy text")
                        }
                        editingNote?.let { note ->
                            IconButton(onClick = { onSaveNoteToDevice(note.copy(title = titleInput.ifBlank { note.title }, content = bodyInput)) }) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = "Save to device")
                            }
                            IconButton(onClick = { onCopyNoteToVault(note.copy(title = titleInput.ifBlank { note.title }, content = bodyInput)) }) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Copy to Store")
                            }
                        }
                        TextButton(
                            onClick = {
                                onSaveNote(editingNote?.id, titleInput, bodyInput)
                                isCreating = false
                                editingNote = null
                            }
                        ) {
                            Text("Save", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        placeholder = { Text("Write note…") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExitHome) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Notes (${notes.size})", style = MaterialTheme.typography.titleLarge)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    editingNote = note
                                    titleInput = note.title
                                    bodyInput = note.content
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.padding(top = 2.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(note.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onTogglePin(note.id) }) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = "Pin note", tint = if (note.pinned) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note")
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = {
                    isCreating = true
                    editingNote = null
                    titleInput = ""
                    bodyInput = ""
                },
                containerColor = Color.White,
                contentColor = Color.Black,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New note")
            }
        }
    }
}

@Composable
fun CalculatorInScreenApp(onExitHome: () -> Unit) {
    BackHandler { onExitHome() }
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    val buttons = listOf(
        listOf("C", "(", ")", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "=")
    )

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExitHome) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Calculator", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            Text(expr.ifEmpty { " " }, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            Text(result, style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily, fontSize = 44.sp), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            buttons.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "−", "+", "=")
                        val bg = when {
                            key == "=" -> Color.White
                            isOp -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> Color.Black
                        }
                        val fg = when {
                            key == "=" -> Color.Black
                            else -> Color.White
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    when (key) {
                                        "C" -> { expr = ""; result = "0" }
                                        "⌫" -> {
                                            expr = expr.dropLast(1)
                                            result = evalExpression(expr)
                                        }
                                        "=" -> {
                                            val computed = evalExpression(expr)
                                            result = computed
                                            if (computed != "Error") expr = computed
                                        }
                                        else -> {
                                            expr += key
                                            result = evalExpression(expr)
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.dp, if (key == "=") Color.White else MaterialTheme.colorScheme.outline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = fg)
                                } else {
                                    Text(key, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily), color = fg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun evalExpression(raw: String): String {
    if (raw.isBlank()) return "0"
    val clean = raw.replace("×", "*").replace("÷", "/").replace("−", "-")
    return try {
        val value = SimpleMathParser(clean).parse()
        if (value.isNaN() || value.isInfinite()) "Error"
        else if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    } catch (_: Exception) {
        "…"
    }
}

private class SimpleMathParser(private val s: String) {
    private var pos = -1
    private var ch = 0
    private fun nextChar() { ch = if (++pos < s.length) s[pos].code else -1 }
    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) { nextChar(); return true }
        return false
    }
    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < s.length) throw IllegalArgumentException("Unexpected")
        return x
    }
    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }
    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> x /= parseFactor()
                else -> return x
            }
        }
    }
    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        val x: Double
        val startPos = pos
        if (eat('('.code)) {
            x = parseExpression()
            eat(')'.code)
        } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            x = s.substring(startPos, pos).toDouble()
        } else {
            throw IllegalArgumentException("Invalid")
        }
        return x
    }
}

@Composable
fun ClockInScreenApp(
    clockText: String,
    dateText: String,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var mode by remember { mutableIntStateOf(0) } // 0=Clock/Stopwatch, 1=Timer
    var timerSec by remember { mutableIntStateOf(60) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running) {
            delay(50L)
            elapsedMs += 50L
        }
    }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec--
            if (timerSec == 0) timerRunning = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExitHome) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Clock & Timer", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(clockText, style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily, fontSize = 52.sp))
                Text(dateText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Stopwatch") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Timer") })
            }
            if (mode == 0) {
                val secs = elapsedMs / 1000
                val mins = secs / 60
                val remSec = secs % 60
                val centi = (elapsedMs % 1000) / 10
                Text(
                    String.format(Locale.US, "%02d:%02d.%02d", mins, remSec, centi),
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { running = !running }, modifier = Modifier.height(48.dp)) {
                        Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { running = false; elapsedMs = 0L }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                }
            } else {
                Text(
                    String.format(Locale.US, "%02d:%02d", timerSec / 60, timerSec % 60),
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60 to "1m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
                        FilterChip(selected = timerSec == sec && !timerRunning, onClick = { timerRunning = false; timerSec = sec }, label = { Text(label) })
                    }
                }
                Button(onClick = { if (timerSec > 0) timerRunning = !timerRunning }, modifier = Modifier.height(48.dp)) {
                    Icon(if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (timerRunning) "Pause Timer" else "Start Timer")
                }
            }
        }
    }
}

@Composable
fun AppDrawerInScreen(
    apps: List<InstalledAppInfo>,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase(Locale.US).contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onExitHome) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search ${apps.size} device apps") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(99.dp)
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val bmp = remember(app.packageName) {
                    try {
                        val d = app.icon ?: return@remember null
                        val b = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
                        val c = Canvas(b)
                        d.setBounds(0, 0, c.width, c.height)
                        d.draw(c)
                        b.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                }
                Column(
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onLaunchApp(app) }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (bmp != null) {
                        Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)))
                    } else {
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Apps, contentDescription = app.label)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(app.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
