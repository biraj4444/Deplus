package com.example.ui.apps

import android.annotation.SuppressLint
import android.net.http.SslError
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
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
import org.json.JSONTokener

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
    onRemoveBookmark: (url: String) -> Unit,
    onClearHistory: () -> Unit,
    onStartDownload: (url: String, contentDisposition: String?, mimeType: String?) -> Unit,
    onSavePageSnapshot: (title: String, text: String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInExternalChrome: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onExitHome: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var showTabDrawer by remember { mutableStateOf(false) }
    var showLibrary by remember { mutableStateOf(false) }
    var showControlPanel by remember { mutableStateOf(false) }
    var libraryTab by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var longPressTarget by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // url to isImage

    var lastLoadedTabId by remember { mutableStateOf(activeTab.id) }
    var lastDesktopMode by remember { mutableStateOf(activeTab.isDesktopMode) }
    var lastMaskDevice by remember { mutableStateOf(privacySettings.maskDeviceInfo) }

    val isBookmarked = remember(bookmarks, activeTab.url) {
        bookmarks.any { it.url == activeTab.url }
    }

    val loadSafeUrl: (String) -> Unit = { raw ->
        val httpsOnly = privacySettings.privacyShieldEnabled && privacySettings.httpsOnly
        val target = normalizeUrl(raw, httpsOnly = httpsOnly)
        pageError = null
        urlInput = target
        showLibrary = false
        showControlPanel = false
        val headers = PrivacyTrackerBlocker.privacyHeaders(privacySettings)
        if (headers.isNotEmpty()) {
            webViewRef?.loadUrl(target, headers)
        } else {
            webViewRef?.loadUrl(target)
        }
    }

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

    LaunchedEffect(privacySettings) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.settings.textZoom = privacySettings.textZoomPercent
        wv.settings.loadsImagesAutomatically = !privacySettings.dataSaverImagesOff
        val accept3p = !(privacySettings.privacyShieldEnabled && privacySettings.blockThirdPartyCookies)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, accept3p)
    }

    fun copySelectedOrPageText() {
        val wv = webViewRef
        if (wv == null) {
            clipboard.setText(AnnotatedString(activeTab.url))
            onShowMessage("Link copied")
            return
        }
        wv.evaluateJavascript("(window.getSelection ? window.getSelection().toString() : '')") { raw ->
            val decoded = try {
                val parsed = JSONTokener(raw ?: "\"\"").nextValue()
                parsed?.toString().orEmpty().trim()
            } catch (_: Exception) {
                ""
            }
            if (decoded.isNotEmpty()) {
                clipboard.setText(AnnotatedString(decoded))
                onShowMessage("Selected text copied")
            } else {
                clipboard.setText(AnnotatedString("${activeTab.title}\n${activeTab.url}"))
                onShowMessage("Page title & link copied")
            }
        }
    }

    fun saveCurrentPageSnapshot() {
        val wv = webViewRef
        if (wv == null) {
            onSavePageSnapshot(activeTab.title, activeTab.url)
            return
        }
        wv.evaluateJavascript("(document.body ? document.body.innerText : '')") { raw ->
            val decoded = try {
                JSONTokener(raw ?: "\"\"").nextValue()?.toString().orEmpty()
            } catch (_: Exception) {
                ""
            }
            val body = buildString {
                appendLine(activeTab.title)
                appendLine(activeTab.url)
                appendLine()
                append(decoded.ifBlank { "No readable text found." })
            }
            onSavePageSnapshot(activeTab.title.ifBlank { "webpage" }, body)
        }
    }

    BackHandler {
        when {
            customVideoView != null -> {
                customViewCallback?.onCustomViewHidden()
                customVideoView = null
            }
            showControlPanel -> showControlPanel = false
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

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Casual App Address Bar (NO top control strip — all controls live in right 3-dot panel!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    leadingIcon = {
                        val secure = urlInput.startsWith("https://", ignoreCase = true)
                        Icon(
                            imageVector = if (secure) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = if (secure) "HTTPS secure" else "HTTP",
                            tint = if (secure) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    placeholder = { Text("Search or enter URL", style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { loadSafeUrl(urlInput) }
                    )
                )

                IconButton(
                    onClick = {
                        showTabDrawer = !showTabDrawer
                        showLibrary = false
                        showControlPanel = false
                    },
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

                IconButton(
                    onClick = {
                        showControlPanel = !showControlPanel
                        showTabDrawer = false
                        showLibrary = false
                    },
                    modifier = Modifier.testTag("browser_more_button")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Browser controls menu", tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (tabs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.id == activeTab.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab.id) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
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
                                    modifier = Modifier.size(14.dp).clickable { onCloseTab(tab.id) }
                                )
                            }
                        )
                    }
                    IconButton(onClick = { onCreateTab("https://www.google.com") }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New tab", modifier = Modifier.size(18.dp))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            // Main WebView / Error Recovery / Overlays
            Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isFocusable = true
                            isFocusableInTouchMode = true
                            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
                            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                                if (!url.isNullOrBlank()) {
                                    onStartDownload(url, contentDisposition, mimeType)
                                }
                            }
                            setOnLongClickListener { view ->
                                val wv = view as? WebView ?: return@setOnLongClickListener false
                                val hit = wv.hitTestResult
                                val extra = hit.extra
                                if (!extra.isNullOrBlank() && (extra.startsWith("http://") || extra.startsWith("https://"))) {
                                    val isImg = hit.type == WebView.HitTestResult.IMAGE_TYPE ||
                                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                                    longPressTarget = extra to isImg
                                    true
                                } else {
                                    false
                                }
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
                                    handler?.cancel()
                                    pageError = "Secure HTTPS connection blocked: untrusted certificate."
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

                // Error Recovery
                pageError?.let { errText ->
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Page Could Not Load", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text(errText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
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

                // Bookmarks & History Library Overlay
                if (showLibrary) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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
                                        label = { Text("Saved (${bookmarks.size})") },
                                        leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                    FilterChip(
                                        selected = libraryTab == 1,
                                        onClick = { libraryTab = 1 },
                                        label = { Text("History (${history.size})") },
                                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                                IconButton(onClick = { showLibrary = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close library")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (libraryTab == 0) {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                                    items(bookmarks, key = { it.url }) { b ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { loadSafeUrl(b.url) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.background,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(b.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(b.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                IconButton(onClick = {
                                                    clipboard.setText(AnnotatedString(b.url))
                                                    onShowMessage("Link copied")
                                                }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { onRemoveBookmark(b.url) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                                                }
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
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items(history, key = { "${it.url}_${it.visitedAtMs}" }) { h ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { loadSafeUrl(h.url) }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(h.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(h.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(h.url))
                                                onShowMessage("Link copied")
                                            }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(18.dp))
                                            }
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
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onSelectTab(tab.id)
                                                showTabDrawer = false
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, if (selected) Color.White else MaterialTheme.colorScheme.outline)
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

                // Right-Side 3-Dot Control Panel (ALL browser controls live here!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControlPanel,
                    enter = fadeIn() + slideInHorizontally { it },
                    exit = fadeOut() + slideOutHorizontally { it }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .clickable { showControlPanel = false }
                    ) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(292.dp)
                                .clickable(enabled = false) {},
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Controls", style = MaterialTheme.typography.titleMedium)
                                    IconButton(onClick = { showControlPanel = false }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close controls")
                                    }
                                }
                                // Nav Row
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    IconButton(enabled = canGoForward, onClick = { webViewRef?.goForward(); showControlPanel = false }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
                                    }
                                    IconButton(onClick = { webViewRef?.reload(); showControlPanel = false }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                                    }
                                    IconButton(onClick = {
                                        if (isBookmarked) onRemoveBookmark(activeTab.url)
                                        else onAddBookmark(activeTab.title, activeTab.url)
                                    }) {
                                        Icon(
                                            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark page"
                                        )
                                    }
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(activeTab.url))
                                        onShowMessage("Link copied")
                                        showControlPanel = false
                                    }) {
                                        Icon(Icons.Rounded.Link, contentDescription = "Copy link")
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                                // Zoom Control
                                Text("Page Zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(onClick = { onAdjustZoom(-15) }, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                                    }
                                    OutlinedButton(onClick = onResetZoom, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) {
                                        Text("${privacySettings.textZoomPercent}%", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(onClick = { onAdjustZoom(15) }, modifier = Modifier.weight(1f).height(44.dp), contentPadding = PaddingValues(0.dp)) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Privacy Shield Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Privacy Shield", style = MaterialTheme.typography.bodyMedium)
                                            Text("$blockedTrackersCount trackers blocked", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Switch(checked = privacySettings.privacyShieldEnabled, onCheckedChange = { onTogglePrivacyShield() })
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                                PanelActionRow(
                                    icon = if (activeTab.isDesktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                                    label = if (activeTab.isDesktopMode) "Desktop Mode: ON" else "Android Mode: ON",
                                    onClick = { onToggleDesktopMode(activeTab.id); showControlPanel = false }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.Bookmark,
                                    label = "Saved & History",
                                    onClick = { showControlPanel = false; showLibrary = true; libraryTab = 0 }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.ContentCopy,
                                    label = "Copy Selected / Page Text",
                                    onClick = { copySelectedOrPageText(); showControlPanel = false }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.SaveAlt,
                                    label = "Save Page to Downloads",
                                    onClick = { saveCurrentPageSnapshot(); showControlPanel = false }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.Download,
                                    label = "View Downloads",
                                    onClick = { showControlPanel = false; onOpenDownloads() }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.VpnKey,
                                    label = "Network & DNS VPN",
                                    onClick = { showControlPanel = false; onOpenNetworkSettings() }
                                )
                                PanelActionRow(
                                    icon = Icons.Rounded.Settings,
                                    label = "Settings",
                                    testTag = "browser_settings_button",
                                    onClick = { showControlPanel = false; onOpenSettings() }
                                )
                                PanelActionRow(
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    label = "Open in External Browser",
                                    onClick = { showControlPanel = false; onOpenInExternalChrome(activeTab.url) }
                                )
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
                        addView(
                            videoView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }
    }

    longPressTarget?.let { (targetUrl, isImage) ->
        AlertDialog(
            onDismissRequest = { longPressTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isImage) "Image Options" else "Link Options") },
            text = {
                Text(
                    targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        longPressTarget = null
                        onStartDownload(targetUrl, null, if (isImage) "image/*" else null)
                    }) { Text(if (isImage) "Download Image" else "Download Link") }
                    TextButton(onClick = {
                        longPressTarget = null
                        clipboard.setText(AnnotatedString(targetUrl))
                        onShowMessage("Link copied")
                    }) { Text("Copy Link") }
                    TextButton(onClick = {
                        longPressTarget = null
                        onCreateTab(targetUrl)
                    }) { Text("Open in New Tab") }
                }
            },
            dismissButton = {
                TextButton(onClick = { longPressTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PanelActionRow(
    icon: ImageVector,
    label: String,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun YouTubeInScreenApp(
    privacySettings: PrivacySettings,
    onTrackerBlocked: () -> Unit,
    onStartDownload: (url: String, contentDisposition: String?, mimeType: String?) -> Unit,
    onOpenSettings: () -> Unit,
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
                modifier = Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else onExitHome() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("YouTube", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { pageError = null; webViewRef?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("youtube_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                    IconButton(onClick = onOpenNativeYouTube) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open YouTube app", tint = Color.White)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            if (progress in 1..99) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Color.White)
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isFocusable = true
                            isFocusableInTouchMode = true
                            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
                            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                                if (!url.isNullOrBlank()) onStartDownload(url, contentDisposition, mimeType)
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
                        modifier = Modifier.fillMaxSize().background(Color.Black).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("YouTube Could Not Load", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { pageError = null; webViewRef?.reload() }) { Text("Retry") }
                            OutlinedButton(onClick = onOpenNativeYouTube) { Text("Open App") }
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
                        addView(
                            videoView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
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
        setSupportMultipleWindows(false)
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        textZoom = privacy.textZoomPercent
        loadsImagesAutomatically = !privacy.dataSaverImagesOff
        userAgentString = PrivacyTrackerBlocker.resolveUserAgent(
            desktopMode = desktopMode,
            maskDeviceInfo = privacy.privacyShieldEnabled && privacy.maskDeviceInfo
        ) ?: WebSettings.getDefaultUserAgent(webView.context)
    }
}
