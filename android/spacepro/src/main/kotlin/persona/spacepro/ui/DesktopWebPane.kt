package persona.spacepro.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import persona.core.contracts.SessionKey
import persona.spacepro.R
import persona.spacepro.hooks.PicoOsHooks
import persona.spacepro.i18n.SpatialLocale
import persona.spacepro.pairing.QrPairingScanActivity
import persona.spacepro.remote.DemoWebAssetServer
import persona.spacepro.remote.HubScreenPage
import persona.spacepro.remote.WebFilePickerActivity
import persona.spacepro.state.DemoWindowTargets
import persona.spacepro.state.SpatialAppController
import persona.spacepro.state.SpatialUiState
import persona.spacepro.state.WorkspaceMode
import persona.spacepro.tunnel.SshTunnelForm
import java.net.URI

private val MacBackground = Color(0xFFF7F7F9)
private val MacCard = Color(0xFFFFFFFF)
private val MacBorder = Color(0xFFE4E4E9)
private val MacInk = Color(0xFF111113)
private val MacSecondary = Color(0xFF6B6B70)

private fun isResidualBootstrapPath(loadedUrl: String?, hubUrl: String): Boolean {
    val url = loadedUrl?.trim()?.takeIf(String::isNotEmpty) ?: return false
    if (!HubScreenPage.isSameHubOrigin(url, hubUrl)) return false
    return runCatching {
        URI(url).rawPath?.startsWith(HubScreenPage.BOOTSTRAP_PATH_PREFIX) == true
    }.getOrDefault(false)
}

@Composable
private fun rememberMacShellStrings(selectedLanguageTag: String): MacShellStrings {
    val configuration = LocalConfiguration.current
    val effectiveTag = SpatialLocale.resolveEffectiveTag(
        selectedLanguageTag,
        configuration.locales.get(0)?.toLanguageTag(),
    )
    return if (effectiveTag == SpatialLocale.ZH_HANS) {
        MacShellStrings(
            subtitle = "连接到运行在 Mac 上的 Persona 服务",
            connectMac = "连接 Mac",
            scanQr = "扫码配对",
            demo = "体验模式",
            voice = "语音",
            macFound = "已找到 Mac：%1\$s",
            lookingForMac = "正在局域网中查找你的 Mac…",
            pairingLink = "配对链接或 HTTPS 地址",
            pairingPlaceholder = "persona://pair?… 或 https://hub.example.com",
            deviceToken = "设备令牌（完整配对链接可留空）",
            tokenPlaceholder = "令牌",
            pairingFailed = "配对失败，请检查链接后重试。",
            connecting = "连接中…",
            pair = "配对",
            passwordSignIn = "密码登录",
            sshTunnel = "SSH 隧道",
            nativeFallback = "切换回原生空间视图",
            setupTitle = "连接设置",
            close = "关闭",
            capsuleVoice = "语音",
            capsuleSetup = "设置",
            capsuleExit = "退出",
            capsuleNative = "原生视图",
            capsuleHighlight = {
                "亮法：" + when (it) {
                    GazeHighlightStyle.Outline -> "描边"
                    GazeHighlightStyle.Tinted -> "淡底"
                    GazeHighlightStyle.Clear -> "透明"
                    GazeHighlightStyle.Framed -> "常显"
                    GazeHighlightStyle.Off -> "关"
                }
            },
        )
    } else {
        MacShellStrings(
            subtitle = "Connect to the Persona server running on your Mac.",
            connectMac = "Connect Mac",
            scanQr = "Scan QR",
            demo = "Demo",
            voice = "Voice",
            macFound = "Mac found at %1\$s",
            lookingForMac = "Looking for your Mac on the local network…",
            pairingLink = "Pairing link or HTTPS address",
            pairingPlaceholder = "persona://pair?… or https://hub.example.com",
            deviceToken = "Device token (optional for full pairing links)",
            tokenPlaceholder = "Token",
            pairingFailed = "Pairing failed. Check the link and try again.",
            connecting = "Connecting…",
            pair = "Pair",
            passwordSignIn = "Password sign-in",
            sshTunnel = "SSH tunnel",
            nativeFallback = "Use native Spatial UI fallback",
            setupTitle = "Connection setup",
            close = "Close",
            capsuleVoice = "Voice",
            capsuleSetup = "Setup",
            capsuleExit = "Exit",
            capsuleNative = "Native",
            capsuleHighlight = {
                "Highlight: " + when (it) {
                    GazeHighlightStyle.Outline -> "outline"
                    GazeHighlightStyle.Tinted -> "tinted"
                    GazeHighlightStyle.Clear -> "clear"
                    GazeHighlightStyle.Framed -> "always on"
                    GazeHighlightStyle.Off -> "off"
                }
            },
        )
    }
}

