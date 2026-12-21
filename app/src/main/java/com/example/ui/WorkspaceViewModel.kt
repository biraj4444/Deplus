package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkItem
import com.example.data.BrowserTab
import com.example.data.DisplayFramePreset
import com.example.data.DownloadItem
import com.example.data.HistoryItem
import com.example.data.NoteItem
import com.example.data.PrivacySettings
import com.example.data.SafCrumb
import com.example.data.SafFileItem
import com.example.data.SafFolderRoot
import com.example.data.ScreenAppId
import com.example.data.VaultAndDownloadStore
import com.example.data.VaultItem
import com.example.data.VaultItemType
import com.example.data.WallpaperMode
import com.example.data.WorkspaceRepository
import com.example.data.WorkspaceUiState
import com.example.data.defaultBookmarks
import com.example.data.defaultHomeApps
import com.example.data.normalizeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    val repository = WorkspaceRepository(application.applicationContext)
    val store = VaultAndDownloadStore(application.applicationContext)

    private val firstTab = BrowserTab(title = "Google", url = "https://www.google.com")
    private val initialRoots = repository.loadSafRoots()
    private val initialPrivacy = repository.loadPrivacySettings()

    private val _uiState = MutableStateFlow(
        WorkspaceUiState(
            framePreset = repository.loadFramePreset(),
            wallpaperMode = store.loadWallpaperMode(),
            customWallpaperPath = store.getCustomWallpaperPath(),
            homeApps = store.loadHomeApps(),
            deviceStatus = repository.readDeviceStatus(),
            networkStatus = repository.readNetworkStatus(),
            privacySettings = initialPrivacy,
            selectedDohProvider = repository.loadDohProvider(),
            dnsVpnBlockTrackers = repository.loadDnsVpnBlockTrackers(),
            dnsVpnLive = com.example.vpn.DnsVpnStateHolder.state.value,
            browserTabs = listOf(firstTab),
            activeBrowserTabId = firstTab.id,
            bookmarks = repository.loadBookmarks(),
            history = repository.loadHistory(),
            downloads = store.loadDownloads(),
            vaultHasPin = store.hasVaultPin(),
            vaultUnlocked = false,
            vaultItems = emptyList(),
            notes = repository.loadNotes(),
            safRoots = initialRoots,
            activeSafRoot = initialRoots.firstOrNull()
        )
    )
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            com.example.vpn.DnsVpnStateHolder.state.collect { live ->
                _uiState.update { it.copy(dnsVpnLive = live) }
            }
        }
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { repository.queryInstalledApps() }
            _uiState.update { it.copy(installedApps = apps) }
            initialRoots.firstOrNull()?.let { openSafRoot(it) }
        }
        viewModelScope.launch {
            while (isActive) {
                _uiState.update {
                    it.copy(
                        deviceStatus = repository.readDeviceStatus(),
                        networkStatus = repository.readNetworkStatus()
                    )
                }
                delay(5_000L)
            }
        }
    }

    fun refreshNetworkNow() {
        _uiState.update {
            it.copy(
                deviceStatus = repository.readDeviceStatus(),
                networkStatus = repository.readNetworkStatus(),
                snackbarMessage = "Network status refreshed"
            )
        }
    }

    fun launchScreenApp(appId: ScreenAppId) {
        _uiState.update { state ->
            val updatedOpen = (listOf(appId) + state.openApps.filterNot { it == appId }).distinct()
            val lockedOnReopen = if (appId != ScreenAppId.STORE) false else state.vaultUnlocked
            state.copy(
                activeApp = appId,
                openApps = updatedOpen,
                showRecents = false,
                showQuickSettings = false,
                showEditHomeApps = false,
                vaultUnlocked = if (appId == ScreenAppId.STORE) state.vaultUnlocked else lockedOnReopen
            )
        }
    }

    fun goHome() {
        _uiState.update {
            it.copy(
                activeApp = null,
                showRecents = false,
                showQuickSettings = false,
                showEditHomeApps = false,
                vaultUnlocked = false
            )
        }
    }

    fun toggleRecents() {
        _uiState.update {
            it.copy(
                showRecents = !it.showRecents,
                showQuickSettings = false
            )
        }
    }

    fun toggleQuickSettings() {
        _uiState.update {
            it.copy(
                showQuickSettings = !it.showQuickSettings,
                showRecents = false
            )
        }
    }

    fun setFramePreset(preset: DisplayFramePreset) {
        repository.saveFramePreset(preset)
        _uiState.update { it.copy(framePreset = preset) }
    }

    fun cycleFramePreset() {
        val all = DisplayFramePreset.entries
        val next = all[(all.indexOf(_uiState.value.framePreset) + 1) % all.size]
        setFramePreset(next)
        showMessage("Display mode: ${next.label}")
    }

    // Wallpaper controls
    fun setWallpaperMode(mode: WallpaperMode) {
        store.saveWallpaperMode(mode)
        _uiState.update { it.copy(wallpaperMode = mode, snackbarMessage = "Wallpaper: ${mode.label}") }
    }

    fun setCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { store.saveCustomWallpaper(uri) }
            if (path != null) {
                _uiState.update {
                    it.copy(
                        wallpaperMode = WallpaperMode.CUSTOM,
                        customWallpaperPath = path,
                        snackbarMessage = "Custom wallpaper applied"
                    )
                }
            } else {
                showMessage("Could not load selected image")
            }
        }
    }

    // Home Screen App Insert / Remove
    fun toggleEditHomeApps(show: Boolean) {
        _uiState.update { it.copy(showEditHomeApps = show, showQuickSettings = false) }
    }

    fun toggleHomeApp(appId: ScreenAppId) {
        _uiState.update { state ->
            val current = state.homeApps
            val updated = if (current.contains(appId)) {
                if (current.size <= 1) current else current.filterNot { it == appId }
            } else {
                current + appId
            }
            store.saveHomeApps(updated)
            state.copy(homeApps = updated)
        }
    }

    fun resetHomeApps() {
        val defaults = defaultHomeApps()
        store.saveHomeApps(defaults)
        _uiState.update { it.copy(homeApps = defaults, snackbarMessage = "Home apps reset to default") }
    }

    fun updatePrivacySettings(transform: (PrivacySettings) -> PrivacySettings) {
        val updated = transform(_uiState.value.privacySettings)
        repository.savePrivacySettings(updated)
        _uiState.update { it.copy(privacySettings = updated) }
    }

    fun togglePrivacyShield() {
        val next = !_uiState.value.privacySettings.privacyShieldEnabled
        updatePrivacySettings { it.copy(privacyShieldEnabled = next) }
        showMessage(if (next) "Privacy Shield enabled" else "Privacy Shield paused")
    }

    fun incrementBlockedTracker() {
        _uiState.update { it.copy(blockedTrackersCount = it.blockedTrackersCount + 1) }
    }

    fun adjustTextZoom(delta: Int) {
        updatePrivacySettings {
            it.copy(textZoomPercent = (it.textZoomPercent + delta).coerceIn(75, 160))
        }
    }

    fun resetTextZoom() {
        updatePrivacySettings { it.copy(textZoomPercent = 100) }
    }

    fun setDohProvider(provider: com.example.vpn.DohProvider) {
        repository.saveDohProvider(provider)
        _uiState.update { it.copy(selectedDohProvider = provider) }
        com.example.vpn.PocketDnsVpnService.updateConfig(
            getApplication(),
            provider,
            _uiState.value.dnsVpnBlockTrackers
        )
        showMessage("DNS provider set to ${provider.label}")
    }

    fun setDnsVpnBlockTrackers(enabled: Boolean) {
        repository.saveDnsVpnBlockTrackers(enabled)
        _uiState.update { it.copy(dnsVpnBlockTrackers = enabled) }
        com.example.vpn.PocketDnsVpnService.updateConfig(
            getApplication(),
            _uiState.value.selectedDohProvider,
            enabled
        )
    }

    fun startBuiltInDnsVpn() {
        val state = _uiState.value
        com.example.vpn.PocketDnsVpnService.startService(
            getApplication(),
            state.selectedDohProvider,
            state.dnsVpnBlockTrackers
        )
        showMessage("Starting ${state.selectedDohProvider.label} DNS Privacy VPN…")
    }

    fun stopBuiltInDnsVpn() {
        com.example.vpn.PocketDnsVpnService.stopService(getApplication())
        showMessage("DNS Privacy VPN turned off")
    }

    fun closeOpenApp(appId: ScreenAppId) {
        _uiState.update { state ->
            val remaining = state.openApps.filterNot { it == appId }
            val nextActive = if (state.activeApp == appId) null else state.activeApp
            state.copy(
                openApps = remaining,
                activeApp = nextActive,
                showRecents = if (remaining.isEmpty()) false else state.showRecents
            )
        }
    }

    fun closeAllOpenApps() {
        _uiState.update {
            it.copy(
                openApps = emptyList(),
                activeApp = null,
                showRecents = false
            )
        }
        showMessage("Closed all open windows")
    }

    fun openUrlInBrowser(rawUrl: String, inNewTab: Boolean = false) {
        val httpsOnly = _uiState.value.privacySettings.let { it.privacyShieldEnabled && it.httpsOnly }
        val url = normalizeUrl(rawUrl, httpsOnly = httpsOnly)
        _uiState.update { state ->
            val tabs = if (inNewTab || state.browserTabs.isEmpty()) {
                val newTab = BrowserTab(title = url.substringAfter("://").substringBefore('/'), url = url)
                state.browserTabs + newTab to newTab.id
            } else {
                val updated = state.browserTabs.map {
                    if (it.id == state.activeBrowserTabId) it.copy(url = url, title = url.substringAfter("://").substringBefore('/'))
                    else it
                }
                updated to state.activeBrowserTabId
            }
            val openApps = (listOf(ScreenAppId.BROWSER) + state.openApps.filterNot { it == ScreenAppId.BROWSER }).distinct()
            state.copy(
                browserTabs = tabs.first,
                activeBrowserTabId = tabs.second,
                activeApp = ScreenAppId.BROWSER,
                openApps = openApps,
                showRecents = false,
                showQuickSettings = false
            )
        }
    }

    fun createBrowserTab(url: String = "https://www.google.com") {
        val newTab = BrowserTab(title = "New Tab", url = url)
        _uiState.update {
            it.copy(
                browserTabs = it.browserTabs + newTab,
                activeBrowserTabId = newTab.id
            )
        }
    }

    fun selectBrowserTab(tabId: String) {
        _uiState.update { it.copy(activeBrowserTabId = tabId) }
    }

    fun closeBrowserTab(tabId: String) {
        _uiState.update { state ->
            val remaining = state.browserTabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTab(title = "Google", url = "https://www.google.com")
                state.copy(browserTabs = listOf(fresh), activeBrowserTabId = fresh.id)
            } else {
                val nextActive = if (state.activeBrowserTabId == tabId) remaining.last().id else state.activeBrowserTabId
                state.copy(browserTabs = remaining, activeBrowserTabId = nextActive)
            }
        }
    }

    fun toggleBrowserDesktopMode(tabId: String) {
        _uiState.update { state ->
            state.copy(
                browserTabs = state.browserTabs.map {
                    if (it.id == tabId) it.copy(isDesktopMode = !it.isDesktopMode) else it
                }
            )
        }
    }

    fun onBrowserPageFinished(tabId: String, title: String, url: String) {
        if (url.isBlank()) return
        val cleanTitle = title.ifBlank { url.substringAfter("://").substringBefore('/') }
        _uiState.update { state ->
            val updatedTabs = state.browserTabs.map {
                if (it.id == tabId) it.copy(title = cleanTitle, url = url) else it
            }
            val newHistory = (listOf(HistoryItem(cleanTitle, url, System.currentTimeMillis())) +
                state.history.filterNot { it.url == url }).take(40)
            repository.saveHistory(newHistory)
            state.copy(browserTabs = updatedTabs, history = newHistory)
        }
    }

    fun addBookmark(title: String, url: String) {
        val safeUrl = normalizeUrl(url, httpsOnly = false)
        val cleanTitle = title.ifBlank { safeUrl.substringAfter("://").substringBefore('/') }
        _uiState.update { state ->
            val updated = (listOf(BookmarkItem(cleanTitle, safeUrl, "Saved")) +
                state.bookmarks.filterNot { it.url == safeUrl }).take(40)
            repository.saveBookmarks(updated)
            state.copy(bookmarks = updated, snackbarMessage = "Saved $cleanTitle")
        }
    }

    fun removeBookmark(url: String) {
        _uiState.update { state ->
            val updated = state.bookmarks.filterNot { it.url == url }
            repository.saveBookmarks(updated)
            state.copy(bookmarks = updated, snackbarMessage = "Bookmark removed")
        }
    }

    fun resetBookmarks() {
        val defaults = defaultBookmarks()
        repository.saveBookmarks(defaults)
        _uiState.update { it.copy(bookmarks = defaults, snackbarMessage = "Bookmarks reset") }
    }

    fun removeHistoryItem(url: String, visitedAtMs: Long) {
        _uiState.update { state ->
            val updated = state.history.filterNot { it.url == url && it.visitedAtMs == visitedAtMs }
            repository.saveHistory(updated)
            state.copy(history = updated, snackbarMessage = "History item removed")
        }
    }

    fun clearBrowserHistory() {
        repository.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList(), snackbarMessage = "Browsing history cleared") }
    }

    fun burnBrowserSessionData() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        } catch (_: Exception) {
            // Ignore WebView cleanup errors on unsupported emulators
        }
        repository.saveHistory(emptyList())
        _uiState.update {
            it.copy(
                history = emptyList(),
                blockedTrackersCount = 0,
                snackbarMessage = "Cookies, web storage, and history cleared"
            )
        }
    }

    // Downloads
    fun startDownload(url: String, contentDisposition: String? = null, mimeType: String? = null) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, snackbarMessage = "Downloading…") }
            val result = withContext(Dispatchers.IO) {
                store.downloadUrlToInternal(url, contentDisposition, mimeType)
            }
            val updated = withContext(Dispatchers.IO) { store.loadDownloads() }
            result.fold(
                onSuccess = { item ->
                    _uiState.update {
                        it.copy(
                            downloads = updated,
                            isDownloading = false,
                            snackbarMessage = "Downloaded ${item.fileName}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            snackbarMessage = "Download failed: ${err.message ?: "Error"}"
                        )
                    }
                }
            )
        }
    }

    fun saveTextSnapshotToDownloads(title: String, body: String, extension: String = "txt") {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                store.saveTextFileToDownloads(title, body, extension)
            }
            val updated = withContext(Dispatchers.IO) { store.loadDownloads() }
            result.fold(
                onSuccess = { item ->
                    _uiState.update {
                        it.copy(downloads = updated, snackbarMessage = "Saved ${item.fileName}")
                    }
                },
                onFailure = { showMessage("Save failed: ${it.message ?: "Error"}") }
            )
        }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { store.deleteDownload(id) }
            _uiState.update { it.copy(downloads = updated, snackbarMessage = "Download removed") }
        }
    }

    fun saveDownloadToDevice(item: DownloadItem) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                store.saveLocalFileToDevice(item.localPath, item.fileName, item.mimeType)
            }
            showMessage(result.getOrElse { it.message ?: "Unable to save to device" })
        }
    }

    fun copyDownloadToVault(item: DownloadItem) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { store.copyDownloadToVault(item) }
            val unlocked = _uiState.value.vaultUnlocked
            val items = if (unlocked) withContext(Dispatchers.IO) { store.loadVaultItems() } else _uiState.value.vaultItems
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(vaultItems = items, snackbarMessage = "Saved privately to Store")
                    }
                },
                onFailure = { showMessage(it.message ?: "Unable to copy to Store") }
            )
        }
    }

    // Secret Store / Vault (4-digit PIN)
    fun setupVaultPin(pin: String): Boolean {
        val ok = store.setVaultPin(pin)
        if (ok) {
            val items = store.loadVaultItems()
            _uiState.update {
                it.copy(
                    vaultHasPin = true,
                    vaultUnlocked = true,
                    vaultItems = items,
                    snackbarMessage = "Store 4-digit PIN set"
                )
            }
        }
        return ok
    }

    fun unlockVault(pin: String): Boolean {
        val ok = store.verifyVaultPin(pin)
        if (ok) {
            val items = store.loadVaultItems()
            _uiState.update { it.copy(vaultUnlocked = true, vaultItems = items) }
        }
        return ok
    }

    fun lockVault() {
        _uiState.update { it.copy(vaultUnlocked = false, vaultItems = emptyList()) }
    }

    fun saveVaultNote(existingId: String?, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                store.saveVaultNote(existingId, title, content)
            }
            _uiState.update { it.copy(vaultItems = updated, snackbarMessage = "Secret note saved") }
        }
    }

    fun addMediaToVault(uris: List<Uri>, type: VaultItemType) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    if (store.importUriIntoVault(uri, type).isSuccess) count++
                }
            }
            val updated = withContext(Dispatchers.IO) { store.loadVaultItems() }
            _uiState.update {
                it.copy(
                    vaultItems = updated,
                    snackbarMessage = if (count > 0) "Added $count item(s) to Store" else "Could not import media"
                )
            }
        }
    }

    fun deleteVaultItem(id: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { store.deleteVaultItem(id) }
            _uiState.update { it.copy(vaultItems = updated, snackbarMessage = "Removed from Store") }
        }
    }

    fun saveVaultItemToDevice(item: VaultItem) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                if (item.type == VaultItemType.NOTE) {
                    store.saveTextToDeviceDownloads(item.title, item.content)
                } else {
                    val path = item.localPath ?: return@withContext Result.failure(IllegalStateException("Missing file"))
                    store.saveLocalFileToDevice(path, item.fileName.ifBlank { item.title }, item.mimeType)
                }
            }
            showMessage(result.getOrElse { it.message ?: "Unable to save to device" })
        }
    }

    fun saveNoteToDevice(note: NoteItem) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                store.saveTextToDeviceDownloads(note.title, note.content)
            }
            showMessage(result.getOrElse { it.message ?: "Unable to save note" })
        }
    }

    fun moveNoteToVault(note: NoteItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.saveVaultNote(null, note.title, note.content) }
            if (_uiState.value.vaultUnlocked) {
                val updated = withContext(Dispatchers.IO) { store.loadVaultItems() }
                _uiState.update { it.copy(vaultItems = updated, snackbarMessage = "Copied note to Store") }
            } else {
                showMessage("Copied note to Store")
            }
        }
    }

    fun saveGalleryPhotoToDevice(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                store.saveUriToDevice(uri, "photo_${System.currentTimeMillis()}.jpg", "image/jpeg")
            }
            showMessage(result.getOrElse { it.message ?: "Unable to save image" })
        }
    }

    // Photos
    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            state.copy(selectedPhotos = (uris + state.selectedPhotos).distinct())
        }
    }

    fun removePhoto(uri: Uri) {
        _uiState.update { state ->
            state.copy(selectedPhotos = state.selectedPhotos.filterNot { it == uri })
        }
    }

    // Notes
    fun saveNote(existingId: String?, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        _uiState.update { state ->
            val updated = if (existingId == null) {
                listOf(NoteItem(title = title.ifBlank { "Untitled" }, content = content)) + state.notes
            } else {
                state.notes.map {
                    if (it.id == existingId) it.copy(
                        title = title.ifBlank { "Untitled" },
                        content = content,
                        updatedAtMs = System.currentTimeMillis()
                    ) else it
                }
            }.sortedByDescending { it.pinned }
            repository.saveNotes(updated)
            state.copy(notes = updated)
        }
    }

    fun togglePinNote(noteId: String) {
        _uiState.update { state ->
            val updated = state.notes.map {
                if (it.id == noteId) it.copy(pinned = !it.pinned) else it
            }.sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAtMs })
            repository.saveNotes(updated)
            state.copy(notes = updated)
        }
    }

    fun deleteNote(noteId: String) {
        _uiState.update { state ->
            val updated = state.notes.filterNot { it.id == noteId }
            repository.saveNotes(updated)
            state.copy(notes = updated, snackbarMessage = "Note deleted")
        }
    }

    // SAF File Explorer
    fun onSafTreePicked(uri: Uri) {
        val root = repository.saveSafRoot(uri)
        val roots = repository.loadSafRoots()
        _uiState.update { it.copy(safRoots = roots, activeSafRoot = root) }
        openSafRoot(root)
    }

    fun openSafRoot(root: SafFolderRoot) {
        val treeUri = Uri.parse(root.uriString)
        val docId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return
        }
        _uiState.update {
            it.copy(
                activeSafRoot = root,
                safCrumbs = listOf(SafCrumb(docId, root.displayName))
            )
        }
        loadSafFolder(treeUri, docId)
    }

    fun openSafDirectory(item: SafFileItem) {
        val root = _uiState.value.activeSafRoot ?: return
        if (!item.isDirectory) return
        _uiState.update { it.copy(safCrumbs = it.safCrumbs + SafCrumb(item.documentId, item.name)) }
        loadSafFolder(Uri.parse(root.uriString), item.documentId)
    }

    fun navigateSafUp(): Boolean {
        val root = _uiState.value.activeSafRoot ?: return false
        val crumbs = _uiState.value.safCrumbs
        if (crumbs.size <= 1) return false
        val next = crumbs.dropLast(1)
        _uiState.update { it.copy(safCrumbs = next) }
        loadSafFolder(Uri.parse(root.uriString), next.last().documentId)
        return true
    }

    fun deleteSafItem(item: SafFileItem) {
        val root = _uiState.value.activeSafRoot ?: return
        val currentDocId = _uiState.value.safCrumbs.lastOrNull()?.documentId ?: return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { repository.deleteSafFile(item.uri) }
            showMessage(if (ok) "Deleted ${item.name}" else "Unable to delete file")
            if (ok) loadSafFolder(Uri.parse(root.uriString), currentDocId)
        }
    }

    fun openSafItemIntent(item: SafFileItem): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(item.uri, item.mimeType.ifBlank { "*/*" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun loadSafFolder(treeUri: Uri, docId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(safLoading = true) }
            val files = withContext(Dispatchers.IO) {
                try { repository.listSafChildren(treeUri, docId) } catch (_: Exception) { emptyList() }
            }
            _uiState.update { it.copy(safFiles = files, safLoading = false) }
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
