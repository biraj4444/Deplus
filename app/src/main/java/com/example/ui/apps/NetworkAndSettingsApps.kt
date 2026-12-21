package com.example.ui.apps

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BookmarkItem
import com.example.data.DisplayFramePreset
import com.example.data.DownloadItem
import com.example.data.HistoryItem
import com.example.data.NetworkStatusInfo
import com.example.data.PrivacySettings
import com.example.data.WallpaperMode
import com.example.data.formatBandwidth
import com.example.ui.theme.MonoFontFamily
import com.example.vpn.DnsLogEntry
import com.example.vpn.DnsVpnLiveState
import com.example.vpn.DohProvider
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SmartNetworkInScreenApp(
    networkStatus: NetworkStatusInfo,
    privacySettings: PrivacySettings,
    blockedTrackersCount: Int,
    dohProvider: DohProvider,
    dnsVpnBlockTrackers: Boolean,
    dnsVpnLive: DnsVpnLiveState,
    onSelectDohProvider: (DohProvider) -> Unit,
    onToggleDnsVpnBlockTrackers: (Boolean) -> Unit,
    onStartDnsVpn: () -> Unit,
    onStopDnsVpn: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onTogglePrivacyShield: () -> Unit,
    onUpdatePrivacy: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onOpenVpnSettings: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onBurnData: () -> Unit,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }
    val context = LocalContext.current

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onStartDnsVpn()
        }
    }

    fun prepareAndStartVpn() {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            onStartDnsVpn()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        prepareAndStartVpn()
    }

    fun requestStartDnsVpn() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            prepareAndStartVpn()
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(dnsVpnLive.isRunning, dnsVpnLive.startedAtMs) {
        if (dnsVpnLive.isRunning) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitHome) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Smart Network & VPN", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(onClick = onRefreshNetwork, modifier = Modifier.testTag("refresh_network_button")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network status")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BuiltInDnsVpnCard(
                    dohProvider = dohProvider,
                    blockTrackers = dnsVpnBlockTrackers,
                    liveState = dnsVpnLive,
                    nowMs = nowMs,
                    onToggleVpn = { enable -> if (enable) requestStartDnsVpn() else onStopDnsVpn() },
                    onSelectDohProvider = onSelectDohProvider,
                    onToggleBlockTrackers = onToggleDnsVpnBlockTrackers
                )
            }

            item {
                val vpnOn = networkStatus.isVpnActive || dnsVpnLive.isRunning
                MonoCard(highlighted = vpnOn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (vpnOn) Color.White else MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (vpnOn) Icons.Rounded.VpnKey
                                else if (networkStatus.isOnline) Icons.Rounded.Wifi
                                else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = if (vpnOn) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(networkStatus.transport, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = buildString {
                                    append(if (networkStatus.isValidated) "Internet Verified" else if (networkStatus.isOnline) "Connected" else "Offline")
                                    append(" • ")
                                    append(
                                        when {
                                            dnsVpnLive.isRunning -> "Built-in DNS VPN ON"
                                            networkStatus.isVpnActive -> "System VPN ON"
                                            else -> "No VPN Active"
                                        }
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        NetMetric("Downlink", formatBandwidth(networkStatus.downstreamKbps))
                        NetMetric("Uplink", formatBandwidth(networkStatus.upstreamKbps))
                        NetMetric("Web Trackers", "$blockedTrackersCount")
                    }
                }
            }

            item {
                MonoCard {
                    Text("System VPN & Encrypted DNS", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Private DNS (DoT)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (networkStatus.isPrivateDnsActive) {
                                networkStatus.privateDnsServer?.ifBlank { "Active (Auto)" } ?: "Active"
                            } else "Off / Standard",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenVpnSettings,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("open_system_vpn_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("VPN Settings", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenNetworkSettings,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("open_dns_settings_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Private DNS", maxLines = 1)
                        }
                    }
                    Text(
                        "Need to hide your public IP address across apps? Install a full exit-server VPN app and enable it in System VPN Settings above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                MonoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null)
                            Column {
                                Text("Browser Privacy Shield", style = MaterialTheme.typography.titleMedium)
                                Text("Real local protection for web browsing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { onTogglePrivacyShield() },
                            modifier = Modifier.testTag("privacy_shield_master_switch")
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PrivacyToggleRow("Block Ad & Analytics Trackers", "Stops known tracking scripts in-screen", privacySettings.blockTrackers, privacySettings.privacyShieldEnabled) { v -> onUpdatePrivacy { it.copy(blockTrackers = v) } }
                    PrivacyToggleRow("Mask Device Model (Generic UA)", "Hides exact phone model in User-Agent header", privacySettings.maskDeviceInfo, privacySettings.privacyShieldEnabled) { v -> onUpdatePrivacy { it.copy(maskDeviceInfo = v) } }
                    PrivacyToggleRow("HTTPS-Only Upgrade", "Automatically upgrades http:// links to https://", privacySettings.httpsOnly, privacySettings.privacyShieldEnabled) { v -> onUpdatePrivacy { it.copy(httpsOnly = v) } }
                    PrivacyToggleRow("Block Third-Party Cookies", "Prevents cross-site tracking cookies", privacySettings.blockThirdPartyCookies, privacySettings.privacyShieldEnabled) { v -> onUpdatePrivacy { it.copy(blockThirdPartyCookies = v) } }
                    PrivacyToggleRow("Send DNT & Sec-GPC Headers", "Requests sites not to track or sell data", privacySettings.sendDntHeader, privacySettings.privacyShieldEnabled) { v -> onUpdatePrivacy { it.copy(sendDntHeader = v) } }
                    PrivacyToggleRow("Data Saver (Pause Images)", "Loads pages faster on slow networks", privacySettings.dataSaverImagesOff, true) { v -> onUpdatePrivacy { it.copy(dataSaverImagesOff = v) } }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onBurnData,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("burn_session_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Wipe Cookies, Web Data & History")
                    }
                }
            }
        }
    }
}

@Composable
fun WorkspaceSettingsInScreenApp(
    framePreset: DisplayFramePreset,
    wallpaperMode: WallpaperMode,
    privacySettings: PrivacySettings,
    history: List<HistoryItem>,
    bookmarks: List<BookmarkItem>,
    downloads: List<DownloadItem>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onRemoveBookmark: (url: String) -> Unit,
    onRemoveHistoryItem: (url: String, visitedAtMs: Long) -> Unit,
    onSaveDownloadToDevice: (DownloadItem) -> Unit,
    onCopyDownloadToVault: (DownloadItem) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenDownloadsApp: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSelectFrame: (DisplayFramePreset) -> Unit,
    onSelectWallpaper: (WallpaperMode) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onOpenEditHomeApps: () -> Unit,
    onResetHomeApps: () -> Unit,
    onClearHistory: () -> Unit,
    onResetBookmarks: () -> Unit,
    onBurnAllData: () -> Unit,
    onUpdatePrivacy: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onOpenNetworkApp: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExitHome: () -> Unit
) {
    var openLibraryTab by remember { mutableStateOf<ManageLibraryTab?>(null) }

    openLibraryTab?.let { tab ->
        ManageLibraryScreen(
            initialTab = tab,
            history = history,
            savedItems = downloads,
            bookmarks = bookmarks,
            onOpenUrl = onOpenUrl,
            onAddBookmark = onAddBookmark,
            onRemoveBookmark = onRemoveBookmark,
            onResetBookmarks = onResetBookmarks,
            onRemoveHistoryItem = onRemoveHistoryItem,
            onClearHistory = onClearHistory,
            onSaveDownloadToDevice = onSaveDownloadToDevice,
            onCopyDownloadToVault = onCopyDownloadToVault,
            onDeleteDownload = onDeleteDownload,
            onOpenDownloadsApp = onOpenDownloadsApp,
            onShowMessage = onShowMessage,
            onBack = { openLibraryTab = null }
        )
        return
    }

    BackHandler { onExitHome() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
            Text("Manage & Settings", style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Wallpaper Selector
            item {
                MonoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                        Text("Home Wallpaper", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(WallpaperMode.BLACK, WallpaperMode.MONO_ART, WallpaperMode.MINIMAL_GRID).forEach { mode ->
                            FilterChip(
                                selected = wallpaperMode == mode,
                                onClick = { onSelectWallpaper(mode) },
                                label = { Text(mode.label.substringBefore(' '), maxLines = 1) },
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
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_pick_wallpaper"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(if (wallpaperMode == WallpaperMode.CUSTOM) "Change Custom Wallpaper Photo" else "Pick Wallpaper from Photos")
                    }
                }
            }

            // Home Apps Insert / Remove
            item {
                MonoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Text("Home Screen Apps", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Insert or remove apps shown on your home wallpaper grid.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onOpenEditHomeApps, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                            Text("Edit Apps")
                        }
                        OutlinedButton(
                            onClick = onResetHomeApps,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            // Data & History Control (Tap to View History, Saved & Bookmarks!)
            item {
                MonoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null)
                        Text("History, Saved & Bookmarks", style = MaterialTheme.typography.titleMedium)
                    }
                    LibraryNavRow(
                        icon = Icons.Rounded.History,
                        label = "History",
                        count = history.size,
                        testTag = "manage_open_history",
                        onClick = { openLibraryTab = ManageLibraryTab.HISTORY }
                    )
                    LibraryNavRow(
                        icon = Icons.Rounded.SaveAlt,
                        label = "Saved Pages & Files",
                        count = downloads.size,
                        testTag = "manage_open_saved",
                        onClick = { openLibraryTab = ManageLibraryTab.SAVED }
                    )
                    LibraryNavRow(
                        icon = Icons.Rounded.Bookmark,
                        label = "Bookmarks",
                        count = bookmarks.size,
                        testTag = "manage_open_bookmarks",
                        onClick = { openLibraryTab = ManageLibraryTab.BOOKMARKS }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onClearHistory,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_clear_history"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear History", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onResetBookmarks,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_reset_bookmarks"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Saved", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onBurnAllData,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_wipe_all_data"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Wipe Cookies, Cache & History")
                    }
                }
            }

            // Display Width Preset
            item {
                MonoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null)
                        Text("Display Width", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DisplayFramePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = framePreset == preset,
                                onClick = { onSelectFrame(preset) },
                                label = { Text(preset.label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }
            }

            // Default Text Zoom Slider
            item {
                MonoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Default Browser Zoom", style = MaterialTheme.typography.titleMedium)
                        Text("${privacySettings.textZoomPercent}%", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily))
                    }
                    Slider(
                        value = privacySettings.textZoomPercent.toFloat(),
                        onValueChange = { v ->
                            onUpdatePrivacy { it.copy(textZoomPercent = ((v / 5f).roundToInt() * 5).coerceIn(75, 160)) }
                        },
                        valueRange = 75f..160f
                    )
                }
            }

            // Shortcuts
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenNetworkApp,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Network & VPN", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenSystemSettings,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Device", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInDnsVpnCard(
    dohProvider: DohProvider,
    blockTrackers: Boolean,
    liveState: DnsVpnLiveState,
    nowMs: Long,
    onToggleVpn: (Boolean) -> Unit,
    onSelectDohProvider: (DohProvider) -> Unit,
    onToggleBlockTrackers: (Boolean) -> Unit
) {
    val active = liveState.isRunning
    val uptimeLabel = if (active && liveState.startedAtMs > 0L) {
        val totalSec = ((nowMs - liveState.startedAtMs).coerceAtLeast(0L)) / 1000L
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        if (h > 0) "${h}h ${m}m" else "%02d:%02d".format(m, s)
    } else "Off"

    MonoCard(highlighted = active) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Color.White else MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VpnKey,
                        contentDescription = if (active) "DNS VPN active" else "DNS VPN off",
                        tint = if (active) Color.Black else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text("Built-in DNS Privacy VPN", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (active) "Active • ${liveState.provider.label} DoH" else "Off • Protect DNS across apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = active,
                onCheckedChange = onToggleVpn,
                modifier = Modifier.testTag("builtin_dns_vpn_switch")
            )
        }

        if (liveState.lastError != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(liveState.lastError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Encrypted DNS Provider (DoH)", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DohProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = dohProvider == provider,
                        onClick = { onSelectDohProvider(provider) },
                        label = { Text(provider.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("doh_chip_${provider.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }
            Text(dohProvider.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        PrivacyToggleRow(
            title = "Block Ad & Tracker Domains",
            subtitle = "Answers known tracker lookups with NXDOMAIN locally",
            checked = blockTrackers,
            enabled = true,
            onCheckedChange = onToggleBlockTrackers
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NetMetric("Queries", "${liveState.queriesHandled}")
            NetMetric("Blocked", "${liveState.trackersBlocked}")
            NetMetric("Cached", "${liveState.cacheHits}")
            NetMetric("Uptime", uptimeLabel)
        }

        if (liveState.recentLogs.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Recent DNS Lookups", style = MaterialTheme.typography.labelMedium)
                liveState.recentLogs.take(6).forEach { entry ->
                    DnsLogRow(entry)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Runs on-device with no external server. Encrypts DNS and blocks trackers locally — does NOT hide or change your public IP address.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonoCard(
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) Color.White else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
private fun DnsLogRow(entry: DnsLogEntry) {
    val badgeText = when {
        entry.blocked -> "BLOCKED"
        entry.cached -> "CACHED"
        else -> "DOH"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.domain,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (entry.blocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NetMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily))
    }
}

@Composable
private fun LibraryNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$count", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open $label", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