private data class MacShellStrings(
    val subtitle: String,
    val connectMac: String,
    val scanQr: String,
    val demo: String,
    val voice: String,
    val macFound: String,
    val lookingForMac: String,
    val pairingLink: String,
    val pairingPlaceholder: String,
    val deviceToken: String,
    val tokenPlaceholder: String,
    val pairingFailed: String,
    val connecting: String,
    val pair: String,
    val passwordSignIn: String,
    val sshTunnel: String,
    val nativeFallback: String,
    val setupTitle: String,
    val close: String,
    val capsuleVoice: String,
    val capsuleSetup: String,
    val capsuleExit: String,
    val capsuleNative: String,
    val capsuleHighlight: (GazeHighlightStyle) -> String,
)

@Composable
fun DesktopWebPane(
    controller: SpatialAppController,
    state: SpatialUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var agentSession by remember(state.workspaceMode is WorkspaceMode.Live) { mutableStateOf<SessionKey?>(null) }
    var highlightStyle by remember { mutableStateOf(GazeHighlightStyle.Outline) }
    var hotspots by remember(state.workspaceMode is WorkspaceMode.Live) { mutableStateOf(WebHotspots.None) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MacBackground),
    ) {
        when (state.workspaceMode) {
            WorkspaceMode.Unpaired -> MacConnectionPage(
                controller = controller,
                state = state,
                onScanQr = { QrPairingScanActivity.launch(context) },
                onVoiceOrb = { PicoOsHooks.openVoiceOrbWindow(context) },
            )

            WorkspaceMode.Demo -> DemoWebView(
                controller = controller,
                state = state,
                onAgentSession = { agentSession = it },
                wantsHotspots = { highlightStyle != GazeHighlightStyle.Off },
                onHotspots = { hotspots = it },
                modifier = Modifier.fillMaxSize(),
            )

            is WorkspaceMode.Live -> HubDesktopWebView(
                controller = controller,
                state = state,
                onAgentSession = { agentSession = it },
                wantsHotspots = { highlightStyle != GazeHighlightStyle.Off },
                onHotspots = { hotspots = it },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (state.workspaceMode != WorkspaceMode.Unpaired && !state.settingsOpen) {
            WebGazeHighlights(hotspots = hotspots, style = highlightStyle)
        }

        if (state.workspaceMode != WorkspaceMode.Unpaired) {
            DesktopSpatialCapsule(
                languageTag = state.selectedLanguageTag,
                onVoice = { PicoOsHooks.openVoiceOrbWindow(context) },
                onPopOutAgent = agentSession?.let { open -> { popOutAgent(controller, context, open) } },
                onSetup = controller::openManualPairingSettings,
                highlightStyle = highlightStyle,
                onNextHighlight = { highlightStyle = highlightStyle.next() },
                onExitDemo = controller::exitDemo.takeIf { state.workspaceMode == WorkspaceMode.Demo },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp),
            )
        }

        if (state.settingsOpen) {
            ConnectionSetupOverlay(controller = controller, state = state, onDismiss = controller::closeSettings)
        }
    }
}

/**
 * What only the headset has, beside the unchanged desktop page: voice, the open Agent in a window of its own, and
 * connection setup, which also holds QR pairing and the native view.
 */
@Composable
internal fun DesktopSpatialCapsule(
    languageTag: String,
    onVoice: () -> Unit,
    onPopOutAgent: (() -> Unit)?,
    onSetup: () -> Unit,
    onExitDemo: (() -> Unit)?,
    modifier: Modifier = Modifier,
    highlightStyle: GazeHighlightStyle = GazeHighlightStyle.Off,
    onNextHighlight: (() -> Unit)? = null,
) {
    val palette = LocalSpatialPalette.current
    val strings = rememberMacShellStrings(languageTag)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SpatialTokens.PillRadius))
            .background(palette.floatingGlass)
            .border(1.dp, palette.rimLight, RoundedCornerShape(SpatialTokens.PillRadius))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MacCapsuleAction(label = strings.capsuleVoice, onClick = onVoice)
        if (onPopOutAgent != null) {
            MacCapsuleAction(label = stringResource(R.string.spacepro_popout_window), onClick = onPopOutAgent)
        }
        MacCapsuleAction(label = strings.capsuleSetup, onClick = onSetup)
        if (onNextHighlight != null) {
            MacCapsuleAction(label = strings.capsuleHighlight(highlightStyle), onClick = onNextHighlight)
        }
        if (onExitDemo != null) {
            MacCapsuleAction(label = strings.capsuleExit, onClick = onExitDemo)
        }
    }
}

