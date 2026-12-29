package persona.spacepro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import persona.core.contracts.SessionKey

class DesktopWebRouteTest {
    private val hub = "https://hub.example.test:8443"

    @Test
    fun readsTheAgentFromItsOwnPageAndFromItsTab() {
        assertEquals(SessionKey("studio", "abc-1"), DesktopWebRoute.agentSession("$hub/s/studio/abc-1", hub))
        assertEquals(SessionKey("studio", "abc-1"), DesktopWebRoute.agentSession("$hub/s/studio/abc-1?view=term#x", hub))
        assertEquals(SessionKey("studio", "abc-1"), DesktopWebRoute.agentSession("$hub/t/studio/work/2/abc-1", hub))
    }

    @Test
    fun decodesIdsAndKeepsAPlusSign() {
        assertEquals(
            SessionKey("my mac", "a/b+c"),
            DesktopWebRoute.agentSession("$hub/s/my%20mac/a%2Fb+c", hub),
        )
    }

    @Test
    fun readsBelowAHubServedUnderAPath() {
        assertEquals(SessionKey("m", "s"), DesktopWebRoute.agentSession("$hub/persona/s/m/s", "$hub/persona/"))
        assertNull(DesktopWebRoute.agentSession("$hub/s/m/s", "$hub/persona/"))
    }

    @Test
    fun offersNothingOnOtherPagesOrOrigins() {
        listOf("$hub/", "$hub/persona/s", "$hub/agents", "$hub/s/studio", "$hub/t/studio/work/2").forEach { page ->
            assertNull(page, DesktopWebRoute.agentSession(page, hub))
        }
        assertNull(DesktopWebRoute.agentSession("https://evil.example.test/s/studio/abc", hub))
        assertNull(DesktopWebRoute.agentSession("$hub/s/%zz/abc", hub))
        assertNull(DesktopWebRoute.agentSession(null, hub))
        assertNull(DesktopWebRoute.agentSession("$hub/s/studio/abc", null))
    }
}
