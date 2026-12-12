package com.nh.lmarenapro.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.nh.lmarenapro.data.LMArenaScripts
import com.nh.lmarenapro.model.AppSettings
import com.nh.lmarenapro.model.ArenaDomain
import com.nh.lmarenapro.model.ConsoleLogEntry
import com.nh.lmarenapro.model.CustomScript
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.WebCommand
import com.nh.lmarenapro.model.WebViewUiState
import com.nh.lmarenapro.ui.components.EditorialCard
import com.nh.lmarenapro.ui.components.EnhancedFloatingPanel
import com.nh.lmarenapro.ui.components.PastelIconTile
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import com.nh.lmarenapro.viewmodel.MainViewModel
import java.util.concurrent.atomic.AtomicBoolean

class LMArenaWebBridge(
    private val onLog: (String, String) -> Unit,
    private val onImage: (String, String, String, String, Long) -> Unit,
    private val onImageUrl: (String, String, String) -> Unit,
    private val onInnerScroll: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun onJsLog(level: String?, message: String?) {
        if (!message.isNullOrBlank()) {
            onLog(level ?: "INFO", message)
        }
    }

    @JavascriptInterface
    fun onImageCaptured(
        dataUrl: String?,
        sourceUrl: String?,
        captureSource: String?,
        mimeType: String?,
        timestampMs: Long
    ) {
        if (!dataUrl.isNullOrBlank()) {
            onImage(
                dataUrl,
                sourceUrl ?: "",
                captureSource ?: "fetch",
                mimeType ?: "image/png",
                if (timestampMs > 0L) timestampMs else System.currentTimeMillis()
            )
        }
    }

    @JavascriptInterface
    fun onImageUrlCaptured(
        imageUrl: String?,
        pageUrl: String?,
        captureSource: String?
    ) {
        if (!imageUrl.isNullOrBlank()) {
            onImageUrl(imageUrl, pageUrl ?: "", captureSource ?: "dom-scan")
        }
    }

    @JavascriptInterface
    fun onInnerScrollState(scrolled: Boolean) {
        onInnerScroll(scrolled)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun WebViewScreen(
    isSelectedTab: Boolean,
    settings: AppSettings,
    webState: WebViewUiState,
    customScripts: List<CustomScript>,
    recentLogs: List<ConsoleLogEntry>,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var defaultUserAgent by remember { mutableStateOf("") }
    val innerWebScrolled = remember { AtomicBoolean(false) }
    val multiTouchActive = remember { AtomicBoolean(false) }
    var coreInjectedUrl by remember { mutableStateOf("") }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult

        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val uris = mutableListOf<Uri>()
            val clip = data?.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { uris.add(it) }
                }
            } else {
                data?.data?.let { uris.add(it) }
            }
            callback.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        } else {
            callback.onReceiveValue(null)
        }
    }

    // Back button handles WebView history when WebView tab is active
    BackHandler(enabled = isSelectedTab && webState.canGoBack) {
        webViewRef?.goBack()
    }

    // Lifecycle resume/pause handling
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    webViewRef?.onPause()
                    CookieManager.getInstance().flush()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidLMArena")
                destroy()
            }
            webViewRef = null
        }
    }

    // Apply WebView dark mode & user agent settings dynamically
    LaunchedEffect(settings.forceDarkWeb, settings.desktopUserAgent) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (defaultUserAgent.isBlank()) {
            defaultUserAgent = wv.settings.userAgentString
                .ifBlank { WebSettings.getDefaultUserAgent(context) }
        }
        wv.settings.userAgentString = if (settings.desktopUserAgent) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        } else {
            defaultUserAgent
        }
        applyWebDarkening(wv, settings.forceDarkWeb)
        wv.evaluateJavascript(LMArenaScripts.buildDynamicEnhancementsJs(settings), null)
    }

    // Handle commands from ViewModel (SoftRefresh, Reload, Switch Domain, Custom Script Injection, etc.)
    LaunchedEffect(viewModel) {
        viewModel.webCommands.collect { cmd ->
            val wv = webViewRef ?: return@collect
            when (cmd) {
                is WebCommand.LoadUrl -> {
                    wv.loadUrl(cmd.url)
                }
                is WebCommand.Reload -> {
                    val existingUrl = wv.url
                    if (existingUrl.isNullOrBlank() || existingUrl == "about:blank") {
                        wv.loadUrl(viewModel.webState.value.currentUrl.ifBlank { viewModel.settings.value.activeDomain.url })
                    } else {
                        wv.reload()
                    }
                }
                is WebCommand.GoBack -> {
                    if (wv.canGoBack()) wv.goBack()
                }
                is WebCommand.GoForward -> {
                    if (wv.canGoForward()) wv.goForward()
                }
                is WebCommand.SoftRefresh -> {
                    wv.evaluateJavascript(LMArenaScripts.SOFT_REFRESH_JS, null)
                }
                is WebCommand.SyncIndexedDb -> {
                    wv.evaluateJavascript(LMArenaScripts.SYNC_INDEXED_DB_JS, null)
                }
                is WebCommand.ScanDomImages -> {
                    wv.evaluateJavascript(LMArenaScripts.SCAN_DOM_IMAGES_JS, null)
                    wv.evaluateJavascript(LMArenaScripts.SYNC_INDEXED_DB_JS, null)
                }
                is WebCommand.InjectScript -> {
                    wv.evaluateJavascript(cmd.code) { result ->
                        val summary = if (result != null && result != "null") " -> $result" else ""
                        viewModel.logAppEvent("⚡ Ejecutado \"${cmd.name}\"$summary", LogLevel.SUCCESS)
                    }
                }
                is WebCommand.ApplyDynamicSettings -> {
                    val latestSettings = viewModel.settings.value
                    applyWebDarkening(wv, latestSettings.forceDarkWeb)
                    wv.evaluateJavascript(LMArenaScripts.buildDynamicEnhancementsJs(latestSettings), null)
                }
                is WebCommand.ClearWebStorage -> {
                    wv.evaluateJavascript(LMArenaScripts.CLEAR_INDEXED_DB_JS, null)
                    wv.clearCache(true)
                    wv.clearFormData()
                    wv.clearHistory()
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    wv.reload()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top navigation & domain switcher bar (hidden in fullscreen mode)
        androidx.compose.animation.AnimatedVisibility(visible = !settings.fullscreenMode) {
            Surface(
                color = colors.navBarBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Domain switcher pills
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surfaceWell,
                            border = BorderStroke(1.dp, colors.hairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ArenaDomain.entries.forEach { domain ->
                                    val active = if (domain == ArenaDomain.LMARENA) {
                                        webState.currentUrl.contains("lmarena.ai", ignoreCase = true) ||
                                            (!webState.currentUrl.contains("arena.ai", ignoreCase = true) && settings.activeDomain == ArenaDomain.LMARENA)
                                    } else {
                                        webState.currentUrl.contains("arena.ai", ignoreCase = true) &&
                                            !webState.currentUrl.contains("lmarena.ai", ignoreCase = true)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (active) colors.heroEnd else Color.Transparent)
                                            .clickable { viewModel.switchDomain(domain) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = domain.label,
                                            color = if (active) Color.White else colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Navigation & quick controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            WebBarIconBtn(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                desc = "Atrás",
                                enabled = webState.canGoBack,
                                onClick = { viewModel.triggerGoBack() }
                            )
                            WebBarIconBtn(
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                desc = "Adelante",
                                enabled = webState.canGoForward,
                                onClick = { viewModel.triggerGoForward() }
                            )
                            WebBarIconBtn(
                                icon = Icons.Rounded.Refresh,
                                desc = "Recargar",
                                enabled = true,
                                onClick = { viewModel.triggerReload() }
                            )
                            if (!settings.floatingPanelVisible) {
                                WebBarIconBtn(
                                    icon = Icons.Rounded.Layers,
                                    desc = "Mostrar panel flotante",
                                    enabled = true,
                                    tint = colors.accent,
                                    onClick = { viewModel.setFloatingPanelVisible(true) }
                                )
                            }
                            WebBarIconBtn(
                                icon = Icons.Rounded.Fullscreen,
                                desc = "Pantalla completa",
                                enabled = true,
                                onClick = { viewModel.setFullscreenMode(true) }
                            )
                        }
                    }

                    // Slim loading bar
                    if (webState.isLoading) {
                        LinearProgressIndicator(
                            progress = { (webState.progress / 100f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = colors.accent,
                            trackColor = colors.hairline
                        )
                    } else {
                        HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                    }
                }
            }
        }

        // Main WebView viewport + overlays
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { containerSize = it }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val swipe = SwipeRefreshLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setColorSchemeColors(colors.accent.toArgb(), colors.tealAccent.toArgb())
                        setProgressBackgroundColorSchemeColor(colors.surface.toArgb())
                    }

                    val wv = WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(colors.background.toArgb())

                        with(this.settings) {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            allowFileAccess = false
                            allowContentAccess = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            cacheMode = WebSettings.LOAD_DEFAULT
                            setSupportMultipleWindows(false)
                            if (defaultUserAgent.isBlank()) {
                                defaultUserAgent = userAgentString
                                    .ifBlank { WebSettings.getDefaultUserAgent(ctx) }
                            }
                            if (settings.desktopUserAgent) {
                                userAgentString =
                                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                            }
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        applyWebDarkening(this, settings.forceDarkWeb)

                        setOnTouchListener { _, event ->
                            multiTouchActive.set(event.pointerCount > 1)
                            false
                        }

                        val bridge = LMArenaWebBridge(
                            onLog = { lvl, msg -> viewModel.onJsLog(lvl, msg) },
                            onImage = { dataUrl, srcUrl, capSrc, mime, ts ->
                                val activeUrl = viewModel.webState.value.currentUrl
                                viewModel.onImageCapturedFromWeb(
                                    dataUrl = dataUrl,
                                    sourceUrl = srcUrl,
                                    currentWebUrl = activeUrl,
                                    captureSource = capSrc,
                                    mimeTypeHint = mime,
                                    timestampMs = ts
                                )
                            },
                            onImageUrl = { imageUrl, pageUrl, capSrc ->
                                val activeUrl = pageUrl.ifBlank { viewModel.webState.value.currentUrl }
                                val ua = this.settings.userAgentString.orEmpty()
                                val cookies = CookieManager.getInstance().getCookie(imageUrl)
                                viewModel.onImageUrlCapturedFromWeb(
                                    imageUrl = imageUrl,
                                    currentWebUrl = activeUrl,
                                    captureSource = capSrc,
                                    userAgent = ua,
                                    cookies = cookies
                                )
                            },
                            onInnerScroll = { scrolled ->
                                innerWebScrolled.set(scrolled)
                            }
                        )
                        addJavascriptInterface(bridge, "AndroidLMArena")

                        setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                            handleWebDownload(
                                context = ctx,
                                url = url,
                                userAgent = userAgent,
                                contentDisposition = contentDisposition,
                                mimetype = mimetype,
                                currentWebUrl = this.url ?: settings.activeDomain.url,
                                viewModel = viewModel
                            )
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                viewModel.onWebProgressChanged(
                                    progress = newProgress,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                                val currentUrl = view?.url
                                if (view != null && newProgress >= 15 && !currentUrl.isNullOrBlank() &&
                                    coreInjectedUrl != currentUrl && isArenaHost(currentUrl)
                                ) {
                                    coreInjectedUrl = currentUrl
                                    injectArenaScripts(
                                        webView = view,
                                        url = currentUrl,
                                        settings = viewModel.settings.value,
                                        customScripts = viewModel.customScripts.value,
                                        includeCustomScripts = false
                                    )
                                }
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) {
                                    viewModel.onWebTitleReceived(title)
                                }
                            }

                            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                val msg = consoleMessage?.message() ?: return false
                                val lvl = when (consoleMessage.messageLevel()) {
                                    ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                                    ConsoleMessage.MessageLevel.WARNING -> "WARNING"
                                    else -> "INFO"
                                }
                                if (msg.contains("[LMArena]") || msg.contains("[Custom]") || lvl == "ERROR") {
                                    viewModel.onJsLog(lvl, msg)
                                }
                                return false
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = filePathCallback
                                return try {
                                    val intent = fileChooserParams?.createIntent()
                                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                            addCategory(Intent.CATEGORY_OPENABLE)
                                            type = "*/*"
                                        }
                                    fileChooserLauncher.launch(intent)
                                    true
                                } catch (_: Exception) {
                                    pendingFileCallback?.onReceiveValue(null)
                                    pendingFileCallback = null
                                    false
                                }
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase() ?: return false
                                if (scheme == "http" || scheme == "https") {
                                    return false
                                }
                                return try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    true
                                } catch (_: Exception) {
                                    true
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                innerWebScrolled.set(false)
                                coreInjectedUrl = ""
                                val targetUrl = url ?: return
                                viewModel.onWebPageStarted(targetUrl)
                                view?.let {
                                    injectArenaScripts(
                                        webView = it,
                                        url = targetUrl,
                                        settings = viewModel.settings.value,
                                        customScripts = viewModel.customScripts.value,
                                        includeCustomScripts = false
                                    )
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                swipe.isRefreshing = false
                                CookieManager.getInstance().flush()
                                val targetUrl = url ?: return
                                viewModel.onWebPageFinished(
                                    url = targetUrl,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                                view?.let {
                                    injectArenaScripts(
                                        webView = it,
                                        url = targetUrl,
                                        settings = viewModel.settings.value,
                                        customScripts = viewModel.customScripts.value,
                                        includeCustomScripts = true
                                    )
                                    it.evaluateJavascript(LMArenaScripts.SYNC_INDEXED_DB_JS, null)
                                }
                            }

                            override fun doUpdateVisitedHistory(
                                view: WebView?,
                                url: String?,
                                isReload: Boolean
                            ) {
                                viewModel.onWebNavFlagsUpdated(
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    swipe.isRefreshing = false
                                    val code = error?.errorCode ?: -1
                                    if (code != ERROR_UNSUPPORTED_SCHEME) {
                                        viewModel.onWebError(
                                            errorCode = code,
                                            description = error?.description?.toString()
                                                ?: "Error de conexión",
                                            failingUrl = request.url?.toString() ?: ""
                                        )
                                    }
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                swipe.isRefreshing = false
                                viewModel.logAppEvent(
                                    "WebView renderer reiniciado tras presión de memoria; recargando...",
                                    LogLevel.WARNING
                                )
                                val fallbackUrl = viewModel.webState.value.currentUrl
                                    .ifBlank { viewModel.settings.value.activeDomain.url }
                                view?.loadUrl(fallbackUrl)
                                return true
                            }
                        }

                        loadUrl(settings.activeDomain.url)
                    }

                    swipe.setOnChildScrollUpCallback { _, _ ->
                        multiTouchActive.get() ||
                            innerWebScrolled.get() ||
                            wv.scrollY > 0 ||
                            wv.canScrollVertically(-1)
                    }
                    swipe.setOnRefreshListener {
                        viewModel.triggerReload()
                    }
                    swipe.addView(wv)
                    webViewRef = wv
                    swipe
                },
                update = { swipe ->
                    swipe.setColorSchemeColors(colors.accent.toArgb(), colors.tealAccent.toArgb())
                    swipe.setProgressBackgroundColorSchemeColor(colors.surface.toArgb())
                    val wv = swipe.getChildAt(0) as? WebView
                    if (wv != null) {
                        val targetVis = if (isSelectedTab) View.VISIBLE else View.INVISIBLE
                        if (wv.visibility != targetVis) {
                            wv.visibility = targetVis
                        }
                        wv.isFocusable = isSelectedTab
                        wv.isFocusableInTouchMode = isSelectedTab
                    }
                }
            )

            // Network Error Overlay (shown only on main-frame network failure)
            if (webState.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = 0.96f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PastelIconTile(
                                icon = Icons.Rounded.WifiOff,
                                tint = colors.danger,
                                containerColor = colors.danger.copy(alpha = 0.14f),
                                size = 54.dp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Error de conexión",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${webState.errorMessage}${webState.errorCode?.let { " (código $it)" } ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val alt = if (settings.activeDomain == ArenaDomain.LMARENA) {
                                            ArenaDomain.ARENA
                                        } else {
                                            ArenaDomain.LMARENA
                                        }
                                        viewModel.switchDomain(alt)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = if (settings.activeDomain == ArenaDomain.LMARENA) {
                                            "Probar arena.ai"
                                        } else {
                                            "Probar lmarena.ai"
                                        },
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { viewModel.triggerReload() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Reintentar", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Fullscreen floating exit & panel restore chips
            if (settings.fullscreenMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!settings.floatingPanelVisible) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.setFloatingPanelVisible(true) },
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC111621),
                            border = BorderStroke(1.dp, Color(0xFF2B3548))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Mostrar panel",
                                tint = colors.accent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.setFullscreenMode(false) },
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC111621),
                        border = BorderStroke(1.dp, Color(0xFF2B3548))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Salir pantalla completa",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Salir",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Enhanced Draggable Floating Panel
            EnhancedFloatingPanel(
                visible = settings.floatingPanelVisible,
                logExpanded = settings.floatingPanelLogExpanded,
                recentLogs = recentLogs,
                capturedCount = webState.sessionCapturedCount,
                containerSize = containerSize,
                onSoftRefresh = { viewModel.triggerSoftRefresh() },
                onScanImages = { viewModel.triggerScanDomImages() },
                onToggleLogExpanded = { viewModel.toggleFloatingPanelLogExpanded() },
                onHideCompletely = { viewModel.setFloatingPanelVisible(false) }
            )
        }
    }
}