private fun popOutAgent(controller: SpatialAppController, context: Context, requested: SessionKey) {
    val state = controller.state.value
    val target = DemoWindowTargets.resolveAgentSession(
        state = state,
        requestedMachineId = requested.machineId,
        requestedSessionId = requested.sessionId,
    ) ?: return
    controller.popOutAgentWindow(context, target, expectedHubGen = state.machineTelemetry.hubGeneration)
}

@Composable
private fun MacCapsuleAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        size = ButtonDefaults.Regular,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = LocalSpatialPalette.current.primaryInk,
        ),
        modifier = Modifier.height(44.dp),
    ) {
        Text(text = label, style = TextStyle(fontSize = 13.sp), maxLines = 1)
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun DemoWebView(
    controller: SpatialAppController,
    state: SpatialUiState,
    onAgentSession: (SessionKey?) -> Unit,
    wantsHotspots: () -> Boolean,
    onHotspots: (WebHotspots) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val systemLanguageTag = rememberUpdatedState(configuration.locales.get(0)?.toLanguageTag())
    val initialRoute = remember {
        DemoWebAssetServer.normalizeSpaRoute(state.webShellRoute) ?: "/"
    }
    val url = DemoWebAssetServer.DEMO_ORIGIN + initialRoute
    val pageUrl = remember { mutableStateOf(url) }
    val currentPageUrlState = rememberUpdatedState(pageUrl.value)
    val currentHubUrl by rememberUpdatedState(DemoWebAssetServer.DEMO_ORIGIN)
    val currentController by rememberUpdatedState(controller)
    val reportHotspots by rememberUpdatedState(wantsHotspots)
    val currentOnHotspots by rememberUpdatedState(onHotspots)
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val routeEpoch = state.webShellRouteEpoch

    val bridge = remember {
        SpaceProJsBridge(
            currentPageUrl = { currentPageUrlState.value },
            allowedHubUrl = { currentHubUrl },
            mode = "demo",
            appearance = { currentController.state.value.spatialAppearance.prefKey },
            language = {
                SpatialLocale.resolveEffectiveTag(
                    currentController.state.value.selectedLanguageTag,
                    systemLanguageTag.value,
                )
            },
            actions = object : SpaceProJsBridge.Actions {
                override fun openVoiceOrb() = PicoOsHooks.openVoiceOrbWindow(context)
                override fun openQrPairing() = QrPairingScanActivity.launch(context)
                override fun openConnectionSetup() = currentController.openManualPairingSettings()
                override fun openAgentWindow(machineId: String, sessionId: String) =
                    popOutAgent(currentController, context, SessionKey(machineId, sessionId))
                override fun openRemoteScreen(machineId: String) {
                    val currentState = currentController.state.value
                    val machine = DemoWindowTargets.resolveRemoteMachine(currentState, machineId)
                        ?: currentState.machineById[machineId]
                    machine?.let {
                        currentController.openRemoteScreenWindow(
                            context,
                            machine,
                            expectedHubGen = currentState.machineTelemetry.hubGeneration,
                        )
                    }
                }
                override fun exitDemo() = currentController.exitDemo()
                override fun switchToNativeSpatialUi() = currentController.switchToNativeSpatialUi()
                override fun wantsHotspots() = reportHotspots()
                override fun showHotspots(report: String) = currentOnHotspots(WebHotspots.parse(report))
            },
            demoStateStore = SharedPreferencesDemoStateStore(context.applicationContext),
        )
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            SpatialVisibleWebView(viewContext).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(android.graphics.Color.rgb(247, 247, 249))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                addJavascriptInterface(bridge, "personaSpacePro")
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                        request?.deny()
                    }
                }
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? =
                        DemoWebAssetServer.interceptDemoRequest(viewContext.assets, request)

                    override fun onPageFinished(view: WebView, loadedUrl: String?) {
                        super.onPageFinished(view, loadedUrl)
                        pageUrl.value = loadedUrl ?: url
                        injectNavigationShim(view)
                    }

                    override fun doUpdateVisitedHistory(view: WebView, address: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, address, isReload)
                        onAgentSession(DesktopWebRoute.agentSession(address, DemoWebAssetServer.DEMO_ORIGIN))
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView ->
            webViewRef.value = webView
        },
        onRelease = { webView ->
            webView.removeJavascriptInterface("personaSpacePro")
            webView.stopLoading()
            webView.destroy()
        },
    )

    LaunchedEffect(routeEpoch) {
        if (routeEpoch <= 0L) return@LaunchedEffect
        val encodedRoute = SpaceProJsBridge.javaScriptString(state.webShellRoute)
        webViewRef.value?.evaluateJavascript(
            "window.__personaSpaceProNavigate && window.__personaSpaceProNavigate($encodedRoute)",
            null,
        )
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun HubDesktopWebView(
    controller: SpatialAppController,
    state: SpatialUiState,
    onAgentSession: (SessionKey?) -> Unit,
    wantsHotspots: () -> Boolean,
    onHotspots: (WebHotspots) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val systemLanguageTag = rememberUpdatedState(configuration.locales.get(0)?.toLanguageTag())
    val access = state.hubWebAccess
    if (access == null) {
        LiveWebAccessUnavailableCard(controller = controller, state = state)
        return
    }

    val initialRawTargetUrl = remember(access) {
        SpatialAppController.buildDesktopShellWebUrl(
            access,
            DemoWebAssetServer.normalizeSpaRoute(state.webShellRoute) ?: "/",
        )
    }
    if (initialRawTargetUrl == null) {
        LiveWebAccessUnavailableCard(controller = controller, state = state)
        return
    }

    var reloadNonce by remember { mutableIntStateOf(0) }
    PinnedHubTlsGate(
        hubUrl = access.hubUrl,
        hubFingerprint = access.hubFingerprint,
        systemTrusted = access.systemTrusted,
        reloadNonce = reloadNonce,
        checkingTextRes = persona.spacepro.R.string.spacepro_web_loading,
        modifier = modifier,
    ) { webViewHubUrl, effectivePin ->
        val currentHubUrl by rememberUpdatedState(webViewHubUrl)
        val currentController by rememberUpdatedState(controller)
        val reportHotspots by rememberUpdatedState(wantsHotspots)
        val currentOnHotspots by rememberUpdatedState(onHotspots)
        val initialTargetUrl = remember(initialRawTargetUrl, webViewHubUrl) {
            SpatialAppController.buildDesktopShellWebUrl(
                access.copy(hubUrl = webViewHubUrl),
                DemoWebAssetServer.normalizeSpaRoute(state.webShellRoute) ?: "/",
            )
        }
        if (initialTargetUrl == null) {
            LiveWebAccessUnavailableCard(controller = controller, state = state)
            return@PinnedHubTlsGate
        }
        var handoff by remember(initialTargetUrl, access, reloadNonce, webViewHubUrl) {
            mutableStateOf<WebViewBootstrapHandoff?>(null)
        }
        var failed by remember(initialTargetUrl, access, reloadNonce, webViewHubUrl) { mutableStateOf(false) }
        val pageUrl = remember(initialTargetUrl) { mutableStateOf(initialTargetUrl) }
        val currentPageUrlState = rememberUpdatedState(pageUrl.value)
        val webViewRef = remember { mutableStateOf<WebView?>(null) }

        LaunchedEffect(initialTargetUrl, access, reloadNonce, webViewHubUrl) {
            handoff = null
            failed = false
            val session = controller.prepareWebViewSession(
                access.hubUrl,
                access.bearerToken,
                reloadNonce > 0,
            )
            handoff = session?.let { WebViewBootstrapHandoff.create(webViewHubUrl, initialTargetUrl, it) }
            if (handoff == null) failed = true
        }

        val bridge = remember {
            SpaceProJsBridge(
                currentPageUrl = { currentPageUrlState.value },
                allowedHubUrl = { currentHubUrl },
                mode = "hub",
                appearance = { currentController.state.value.spatialAppearance.prefKey },
                language = {
                    SpatialLocale.resolveEffectiveTag(
                        currentController.state.value.selectedLanguageTag,
                        systemLanguageTag.value,
                    )
                },
                actions = object : SpaceProJsBridge.Actions {
                    override fun openVoiceOrb() = PicoOsHooks.openVoiceOrbWindow(context)
                    override fun openQrPairing() = QrPairingScanActivity.launch(context)
                    override fun openConnectionSetup() = currentController.openManualPairingSettings()
                    override fun openAgentWindow(machineId: String, sessionId: String) =
                        popOutAgent(currentController, context, SessionKey(machineId, sessionId))
                    override fun openRemoteScreen(machineId: String) {
                    val currentState = currentController.state.value
                    val machine = DemoWindowTargets.resolveRemoteMachine(currentState, machineId)
                        ?: currentState.machineById[machineId]
                    machine?.let {
                        currentController.openRemoteScreenWindow(
                            context,
                            it,
                            expectedHubGen = currentState.machineTelemetry.hubGeneration,
                        )
                    }
                    }
                    override fun exitDemo() = currentController.exitDemo()
                    override fun switchToNativeSpatialUi() = currentController.switchToNativeSpatialUi()
                override fun wantsHotspots() = reportHotspots()
                override fun showHotspots(report: String) = currentOnHotspots(WebHotspots.parse(report))
                },
            )
        }

        val activeHandoff = handoff
        if (failed) {
            Box(modifier = modifier.background(MacBackground), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.spacepro_remote_screen_pin_failed),
                    color = MacSecondary,
                    style = TextStyle(fontSize = 15.sp),
                    modifier = Modifier.padding(32.dp),
                )
            }
            return@PinnedHubTlsGate
        }
        if (activeHandoff == null) {
            Box(modifier = modifier.background(MacBackground), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.spacepro_web_loading),
                    color = MacSecondary,
                    style = TextStyle(fontSize = 15.sp),
                    modifier = Modifier.padding(32.dp),
                )
            }
            return@PinnedHubTlsGate
        }

        val loadKey = "${activeHandoff.bootstrapUrl}::$initialTargetUrl::$reloadNonce"
        AndroidView(
            modifier = modifier,
            factory = { viewContext ->
                SpatialVisibleWebView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(android.graphics.Color.rgb(247, 247, 249))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    addJavascriptInterface(bridge, "personaSpacePro")
                    webChromeClient = object : WebChromeClient() {
                        override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                            val req = request ?: return
                            val origin = req.origin?.toString()
                            if (HubScreenPage.isSameHubOrigin(origin, currentHubUrl)) {
                                val allowed = req.resources.filter {
                                    it == android.webkit.PermissionRequest.RESOURCE_AUDIO_CAPTURE ||
                                        it == android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                }.toTypedArray()
                                if (allowed.isNotEmpty()) req.grant(allowed) else req.deny()
                            } else {
                                req.deny()
                            }
                        }

                        override fun onShowFileChooser(
                            webView: WebView,
                            filePathCallback: ValueCallback<Array<Uri>>,
                            fileChooserParams: FileChooserParams,
                        ): Boolean = WebFilePickerActivity.launch(
                            context = context,
                            acceptTypes = fileChooserParams.acceptTypes,
                            multiple = fileChooserParams.mode == FileChooserParams.MODE_OPEN_MULTIPLE,
                            callback = filePathCallback,
                        )
                    }
                    webViewClient = createPinnedHubWebViewClient(
                        allowedHubUrl = webViewHubUrl,
                        hubFingerprint = effectivePin,
                        bootstrap = activeHandoff,
                        onPageFinishedCallback = { view, loadedUrl ->
                            if (isResidualBootstrapPath(loadedUrl, currentHubUrl)) {
                                pageUrl.value = initialTargetUrl
                                view.loadUrl(initialTargetUrl)
                            } else {
                                pageUrl.value = loadedUrl ?: initialTargetUrl
                            }
                            injectNavigationShim(view)
                        },
                        onAddressChanged = { onAgentSession(DesktopWebRoute.agentSession(it, currentHubUrl)) },
                        localAssets = viewContext.assets,
                    )
                    tag = loadKey
                    loadUrl(activeHandoff.bootstrapUrl)
                }
            },
            update = { webView ->
                webViewRef.value = webView
                if (webView.tag != loadKey) {
                    webView.webViewClient = createPinnedHubWebViewClient(
                        allowedHubUrl = webViewHubUrl,
                        hubFingerprint = effectivePin,
                        bootstrap = activeHandoff,
                        onPageFinishedCallback = { view, loadedUrl ->
                            if (isResidualBootstrapPath(loadedUrl, currentHubUrl)) {
                                pageUrl.value = initialTargetUrl
                                view.loadUrl(initialTargetUrl)
                            } else {
                                pageUrl.value = loadedUrl ?: initialTargetUrl
                            }
                            injectNavigationShim(view)
                        },
                        onAddressChanged = { onAgentSession(DesktopWebRoute.agentSession(it, currentHubUrl)) },
                        localAssets = context.assets,
                    )
                    webView.tag = loadKey
                    webView.loadUrl(activeHandoff.bootstrapUrl)
                }
            },
            onRelease = { webView ->
                webView.removeJavascriptInterface("personaSpacePro")
                webView.onPause()
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            },
        )

        LaunchedEffect(state.webShellRouteEpoch) {
            if (state.webShellRouteEpoch <= 0L) return@LaunchedEffect
            val encodedRoute = SpaceProJsBridge.javaScriptString(state.webShellRoute)
            webViewRef.value?.evaluateJavascript(
                "window.__personaSpaceProNavigate && window.__personaSpaceProNavigate($encodedRoute)",
                null,
            )
        }
    }
}

