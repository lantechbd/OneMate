package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Zoom state of one wide page (periodic table, spreadsheet grid, plots). The page scrolls with its own scrollbars;
 * [scale] only makes the content bigger or smaller. [hand] switches the page to "move only" (taps on the content are
 * ignored, so a drag never opens something by mistake). [locked] freezes the zoom (pinch and the buttons do nothing).
 */
@Stable
class ZoomState(val min: Float = 0.5f, val max: Float = 4f, private val handDefault: Boolean = true) {
    var scale by mutableFloatStateOf(1f)
        private set
    // The hand tool starts selected: one finger moves the picture; two fingers zoom
    var hand by mutableStateOf(handDefault)
    var locked by mutableStateOf(false)

    fun zoomBy(factor: Float) {
        if (!locked) scale = (scale * factor).coerceIn(min, max)
    }

    fun step(up: Boolean) = zoomBy(if (up) 1.25f else 0.8f)

    /** Everything back to how the page was when it opened. */
    fun reset() {
        scale = 1f
        hand = handDefault
        locked = false
    }

    val changed: Boolean get() = scale != 1f || hand != handDefault || locked
}

@Composable
fun rememberZoomState(): ZoomState = remember { ZoomState() }

/**
 * Two-finger pinch changes the zoom. One finger is never taken (so scrolling and taps of the content keep working);
 * only while two fingers are down the touches are consumed.
 */
fun Modifier.pinchZoom(state: ZoomState): Modifier = this.ownsPinch().pointerInput(state) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.count { it.pressed }
            // v0.1.279.3: while the whole app is zoomed, the board does not zoom or take the two fingers
            if (down >= 2 && AppZoom.scale <= 1.01f) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) state.zoomBy(zoom)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Makes the content [scale] times bigger (or smaller) and reports the scaled size to its parent, so the parent's
 * scrollbars follow the zoom. The content is measured at its natural size, so it must sit in a scrolling parent
 * (or have room to grow).
 */
fun Modifier.zoomScale(scale: Float): Modifier = this.layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    val w = (placeable.width * scale).roundToInt().coerceAtLeast(1)
    val h = (placeable.height * scale).roundToInt().coerceAtLeast(1)
    layout(w, h) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/**
 * Small floating toolbar of a zoomable page. Folded it is one magnifier button; opened it shows the hand tool,
 * zoom out, the zoom in percent, zoom in, the lock and the reset button (back to how the page opened).
 */
@Composable
fun ZoomBar(state: ZoomState, modifier: Modifier = Modifier) {
    // The toolbar is always open: the hand tool, zoom out / in, lock and Default are visible at once
    val open = true
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.height(28.dp).clip(shape).background(GColors.Surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (open) {
            ZoomBtn(Icons.Hand, on = state.hand) { state.hand = !state.hand }
            ZoomBtn(listOf("M6 12h12"), on = false) { state.step(false) }
            Box(Modifier.width(36.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                BasicText("${(state.scale * 100).roundToInt()}%", maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
            ZoomBtn(listOf("M12 6v12M6 12h12"), on = false) { state.step(true) }
            ZoomBtn(if (state.locked) Icons.Lock else Icons.LockOpen, on = state.locked) { state.locked = !state.locked }
            // Default: zoom, position and switches go back to how the page was at the start
            ZoomBtn(listOf("M4 12a8 8 0 1 0 3-6.2M4 4v4h4"), on = false) { state.reset() }
        }
    }
}

@Composable
private fun ZoomBtn(icon: List<String>, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(28.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(if (on) GColors.Amber.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent), contentAlignment = Alignment.Center) {
            SvgIcon(icon, 15.dp, if (on) GColors.Amber else GColors.TextPrimary, 2f)
        }
    }
}
