package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.FlipMath
import com.lantechbd.onemate.engine.PageTurn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

/**
 * The change between the Basic and the Scientific keypad. When a sideways move starts on the number keys, a picture of the
 * screen is taken, the other keypad is put underneath, and the old picture is moved away with the finger: as a turning page
 * (the standard) or with one of the animations of [FlipMath] chosen in Settings. Some of those also need a picture of the
 * new keypad, which is taken from the drawing of the calculator itself (see [flipRecorder]).
 */
internal object FlipUi {
    /** v0.1.294: opens one of the two full pages of the ring ("elechome", "elcnboard"); set by the calculator screen. */
    var openPage: ((String) -> Unit)? = null
    /** The finger that went down on the number keys. */
    var zoneDown: PointerId? = null
    /** Where the keypad shown now is, in window pixels. */
    var page by mutableStateOf<Rect?>(null)
    /** v0.1.279.4: where the number keys (the place a swipe starts) are now, in window pixels; only this part turns. */
    var zone: Rect? = null
    /** v0.1.279.6: the whole Basic / Convert keypad (small keys and number keys); every turn has exactly this place. */
    var basicPage: Rect? = null
    /** The drag zone of the keypad that was shown when the turn started. */
    var oldZone = Rect.Zero
        private set
    /** The picture of the old screen while a page is turning. */
    var shot by mutableStateOf<Bitmap?>(null)
        private set
    /** The place the old keypad had. */
    var oldPage = Rect.Zero
        private set
    var progress by mutableStateOf(0f)
        private set
    var forward = true
        private set
    var busy = false
        private set
    /** The animation of this change, fixed when it starts. */
    var style by mutableStateOf(FlipMath.PAGE)
        private set
    /** The picture of the new keypad, for the animations that draw it. */
    var newShot by mutableStateOf<Bitmap?>(null)
        private set
    /** True while the drawing of the calculator is being kept for [newShot]. */
    var recording by mutableStateOf(false)
        private set
    var layer: GraphicsLayer? = null
    var layerOrigin = Offset.Zero
    /** Where the finger is, in window pixels from the top. */
    var fingerY by mutableStateOf(0f)
    private var wanted = 0f
    private var lifted: Float? = null
    private var turn = 0
    /** True for a turn that was started by a tap: it runs to the end by itself. */
    private var auto = false

    /** v0.1.279.1: which change this turn makes: 0 Basic/Scientific/Convert<->Scientific, 1 Basic to Convert, 2 Convert to Basic. */
    private var route = 0

    /** v0.1.230: turns the page to the other keypad without a finger, with the same animation as a swipe. */
    fun turnNow(context: Context, scope: CoroutineScope, route: Int = 0, forward: Boolean = true) {
        if (busy) return
        page?.let { fingerY = (it.top + it.bottom) / 2f }
        auto = true
        begin(context, forward, scope, route)
    }

    /** Puts the other keypad under the picture (or, with [undo], brings the old one back). Basic and Convert change at once. */
    private fun switchKeypad(context: Context, undo: Boolean = false) {
        when (route) {
            1, 2 -> {
                val toConvert = (route == 1) != undo
                ConvUi.snap = true
                ConvUi.active = toConvert
                if (toConvert) ConvUi.convertAsks += 1 else ConvUi.basicAsks += 1
            }
            else -> UiSettings.setSci(context, !UiSettings.sci)
        }
    }

    fun begin(context: Context, goForward: Boolean, scope: CoroutineScope, route: Int = 0) {
        this.route = route
        busy = true
        turn += 1
        val mine = turn
        forward = goForward
        wanted = 0f
        lifted = null
        progress = 0f
        style = UiSettings.flipStyle
        newShot = null
        recording = false
        val old = page
        val window = (context as? Activity)?.window
        val view = window?.decorView
        if (window == null || view == null || old == null || view.width <= 0 || view.height <= 0) {
            switchKeypad(context)
            busy = false
            auto = false
            return
        }
        // Without a picture (very unlikely) the keypad simply switches
        fun plain() {
            if (mine != turn) return
            switchKeypad(context)
            clear()
        }
        try {
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(window, bitmap, { result ->
                if (mine != turn) return@request
                if (result != PixelCopy.SUCCESS) { plain(); return@request }
                oldPage = old
                oldZone = zone?.takeIf { it.width > 1f && it.height > 1f } ?: old
                shot = bitmap
                val needsNew = FlipMath.needsNewPicture(style)
                if (needsNew && layer == null) style = FlipMath.PAGE
                if (FlipMath.needsNewPicture(style)) recording = true
                switchKeypad(context)
                if (recording) takeNew(mine, scope)
                progress = wanted
                // A turn started by a tap goes all the way as if the finger had moved across and left
                if (auto) { auto = false; wanted = 1f; lifted = 0f }
                val speed = lifted
                if (speed != null) finish(context, speed, scope)
            }, Handler(Looper.getMainLooper()))
        } catch (e: IllegalArgumentException) {
            plain()
        } catch (e: OutOfMemoryError) {
            plain()
        }
    }