@Composable
private fun LiveWebAccessUnavailableCard(
    controller: SpatialAppController,
    state: SpatialUiState,
) {
    val configuration = LocalConfiguration.current
    val isChinese = SpatialLocale.resolveEffectiveTag(
        state.selectedLanguageTag,
        configuration.locales.get(0)?.toLanguageTag(),
    ) == SpatialLocale.ZH_HANS
    val title = if (isChinese) "已连接真实 Hub，但暂无安全桌面地址" else "Connected to Hub, but no secure desktop route is available"
    val body = if (isChinese) {
        "当前原生连接已建立，但配对地址中没有可用于 WebView 的 HTTPS 或回环 HTTP 路线。请打开连接设置检查配对，或先切回原生空间视图。"
    } else {
        "The native connection is active, but the paired addresses do not include an HTTPS or loopback HTTP route for the WebView. Open connection settings to review pairing, or return to the native spatial UI."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MacBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 48.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MacCard)
                .border(1.dp, MacBorder, RoundedCornerShape(8.dp))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, color = MacInk, style = TextStyle(fontSize = 22.sp))
            Text(body, color = MacSecondary, style = TextStyle(fontSize = 15.sp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MacPrimaryButton(
                    text = if (isChinese) "切换回原生空间视图" else "Use native spatial UI",
                    onClick = controller::switchToNativeSpatialUi,
                )
                MacSecondaryButton(
                    text = if (isChinese) "打开连接设置" else "Open connection settings",
                    onClick = controller::openManualPairingSettings,
                )
            }
        }
    }
}

