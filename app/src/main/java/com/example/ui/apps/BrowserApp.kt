package com.example.ui.apps

import android.annotation.SuppressLint
import android.net.http.SslError
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BookmarkItem
import com.example.data.BrowserTab
import com.example.data.HistoryItem
import com.example.data.PrivacySettings
import com.example.data.PrivacyTrackerBlocker
import com.example.data.normalizeUrl
import com.example.ui.theme.MonoFontFamily

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun MultiTabBrowserApp(
    tabs: List<BrowserTab>,
    activeTabId: String,
    bookmarks: List<BookmarkItem>,
    history: List<HistoryItem>,
    privacySettings: PrivacySettings,
    blockedTrackersCount: Int,
    onSelectTab: (String) -> Unit,
    onCreateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onToggleDesktopMode: (String) -> Unit,
    onTogglePrivacyShield: () -> Unit,
    onTrackerBlocked: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onPageFinished: (tabId: String, title: String, url: String) -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenInExternalChrome: (String) -> Unit,
    onExitHome: () -> Unit
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var showTabDrawer by remember { mutableStateOf(false) }
    var showLibrary by remember { mutableStateOf(false) }
    var libraryTab by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Track last applied config to prevent infinite reload loops on redirects!
    var lastLoadedTabId by remember { mutableStateOf(activeTab.id) }
    var lastDesktopMode by remember { mutableStateOf(activeTab.isDesktopMode) }
    var lastMaskDevice by remember { mutableStateOf(privacySettings.maskDeviceInfo) }

    val loadSafeUrl: (String) -> Unit = { raw ->
        val httpsOnly = privacySettings.privacyShieldEnabled && privacySettings.httpsOnly
        val target = normalizeUrl(raw, httpsOnly = httpsOnly)
        pageError = null
        urlInput = target
        showLibrary = false
        val headers = PrivacyTrackerBlocker.privacyHeaders(privacySettings)
        if (headers.isNotEmpty()) {
            webViewRef?.loadUrl(target, headers)
        } else {
            webViewRef?.loadUrl(target)
        }
    }

    // Apply tab switches & UA toggles cleanly without looping on redirects
    LaunchedEffect(activeTab.id, activeTab.isDesktopMode, privacySettings.maskDeviceInfo) {
        val wv = webViewRef ?: return@LaunchedEffect
        val uaChanged = (lastDesktopMode != activeTab.isDesktopMode) ||
            (lastMaskDevice != privacySettings.maskDeviceInfo)
        val tabChanged = (lastLoadedTabId != activeTab.id)

        if (uaChanged) {
            lastDesktopMode = activeTab.isDesktopMode
            lastMaskDevice = privacySettings.maskDeviceInfo
            applyWebViewConfig(wv, activeTab.isDesktopMode, privacySettings)
            wv.reload()
        }
        if (tabChanged) {
            lastLoadedTabId = activeTab.id
            urlInput = activeTab.url
            pageError = null
            loadSafeUrl(activeTab.url)
        }
    }

    // Dynamically update zoom, images & cookie policy without reloading the page
    LaunchedEffect(privacySettings) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.settings.textZoom = privacySettings.textZoomPercent
        wv.settings.loadsImagesAutomatically = !privacySettings.dataSaverImagesOff
        val accept3p = !(privacySettings.privacyShieldEnabled && privacySettings.blockThirdPartyCookies)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, accept3p)
    }

    BackHandler {
        when {
            customVideoView != null -> {
                customViewCallback?.onCustomViewHidden()
                customVideoView = null
            }
            showTabDrawer -> showTabDrawer = false
            showLibrary -> showLibrary = false
            webViewRef?.canGoBack() == true -> {
                pageError = null
                webViewRef?.goBack()
            }
            else -> onExitHome()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Address Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (webViewRef?.canGoBack() == true) {
                            pageError = null
                            webViewRef?.goBack()
                        } else {
                            onExitHome()
                        }
                    },
                    modifier = Modifier.testTag("browser_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("browser_address_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    leadingIcon = {
                        val secure = urlInput.startsWith("https://", ignoreCase = true)
                        Icon(
                            imageVector = if (secure) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = if (secure) "HTTPS secure" else "HTTP",
                            tint = if (secure) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            pageError = null
                            webViewRef?.reload()
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload page", modifier = Modifier.size(18.dp))
                        }
                    },
                    placeholder = { Text("Search or enter URL") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { loadSafeUrl(urlInput) }
                    )
                )

                IconButton(
                    onClick = { showTabDrawer = !showTabDrawer; showLibrary = false },
                    modifier = Modifier.testTag("browser_tabs_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Tab, contentDescription = "Tabs (${tabs.size})")
                        Text(
                            text = "${tabs.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quick Tab Strip for instant multi-page switching
            if (tabs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.id == activeTab.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab.id) },
                            label = {
                                Text(
                                    tab.title.take(18),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close tab",
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onCloseTab(tab.id) }
                                )
                            }
                        )
                    }
                    IconButton(onClick = { onCreateTab("https://www.google.com") }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New tab", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Control Strip: Shield, Zoom (-/100%/+), Desktop/Mobile, Bookmarks, Chrome
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onTogglePrivacyShield,
                    label = {
                        Text(
                            if (privacySettings.privacyShieldEnabled) "Shield ($blockedTrackersCount)"
                            else "Shield Off",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = "Toggle Privacy Shield",
                            tint = if (privacySettings.privacyShieldEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (privacySettings.privacyShieldEnabled) Color(0xFF064E3B).copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                )
                AssistChip(
                    onClick = { onAdjustZoom(-15) },
                    label = { Text("−", style = MaterialTheme.typography.labelLarge) },
                    leadingIcon = { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = onResetZoom,
                    label = {
                        Text(
                            "${privacySettings.textZoomPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                        )
                    }
                )
                AssistChip(
                    onClick = { onAdjustZoom(15) },
                    label = { Text("+", style = MaterialTheme.typography.labelLarge) },
                    leadingIcon = { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = { onToggleDesktopMode(activeTab.id) },
                    label = { Text(if (activeTab.isDesktopMode) "Desktop" else "Android") },
                    leadingIcon = {
                        Icon(
                            if (activeTab.isDesktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                            contentDescription = "Toggle desktop mode",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = { showLibrary = !showLibrary; showTabDrawer = false },
                    label = { Text("Saved") },
                    leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = { onAddBookmark(activeTab.title, activeTab.url) },
                    label = { Text("Star") },
                    leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = onOpenNetworkSettings,
                    label = { Text("VPN/Net") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = { onOpenInExternalChrome(activeTab.url) },
                    label = { Text("Chrome") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                if (canGoForward) {
                    AssistChip(
                        onClick = { webViewRef?.goForward() },
                        label = { Text("Fwd") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                }
            }

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                )
            }

            // Main WebView / Error Recovery / Overlays
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            // Prevent parent Compose containers from stealing touch/scroll events!
                            setOnTouchListener { v, event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                }
                                false
                            }
                            applyWebViewConfig(this, activeTab.isDesktopMode, privacySettings)
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    if (privacySettings.privacyShieldEnabled &&
                                        privacySettings.blockTrackers &&
                                        PrivacyTrackerBlocker.isTrackerUrl(request?.url)
                                    ) {
                                        view?.post { onTrackerBlocked() }
                                        return PrivacyTrackerBlocker.emptyBlockedResponse()
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    val scheme = uri.scheme?.lowercase().orEmpty()
                                    if (scheme == "http" && privacySettings.privacyShieldEnabled && privacySettings.httpsOnly) {
                                        val upgraded = "https://" + uri.toString().substring(7)
                                        view?.loadUrl(upgraded, PrivacyTrackerBlocker.privacyHeaders(privacySettings))
                                        return true
                                    }
                                    return !(scheme == "http" || scheme == "https")
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    val finalUrl = url ?: return
                                    if (finalUrl != "about:blank") {
                                        urlInput = finalUrl
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                        onPageFinished(activeTab.id, view?.title.orEmpty(), finalUrl)
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        pageError = error?.description?.toString() ?: "Unable to load page"
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    // Never silently bypass invalid certificates
                                    handler?.cancel()
                                    pageError = "Secure HTTPS connection blocked: untrusted or expired certificate."
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onGeolocationPermissionsShowPrompt(
                                    origin: String?,
                                    callback: GeolocationPermissions.Callback?
                                ) {
                                    // Protect user location when Privacy Shield is active
                                    callback?.invoke(origin, !privacySettings.privacyShieldEnabled, false)
                                }

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customVideoView = view
                                    customViewCallback = callback
                                }

                                override fun onHideCustomView() {
                                    customVideoView = null
                                    customViewCallback = null
                                }
                            }
                            val headers = PrivacyTrackerBlocker.privacyHeaders(privacySettings)
                            if (headers.isNotEmpty()) loadUrl(activeTab.url, headers) else loadUrl(activeTab.url)
                            webViewRef = this
                        }
                    }
                )

                // Safe Error Recovery Screen
                pageError?.let { errText ->
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Page Could Not Load", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                errText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { loadSafeUrl(urlInput) }, modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retry")
                                }
                                OutlinedButton(onClick = { onOpenInExternalChrome(urlInput) }, modifier = Modifier.height(48.dp)) {
                                    Text("Open in Chrome")
                                }
                            }
                        }
                    }
                }

                // Bookmarks & History Overlay
                if (showLibrary) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = libraryTab == 0,
                                        onClick = { libraryTab = 0 },
                                        label = { Text("Bookmarks") },
                                        leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    FilterChip(
                                        selected = libraryTab == 1,
                                        onClick = { libraryTab = 1 },
                                        label = { Text("History") },
                                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                }
                                IconButton(onClick = { showLibrary = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close library")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (libraryTab == 0) {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                                    items(bookmarks, key = { it.url }) { b ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { loadSafeUrl(b.url) },
                                            color = MaterialTheme.colorScheme.surfaceContainerLow
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(b.title, style = MaterialTheme.typography.titleSmall)
                                                    Text(b.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text(b.tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = onClearHistory) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear History")
                                    }
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(history, key = { "${it.url}_${it.visitedAtMs}" }) { h ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { loadSafeUrl(h.url) }
                                                .padding(12.dp)
                                        ) {
                                            Text(h.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(h.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-Tab Switcher Overlay
                if (showTabDrawer) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Open Tabs (${tabs.size})", style = MaterialTheme.typography.titleMedium)
                                Row {
                                    TextButton(onClick = { onCreateTab("https://www.google.com"); showTabDrawer = false }) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("New Tab")
                                    }
                                    IconButton(onClick = { showTabDrawer = false }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close tabs")
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(tabs, key = { it.id }) { tab ->
                                    val selected = tab.id == activeTab.id
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                onSelectTab(tab.id)
                                                showTabDrawer = false
                                            },
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tab.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(tab.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Close ${tab.title}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        customVideoView?.let { videoView ->
            AndroidView(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (videoView.parent as? ViewGroup)?.removeView(videoView)
                        addView(videoView)
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun YouTubeInScreenApp(
    privacySettings: PrivacySettings,
    onTrackerBlocked: () -> Unit,
    onOpenNativeYouTube: () -> Unit,
    onExitHome: () -> Unit
) {
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var pageError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        when {
            customVideoView != null -> {
                customCallback?.onCustomViewHidden()
                customVideoView = null
            }
            webViewRef?.canGoBack() == true -> {
                pageError = null
                webViewRef?.goBack()
            }
            else -> onExitHome()
        }
    }

    DisposableEffect(Unit) {
        onDispose { webViewRef?.apply { stopLoading(); destroy() } }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141418))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else onExitHome() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("YouTube Web", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { pageError = null; webViewRef?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                    IconButton(onClick = onOpenNativeYouTube) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open YouTube app", tint = Color(0xFFF43F5E))
                    }
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Color(0xFFF43F5E))
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setOnTouchListener { v, event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                                false
                            }
                            applyWebViewConfig(this, desktopMode = false, privacy = privacySettings)
                            settings.mediaPlaybackRequiresUserGesture = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                    if (privacySettings.privacyShieldEnabled && privacySettings.blockTrackers &&
                                        PrivacyTrackerBlocker.isTrackerUrl(request?.url)
                                    ) {
                                        view?.post { onTrackerBlocked() }
                                        return PrivacyTrackerBlocker.emptyBlockedResponse()
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return !(scheme == "http" || scheme == "https")
                                }
                                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                    if (request?.isForMainFrame == true) {
                                        pageError = error?.description?.toString() ?: "Unable to connect to YouTube"
                                    }
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customVideoView = view
                                    customCallback = callback
                                }
                                override fun onHideCustomView() {
                                    customVideoView = null
                                    customCallback = null
                                }
                            }
                            loadUrl("https://m.youtube.com")
                            webViewRef = this
                        }
                    }
                )
                pageError?.let { err ->
                    Column(
                        modifier = Modifier.fillMaxSize().background(Color(0xFF0A1018)).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("YouTube Could Not Load", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { pageError = null; webViewRef?.reload() }) { Text("Retry") }
                            OutlinedButton(onClick = onOpenNativeYouTube) { Text("Open App", color = Color.White) }
                        }
                    }
                }
            }
        }

        customVideoView?.let { videoView ->
            AndroidView(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (videoView.parent as? ViewGroup)?.removeView(videoView)
                        addView(videoView)
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyWebViewConfig(
    webView: WebView,
    desktopMode: Boolean,
    privacy: PrivacySettings
) {
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(
        webView,
        !(privacy.privacyShieldEnabled && privacy.blockThirdPartyCookies)
    )

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        javaScriptCanOpenWindowsAutomatically = false
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
        textZoom = privacy.textZoomPercent
        loadsImagesAutomatically = !privacy.dataSaverImagesOff
        userAgentString = PrivacyTrackerBlocker.resolveUserAgent(
            desktopMode = desktopMode,
            maskDeviceInfo = privacy.privacyShieldEnabled && privacy.maskDeviceInfo
        )
    }
}