    /** The picture of the new keypad, once it has been laid out and drawn. */
    private fun takeNew(mine: Int, scope: CoroutineScope) {
        val kept = layer ?: return
        scope.launch {
            withFrameMillis { }
            withFrameMillis { }
            if (mine != turn || !recording) return@launch
            try {
                val picture = kept.toImageBitmap().asAndroidBitmap()
                if (mine == turn && recording) newShot = picture
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Without the picture the change is shown as the page turn
                if (mine == turn) style = FlipMath.PAGE
            } catch (e: OutOfMemoryError) {
                if (mine == turn) style = FlipMath.PAGE
            }
            if (mine == turn) recording = false
        }
    }

    fun drag(value: Float) {
        if (!busy || lifted != null) return
        wanted = value
        if (shot != null) progress = value
    }

    /** The finger left: [speed] (dp per ms) is positive in the direction of the turn. */
    fun release(context: Context, speed: Float, scope: CoroutineScope) {
        if (!busy || lifted != null) return
        lifted = speed
        if (shot != null) finish(context, speed, scope)
    }

    private fun finish(context: Context, speed: Float, scope: CoroutineScope) {
        val mine = turn
        val done = PageTurn.completes(wanted, speed)
        val target = if (done) 1f else 0f
        scope.launch {
            val from = progress
            // The extra animations are given a little more time than the page turn, so their details can be seen
            val millis = if (style == FlipMath.PAGE) 120 + 260 * abs(target - from) else 180 + 420 * abs(target - from)
            animate(from, target, animationSpec = tween(millis.toInt())) { v, _ -> if (mine == turn) progress = v }
            if (mine != turn) return@launch
            if (!done) {
                // Not turned far enough: the old keypad comes back under the flat picture before the picture is removed
                recording = false
                // The turn from Scientific did not finish: the wish for the Convert page goes with it
                ConvUi.wantConvert = false
                switchKeypad(context, undo = true)
                withFrameMillis { }
                withFrameMillis { }
            }
            if (mine == turn) clear()
        }
    }

    fun clear() {
        turn += 1
        ConvUi.snap = false
        shot = null
        newShot = null
        recording = false
        busy = false
        auto = false
        lifted = null
        progress = 0f
    }
}

/**
 * Put on a box around the whole calculator. While a change needs the picture of the new keypad, what this box draws is
 * also kept in a layer, from which the picture is made.
 */
internal fun Modifier.flipRecorder(): Modifier = composed {
    val layer = rememberGraphicsLayer()
    DisposableEffect(layer) {
        FlipUi.layer = layer
        onDispose { if (FlipUi.layer === layer) FlipUi.layer = null }
    }
    onGloballyPositioned { FlipUi.layerOrigin = it.positionInWindow() }
        .drawWithContent {
            if (FlipUi.recording) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            } else drawContent()
        }
}

/** Put on the number keys: a sideways move that starts here turns the page (see [pageFlip]). */
internal fun Modifier.flipZone(@Suppress("UNUSED_PARAMETER") sci: Boolean = false): Modifier = onGloballyPositioned {
    val at = it.positionInWindow()
    FlipUi.zone = Rect(at.x, at.y, at.x + it.size.width, at.y + it.size.height)
}.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        FlipUi.zoneDown = down.id
    }
}

/** Put on the whole keypad: its place is the page that turns. */
internal fun Modifier.keyPage(): Modifier = onGloballyPositioned {
    val at = it.positionInWindow()
    val place = Rect(at.x, at.y, at.x + it.size.width, at.y + it.size.height)
    FlipUi.page = place
    // The Basic / Convert keypad is the biggest place a turn may have
    if (!UiSettings.sci) FlipUi.basicPage = place
}

