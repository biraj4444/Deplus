package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wallpaper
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DisplayFramePreset
import com.example.data.ScreenAppId
import com.example.data.WallpaperMode
import com.example.data.WorkspaceUiState
import com.example.ui.apps.AppDrawerInScreen
import com.example.ui.apps.CalculatorInScreenApp
import com.example.ui.apps.ClockInScreenApp
import com.example.ui.apps.DownloadsInScreenApp
import com.example.ui.apps.FilesInScreenApp
import com.example.ui.apps.GmailHubInScreenApp
import com.example.ui.apps.MultiTabBrowserApp
import com.example.ui.apps.NotesInScreenApp
import com.example.ui.apps.PhotosInScreenApp
import com.example.ui.apps.SecretStoreInScreenApp
import com.example.ui.apps.SmartNetworkInScreenApp
import com.example.ui.apps.WorkspaceSettingsInScreenApp
import com.example.ui.apps.YouTubeInScreenApp
import com.example.ui.apps.rememberFileBitmap

private data class AppTileMeta(
    val id: ScreenAppId,
    val label: String,
    val icon: ImageVector
)

private val AllAppMeta: Map<ScreenAppId, AppTileMeta> = mapOf(
    ScreenAppId.BROWSER to AppTileMeta(ScreenAppId.BROWSER, "Browser", Icons.Rounded.Language),
    ScreenAppId.YOUTUBE to AppTileMeta(ScreenAppId.YOUTUBE, "YouTube", Icons.Rounded.PlayCircle),
    ScreenAppId.GMAIL to AppTileMeta(ScreenAppId.GMAIL, "Gmail", Icons.Rounded.Email),
    ScreenAppId.PHOTOS to AppTileMeta(ScreenAppId.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary),
    ScreenAppId.STORE to AppTileMeta(ScreenAppId.STORE, "Store", Icons.Rounded.Lock),
    ScreenAppId.DOWNLOADS to AppTileMeta(ScreenAppId.DOWNLOADS, "Downloads", Icons.Rounded.Download),
    ScreenAppId.NETWORK to AppTileMeta(ScreenAppId.NETWORK, "Network", Icons.Rounded.VpnKey),
    ScreenAppId.FILES to AppTileMeta(ScreenAppId.FILES, "Files", Icons.Rounded.Folder),
    ScreenAppId.NOTES to AppTileMeta(ScreenAppId.NOTES, "Notes", Icons.Rounded.Description),
    ScreenAppId.CALCULATOR to AppTileMeta(ScreenAppId.CALCULATOR, "Calc", Icons.Rounded.Calculate),
    ScreenAppId.CLOCK to AppTileMeta(ScreenAppId.CLOCK, "Clock", Icons.Rounded.Schedule),
    ScreenAppId.SETTINGS to AppTileMeta(ScreenAppId.SETTINGS, "Settings", Icons.Rounded.Settings),
    ScreenAppId.APPS to AppTileMeta(ScreenAppId.APPS, "All Apps", Icons.Rounded.Apps)
)

