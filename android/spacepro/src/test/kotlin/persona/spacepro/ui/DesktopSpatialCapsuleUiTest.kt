package persona.spacepro.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-w1200dp-h840dp-mdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DesktopSpatialCapsuleUiTest {
    init {
        val app = RuntimeEnvironment.getApplication()
        Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
    }

    @get:Rule val rule = createComposeRule()

    @Test
    fun offersAWindowOnlyWhileAnAgentIsOpenAndLeavesPairingToSetup() {
        val used = mutableListOf<String>()
        var agentOpen by mutableStateOf(false)
        rule.setContent {
            DesktopSpatialCapsule(
                languageTag = "en",
                onVoice = { used += "voice" },
                onPopOutAgent = if (agentOpen) ({ used += "window" }) else null,
                onSetup = { used += "setup" },
                onExitDemo = null,
            )
        }
        rule.onNodeWithText("Voice").assertIsDisplayed().performClick()
        rule.onNodeWithText("Setup").assertIsDisplayed().performClick()
        listOf("Open in new window", "Scan", "Native", "Exit").forEach { rule.onNodeWithText(it).assertDoesNotExist() }

        rule.runOnIdle { agentOpen = true }
        rule.onNodeWithText("Open in new window").assertIsDisplayed().performClick()
        assertEquals(listOf("voice", "setup", "window"), used)
    }
}