/**
 * Put on a box that stays while the keypad inside it changes. One finger moved sideways over the number keys changes
 * the page; taps are not touched. v0.1.236: the three pages turn round in a ring. On Basic a move
 * to the left turns to the next page of the ring Basic - Scientific - Convert, a move to the right to the page before it (v0.1.236); a
 * turn to Scientific is a turning page, Basic and Convert change by the small pager. A move over the small keys does nothing.
 */
internal fun Modifier.pageFlip(): Modifier = composed {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { FlipUi.clear() } }
    // The top of this box in the window, to know the height of the finger on the screen
    val boxTop = remember { floatArrayOf(0f) }
    onGloballyPositioned { boxTop[0] = it.positionInWindow().y }.pointerInput(Unit) {
        val need = 28.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // The number keys report the finger after this box has seen it
            FlipUi.zoneDown = null
            val start = down.position
            var turning = false
            var goForward = true
            // The move was used for something else than a turning page (or for nothing): it must not press a key either
            var swallow = false
            // The last steps of the finger, for its speed at the end
            val steps = ArrayList<Pair<Long, Float>>()
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    val dx = c.position.x - start.x
                    val dy = c.position.y - start.y
                    if (!turning && !swallow && !FlipUi.busy && FlipUi.zoneDown == down.id && abs(dx) >= need && abs(dx) > abs(dy) * 0.6f) {
                        // v0.1.236: the pages turn round in a ring, Basic - Scientific - Convert - Basic. A move to the
                        // left goes to the next page, a move to the right to the one before.
                        val left = dx < 0f
                        val here = if (UiSettings.sci) 2 else if (ConvUi.active) 1 else 0
                        // v0.1.279.1: every change of page is a turning page now, Basic <-> Convert as well
                        val route = when (here) { 0 -> if (left) 0 else 1; 1 -> if (left) 2 else 0; else -> 0 }
                        // v0.1.294: the ring is Basic - Scientific - Convert - Electrical - Electronics - Basic. The last
                        // two are full pages: from Convert the next one is Electrical, from Basic the one before is
                        // Electronics. They open without the turning picture.
                        // v0.1.317.1: Electrical, Electronics and CNC are out of the ring (a drag there changed the page by mistake); only the menu opens them
                        val jump: String? = null
                        val open = FlipUi.openPage
                        if (jump != null && open != null) {
                            swallow = true
                            open(jump)
                        } else {
                            if (here == 2) ConvUi.wantConvert = left
                            turning = true
                            goForward = left
                            FlipUi.begin(context, goForward, scope, route)
                        }
                    }
                    if (swallow) event.changes.forEach { it.consume() }
                    if (c.pressed) {
                        steps.add(c.uptimeMillis to c.position.x)
                        while (steps.size > 2 && c.uptimeMillis - steps[0].first > 90L) steps.removeAt(0)
                    }
                    // After the turn starts the rest of the move must not press a key
                    if (turning) {
                        FlipUi.fingerY = boxTop[0] + c.position.y
                        event.changes.forEach { it.consume() }
                        FlipUi.drag(PageTurn.progress(dx, size.width.toFloat(), goForward))
                    }
                } while (event.changes.any { it.pressed })
            } finally {
                if (turning) {
                    val first = steps.firstOrNull()
                    val last = steps.lastOrNull()
                    val along = if (first == null || last == null || last.first <= first.first) 0f
                    else (last.second - first.second) / (last.first - first.first) / 1.dp.toPx()
                    FlipUi.release(context, if (goForward) -along else along, scope)
                }
            }
        }
    }
}

