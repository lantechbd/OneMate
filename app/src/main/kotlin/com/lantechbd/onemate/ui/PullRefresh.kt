package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.OneMateApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Pull down from the top of a list to reload it (like other apps). A round amber spinner follows the finger;
 * letting go past the threshold reloads history and khata from the server (or from the phone when signed out).
 * v0.1.417: also wraps the whole app, so every page that scrolls (Electrical, Electronics, CNC, the tools, settings)
 * reloads when pulled down from its top. A list with its own PullToRefresh keeps the pull to itself.
 */
@Composable
fun PullToRefresh(modifier: Modifier = Modifier, belowStatusBar: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as OneMateApp
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val trigger = with(density) { 72.dp.toPx() }
    val maxPull = trigger * 1.6f
    val indicator = with(density) { 40.dp.toPx() }
    // v0.1.417: at the app root the spinner starts under the status bar
    val topInset = if (belowStatusBar) WindowInsets.statusBars.getTop(density) else 0
    var pull by remember { mutableFloatStateOf(0f) }
    var refreshing by remember { mutableStateOf(false) }

    fun startRefresh() {
        refreshing = true
        scope.launch {
            animate(pull, trigger) { v, _ -> pull = v }
            val started = System.currentTimeMillis()
            val ok = try { app.sync.syncNow() } catch (ex: Exception) { false }
            // Keep the spinner visible long enough to be noticed
            val rest = 700L - (System.currentTimeMillis() - started)
            if (rest > 0) delay(rest)
            if (!ok) Toast.makeText(context, t("Could not reach the server. Check your internet.", "সার্ভারে পৌঁছানো যায়নি। ইন্টারনেট দেখুন।"), Toast.LENGTH_SHORT).show()
            animate(pull, 0f) { v, _ -> pull = v }
            refreshing = false
        }
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (refreshing || source != NestedScrollSource.UserInput || available.y >= 0f || pull <= 0f) return Offset.Zero
                val used = maxOf(available.y, -pull)
                pull += used
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // The mouse wheel only scrolls; it never pulls the page down to reload
                if (refreshing || MouseUi.wheeling || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                // The list is at its top: the extra drag pulls the spinner down (with some resistance)
                pull = (pull + available.y * 0.5f).coerceAtMost(maxPull)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (refreshing) return Velocity.Zero
                if (pull >= trigger) startRefresh()
                else if (pull > 0f) scope.launch { animate(pull, 0f) { v, _ -> pull = v } }
                return Velocity.Zero
            }
        }
    }

    Box(modifier.nestedScroll(connection)) {
        content()
        if (pull > 0f || refreshing) {
            val progress = (pull / trigger).coerceIn(0f, 1f)
            val spin = rememberInfiniteTransition(label = "pull").animateFloat(
                initialValue = 0f, targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "spin",
            )
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (pull - indicator).roundToInt() + topInset) }
                    .graphicsLayer { alpha = if (refreshing) 1f else progress }
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.Surface)
                    .size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                val color = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber
                Canvas(Modifier.size(22.dp)) {
                    val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    val inset = stroke.width / 2
                    drawArc(
                        color = color,
                        startAngle = if (refreshing) spin.value - 90f else -90f + progress * 180f,
                        sweepAngle = if (refreshing) 270f else progress * 270f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke.width, size.height - stroke.width),
                        style = stroke,
                    )
                }
            }
        }
    }
}
