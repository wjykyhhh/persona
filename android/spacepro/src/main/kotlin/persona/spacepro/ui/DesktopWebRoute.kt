package persona.spacepro.ui

import persona.core.contracts.SessionKey
import persona.spacepro.remote.HubScreenPage
import java.net.URI
import java.net.URLDecoder

/** Reads the desktop web page's address, so the native capsule can offer what fits the page without a web change. */
internal object DesktopWebRoute {
    /**
     * The Agent session [pageUrl] shows, or null on any other page. The web app addresses one as `/s/<machine>/<session>`
     * or, inside a terminal tab, `/t/<machine>/<space>/<slot>/<session>` (`web/src/lib/router.ts`), below the hub's own
     * path when it is served under one.
     */
    fun agentSession(pageUrl: String?, hubUrl: String?): SessionKey? {
        if (pageUrl == null || hubUrl == null || !HubScreenPage.isSameHubOrigin(pageUrl, hubUrl)) return null
        val base = segments(hubUrl) ?: return null
        val page = segments(pageUrl) ?: return null
        if (page.size < base.size || page.subList(0, base.size) != base) return null
        val route = page.drop(base.size)
        val (machine, session) = when {
            route.size >= 3 && route[0] == "s" -> route[1] to route[2]
            route.size >= 5 && route[0] == "t" -> route[1] to route[4]
            else -> return null
        }
        return SessionKey(machine, session)
    }

    private fun segments(url: String): List<String>? = runCatching {
        URI(url.trim()).rawPath.orEmpty()
            .split('/')
            .filter(String::isNotEmpty)
            .map { URLDecoder.decode(it.replace("+", "%2B"), Charsets.UTF_8.name()) }
    }.getOrNull()
}
