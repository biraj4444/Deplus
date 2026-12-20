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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.DisplayFramePreset
import com.example.data.NetworkStatusInfo
import com.example.data.PrivacySettings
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
                IconButton(onClick = onExitHome) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Smart Network & VPN", style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onRefreshNetwork, modifier = Modifier.testTag("refresh_network_button")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network status")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Built-in On-Device DNS Privacy VPN (Primary Hero Control)
            item {
                BuiltInDnsVpnCard(
                    dohProvider = dohProvider,
                    blockTrackers = dnsVpnBlockTrackers,
                    liveState = dnsVpnLive,
                    nowMs = nowMs,
                    onToggleVpn = { enable ->
                        if (enable) requestStartDnsVpn() else onStopDnsVpn()
                    },
                    onSelectDohProvider = onSelectDohProvider,
                    onToggleBlockTrackers = onToggleDnsVpnBlockTrackers
                )
            }

            // 2. Live Connection Status
            item {
                val vpnOn = networkStatus.isVpnActive || dnsVpnLive.isRunning
                val shieldOn = privacySettings.privacyShieldEnabled
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (vpnOn || shieldOn) Color(0xFF10B981).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (networkStatus.isOnline) Color(0xFF064E3B) else Color(0xFF451A03)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (vpnOn) Icons.Rounded.VpnKey
                                    else if (networkStatus.isOnline) Icons.Rounded.Wifi
                                    else Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = if (networkStatus.isOnline) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(networkStatus.transport, style = MaterialTheme.typography.titleLarge)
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
                                    color = if (vpnOn) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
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
            }

            // 2. Real System VPN & Private DNS Controls
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                } else {
                                    "Off / Standard"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = if (networkStatus.isPrivateDnsActive) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface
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
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Private DNS", maxLines = 1)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Text(
                                    "Need to hide your public IP address across apps? Install a full exit-server VPN app and enable it in System VPN Settings above. The built-in DNS Privacy VPN encrypts DNS and blocks trackers locally without changing your IP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 3. In-Screen Privacy Shield Master Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (privacySettings.privacyShieldEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

                        PrivacyToggleRow(
                            title = "Block Ad & Analytics Trackers",
                            subtitle = "Stops known tracking scripts in-screen",
                            checked = privacySettings.blockTrackers,
                            enabled = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(blockTrackers = v) } }
                        )
                        PrivacyToggleRow(
                            title = "Mask Device Model (Generic UA)",
                            subtitle = "Hides exact phone model in User-Agent header",
                            checked = privacySettings.maskDeviceInfo,
                            enabled = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(maskDeviceInfo = v) } }
                        )
                        PrivacyToggleRow(
                            title = "HTTPS-Only Upgrade",
                            subtitle = "Automatically upgrades http:// links to https://",
                            checked = privacySettings.httpsOnly,
                            enabled = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(httpsOnly = v) } }
                        )
                        PrivacyToggleRow(
                            title = "Block Third-Party Cookies",
                            subtitle = "Prevents cross-site tracking cookies",
                            checked = privacySettings.blockThirdPartyCookies,
                            enabled = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(blockThirdPartyCookies = v) } }
                        )
                        PrivacyToggleRow(
                            title = "Send DNT & Sec-GPC Headers",
                            subtitle = "Requests sites not to track or sell data",
                            checked = privacySettings.sendDntHeader,
                            enabled = privacySettings.privacyShieldEnabled,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(sendDntHeader = v) } }
                        )
                        PrivacyToggleRow(
                            title = "Data Saver (Pause Images)",
                            subtitle = "Loads pages faster on slow networks",
                            checked = privacySettings.dataSaverImagesOff,
                            enabled = true,
                            onCheckedChange = { v -> onUpdatePrivacy { it.copy(dataSaverImagesOff = v) } }
                        )

                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onBurnData,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("burn_session_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Wipe Cookies, Web Data & History", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkspaceSettingsInScreenApp(
    framePreset: DisplayFramePreset,
    privacySettings: PrivacySettings,
    onSelectFrame: (DisplayFramePreset) -> Unit,
    onUpdatePrivacy: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onOpenNetworkApp: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExitHome) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Display & Browser Settings", style = MaterialTheme.typography.titleMedium)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Frame Preset Selector
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Display Frame Mode", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Choose the frame that best fits your screen and prevents edge clipping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DisplayFramePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = framePreset == preset,
                                    onClick = { onSelectFrame(preset) },
                                    label = { Text(preset.label, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Default Text Zoom Slider
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Default Browser Text Zoom", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${privacySettings.textZoomPercent}%",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = privacySettings.textZoomPercent.toFloat(),
                            onValueChange = { v ->
                                onUpdatePrivacy { it.copy(textZoomPercent = ((v / 5f).roundToInt() * 5).coerceIn(75, 160)) }
                            },
                            valueRange = 75f..160f
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("75%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("100% Normal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("160%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Shortcuts
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenNetworkApp,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Network & VPN")
                    }
                    OutlinedButton(
                        onClick = onOpenSystemSettings,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Android Settings")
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
    val accent = if (active) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
    val uptimeLabel = if (active && liveState.startedAtMs > 0L) {
        val totalSec = ((nowMs - liveState.startedAtMs).coerceAtLeast(0L)) / 1000L
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        if (h > 0) "${h}h ${m}m" else "%02d:%02d".format(m, s)
    } else {
        "Off"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) Color(0xFF10B981).copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Color(0xFF064E3B) else MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VpnKey,
                            contentDescription = if (active) "DNS VPN active" else "DNS VPN off",
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text("Built-in DNS Privacy VPN", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (active) "Active • ${liveState.provider.label} DoH" else "Off • Tap to protect DNS across apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = active,
                    onCheckedChange = onToggleVpn,
                    modifier = Modifier.testTag("builtin_dns_vpn_switch")
                )
            }

            if (liveState.lastError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(
                            liveState.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // DoH Provider Selection
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Encrypted DNS Provider (DoH)", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DohProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = dohProvider == provider,
                            onClick = { onSelectDohProvider(provider) },
                            label = { Text(provider.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f).testTag("doh_chip_${provider.name.lowercase()}")
                        )
                    }
                }
                Text(
                    dohProvider.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PrivacyToggleRow(
                title = "Block Ad & Tracker Domains",
                subtitle = "Answers known tracker lookups with NXDOMAIN locally",
                checked = blockTrackers,
                enabled = true,
                onCheckedChange = onToggleBlockTrackers
            )

            // Live Stats Row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NetMetric("Queries", "${liveState.queriesHandled}")
                    NetMetric("Blocked", "${liveState.trackersBlocked}")
                    NetMetric("Cached", "${liveState.cacheHits}")
                    NetMetric("Uptime", uptimeLabel)
                }
            }

            // Recent DNS Activity Feed
            if (liveState.recentLogs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Recent DNS Lookups", style = MaterialTheme.typography.labelLarge)
                    liveState.recentLogs.take(6).forEach { entry ->
                        DnsLogRow(entry)
                    }
                }
            }

            // Honest Non-IP-Masking Disclosure
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        "Runs entirely on-device with no external VPN server required. Encrypts DNS and blocks trackers while keeping normal web speed — it does NOT hide or change your public IP address.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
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
    val badgeBg = when {
        entry.blocked -> Color(0xFF7F1D1D)
        entry.cached -> Color(0xFF1E3A5F)
        else -> Color(0xFF064E3B)
    }
    val badgeFg = when {
        entry.blocked -> Color(0xFFFCA5A5)
        entry.cached -> Color(0xFF93C5FD)
        else -> Color(0xFF6EE7B7)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.domain,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeBg)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = badgeFg
            )
        }
    }
}

@Composable
private fun NetMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurface)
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
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
