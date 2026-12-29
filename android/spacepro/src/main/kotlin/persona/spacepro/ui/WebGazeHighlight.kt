package persona.spacepro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * Experiment: PICO OS tells no app what the eyes rest on, so a web page cannot light up under them. It does light up a
 * native view that asks for its hover effect. The page reports where its sidebar controls are, and the headset draws an
 * empty native box over each one for the system to light up. The boxes handle no input, so a pinch still reaches the page.
 */
internal data class WebHotspot(val left: Float, val top: Float, val width: Float, val height: Float, val radius: Float)

/** [items] in the page's CSS pixels, in drawing order, on a page [viewportWidth] of them wide. */
internal data class WebHotspots(val viewportWidth: Float, val items: List<WebHotspot>) {
    companion object {
        val None = WebHotspots(0f, emptyList())
        private const val MAX_ITEMS = 200
        private const val MAX_COORDINATE = 20_000f

        /** Reads `<viewport width>;<left>,<top>,<width>,<height>,<radius>;…`. Anything malformed lights nothing up. */
        fun parse(report: String?): WebHotspots {
            val parts = report.orEmpty().split(';')
            val viewport = number(parts.first())?.takeIf { it > 0f } ?: return None
            if (parts.size - 1 > MAX_ITEMS) return None
            val items = parts.drop(1).map { part ->
                val n = part.split(',').map { number(it) ?: return None }
                if (n.size != 5 || n[2] <= 0f || n[3] <= 0f || n[4] < 0f) return None
                WebHotspot(n[0], n[1], n[2], n[3], n[4])
            }
            return WebHotspots(viewport, items)
        }

        private fun number(text: String): Float? =
            text.toFloatOrNull()?.takeIf { it.isFinite() && it in -MAX_COORDINATE..MAX_COORDINATE }
    }
}

/** The ways to light a control up that are worth comparing on a headset, in the order the toolbar steps through them. */
internal enum class GazeHighlightStyle {
    /** An outline the system fades in. */
    Outline,

    /** The system's own highlight over a box with a barely visible fill. */
    Tinted,

    /** The system's own highlight over a box with nothing drawn in it. */
    Clear,

    /** Always drawn, to see whether the boxes sit on their controls. */
    Framed,

    /** No boxes: the page's own outline, for a hand ray, controller or mouse only. */
    Off;

    fun next(): GazeHighlightStyle = entries[(ordinal + 1) % entries.size]
}

@Composable
internal fun WebGazeHighlights(hotspots: WebHotspots, style: GazeHighlightStyle, modifier: Modifier = Modifier) {
    if (style == GazeHighlightStyle.Off || hotspots.items.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val scale = maxWidth.value / hotspots.viewportWidth
        val accent = LocalSpatialPalette.current.accent
        hotspots.items.forEachIndexed { index, spot ->
            key(index) {
                Box(
                    Modifier
                        .offset(x = (spot.left * scale).dp, y = (spot.top * scale).dp)
                        .size(width = (spot.width * scale).dp, height = (spot.height * scale).dp)
                        .testTag("web-hotspot-$index")
                        .highlight(style, RoundedCornerShape((spot.radius * scale).dp), accent),
                )
            }
        }
    }
}

private fun Modifier.highlight(style: GazeHighlightStyle, shape: RoundedCornerShape, accent: Color): Modifier = when (style) {
    // Never fully transparent while idle: a layer at zero opacity may be skipped, and then nothing would be looked at.
    GazeHighlightStyle.Outline -> spatialHoverEffect { hover -> alpha(if (hover.isActive) 1f else IDLE_ALPHA) }
        .border(2.dp, accent, shape)
        .background(accent.copy(alpha = 0.12f), shape)
    GazeHighlightStyle.Tinted -> clip(shape).background(accent.copy(alpha = IDLE_ALPHA)).spatialHoverEffect()
    GazeHighlightStyle.Clear -> clip(shape).spatialHoverEffect()
    GazeHighlightStyle.Framed -> border(2.dp, accent, shape)
    GazeHighlightStyle.Off -> this
}

private const val IDLE_ALPHA = 0.02f