@Composable
private fun WebBarIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    enabled: Boolean,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = LMArenaTheme.colors
    val effectiveTint = tint ?: if (enabled) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = effectiveTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun isArenaHost(url: String): Boolean {
    val host = Uri.parse(url).host?.lowercase() ?: return false
    return host == "lmarena.ai" ||
        host.endsWith(".lmarena.ai") ||
        host == "arena.ai" ||
        host.endsWith(".arena.ai")
}

private fun injectArenaScripts(
    webView: WebView,
    url: String,
    settings: AppSettings,
    customScripts: List<CustomScript>,
    includeCustomScripts: Boolean
) {
    if (!isArenaHost(url)) return
    webView.evaluateJavascript(LMArenaScripts.PRE_HOOK_BRIDGE_JS, null)
    if (settings.autoInjectUserscript) {
        webView.evaluateJavascript(LMArenaScripts.COMPACT_USERSCRIPT, null)
    }
    webView.evaluateJavascript(LMArenaScripts.buildDynamicEnhancementsJs(settings), null)
    if (includeCustomScripts) {
        customScripts.filter { it.autoInject && it.code.isNotBlank() }.forEach { script ->
            webView.evaluateJavascript(script.code, null)
        }
    }
}

private fun applyWebDarkening(webView: WebView, forceDark: Boolean) {
    if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
        WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, forceDark)
    } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
        @Suppress("DEPRECATION")
        WebSettingsCompat.setForceDark(
            webView.settings,
            if (forceDark) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF
        )
    }
}

private fun handleWebDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimetype: String,
    currentWebUrl: String,
    viewModel: MainViewModel
) {
    if (url.startsWith("data:image/")) {
        viewModel.onImageCapturedFromWeb(
            dataUrl = url,
            sourceUrl = currentWebUrl,
            currentWebUrl = currentWebUrl,
            captureSource = "download",
            mimeTypeHint = mimetype,
            timestampMs = System.currentTimeMillis()
        )
        viewModel.emitSnackbar("Imagen guardada en Biblioteca")
        return
    }
    try {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setMimeType(mimetype)
            addRequestHeader("User-Agent", userAgent)
            val cookies = CookieManager.getInstance().getCookie(url)
            if (!cookies.isNullOrBlank()) {
                addRequestHeader("Cookie", cookies)
            }
            setTitle(fileName)
            setDescription("Descargando desde LMArena Pro")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.enqueue(request)
        viewModel.logAppEvent("Descarga iniciada: $fileName", LogLevel.SUCCESS)
        viewModel.emitSnackbar("Descargando: $fileName")
    } catch (e: Exception) {
        viewModel.logAppEvent("No se pudo descargar: ${e.message}", LogLevel.ERROR)
        viewModel.emitSnackbar("Error al iniciar descarga")
    }
}
