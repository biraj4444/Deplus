package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
    AppTileMeta(ScreenAppId.FILES, "Files", Icons.Rounded.Folder, Color(0xFFF59E0B)),
    AppTileMeta(ScreenAppId.NOTES, "Notes", Icons.Rounded.Description, Color(0xFF818CF8)),
    AppTileMeta(ScreenAppId.CALCULATOR, "Calc", Icons.Rounded.Calculate, Color(0xFF2DD4BF)),
    AppTileMeta(ScreenAppId.CLOCK, "Clock", Icons.Rounded.Schedule, Color(0xFF60A5FA))
)

private val DockApps = listOf(
    AppTileMeta(ScreenAppId.BROWSER, "Browser", Icons.Rounded.Language, Color(0xFF38BDF8)),
    AppTileMeta(ScreenAppId.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary, Color(0xFF10B981)),
    AppTileMeta(ScreenAppId.GMAIL, "Gmail", Icons.Rounded.Email, Color(0xFFEF4444)),
    AppTileMeta(ScreenAppId.YOUTUBE, "YouTube", Icons.Rounded.PlayCircle, Color(0xFFF43F5E)),
    AppTileMeta(ScreenAppId.APPS, "Apps", Icons.Rounded.Apps, Color(0xFF94A3B8))
)

@Composable
fun PocketScreenApp(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHost.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val framed = state.isFramedMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04070C))
            .then(
                if (framed) Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                else Modifier
            )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(if (framed) 30.dp else 0.dp),
            border = if (framed) BorderStroke(2.dp, Color(0xFF223447)) else null,
            color = Color(0xFF060B14)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Real Live Android Status Bar (tap to toggle Quick Settings shade)
                StatusBar(
                    state = state,
                    framed = framed,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleQuickSettings()
                    }
                )

                // Active Screen Content Area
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
                                onSelectTab = viewModel::selectBrowserTab,
                                onCreateTab = viewModel::createBrowserTab,
                                onCloseTab = viewModel::closeBrowserTab,
                                onToggleDesktopMode = viewModel::toggleBrowserDesktopMode,
                                onPageFinished = viewModel::onBrowserPageFinished,
                                onAddBookmark = viewModel::addBookmark,
                                onClearHistory = viewModel::clearBrowserHistory,
                                onOpenInExternalChrome = { url ->
                                    viewModel.showMessage(viewModel.repository.openInSystemBrowser(url))
                                },
                                onExitHome = viewModel::goHome
                            )

                            ScreenAppId.YOUTUBE -> YouTubeInScreenApp(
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

                    // Quick Settings Shade Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.showQuickSettings,
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 }
                    ) {
                        QuickSettingsShade(
                            framed = framed,
                            openCount = state.openApps.size,
                            onToggleFrame = viewModel::toggleFramedMode,
                            onClearHistory = viewModel::clearBrowserHistory,
                            onCloseAll = viewModel::closeAllOpenApps,
                            onOpenAndroidSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onDismiss = viewModel::toggleQuickSettings
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHost,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    )
                }

                // Real Android 3-Button Virtual Navigation Bar
                VirtualAndroidNavBar(
                    framed = framed,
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
    framed: Boolean,
    onClick: () -> Unit
) {
    val st = state.deviceStatus
    val activeLabel = state.activeApp?.title ?: "Home"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A12))
            .then(if (!framed) Modifier.statusBarsPadding() else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("virtual_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = st.clockText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF132234))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF2DD4BF)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = if (st.isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = st.networkLabel,
                tint = if (st.isOnline) Color.White else Color(0xFFF59E0B),
                modifier = Modifier.size(15.dp)
            )
            Icon(
                imageVector = if (st.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Battery ${st.batteryPercent}%",
                tint = if (st.batteryPercent <= 15) Color(0xFFF43F5E) else Color(0xFF10B981),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${st.batteryPercent}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = Color.White
            )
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper Background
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
                            Color(0xFF050A12).copy(alpha = 0.55f),
                            Color(0xFF050A12).copy(alpha = 0.25f),
                            Color(0xFF050A12).copy(alpha = 0.78f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Clock & Search Widget Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = state.deviceStatus.clockText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Text(
                    text = state.deviceStatus.dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(Modifier.height(22.dp))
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
                        focusedContainerColor = Color(0xFF0C1826).copy(alpha = 0.9f),
                        unfocusedContainerColor = Color(0xFF0C1826).copy(alpha = 0.78f),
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

            // Middle App Grid (2x4)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(HomeApps, key = { it.id.name }) { app ->
                    HomeAppIcon(meta = app, showLabel = true, onClick = { onLaunchApp(app.id) })
                }
            }

            // Bottom Frosted Glass Dock
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0B1522).copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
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
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("home_icon_${meta.id.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (showLabel) 56.dp else 48.dp)
                .clip(RoundedCornerShape(if (showLabel) 18.dp else 15.dp))
                .background(meta.accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = meta.icon,
                contentDescription = meta.label,
                tint = meta.accent,
                modifier = Modifier.size(if (showLabel) 30.dp else 26.dp)
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = meta.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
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
            .background(Color(0xFF050A12).copy(alpha = 0.90f))
            .clickable(onClick = onDismiss)
            .padding(20.dp)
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
            Spacer(Modifier.height(20.dp))
            if (openApps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    items(openApps, key = { it.name }) { appId ->
                        val meta = (HomeApps + DockApps).firstOrNull { it.id == appId }
                            ?: AppTileMeta(appId, appId.title, Icons.Rounded.Apps, Color(0xFF2DD4BF))
                        Surface(
                            modifier = Modifier
                                .width(190.dp)
                                .height(260.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { onSelectApp(appId) },
                            color = Color(0xFF132030),
                            border = BorderStroke(
                                if (appId == activeApp) 2.dp else 1.dp,
                                if (appId == activeApp) Color(0xFF2DD4BF) else Color(0xFF2A3E54)
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(meta.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    IconButton(onClick = { onCloseApp(appId) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close ${meta.label}", tint = Color(0xFFCBD5E1))
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(meta.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(meta.icon, contentDescription = null, tint = meta.accent, modifier = Modifier.size(34.dp))
                                    }
                                }
                                Text(
                                    "Tap to resume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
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
    framed: Boolean,
    openCount: Int,
    onToggleFrame: () -> Unit,
    onClearHistory: () -> Unit,
    onCloseAll: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111C2A),
            border = BorderStroke(1.dp, Color(0xFF25374B))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        label = if (framed) "Full Screen" else "Device Frame",
                        icon = if (framed) Icons.Rounded.Fullscreen else Icons.Rounded.PhoneAndroid,
                        active = framed,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleFrame
                    )
                    QuickTile(
                        label = "Clear History",
                        icon = Icons.Rounded.DeleteSweep,
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onClearHistory
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        label = "Close ($openCount)",
                        icon = Icons.Rounded.Close,
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onCloseAll
                    )
                    QuickTile(
                        label = "OS Settings",
                        icon = Icons.Rounded.Settings,
                        active = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAndroidSettings
                    )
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
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = if (active) Color(0xFF2DD4BF) else Color(0xFF1A293B)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) Color(0xFF041413) else Color(0xFF38BDF8))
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
    framed: Boolean,
    hasOpenApps: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A12))
            .then(if (!framed) Modifier.navigationBarsPadding() else Modifier)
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
            Icon(
                Icons.Rounded.CropSquare,
                contentDescription = "Recents",
                tint = if (hasOpenApps) Color.White else Color(0xFF94A3B8)
            )
        }
    }
}