@Composable
fun PocketScreenApp(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHost = remember { SnackbarHostState() }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.setCustomWallpaper(it) }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.startBuiltInDnsVpn()
        }
    }

    fun prepareAndStartBuiltInVpn() {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.startBuiltInDnsVpn()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        prepareAndStartBuiltInVpn()
    }

    fun toggleBuiltInDnsVpn() {
        if (state.dnsVpnLive.isRunning) {
            viewModel.stopBuiltInDnsVpn()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            prepareAndStartBuiltInVpn()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHost.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val preset = state.framePreset
    val isConstrained = preset != DisplayFramePreset.FULL

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        val maxFrameWidth = when (preset) {
            DisplayFramePreset.PHONE -> 420.dp
            DisplayFramePreset.WIDE -> 860.dp
            DisplayFramePreset.FULL -> maxWidth
        }

        Column(
            modifier = Modifier
                .widthIn(max = maxFrameWidth)
                .fillMaxSize()
                .background(Color.Black)
                .then(
                    if (isConstrained) Modifier.border(1.dp, MaterialTheme.colorScheme.outline)
                    else Modifier
                )
        ) {
            // Main Content Area (NO top status bar, NO timestamp, NO battery, NO top body frame!)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(
                    targetState = state.activeApp,
                    label = "active_screen_app"
                ) { activeApp ->
                    when (activeApp) {
                        null -> MonochromeHomeScreen(
                            state = state,
                            onSearchSubmit = { query -> viewModel.openUrlInBrowser(query, inNewTab = false) },
                            onLaunchApp = { id ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.launchScreenApp(id)
                            },
                            onOpenControlPanel = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleQuickSettings()
                            }
                        )

                        ScreenAppId.BROWSER -> MultiTabBrowserApp(
                            tabs = state.browserTabs,
                            activeTabId = state.activeBrowserTabId,
                            bookmarks = state.bookmarks,
                            history = state.history,
                            privacySettings = state.privacySettings,
                            blockedTrackersCount = state.blockedTrackersCount,
                            onSelectTab = viewModel::selectBrowserTab,
                            onCreateTab = viewModel::createBrowserTab,
                            onCloseTab = viewModel::closeBrowserTab,
                            onToggleDesktopMode = viewModel::toggleBrowserDesktopMode,
                            onTogglePrivacyShield = viewModel::togglePrivacyShield,
                            onTrackerBlocked = viewModel::incrementBlockedTracker,
                            onAdjustZoom = viewModel::adjustTextZoom,
                            onResetZoom = viewModel::resetTextZoom,
                            onPageFinished = viewModel::onBrowserPageFinished,
                            onAddBookmark = viewModel::addBookmark,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onClearHistory = viewModel::clearBrowserHistory,
                            onStartDownload = viewModel::startDownload,
                            onSavePageSnapshot = { title, body ->
                                viewModel.saveTextSnapshotToDownloads(title, body, "txt")
                            },
                            onOpenDownloads = { viewModel.launchScreenApp(ScreenAppId.DOWNLOADS) },
                            onOpenNetworkSettings = { viewModel.launchScreenApp(ScreenAppId.NETWORK) },
                            onOpenInExternalChrome = { url ->
                                viewModel.showMessage(viewModel.repository.openInSystemBrowser(url))
                            },
                            onShowMessage = viewModel::showMessage,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.YOUTUBE -> YouTubeInScreenApp(
                            privacySettings = state.privacySettings,
                            onTrackerBlocked = viewModel::incrementBlockedTracker,
                            onStartDownload = viewModel::startDownload,
                            onOpenNativeYouTube = {
                                viewModel.showMessage(
                                    viewModel.repository.launchAppOrBrowser(
                                        "com.google.android.youtube",
                                        "https://m.youtube.com"
                                    )
                                )
                            },
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.GMAIL -> GmailHubInScreenApp(
                            onOpenGmailApp = {
                                viewModel.showMessage(
                                    viewModel.repository.launchAppOrBrowser(
                                        "com.google.android.gm",
                                        "https://mail.google.com"
                                    )
                                )
                            },
                            onOpenGmailInChrome = {
                                viewModel.showMessage(
                                    viewModel.repository.openInSystemBrowser("https://mail.google.com")
                                )
                            },
                            onComposeEmail = {
                                viewModel.showMessage(viewModel.repository.composeExternalEmail())
                            },
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.PHOTOS -> PhotosInScreenApp(
                            photos = state.selectedPhotos,
                            onAddPhotos = viewModel::addPhotos,
                            onRemovePhoto = viewModel::removePhoto,
                            onSavePhotoToDevice = viewModel::saveGalleryPhotoToDevice,
                            onSavePhotoToVault = { uri ->
                                viewModel.addMediaToVault(listOf(uri), com.example.data.VaultItemType.IMAGE)
                            },
                            onOpenGooglePhotos = {
                                viewModel.showMessage(
                                    viewModel.repository.launchAppOrBrowser(
                                        "com.google.android.apps.photos",
                                        "https://photos.google.com"
                                    )
                                )
                            },
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.STORE -> SecretStoreInScreenApp(
                            hasPin = state.vaultHasPin,
                            unlocked = state.vaultUnlocked,
                            items = state.vaultItems,
                            onSetupPin = viewModel::setupVaultPin,
                            onUnlock = viewModel::unlockVault,
                            onLock = viewModel::lockVault,
                            onSaveNote = viewModel::saveVaultNote,
                            onAddMedia = viewModel::addMediaToVault,
                            onDeleteItem = viewModel::deleteVaultItem,
                            onSaveToDevice = viewModel::saveVaultItemToDevice,
                            onShowMessage = viewModel::showMessage,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.DOWNLOADS -> DownloadsInScreenApp(
                            downloads = state.downloads,
                            isDownloading = state.isDownloading,
                            onStartDownload = { url -> viewModel.startDownload(url) },
                            onSaveToDevice = viewModel::saveDownloadToDevice,
                            onCopyToVault = viewModel::copyDownloadToVault,
                            onDelete = viewModel::deleteDownload,
                            onBuildOpenIntent = { item ->
                                viewModel.store.openFileIntent(item.localPath, item.mimeType)
                            },
                            onShowMessage = viewModel::showMessage,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.NETWORK -> SmartNetworkInScreenApp(
                            networkStatus = state.networkStatus,
                            privacySettings = state.privacySettings,
                            blockedTrackersCount = state.blockedTrackersCount,
                            dohProvider = state.selectedDohProvider,
                            dnsVpnBlockTrackers = state.dnsVpnBlockTrackers,
                            dnsVpnLive = state.dnsVpnLive,
                            onSelectDohProvider = viewModel::setDohProvider,
                            onToggleDnsVpnBlockTrackers = viewModel::setDnsVpnBlockTrackers,
                            onStartDnsVpn = viewModel::startBuiltInDnsVpn,
                            onStopDnsVpn = viewModel::stopBuiltInDnsVpn,
                            onRefreshNetwork = viewModel::refreshNetworkNow,
                            onTogglePrivacyShield = viewModel::togglePrivacyShield,
                            onUpdatePrivacy = viewModel::updatePrivacySettings,
                            onOpenVpnSettings = {
                                viewModel.showMessage(viewModel.repository.openSystemVpnSettings())
                            },
                            onOpenNetworkSettings = {
                                viewModel.showMessage(viewModel.repository.openSystemNetworkSettings())
                            },
                            onBurnData = viewModel::burnBrowserSessionData,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.SETTINGS -> WorkspaceSettingsInScreenApp(
                            framePreset = state.framePreset,
                            wallpaperMode = state.wallpaperMode,
                            privacySettings = state.privacySettings,
                            history = state.history,
                            bookmarks = state.bookmarks,
                            downloads = state.downloads,
                            onOpenUrl = { url -> viewModel.openUrlInBrowser(url, inNewTab = false) },
                            onAddBookmark = viewModel::addBookmark,
                            onRemoveBookmark = viewModel::removeBookmark,
                            onRemoveHistoryItem = viewModel::removeHistoryItem,
                            onSaveDownloadToDevice = viewModel::saveDownloadToDevice,
                            onCopyDownloadToVault = viewModel::copyDownloadToVault,
                            onDeleteDownload = viewModel::deleteDownload,
                            onOpenDownloadsApp = { viewModel.launchScreenApp(ScreenAppId.DOWNLOADS) },
                            onShowMessage = viewModel::showMessage,
                            onSelectFrame = viewModel::setFramePreset,
                            onSelectWallpaper = viewModel::setWallpaperMode,
                            onPickCustomWallpaper = {
                                wallpaperPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpenEditHomeApps = { viewModel.toggleEditHomeApps(true) },
                            onResetHomeApps = viewModel::resetHomeApps,
                            onClearHistory = viewModel::clearBrowserHistory,
                            onResetBookmarks = viewModel::resetBookmarks,
                            onBurnAllData = viewModel::burnBrowserSessionData,
                            onUpdatePrivacy = viewModel::updatePrivacySettings,
                            onOpenNetworkApp = { viewModel.launchScreenApp(ScreenAppId.NETWORK) },
                            onOpenSystemSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.FILES -> FilesInScreenApp(
                            roots = state.safRoots,
                            activeRoot = state.activeSafRoot,
                            crumbs = state.safCrumbs,
                            files = state.safFiles,
                            isLoading = state.safLoading,
                            onTreePicked = viewModel::onSafTreePicked,
                            onOpenRoot = viewModel::openSafRoot,
                            onOpenDir = viewModel::openSafDirectory,
                            onNavigateUp = viewModel::navigateSafUp,
                            onDeleteItem = viewModel::deleteSafItem,
                            onOpenIntent = viewModel::openSafItemIntent,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.NOTES -> NotesInScreenApp(
                            notes = state.notes,
                            onSaveNote = viewModel::saveNote,
                            onTogglePin = viewModel::togglePinNote,
                            onDeleteNote = viewModel::deleteNote,
                            onSaveNoteToDevice = viewModel::saveNoteToDevice,
                            onCopyNoteToVault = viewModel::moveNoteToVault,
                            onShowMessage = viewModel::showMessage,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.CALCULATOR -> CalculatorInScreenApp(onExitHome = viewModel::goHome)

                        ScreenAppId.CLOCK -> ClockInScreenApp(
                            clockText = state.deviceStatus.clockText,
                            dateText = state.deviceStatus.dateText,
                            onExitHome = viewModel::goHome
                        )

                        ScreenAppId.APPS -> AppDrawerInScreen(
                            apps = state.installedApps,
                            onLaunchApp = { app ->
                                viewModel.showMessage(
                                    viewModel.repository.launchAppOrBrowser(
                                        app.packageName,
                                        "https://www.google.com"
                                    )
                                )
                            },
                            onExitHome = viewModel::goHome
                        )
                    }
                }

                // Recents Overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showRecents,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 }
                ) {
                    RecentsSwitcherOverlay(
                        openApps = state.openApps,
                        activeApp = state.activeApp,
                        onSelectApp = viewModel::launchScreenApp,
                        onCloseApp = viewModel::closeOpenApp,
                        onClearAll = viewModel::closeAllOpenApps,
                        onDismiss = viewModel::toggleRecents
                    )
                }

                // Right-Side 3-Dot Control Panel Drawer (ALL app controls live here!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showQuickSettings,
                    enter = fadeIn() + slideInHorizontally { it },
                    exit = fadeOut() + slideOutHorizontally { it }
                ) {
                    RightControlPanelDrawer(
                        state = state,
                        onToggleShield = viewModel::togglePrivacyShield,
                        onToggleDnsVpn = ::toggleBuiltInDnsVpn,
                        onAdjustZoom = viewModel::adjustTextZoom,
                        onResetZoom = viewModel::resetTextZoom,
                        onSelectWallpaper = viewModel::setWallpaperMode,
                        onPickCustomWallpaper = {
                            wallpaperPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSelectFrame = viewModel::setFramePreset,
                        onEditHomeApps = { viewModel.toggleEditHomeApps(true) },
                        onOpenNetwork = { viewModel.launchScreenApp(ScreenAppId.NETWORK) },
                        onOpenSettings = { viewModel.launchScreenApp(ScreenAppId.SETTINGS) },
                        onOpenRecents = {
                            viewModel.toggleQuickSettings()
                            viewModel.toggleRecents()
                        },
                        onCloseAll = viewModel::closeAllOpenApps,
                        onDismiss = viewModel::toggleQuickSettings
                    )
                }

                SnackbarHost(
                    hostState = snackbarHost,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                )
            }
        }
    }

    if (state.showEditHomeApps) {
        EditHomeAppsDialog(
            selectedApps = state.homeApps,
            onToggleApp = viewModel::toggleHomeApp,
            onReset = viewModel::resetHomeApps,
            onDismiss = { viewModel.toggleEditHomeApps(false) }
        )
    }
}

@Composable
private fun MonochromeHomeScreen(
    state: WorkspaceUiState,
    onSearchSubmit: (String) -> Unit,
    onLaunchApp: (ScreenAppId) -> Unit,
    onOpenControlPanel: () -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    val customWallpaperBmp = if (state.wallpaperMode == WallpaperMode.CUSTOM && state.customWallpaperPath != null) {
        rememberFileBitmap(state.customWallpaperPath, 1440)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Wallpaper Background Layer
        when (state.wallpaperMode) {
            WallpaperMode.BLACK -> Unit
            WallpaperMode.MONO_ART -> {
                val grayscaleMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
                Image(
                    painter = painterResource(id = R.drawable.img_homescreen_wall_1797704469181),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(grayscaleMatrix)
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)))
            }
            WallpaperMode.MINIMAL_GRID -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 42.dp.toPx()
                    val line = Color(0xFF1A1A1A)
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }
            }
            WallpaperMode.CUSTOM -> {
                if (customWallpaperBmp != null) {
                    Image(
                        bitmap = customWallpaperBmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Minimal Brand Header (NO timestamp, NO battery!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PocketScreen",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.dnsVpnLive.isRunning || state.networkStatus.isVpnActive) {
                        Text(
                            text = if (state.dnsVpnLive.isRunning) "DNS VPN Active" else "VPN Active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onOpenControlPanel,
                    modifier = Modifier.testTag("home_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More controls",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Minimal Monochrome Search / URL Bar
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth().testTag("home_search_bar"),
                placeholder = { Text("Search or type URL…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White) },
                trailingIcon = {
                    IconButton(onClick = { onLaunchApp(ScreenAppId.BROWSER) }) {
                        Icon(Icons.Rounded.Language, contentDescription = "Open Browser", tint = Color.White)
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Black.copy(alpha = 0.85f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.72f),
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val q = searchText
                        searchText = ""
                        onSearchSubmit(q)
                    }
                )
            )

            // Customizable App Grid on Home Wallpaper
            val homeMetas = state.homeApps.mapNotNull { AllAppMeta[it] }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                homeMetas.chunked(4).forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowApps.forEach { app ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                HomeAppIcon(meta = app, onClick = { onLaunchApp(app.id) })
                            }
                        }
                        repeat((4 - rowApps.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAppIcon(
    meta: AppTileMeta,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("home_icon_${meta.id.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = meta.label,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = meta.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RightControlPanelDrawer(
    state: WorkspaceUiState,
    onToggleShield: () -> Unit,
    onToggleDnsVpn: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onSelectWallpaper: (WallpaperMode) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onSelectFrame: (DisplayFramePreset) -> Unit,
    onEditHomeApps: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecents: () -> Unit,
    onCloseAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(304.dp)
                .clickable(enabled = false) {},
            color = Color.Black,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Control Panel", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close control panel")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // VPN & Privacy Shield
                ControlSwitchRow(
                    icon = Icons.Rounded.VpnKey,
                    title = "DNS Privacy VPN",
                    subtitle = if (state.dnsVpnLive.isRunning) "${state.dnsVpnLive.provider.label} DoH active" else "Tap to protect DNS",
                    checked = state.dnsVpnLive.isRunning,
                    onCheckedChange = { onToggleDnsVpn() }
                )
                ControlSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = "Privacy Shield",
                    subtitle = "${state.blockedTrackersCount} trackers blocked",
                    checked = state.privacySettings.privacyShieldEnabled,
                    onCheckedChange = { onToggleShield() }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Zoom
                Text("Default Text Zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onAdjustZoom(-15) }, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                    OutlinedButton(onClick = onResetZoom, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) { Text("${state.privacySettings.textZoomPercent}%") }
                    OutlinedButton(onClick = { onAdjustZoom(15) }, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Wallpaper Quick Picker
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Wallpaper", style = MaterialTheme.typography.titleSmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(WallpaperMode.BLACK, WallpaperMode.MONO_ART, WallpaperMode.MINIMAL_GRID).forEach { mode ->
                        FilterChip(
                            selected = state.wallpaperMode == mode,
                            onClick = { onSelectWallpaper(mode) },
                            label = { Text(mode.label.substringBefore(' '), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
                OutlinedButton(
                    onClick = onPickCustomWallpaper,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Choose Wallpaper Photo")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Display Frame Mode
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Display Width", style = MaterialTheme.typography.titleSmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DisplayFramePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = state.framePreset == preset,
                            onClick = { onSelectFrame(preset) },
                            label = { Text(preset.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Shortcuts
                DrawerLinkRow(Icons.Rounded.Edit, "Insert / Remove Home Apps", onEditHomeApps)
                DrawerLinkRow(Icons.Rounded.VpnKey, "Network & DNS VPN", onOpenNetwork)
                DrawerLinkRow(Icons.Rounded.Apps, "Open Windows (${state.openApps.size})", onOpenRecents)
                DrawerLinkRow(Icons.Rounded.Settings, "Settings & Data History", onOpenSettings)
                if (state.openApps.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onCloseAll,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Close All Windows")
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DrawerLinkRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EditHomeAppsDialog(
    selectedApps: List<ScreenAppId>,
    onToggleApp: (ScreenAppId) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Edit Home Apps") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ScreenAppId.entries) { appId ->
                    val meta = AllAppMeta[appId] ?: return@items
                    val active = selectedApps.contains(appId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, if (active) Color.White else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clickable { onToggleApp(appId) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(meta.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(meta.label, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = "Shown on home", tint = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Rounded.Add, contentDescription = "Add to home", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onReset) { Text("Reset") }
        }
    )
}

@Composable
private fun RecentsSwitcherOverlay(
    openApps: List<ScreenAppId>,
    activeApp: ScreenAppId?,
    onSelectApp: (ScreenAppId) -> Unit,
    onCloseApp: (ScreenAppId) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(onClick = onDismiss)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (openApps.isEmpty()) "No Open Apps" else "Open Apps (${openApps.size})",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(16.dp))
            if (openApps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    items(openApps, key = { it.name }) { appId ->
                        val meta = AllAppMeta[appId] ?: AppTileMeta(appId, appId.title, Icons.Rounded.Apps)
                        Surface(
                            modifier = Modifier
                                .width(164.dp)
                                .height(200.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectApp(appId) },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Black,
                            border = BorderStroke(
                                if (appId == activeApp) 1.5.dp else 1.dp,
                                if (appId == activeApp) Color.White else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(meta.label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    IconButton(onClick = { onCloseApp(appId) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close ${meta.label}")
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Icon(meta.icon, contentDescription = null, modifier = Modifier.size(34.dp), tint = Color.White)
                                }
                                Text("Tap to resume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                OutlinedButton(onClick = onClearAll, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Close All")
                }
            }
        }
    }
}
