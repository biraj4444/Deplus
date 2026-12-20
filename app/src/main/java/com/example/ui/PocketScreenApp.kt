package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DisplayFramePreset
import com.example.data.ScreenAppId
import com.example.data.WorkspaceUiState
import com.example.ui.apps.AppDrawerInScreen
import com.example.ui.apps.CalculatorInScreenApp
import com.example.ui.apps.ClockInScreenApp
import com.example.ui.apps.FilesInScreenApp
import com.example.ui.apps.GmailHubInScreenApp
import com.example.ui.apps.MultiTabBrowserApp
import com.example.ui.apps.NotesInScreenApp
import com.example.ui.apps.PhotosInScreenApp
import com.example.ui.apps.SmartNetworkInScreenApp
import com.example.ui.apps.WorkspaceSettingsInScreenApp
import com.example.ui.apps.YouTubeInScreenApp
import com.example.ui.theme.MonoFontFamily

private data class AppTileMeta(
    val id: ScreenAppId,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private val HomeApps = listOf(
    AppTileMeta(ScreenAppId.BROWSER, "Browser", Icons.Rounded.Language, Color(0xFF38BDF8)),
    AppTileMeta(ScreenAppId.YOUTUBE, "YouTube", Icons.Rounded.PlayCircle, Color(0xFFF43F5E)),
    AppTileMeta(ScreenAppId.GMAIL, "Gmail", Icons.Rounded.Email, Color(0xFFEF4444)),
    AppTileMeta(ScreenAppId.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary, Color(0xFF10B981)),
    AppTileMeta(ScreenAppId.NETWORK, "Network", Icons.Rounded.VpnKey, Color(0xFF2DD4BF)),
    AppTileMeta(ScreenAppId.FILES, "Files", Icons.Rounded.Folder, Color(0xFFF59E0B)),
    AppTileMeta(ScreenAppId.NOTES, "Notes", Icons.Rounded.Description, Color(0xFF818CF8)),
    AppTileMeta(ScreenAppId.SETTINGS, "Settings", Icons.Rounded.Settings, Color(0xFF94A3B8))
)

private val DockApps = listOf(
    AppTileMeta(ScreenAppId.BROWSER, "Browser", Icons.Rounded.Language, Color(0xFF38BDF8)),
    AppTileMeta(ScreenAppId.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary, Color(0xFF10B981)),
    AppTileMeta(ScreenAppId.CALCULATOR, "Calc", Icons.Rounded.Calculate, Color(0xFF2DD4BF)),
    AppTileMeta(ScreenAppId.CLOCK, "Clock", Icons.Rounded.Schedule, Color(0xFF60A5FA)),
    AppTileMeta(ScreenAppId.APPS, "Apps", Icons.Rounded.Apps, Color(0xFFCBD5E1))
)

@Composable
fun PocketScreenApp(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHost = remember { SnackbarHostState() }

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
    val isFramed = preset != DisplayFramePreset.FULL

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03060B))
            .imePadding()
            .then(
                if (isFramed) Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 10.dp, vertical = 8.dp)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val maxFrameWidth = when (preset) {
            DisplayFramePreset.PHONE -> 420.dp
            DisplayFramePreset.WIDE -> 860.dp
            DisplayFramePreset.FULL -> maxWidth
        }

        Surface(
            modifier = Modifier
                .widthIn(max = maxFrameWidth)
                .fillMaxSize(),
            shape = RoundedCornerShape(if (isFramed) 26.dp else 0.dp),
            border = if (isFramed) BorderStroke(1.5.dp, Color(0xFF24374A)) else null,
            color = Color(0xFF060B14)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Live Status Bar (shows real VPN, Privacy Shield, Wi-Fi, Battery!)
                StatusBar(
                    state = state,
                    isFramed = isFramed,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleQuickSettings()
                    }
                )

                // Main Content Area
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Crossfade(
                        targetState = state.activeApp,
                        label = "active_screen_app"
                    ) { activeApp ->
                        when (activeApp) {
                            null -> AndroidHomeScreen(
                                state = state,
                                onSearchSubmit = { query ->
                                    viewModel.openUrlInBrowser(query, inNewTab = false)
                                },
                                onLaunchApp = { id ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.launchScreenApp(id)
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
                                onClearHistory = viewModel::clearBrowserHistory,
                                onOpenNetworkSettings = { viewModel.launchScreenApp(ScreenAppId.NETWORK) },
                                onOpenInExternalChrome = { url ->
                                    viewModel.showMessage(viewModel.repository.openInSystemBrowser(url))
                                },
                                onExitHome = viewModel::goHome
                            )

                            ScreenAppId.YOUTUBE -> YouTubeInScreenApp(
                                privacySettings = state.privacySettings,
                                onTrackerBlocked = viewModel::incrementBlockedTracker,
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
                                privacySettings = state.privacySettings,
                                onSelectFrame = viewModel::setFramePreset,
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

                    // Recents Multitasking Switcher Overlay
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

                    // Quick Controls Shade Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.showQuickSettings,
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 }
                    ) {
                        QuickSettingsShade(
                            framePreset = preset,
                            privacyShieldOn = state.privacySettings.privacyShieldEnabled,
                            builtInDnsVpnOn = state.dnsVpnLive.isRunning,
                            systemVpnOn = state.networkStatus.isVpnActive,
                            openCount = state.openApps.size,
                            onCycleFrame = viewModel::cycleFramePreset,
                            onToggleShield = viewModel::togglePrivacyShield,
                            onToggleDnsVpn = ::toggleBuiltInDnsVpn,
                            onOpenNetwork = { viewModel.launchScreenApp(ScreenAppId.NETWORK) },
                            onOpenSettings = { viewModel.launchScreenApp(ScreenAppId.SETTINGS) },
                            onCloseAll = viewModel::closeAllOpenApps,
                            onDismiss = viewModel::toggleQuickSettings
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHost,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    )
                }

                // Virtual Android 3-Button Navigation Bar
                VirtualAndroidNavBar(
                    isFramed = isFramed,
                    hasOpenApps = state.openApps.isNotEmpty(),
                    onBack = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when {
                            state.showQuickSettings -> viewModel.toggleQuickSettings()
                            state.showRecents -> viewModel.toggleRecents()
                            state.activeApp != null -> viewModel.goHome()
                        }
                    },
                    onHome = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.goHome()
                    },
                    onRecents = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleRecents()
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusBar(
    state: WorkspaceUiState,
    isFramed: Boolean,
    onClick: () -> Unit
) {
    val st = state.deviceStatus
    val activeLabel = state.activeApp?.title ?: "Home"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A12))
            .then(if (!isFramed) Modifier.statusBarsPadding() else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("virtual_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = st.clockText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF132234))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(activeLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF2DD4BF), maxLines = 1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val vpnActive = st.isVpnActive || state.dnsVpnLive.isRunning
            if (vpnActive) {
                Icon(
                    Icons.Rounded.VpnKey,
                    contentDescription = if (state.dnsVpnLive.isRunning) "DNS Privacy VPN active" else "System VPN active",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(14.dp)
                )
            }
            if (state.privacySettings.privacyShieldEnabled) {
                Icon(Icons.Rounded.Shield, contentDescription = "Privacy Shield active", tint = Color(0xFF2DD4BF), modifier = Modifier.size(14.dp))
            }
            Icon(
                imageVector = if (st.isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = st.networkLabel,
                tint = if (st.isOnline) Color.White else Color(0xFFF59E0B),
                modifier = Modifier.size(14.dp)
            )
            Icon(
                imageVector = if (st.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Battery ${st.batteryPercent}%",
                tint = if (st.batteryPercent <= 15) Color(0xFFF43F5E) else Color(0xFF10B981),
                modifier = Modifier.size(14.dp)
            )
            Text("${st.batteryPercent}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = Color.White)
        }
    }
}

@Composable
private fun AndroidHomeScreen(
    state: WorkspaceUiState,
    onSearchSubmit: (String) -> Unit,
    onLaunchApp: (ScreenAppId) -> Unit
) {
    var searchText by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 580.dp
        val clockSize = if (compactHeight) 40.sp else 54.sp

        Image(
            painter = painterResource(id = R.drawable.img_homescreen_wall_1797704469181),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF050A12).copy(alpha = 0.58f),
                            Color(0xFF050A12).copy(alpha = 0.25f),
                            Color(0xFF050A12).copy(alpha = 0.80f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Clock & Search Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(if (compactHeight) 4.dp else 14.dp))
                Text(
                    text = state.deviceStatus.clockText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = clockSize,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                val statusTag = when {
                    state.dnsVpnLive.isRunning -> "DNS VPN ON"
                    state.networkStatus.isVpnActive -> "VPN ON"
                    state.privacySettings.privacyShieldEnabled -> "Shield ON"
                    else -> state.networkStatus.transport
                }
                Text(
                    text = "${state.deviceStatus.dateText} • $statusTag",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(Modifier.height(if (compactHeight) 12.dp else 18.dp))
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth().testTag("home_search_bar"),
                    placeholder = { Text("Search Google or type URL…", color = Color(0xFFCBD5E1)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF2DD4BF)) },
                    trailingIcon = {
                        IconButton(onClick = { onLaunchApp(ScreenAppId.BROWSER) }) {
                            Icon(Icons.Rounded.Language, contentDescription = "Open Browser", tint = Color(0xFF38BDF8))
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0C1826).copy(alpha = 0.92f),
                        unfocusedContainerColor = Color(0xFF0C1826).copy(alpha = 0.80f),
                        focusedBorderColor = Color(0xFF2DD4BF),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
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
            }

            Spacer(Modifier.height(14.dp))

            // 2x4 Responsive App Grid (explicit height calculation prevents scroll conflicts)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HomeApps.chunked(4).forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowApps.forEach { app ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                HomeAppIcon(meta = app, showLabel = true, onClick = { onLaunchApp(app.id) })
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Frosted Glass Dock
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0B1522).copy(alpha = 0.76f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockApps.forEach { app ->
                        HomeAppIcon(meta = app, showLabel = false, onClick = { onLaunchApp(app.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAppIcon(
    meta: AppTileMeta,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("home_icon_${meta.id.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (showLabel) 54.dp else 48.dp)
                .clip(RoundedCornerShape(if (showLabel) 17.dp else 14.dp))
                .background(meta.accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = meta.icon,
                contentDescription = meta.label,
                tint = meta.accent,
                modifier = Modifier.size(if (showLabel) 28.dp else 24.dp)
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = meta.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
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
            .background(Color(0xFF050A12).copy(alpha = 0.92f))
            .clickable(onClick = onDismiss)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (openApps.isEmpty()) "No Recent Apps" else "Open Windows (${openApps.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))
            if (openApps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    items(openApps, key = { it.name }) { appId ->
                        val meta = (HomeApps + DockApps).firstOrNull { it.id == appId }
                            ?: AppTileMeta(appId, appId.title, Icons.Rounded.Apps, Color(0xFF2DD4BF))
                        Surface(
                            modifier = Modifier
                                .width(170.dp)
                                .height(220.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { onSelectApp(appId) },
                            color = Color(0xFF132030),
                            border = BorderStroke(
                                if (appId == activeApp) 2.dp else 1.dp,
                                if (appId == activeApp) Color(0xFF2DD4BF) else Color(0xFF2A3E54)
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
                                    Text(meta.label, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                                    IconButton(onClick = { onCloseApp(appId) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close ${meta.label}", tint = Color(0xFFCBD5E1))
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(meta.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(meta.icon, contentDescription = null, tint = meta.accent, modifier = Modifier.size(30.dp))
                                    }
                                }
                                Text("Tap to resume", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                OutlinedButton(onClick = onClearAll, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Close All Windows", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsShade(
    framePreset: DisplayFramePreset,
    privacyShieldOn: Boolean,
    builtInDnsVpnOn: Boolean,
    systemVpnOn: Boolean,
    openCount: Int,
    onCycleFrame: () -> Unit,
    onToggleShield: () -> Unit,
    onToggleDnsVpn: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111C2A),
            border = BorderStroke(1.dp, Color(0xFF25374B))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Controls", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close quick controls", tint = Color.White)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        label = if (builtInDnsVpnOn) "DNS VPN ON" else "DNS VPN OFF",
                        icon = Icons.Rounded.VpnKey,
                        active = builtInDnsVpnOn,
                        modifier = Modifier.weight(1f).testTag("quick_tile_dns_vpn"),
                        onClick = onToggleDnsVpn
                    )
                    QuickTile(
                        label = if (privacyShieldOn) "Shield ON" else "Shield OFF",
                        icon = Icons.Rounded.Shield,
                        active = privacyShieldOn,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleShield
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        label = if (systemVpnOn || builtInDnsVpnOn) "VPN Details" else "Network / VPN",
                        icon = Icons.Rounded.Wifi,
                        active = systemVpnOn,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNetwork
                    )
                    QuickTile(
                        label = framePreset.label,
                        icon = Icons.Rounded.PhoneAndroid,
                        active = framePreset != DisplayFramePreset.FULL,
                        modifier = Modifier.weight(1f),
                        onClick = onCycleFrame
                    )
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Display & Browser Settings", color = Color.White)
                }
                if (openCount > 0) {
                    OutlinedButton(onClick = onCloseAll, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Close All Windows ($openCount)", color = Color.White)
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = if (active) Color(0xFF2DD4BF) else Color(0xFF1A293B)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) Color(0xFF041413) else Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) Color(0xFF041413) else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VirtualAndroidNavBar(
    isFramed: Boolean,
    hasOpenApps: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A12))
            .then(if (!isFramed) Modifier.navigationBarsPadding() else Modifier)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("nav_virtual_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFFE2E8F0))
        }
        IconButton(onClick = onHome, modifier = Modifier.testTag("nav_virtual_home")) {
            Icon(Icons.Rounded.Circle, contentDescription = "Home", tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onRecents, modifier = Modifier.testTag("nav_virtual_recents")) {
            Icon(Icons.Rounded.CropSquare, contentDescription = "Recents", tint = if (hasOpenApps) Color.White else Color(0xFF94A3B8))
        }
    }
}
