package persona.spacepro.ui

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import persona.spacepro.hooks.PicoOsHooks
import persona.spacepro.remote.DemoWebAssetServer
import persona.spacepro.remote.HubScreenPage

/**
 * Native bridge exposed to the full-size Mac desktop web shell as `window.personaSpacePro`.
 *
 * Every call is origin checked against the virtual Demo origin or the currently paired Hub origin. The methods
 * annotated with [JavascriptInterface] run on WebView's binder thread, so all native actions are posted to the main
 * thread. Pure origin/route helpers live in [Companion] for JVM tests.
 */
class SpaceProJsBridge(
    private val currentPageUrl: () -> String?,
    private val allowedHubUrl: () -> String?,
    private val mode: String,
    private val appearance: () -> String,
    private val language: () -> String,
    private val actions: Actions,
    private val postToMain: ((() -> Unit) -> Unit)? = null,
    private val demoStateStore: DemoStateStore? = null,
) {
    /** Synchronous, committed persistence used only by the Demo WebView. */
    interface DemoStateStore {
        fun read(): String
        fun write(json: String)
        fun clear()
    }

    interface Actions {
        fun openVoiceOrb()
        fun openQrPairing()
        fun openConnectionSetup()
        fun openAgentWindow(machineId: String, sessionId: String)
        fun openRemoteScreen(machineId: String)
        fun exitDemo()
        fun switchToNativeSpatialUi()

        /** Whether the page should report its hotspots now. Called on WebView's binder thread. */
        fun wantsHotspots(): Boolean = false
        fun showHotspots(report: String) = Unit
    }

    private val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }

    @JavascriptInterface
    fun openVoiceOrb() = guarded { actions.openVoiceOrb() }

    @JavascriptInterface
    fun openQrPairing() = guarded { actions.openQrPairing() }

    @JavascriptInterface
    fun openConnectionSetup() = guarded { actions.openConnectionSetup() }

    @JavascriptInterface
    fun openAgentWindow(machineId: String?, sessionId: String?) {
        val machine = machineId?.trim().orEmpty()
        val session = sessionId?.trim().orEmpty()
        if (mode != "demo" && (machine.isEmpty() || session.isEmpty())) return
        guarded { actions.openAgentWindow(machine, session) }
    }

    @JavascriptInterface
    fun openRemoteScreen(machineId: String?) {
        val machine = machineId?.trim().orEmpty()
        if (mode != "demo" && machine.isEmpty()) return
        guarded { actions.openRemoteScreen(machine) }
    }

    @JavascriptInterface
    fun exitDemo() {
        if (mode != "demo") return
        guarded { actions.exitDemo() }
    }

    @JavascriptInterface
    fun switchToNativeSpatialUi() = guarded { actions.switchToNativeSpatialUi() }

    @JavascriptInterface
    fun wantsHotspots(): Boolean =
        isAllowedPageUrl(currentPageUrl(), allowedHubUrl(), mode) && actions.wantsHotspots()

    /** Where the page's sidebar controls are, for [WebHotspots.parse]. */
    @JavascriptInterface
    fun showHotspots(report: String?) {
        val value = report?.takeIf { it.length <= MAX_HOTSPOT_REPORT_CHARS } ?: return
        guarded { actions.showHotspots(value) }
    }

    @JavascriptInterface
    fun readDemoState(): String {
        if (!canAccessDemoState()) return ""
        return runCatching { demoStateStore?.read() ?: "" }.getOrDefault("")
    }

    @JavascriptInterface
    fun writeDemoState(json: String?): Boolean {
        if (!canAccessDemoState()) return false
        val value = json ?: return false
        if (value.length > MAX_DEMO_STATE_BYTES) return false
        return runCatching {
            val store = demoStateStore ?: return@runCatching false
            if (value.isEmpty()) store.clear() else store.write(value)
            true
        }.getOrDefault(false)
    }

    @JavascriptInterface
    fun clearDemoState(): Boolean {
        if (!canAccessDemoState()) return false
        return runCatching {
            val store = demoStateStore ?: return@runCatching false
            store.clear()
            true
        }.getOrDefault(false)
    }

    private fun canAccessDemoState(): Boolean =
        mode == "demo" && DemoWebAssetServer.isDemoOrigin(currentPageUrl())

    @JavascriptInterface
    fun getPlatformInfo(): String {
        if (!isAllowedPageUrl(currentPageUrl(), allowedHubUrl(), mode)) return ""
        return buildPlatformInfoJson(mode, appearance(), language())
    }

    private inline fun guarded(crossinline action: () -> Unit) {
        if (!isAllowedPageUrl(currentPageUrl(), allowedHubUrl(), mode)) return
        val posted: () -> Unit = {
            if (isAllowedPageUrl(currentPageUrl(), allowedHubUrl(), mode)) {
                try {
                    action()
                } catch (_: Throwable) {
                    // JS bridge callbacks must never crash the WebView host.
                }
            }
        }
        if (postToMain != null) postToMain(posted) else mainHandler.post(posted)
    }

    companion object {
        const val DEMO_ORIGIN = "https://demo.persona.local"
        private const val MAX_DEMO_STATE_BYTES = 2 * 1024 * 1024
        private const val MAX_HOTSPOT_REPORT_CHARS = 16 * 1024

        fun isAllowedPageUrl(url: String?, allowedHubUrl: String?): Boolean {
            if (allowedHubUrl.isNullOrBlank()) return false
            if (DemoWebAssetServer.isDemoOrigin(url)) return true
            return HubScreenPage.isSameHubOrigin(url, allowedHubUrl)
        }

        fun isAllowedPageUrl(url: String?, allowedHubUrl: String?, mode: String): Boolean {
            return if (mode == "demo") {
                DemoWebAssetServer.isDemoOrigin(url)
            } else {
                !allowedHubUrl.isNullOrBlank() && HubScreenPage.isSameHubOrigin(url, allowedHubUrl)
            }
        }

        fun routeForIntent(command: PicoOsHooks.ResolvedIntentCommand): String? = when (command) {
            is PicoOsHooks.ResolvedIntentCommand.OpenAssistant -> "/"
            is PicoOsHooks.ResolvedIntentCommand.OpenAgents -> "/agents"
            is PicoOsHooks.ResolvedIntentCommand.ReviewNeedsYou -> "/todos"
            is PicoOsHooks.ResolvedIntentCommand.EnterDemo -> "/"
            else -> null
        }

        fun normalizeRoute(route: String?): String? = DemoWebAssetServer.normalizeSpaRoute(route)

        fun javaScriptString(value: String): String = buildString {
            append('\'')
            value.forEach { char ->
                when {
                    char == '\\' -> append("\\\\")
                    char == '\'' -> append("\\'")
                    char == '\n' -> append("\\n")
                    char == '\r' -> append("\\r")
                    char == '\t' -> append("\\t")
                    char == '\u2028' -> append("\\u2028")
                    char == '\u2029' -> append("\\u2029")
                    char == '<' -> append("\\u003c")
                    char == '>' -> append("\\u003e")
                    char == '&' -> append("\\u0026")
                    char.code < 0x20 -> append("\\u%04x".format(char.code))
                    else -> append(char)
                }
            }
            append('\'')
        }

        fun buildPlatformInfoJson(mode: String, appearance: String, language: String): String {
            val safeMode = mode.takeIf { it == "demo" || it == "hub" } ?: "hub"
            val safeAppearance = appearance.takeIf { it == "light" || it == "dark" || it == "system" } ?: "system"
            return """{"platform":"pico-space-pro","mode":"$safeMode","appearance":"$safeAppearance","language":${jsonString(language)}}"""
        }

        private fun jsonString(value: String): String = buildString {
            append('"')
            value.forEach { char ->
                when {
                    char == '\\' -> append("\\\\")
                    char == '"' -> append("\\\"")
                    char == '\n' -> append("\\n")
                    char == '\r' -> append("\\r")
                    char == '\t' -> append("\\t")
                    char == '\u2028' -> append("\\u2028")
                    char == '\u2029' -> append("\\u2029")
                    char == '<' -> append("\\u003c")
                    char == '>' -> append("\\u003e")
                    char == '&' -> append("\\u0026")
                    char.code < 0x20 -> append("\\u%04x".format(char.code))
                    else -> append(char)
                }
            }
            append('"')
        }

    }
}
