package com.lantechbd.onemate.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * v0.1.258: the floating / hiding header of v0.1.255-257 is gone. The OneMate menu row and the tool header row (title line)
 * always stay on top; everything under them (tool chips, inputs, results, steps) moves up as one normal page.
 * Only the height of the OneMate menu row is kept here (the page export picture includes that row).
 */
internal object ToolChrome {
    /** Height in pixels of the OneMate menu row (measured by CalcScreen). */
    var topPx by mutableStateOf(0)
}

/**
 * v0.1.258: one page under the fixed rows. The block above the scrolling body (chips, tabs, input boxes) is moved up first,
 * then the body scrolls, so the two feel like one page. The body gets the room that the block leaves.
 */
internal class PageCollapse {
    /** Pixels the leading block has moved up. */
    var offset by mutableFloatStateOf(0f)
    /** Window positions (pixels) of the page root, the collapsing block and the scrolling body. */
    var rootTop by mutableFloatStateOf(0f)
    var contentTop by mutableFloatStateOf(0f)
    var bodyTop by mutableFloatStateOf(0f)
    var bodyHeight by mutableFloatStateOf(0f)
    /** The scroll state of the body that is on screen now. */
    var scroll by mutableStateOf<ScrollState?>(null)
    /** The offset that was in force when the body was last measured. */
    private var measuredOffset = 0f

    /** The most the leading block can move: its own height (the body top inside the block). */
    val limit: Float get() = Math.max(0f, bodyTop - contentTop)

    fun reset() { offset = 0f }

    fun bodyPlaced(st: ScrollState, top: Float, height: Float) {
        if (scroll !== st) { scroll = st; offset = 0f }
        bodyTop = top
        bodyHeight = height
        measuredOffset = offset
    }

    val nested = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            val sc = scroll ?: return Offset.Zero
            if (dy >= 0f) return Offset.Zero
            // The body range that is left, as the last measure saw it, less what was moved since
            val left = sc.maxValue.toFloat() - (offset - measuredOffset)
            val room = Math.min(limit - offset, left)
            if (room <= 0f) return Offset.Zero
            val take = Math.min(-dy, room)
            offset += take
            return Offset(0f, -take)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy <= 0f || offset <= 0f) return Offset.Zero
            val give = Math.min(dy, offset)
            offset -= give
            return Offset(0f, give)
        }
    }
}

/** The block is as tall as its room plus the offset, and sits that much higher; what leaves the top is cut off. */
internal fun Modifier.collapseHost(c: PageCollapse): Modifier = this.drawWithContent {
    // v0.1.457: only what leaves the top or the foot is cut off; the sheet of a keypad is 16 dp wider than the page on both sides
    val side = 16.dp.toPx()
    clipRect(left = -side, top = 0f, right = size.width + side, bottom = size.height) { this@drawWithContent.drawContent() }
}.layout { measurable, cons ->
    val extra = Math.max(0, c.offset.toInt())
    val h = cons.maxHeight
    val p = measurable.measure(Constraints(cons.minWidth, cons.maxWidth, h + extra, h + extra))
    layout(p.width, h) { p.placeRelative(0, -extra) }
}

/**
 * v0.1.258: a thin scrollbar over the right edge of the page, drawn on top so it never narrows the text on its left.
 * It covers the body area only (below the fixed rows), shows the position in the whole page, and can be dragged.
 * After scrolling down a round button brings the page back to its top. Put it as the last child of the page root (no padding).
 */
@Composable
internal fun PageScrollBar(c: PageCollapse) {
    val state = c.scroll ?: return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    val max = state.maxValue
    if (max <= 0 || max == Int.MAX_VALUE) return
    val offset = c.offset
    // The track is the body area as it is when nothing has moved up
    val trackPx = c.bodyHeight - offset
    if (trackPx < 80f) return
    val range = max + offset
    val pos = (state.value + offset).coerceIn(0f, range)
    val minThumbPx = with(density) { 40.dp.toPx() }
    val thumbPx = (trackPx * trackPx / (trackPx + range)).coerceIn(minThumbPx, trackPx)
    val free = Math.max(1f, trackPx - thumbPx)
    val thumbTop = free * (pos / range)
    val trackTopLocal = c.bodyTop + offset - c.rootTop
    val widthPx = with(density) { 24.dp.toPx() }
    val trackDp = with(density) { trackPx.toDp() }
    Box(
        Modifier.fillMaxWidth().height(trackDp)
            .offset { IntOffset(0, trackTopLocal.toInt()) },
    ) {
        // The thumb: thin at rest, wide and amber while it is held
        Box(
            Modifier.align(Alignment.TopEnd).offset { IntOffset(0, thumbTop.toInt()) }
                .width(if (dragging) 20.dp else 8.dp).height(with(density) { thumbPx.toDp() })
                .clip(RoundedCornerShape(10.dp))
                .background(if (dragging) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.55f)),
        )
        // The touch area is wider than the thumb but only as tall as the thumb, so the text beside the track stays tappable
        Box(
            Modifier.align(Alignment.TopEnd).offset { IntOffset(0, thumbTop.toInt()) }
                .width(with(density) { widthPx.toDp() }).height(with(density) { thumbPx.toDp() })
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, dy ->
                        change.consume()
                        val sc = c.scroll ?: return@detectVerticalDragGestures
                        val tr = c.bodyHeight - c.offset
                        val rg = sc.maxValue + c.offset
                        if (tr <= 0f || rg <= 0f) return@detectVerticalDragGestures
                        // The same drag in page pixels; the block above moves first, then the body
                        val th = (tr * tr / (tr + rg)).coerceIn(minThumbPx, tr)
                        val target = (sc.value + c.offset + dy * rg / Math.max(1f, tr - th)).coerceIn(0f, rg)
                        val cap = Math.min(c.limit, rg)
                        val off = Math.min(target, cap)
                        c.offset = off
                        scope.launch { sc.scrollTo((target - off).toInt()) }
                    }
                },
        )
        // Hidden at the very end of the page so it never sits on the last row of buttons; at the right edge otherwise
        if (pos > trackPx * 1.5f && state.maxValue - state.value > 48) {
            Box(
                // v0.1.388 (sample E110): in the light look soft blue with a blue arrow (the Next key colours)
                Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 14.dp).size(40.dp)
                    .then(if (WhiteLook.on) Modifier.whiteSoft(CircleShape) else Modifier).clip(CircleShape)
                    .background(if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber)
                    .clickable {
                        scope.launch {
                            state.animateScrollTo(0)
                            animate(c.offset, 0f) { v, _ -> c.offset = v }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { SvgIcon(Icons.ChevronUp, 22.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink, 2.4f) }
        }
    }
}
