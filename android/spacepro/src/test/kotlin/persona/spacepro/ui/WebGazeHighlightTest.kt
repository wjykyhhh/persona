package persona.spacepro.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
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
class WebGazeHighlightTest {
    init {
        val app = RuntimeEnvironment.getApplication()
        Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
    }

    @get:Rule val rule = createComposeRule()

    @Test
    fun readsAReportAndIgnoresAMalformedOne() {
        assertEquals(
            WebHotspots(1280f, listOf(WebHotspot(10f, 20.5f, 200f, 44f, 8f), WebHotspot(180f, 24f, 28f, 28f, 14f))),
            WebHotspots.parse("1280;10,20.5,200,44,8;180,24,28,28,14"),
        )
        assertEquals(WebHotspots(1280f, emptyList()), WebHotspots.parse("1280"))
        listOf(null, "", "0;1,1,1,1,1", "x", "1280;1,2,3", "1280;1,2,-3,4,0", "1280;NaN,2,3,4,0", "1280;1,2,3,1e30,0", "1280;" + "1,1,1,1,1;".repeat(300))
            .forEach { assertEquals(it, WebHotspots.None, WebHotspots.parse(it)) }
    }

    @Test
    fun boxesSitOnTheirControlsAndLetAPinchThrough() {
        var pinches = 0
        var style by mutableStateOf(GazeHighlightStyle.Outline)
        rule.setContent {
            Box(Modifier.size(600.dp, 400.dp)) {
                Box(Modifier.fillMaxSize().testTag("page").clickable { pinches++ })
                WebGazeHighlights(WebHotspots(1200f, listOf(WebHotspot(20f, 100f, 400f, 88f, 16f))), style)
            }
        }
        GazeHighlightStyle.entries.forEachIndexed { index, each ->
            rule.runOnIdle { style = each }
            val box = rule.onNodeWithTag("web-hotspot-0")
            if (each == GazeHighlightStyle.Off) {
                box.assertDoesNotExist()
            } else {
                box.assertLeftPositionInRootIsEqualTo(10.dp).assertTopPositionInRootIsEqualTo(50.dp)
                    .assertWidthIsEqualTo(200.dp).assertHeightIsEqualTo(44.dp)
            }
            rule.onRoot().performTouchInput { click(Offset(100f, 70f)) }
            rule.runOnIdle { assertEquals("$each", index + 1, pinches) }
        }
    }

    @Test
    fun theToolbarStepsThroughEveryStyle() {
        val seen = generateSequence(GazeHighlightStyle.Outline) { it.next() }.take(GazeHighlightStyle.entries.size + 1).toList()
        assertEquals(GazeHighlightStyle.entries + GazeHighlightStyle.Outline, seen)
    }
}