@Composable
private fun MacConnectionPage(
    controller: SpatialAppController,
    state: SpatialUiState,
    onScanQr: () -> Unit,
    onVoiceOrb: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val strings = rememberMacShellStrings(state.selectedLanguageTag)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MacBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 48.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Persona", color = MacInk, style = TextStyle(fontSize = 34.sp))
            Text(
                strings.subtitle,
                color = MacSecondary,
                style = TextStyle(fontSize = 15.sp),
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MacCard)
                .border(1.dp, MacBorder, RoundedCornerShape(8.dp))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MacPrimaryButton(
                    text = strings.connectMac,
                    onClick = { controller.connectDetectedLocalHub(context) },
                )
                MacSecondaryButton(
                    text = strings.scanQr,
                    onClick = onScanQr,
                )
                MacSecondaryButton(
                    text = strings.demo,
                    onClick = { controller.enterDemo(context) },
                )
                if (onVoiceOrb != null) {
                    MacSecondaryButton(text = strings.voice, onClick = onVoiceOrb)
                }
            }

            if (state.localHubProbe.detected) {
                Text(strings.macFound.format(state.localHubProbe.endpoint), color = MacSecondary, style = TextStyle(fontSize = 14.sp))
            } else if (state.localHubProbe.probing) {
                Text(strings.lookingForMac, color = MacSecondary, style = TextStyle(fontSize = 14.sp))
            }

            Text(strings.pairingLink, color = MacInk, style = TextStyle(fontSize = 14.sp))
            TextField(
                value = state.pairingLinkInput,
                onValueChange = controller::updatePairingLinkInput,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                placeholder = { Text(strings.pairingPlaceholder, style = TextStyle(fontSize = 14.sp)) },
            )
            Text(strings.deviceToken, color = MacSecondary, style = TextStyle(fontSize = 13.sp))
            TextField(
                value = state.pairingTokenInput,
                onValueChange = controller::updatePairingTokenInput,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text(strings.tokenPlaceholder, style = TextStyle(fontSize = 14.sp)) },
            )

            when (val status = state.pairingStatus) {
                is persona.spacepro.state.PairingStatus.Failed -> Text(
                    text = strings.pairingFailed,
                    color = Color(0xFFB42318),
                    style = TextStyle(fontSize = 14.sp),
                )
                is persona.spacepro.state.PairingStatus.Connecting -> Text(
                    strings.connecting,
                    color = MacSecondary,
                    style = TextStyle(fontSize = 14.sp),
                )
                else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MacPrimaryButton(
                    text = strings.pair,
                    onClick = { controller.pairFromInputs(context) },
                )
                val passwordTarget = state.pairingLinkInput.trim().takeIf {
                    persona.spacepro.pairing.SpaceProPasswordLogin.normalizeHttpsHubAddress(it) != null
                }
                if (passwordTarget != null) {
                    MacSecondaryButton(
                        text = strings.passwordSignIn,
                        onClick = { controller.startPasswordLogin(context, passwordTarget) },
                    )
                }
                MacSecondaryButton(
                    text = strings.sshTunnel,
                    onClick = controller::openManualPairingSettings,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    strings.nativeFallback,
                    color = MacSecondary,
                    style = TextStyle(fontSize = 13.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { controller.switchToNativeSpatialUi() }
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun MacPrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        size = ButtonDefaults.Regular,
        colors = ButtonDefaults.buttonColors(
            containerColor = MacInk,
            contentColor = Color.White,
        ),
    ) {
        Text(text, style = TextStyle(fontSize = 14.sp))
    }
}

@Composable
private fun MacSecondaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        size = ButtonDefaults.Regular,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = MacInk,
        ),
    ) {
        Text(text, style = TextStyle(fontSize = 14.sp))
    }
}

