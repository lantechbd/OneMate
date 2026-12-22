package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Areas that handle their own two-finger zoom (graphs, QR preview, picture board). The app-wide zoom leaves them alone. */
internal object AppZoom {
    val regions = HashMap<Any, Rect>()

    /** v0.1.323.1: areas (the Electronics board grid) that keep their own zoom and move even while the whole app is zoomed. */
    val always = HashMap<Any, Rect>()

    /** v0.1.279.8: zoom and move of the whole app as shared state, so a part kept still (the top row) can follow them. */
    val scaleState = mutableStateOf(1f)
    val offXState = mutableStateOf(0f)
    val offYState = mutableStateOf(0f)

    /** v0.1.279.3: the zoom of the whole app now; while it is above 100 % the areas above give up their own zoom. */
    var scale: Float
        get() = scaleState.value
        set(v) { scaleState.value = v }
    val offX: Float get() = offXState.value
    val offY: Float get() = offYState.value

    /** v0.1.279.9: back to 100 % (a page that is opened starts at normal size). */
    fun reset() { scaleState.value = 1f; offXState.value = 0f; offYState.value = 0f }

    /** Top-left corner and width of the zoom host on the screen, in pixels. */
    var hostOrigin: Offset = Offset.Zero
    var hostWidth: Float = 0f

    /** Last place of the top row at 100 % zoom, in pixels; a row that appears while zoomed starts from it. */
    var rowSpot: Offset = Offset.Zero
}

/**
 * v0.1.279.8: keeps a part of the page (the top row with the name, More and the icons) still while the rest is zoomed:
 * it stays on its own place and at its own size. A plain background covers the zoomed page behind it (status bar included).
 */
internal fun Modifier.fixedInZoom(): Modifier = composed {
    var spot by remember { mutableStateOf(AppZoom.rowSpot) }
    this
        .onGloballyPositioned { c ->
            // Only at 100 % is the place on the screen the true place of the row
            if (AppZoom.scale <= 1.01f) {
                val p = c.positionInRoot() - AppZoom.hostOrigin
                AppZoom.rowSpot = p
                if ((p - spot).getDistance() > 0.5f) spot = p
            }
        }
        .graphicsLayer {
            val s = AppZoom.scale
            if (s > 1.01f) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = 1f / s; scaleY = 1f / s
                translationX = -(AppZoom.offX + (s - 1f) * spot.x) / s
                translationY = -(AppZoom.offY + (s - 1f) * spot.y) / s
            }
        }
        .drawBehind {
            if (AppZoom.scale > 1.01f) {
                drawRect(
                    color = GColors.Background,
                    topLeft = Offset(-spot.x, -spot.y),
                    size = androidx.compose.ui.geometry.Size(AppZoom.hostWidth, size.height + spot.y),
                )
            }
        }
}

/**
 * v0.1.325.1: keeps one part (the Electronics board) at its own size while the page is zoomed: it is shrunk back by the page zoom
 * around its own middle, so it stays as big as at 100 % and sits in the middle of its (larger) place on the zoomed page.
 */
internal fun Modifier.unzoomedInZoom(): Modifier = graphicsLayer {
    val s = AppZoom.scale
    if (s > 1.01f) {
        transformOrigin = TransformOrigin.Center
        scaleX = 1f / s
        scaleY = 1f / s
    }
}

/** Marks the part of the screen that has its own pinch gesture so the app-wide zoom does not take it. */
internal fun Modifier.ownsPinch(always: Boolean = false): Modifier = composed {
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { AppZoom.regions.remove(key); AppZoom.always.remove(key) } }
    this.onGloballyPositioned {
        AppZoom.regions[key] = it.boundsInRoot()
        if (always) AppZoom.always[key] = it.boundsInRoot()
    }
}

/**
 * Two-finger pinch zoom (100 % to 300 %) and two-finger drag for everything inside, on every page.
 * One finger is never touched, so scrolling, taps, keypads and text input work as before.
 */