/** Draws the keypad change over the calculator. Place it above the calculator in the full-screen root box. */
@Composable
internal fun PageTurnOverlay() {
    val picture = FlipUi.shot ?: return
    var origin by remember { mutableStateOf(Offset.Zero) }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG) }
    val background = GColors.Background
    // Colours of the dust cells, read from the old picture once per change
    val dust = remember(picture) { HashMap<Int, IntArray>() }
    Canvas(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            // Keys are not pressed while the page is moving
            .pointerInput(Unit) { awaitEachGesture { do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }) } },
    ) {
        // v0.1.279.4: only the place of the number keys (the drag zone) turns; the rest of the keypad changes at once
        // v0.1.279.7: back to the first way: the whole keypad of the old and of the new page (the higher and lower of the two), full width
        val oldRect = FlipUi.oldPage
        val newRect = FlipUi.page ?: oldRect
        val zone = Rect(0f, minOf(oldRect.top, newRect.top), picture.width.toFloat(), maxOf(oldRect.bottom, newRect.bottom))
        val left = zone.left.coerceAtLeast(0f)
        val right = zone.right.coerceAtMost(picture.width.toFloat())
        val top = zone.top.coerceAtLeast(0f)
        val bottom = zone.bottom.coerceAtMost(picture.height.toFloat())
        val w = right - left
        val h = bottom - top
        if (h < 1f || w < 1f) return@Canvas
        val progress = FlipUi.progress
        val forward = FlipUi.forward
        val style = FlipUi.style
        if (style != FlipMath.PAGE) {
            val newPicture = FlipUi.newShot
            val at = FlipUi.layerOrigin
            val rows = dustRows(w, h)
            val frame = FlipFrame(
                w, h, forward, FlipFace(picture, left, top), newPicture?.let { FlipFace(it, left - at.x, top - at.y) },
                FlipUi.fingerY - top, background,
                dust.getOrPut(rows) { IntArray(rows * FlipMath.DUST_ACROSS) },
            )
            translate(left - origin.x, top - origin.y) { clipRect(0f, 0f, w, h) { drawFlipEffect(style, progress, frame) } }
            return@Canvas
        }
        val (foldTop, foldBottom) = PageTurn.fold(progress, w, forward)
        // The same part of the old screen, moved to page coordinates
        val source = android.graphics.Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())
        val target = android.graphics.RectF(0f, 0f, w, h)
        val far = 4f * w
        fun half(rightOfFold: Boolean) = Path().apply {
            val x = if (rightOfFold) far else -far
            moveTo(foldTop, 0f); lineTo(x, 0f); lineTo(x, h); lineTo(foldBottom, h); close()
        }
        val kept = half(!forward)
        val turned = half(forward)
        // Direction at right angles to the fold, pointing to the turned side
        val length = hypot(foldBottom - foldTop, h)
        val sign = if (forward) 1f else -1f
        val normal = Offset(sign * h / length, -sign * (foldBottom - foldTop) / length)
        val lift = (progress * w / 60.dp.toPx()).coerceIn(0f, 1f)
        val fold = Offset(foldTop, 0f)
        translate(left - origin.x, top - origin.y) {
            clipRect(0f, 0f, w, h) {
                // Shade on the new keypad beside the fold
                clipPath(turned) {
                    drawRect(
                        Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.6f * lift), Color.Transparent), start = fold, end = fold + normal * 55.dp.toPx()),
                        Offset.Zero, androidx.compose.ui.geometry.Size(w, h),
                    )
                }
                // The part of the old page that still lies flat
                clipPath(kept) {
                    drawIntoCanvas { paint.alpha = 255; it.nativeCanvas.drawBitmap(picture, source, target, paint) }
                }
                val corners = PageTurn.flap(foldTop, foldBottom, w, h, forward)
                if (corners.size >= 3) {
                    val flap = Path().apply {
                        corners.forEachIndexed { i, p -> if (i == 0) moveTo(p.first, p.second) else lineTo(p.first, p.second) }
                        close()
                    }
                    // Soft shadow of the lifted part on the flat part
                    for (k in 1..3) translate(-sign * k * 5.dp.toPx(), k * 1.5f.dp.toPx()) { drawPath(flap, Color.Black.copy(alpha = 0.13f * lift)) }
                    clipPath(flap) {
                        // The back of the page: grey paper, lit along the fold
                        val span = (if (forward) w - minOf(foldTop, foldBottom) else maxOf(foldTop, foldBottom)).coerceAtLeast(1f)
                        drawRect(
                            Brush.linearGradient(
                                0f to Color(0xFF242429), 0.16f to Color(0xFF66666D), 0.42f to Color(0xFF34343A), 1f to Color(0xFF222227),
                                start = fold, end = fold - normal * span,
                            ),
                            Offset.Zero, androidx.compose.ui.geometry.Size(w, h),
                        )
                        // A faint mirror picture of the keys shows through
                        val d = Offset((foldBottom - foldTop) / length, h / length)
                        val a = 2f * d.x * d.x - 1f
                        val b = 2f * d.x * d.y
                        val e = 2f * d.y * d.y - 1f
                        val mirror = android.graphics.Matrix().apply {
                            setValues(floatArrayOf(a, b, foldTop - a * foldTop, b, e, -b * foldTop, 0f, 0f, 1f))
                        }
                        drawIntoCanvas {
                            val canvas = it.nativeCanvas
                            canvas.save()
                            canvas.concat(mirror)
                            paint.alpha = 28
                            canvas.drawBitmap(picture, source, target, paint)
                            canvas.restore()
                        }
                    }
                }
            }
        }
    }
}