private fun injectNavigationShim(view: WebView) {
    val script = """
        (function () {
          try { document.documentElement.setAttribute('data-spacepro-webview', '1'); } catch (e) {}
          if (!document.getElementById('spacepro-spatial-css')) {
            try {
              var link = document.createElement('link');
              link.id = 'spacepro-spatial-css';
              link.rel = 'stylesheet';
              link.href = '/spacepro-spatial.css';
              document.head && document.head.appendChild(link);
            } catch (e) {}
          }
          if (window.__personaSpaceProNavigate) return;
          // Marks the page while a pointer that can hover is in use (hand ray, controller, trackpad), for
          // spacepro-spatial.css. A touch ends it: the :hover it leaves behind is not something pointed at.
          var hoverMark = function (event) {
            var root = document.documentElement;
            var hovers = event.pointerType !== 'touch';
            if (root.hasAttribute('data-spacepro-hover') !== hovers) root.toggleAttribute('data-spacepro-hover', hovers);
          };
          window.addEventListener('pointermove', hoverMark, { capture: true, passive: true });
          window.addEventListener('pointerdown', hoverMark, { capture: true, passive: true });
          // Tells the headset where the sidebar's controls are, so the system can light up the one looked at
          // (WebGazeHighlight.kt). Asked for on a timer: rows come, go and move without any event of their own.
          var bridge = window.personaSpacePro;
          if (bridge && bridge.wantsHotspots) {
            var SIDEBAR = '[data-sidebar-root], [data-sidebar-rail]';
            var CONTROLS = 'button, a[href], summary, [role="button"], [role="menuitem"], [role="option"], [role="tab"]';
            var reported = '', scrolledAt = 0;
            var report = function (value) { if (value !== reported) { reported = value; bridge.showHotspots(value); } };
            var spot = function (el) {
              if (el.disabled || el.getAttribute('aria-disabled') === 'true') return null;
              if (el.checkVisibility && !el.checkVisibility({ checkOpacity: true, checkVisibilityCSS: true })) return null;
              var box = el.getBoundingClientRect();
              var left = Math.max(box.left, 0), top = Math.max(box.top, 0);
              var right = Math.min(box.right, innerWidth), bottom = Math.min(box.bottom, innerHeight);
              var list = el.closest('[data-sidebar-scroller]');
              if (list) {
                var clip = list.getBoundingClientRect();
                left = Math.max(left, clip.left); top = Math.max(top, clip.top);
                right = Math.min(right, clip.right); bottom = Math.min(bottom, clip.bottom);
              }
              if (right - left < 12 || bottom - top < 12) return null;
              // Under a dialog, menu or sticky heading: what is on top there is not this control.
              var seen = document.elementFromPoint((left + right) / 2, (top + bottom) / 2);
              if (!seen || !(el.contains(seen))) return null;
              var radius = Math.min(parseFloat(getComputedStyle(el).borderTopLeftRadius) || 8, (bottom - top) / 2, (right - left) / 2);
              return [left, top, right - left, bottom - top, radius].map(function (n) { return Math.round(n * 10) / 10; });
            };
            var measure = function () {
              var wanted = bridge.wantsHotspots();
              document.documentElement.toggleAttribute('data-spacepro-hotspots', wanted);
              if (!wanted || document.hidden || Date.now() - scrolledAt < 150) return report('');
              var spots = [];
              document.querySelectorAll(SIDEBAR).forEach(function (side) {
                side.querySelectorAll(CONTROLS).forEach(function (el) { var s = spot(el); if (s) spots.push(s); });
              });
              // A small control inside a row goes last, on top of the row.
              spots.sort(function (a, b) { return b[2] * b[3] - a[2] * a[3]; });
              report([innerWidth].concat(spots.slice(0, 200).map(function (s) { return s.join(','); })).join(';'));
            };
            // Boxes cannot keep up with a moving list, so they go while it moves.
            window.addEventListener('scroll', function (event) {
              var at = event.target;
              if (at !== document && !(at.closest && at.closest(SIDEBAR))) return;
              scrolledAt = Date.now(); report('');
            }, { capture: true, passive: true });
            window.addEventListener('pagehide', function () { report(''); });
            window.addEventListener('resize', measure);
            setInterval(measure, 250);
            measure();
          }
          window.__personaSpaceProNavigate = function (route) {
            var target = String(route || '/');
            if (!target.startsWith('/') || target.startsWith('//')) return;
            if (target === location.pathname + location.search + location.hash) return;
            try { history.pushState({}, '', target); } catch (e) {}
            window.dispatchEvent(new PopStateEvent('popstate'));
            window.dispatchEvent(new CustomEvent('persona:navigate', { detail: target }));
          };
        })();
    """.trimIndent()
    view.evaluateJavascript(script, null)
}