@Composable
internal fun AppZoomHost(content: @Composable () -> Unit) {
    var scale by AppZoom.scaleState
    var offX by AppZoom.offXState
    var offY by AppZoom.offYState
    var origin by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    // v0.1.279.4: a vertical drag first moves the zoomed picture to its edge, then the page content scrolls
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (scale <= 1.01f || available.y == 0f) return Offset.Zero
                val moved = (offY + available.y * scale).coerceIn(box.height * (1f - scale), 0f)
                val used = moved - offY
                offY = moved
                return Offset(0f, used / scale)
            }
        }
    }
    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { box = it; AppZoom.hostWidth = it.width.toFloat() }
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft; AppZoom.hostOrigin = origin }
            // v0.1.279.4: one finger moves the zoomed picture where nothing else used the move (sideways, or a page without scroll)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var moved = 0f
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Final)
                        if (ev.changes.size != 1 || scale <= 1.01f) { moved = 0f; continue }
                        val ch = ev.changes[0]
                        if (!ch.pressed) { moved = 0f; continue }
                        if (ch.changedToDown()) moved = 0f
                        if (ch.isConsumed || !ch.positionChanged()) continue
                        val d = ch.positionChange()
                        moved += d.getDistance()
                        if (moved < viewConfiguration.touchSlop) continue
                        offX = (offX + d.x).coerceIn(this.size.width * (1f - scale), 0f)
                        offY = (offY + d.y).coerceIn(this.size.height * (1f - scale), 0f)
                        ch.consume()
                    }
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    // 0 = waiting for two fingers, 1 = zooming, 2 = the two fingers started inside a page area with its own zoom
                    var mode = 0
                    // Double tap while zoomed goes back to 100 %: the time and place of the last quick tap
                    var downAt = 0L
                    var downPos = Offset.Zero
                    var lastTapAt = -10000L
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val down = ev.changes.count { it.pressed }
                        if (ev.changes.size == 1) {
                            val ch = ev.changes[0]
                            if (ch.changedToDown()) { downAt = ch.uptimeMillis; downPos = ch.position }
                            if (ch.changedToUp() && ch.uptimeMillis - downAt < 250L && (ch.position - downPos).getDistance() < 40f) {
                                if (scale > 1.01f && ch.uptimeMillis - lastTapAt < 300L && !AppZoom.always.values.any { it.contains(ch.position + origin) }) {
                                    scale = 1f; offX = 0f; offY = 0f; lastTapAt = -10000L
                                    ch.consume()
                                } else lastTapAt = ch.uptimeMillis
                            }
                        }
                        if (down >= 2) lastTapAt = -10000L
                        if (down < 2) { mode = 0; continue }
                        if (mode == 0) {
                            val c = ev.calculateCentroid(useCurrent = true) + origin
                            // While the whole app is zoomed, the app zoom works everywhere except the board grid (v0.1.323.1), which always keeps its own zoom
                            mode = if ((scale <= 1.01f && AppZoom.regions.values.any { it.contains(c) }) || AppZoom.always.values.any { it.contains(c) }) 2 else 1
                        }
                        if (mode != 1) continue
                        val z = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        val c = ev.calculateCentroid(useCurrent = false)
                        val next = (scale * z).coerceIn(1f, 10f)
                        val f = next / scale
                        var nx = c.x - (c.x - offX) * f + pan.x
                        var ny = c.y - (c.y - offY) * f + pan.y
                        // The picture may not leave the screen
                        nx = nx.coerceIn(this.size.width * (1f - next), 0f)
                        ny = ny.coerceIn(this.size.height * (1f - next), 0f)
                        if (next <= 1.001f) { nx = 0f; ny = 0f }
                        scale = next; offX = nx; offY = ny
                        ev.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            },
    ) {
        Box(
            Modifier.fillMaxSize().nestedScroll(connection).graphicsLayer {
                scaleX = scale; scaleY = scale
                translationX = offX; translationY = offY
                transformOrigin = TransformOrigin(0f, 0f)
            },
        ) { content() }
        if (scale > 1.01f) {
            Box(
                // v0.1.392 (sample E119): soft blue with a blue word and a light soft shadow in the light look
                Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 96.dp)
                    .then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(50)) else Modifier)
                    .background(AccentFill, RoundedCornerShape(50))
                    .clickable { scale = 1f; offX = 0f; offY = 0f }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                BasicText(
                    (scale * 100f).toInt().toString() + "% ↺",
                    style = TextStyle(color = AccentInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
                )
            }
        }
    }
}