@Composable
private fun ConnectionSetupOverlay(
    controller: SpatialAppController,
    state: SpatialUiState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val strings = rememberMacShellStrings(state.selectedLanguageTag)
    val sshTunnel by controller.sshTunnelView.collectAsState(initial = SshTunnelForm())
    val sshActions = remember(controller) {
        SshTunnelActions(
            onOpen = controller::loadSshKey,
            onEdit = { field, value ->
                when (field) {
                    SshField.Host -> controller.editSshTunnel(host = value)
                    SshField.Port -> controller.editSshTunnel(port = value)
                    SshField.User -> controller.editSshTunnel(user = value)
                    SshField.TargetHost -> controller.editSshTunnel(targetHost = value)
                    SshField.TargetPort -> controller.editSshTunnel(targetPort = value)
                }
            },
            onAlways = controller::setSshAlways,
            onTestAndSave = controller::testAndSaveSshTunnel,
            onDismissQuestion = controller::dismissSshQuestion,
            onDelete = controller::deleteSshTunnel,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxSize()
                    .padding(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MacCard)
                    .border(1.dp, MacBorder, RoundedCornerShape(8.dp))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {},
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.setupTitle, color = MacInk, style = TextStyle(fontSize = 18.sp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MacSecondaryButton(
                            text = strings.capsuleNative,
                            onClick = {
                                onDismiss()
                                controller.switchToNativeSpatialUi()
                            },
                        )
                        MacSecondaryButton(text = strings.close, onClick = onDismiss)
                    }
                }
                SettingsPane(
                    state = state,
                    onSelectSection = controller::selectSettingsSection,
                    onUpdateLink = controller::updatePairingLinkInput,
                    onUpdateToken = controller::updatePairingTokenInput,
                    onConnectHub = { controller.pairFromInputs(context) },
                    onConnectDetectedLocalHub = { controller.connectDetectedLocalHub(context) },
                    onRetryLocalProbe = controller::probeLocalMacHub,
                    onStartPasswordLogin = { address -> controller.startPasswordLogin(context, address) },
                    onDisconnectHub = { controller.disconnectHub(context) },
                    onReconnect = controller::reconnectHub,
                    onConfirmPendingPairLink = {
                        controller.confirmPendingPairLink(
                            context,
                            expectedPromptEpoch = state.pendingPairLinkPromptEpoch,
                            expectedDestructiveReset = state.pendingPairLinkResetsRoster,
                        )
                    },
                    onDismissPendingPairLink = controller::dismissPendingPairLink,
                    onScanQr = { QrPairingScanActivity.launch(context) },
                    onExitDemo = controller::exitDemo,
                    onSelectLanguage = { tag -> controller.setLanguageSelection(context, tag) },
                    onSelectAppearance = { appearance -> controller.setSpatialAppearance(context, appearance) },
                    onSelectTypographyScale = { scale -> controller.setSpatialTypographyScale(context, scale) },
                    onLaunchSystemQr = {
                        if (!PicoOsHooks.launchPicoSystemQrCenter(context)) {
                            QrPairingScanActivity.launch(context)
                        }
                    },
                    onOpenVoiceOrb = { PicoOsHooks.openVoiceOrbWindow(context) },
                    sshTunnel = sshTunnel,
                    sshActions = sshActions,
                    deskPresetsActions = null,
                    serverSettingsActions = null,
                    prepareWebViewSession = controller::prepareWebViewSession,
                )
        }
    }
}

private class SharedPreferencesDemoStateStore(
    context: Context,
) : SpaceProJsBridge.DemoStateStore {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun read(): String = preferences.getString(STATE_KEY, "").orEmpty()

    override fun write(json: String) {
        preferences.edit().putString(STATE_KEY, json).commit()
    }

    override fun clear() {
        preferences.edit().remove(STATE_KEY).commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "spacepro_demo_state"
        const val STATE_KEY = "state_v1"
    }
}
