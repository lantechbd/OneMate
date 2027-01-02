package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/*
 * v0.1.455: what can lie over every page of the app: a sheet from the bottom, the line that brings a deleted thing back, and the grid
 * whose tiles can be put in another order. Both hosts stand once, in CalcScreen, above all pages.
 */

/** The sheet that is open, or null. Any page can open one; the page itself goes on under it. */
internal object BottomSheet {
    internal class Content(val body: @Composable ColumnScope.(close: () -> Unit) -> Unit)
    internal var now by mutableStateOf<Content?>(null)
    fun open(body: @Composable ColumnScope.(close: () -> Unit) -> Unit) { now = Content(body) }
    fun close() { now = null }
}

/** The dark line at the foot of the page after something was taken away. */
internal object Undo {
    internal class Line(val text: String, val icon: List<String>, val word: String, val back: () -> Unit)
    internal var now by mutableStateOf<Line?>(null)
    /** Shows [text] for some seconds; [back] is called when the user wants it back. */
    fun say(text: String, icon: List<String> = Ki.bin, word: String = t("Bring back", "ফিরিয়ে আনুন"), back: () -> Unit) { now = Line(text, icon, word, back) }
    const val SHOWN_MS = 7000L
}

/** The colour that lies over the page while a sheet is open. */
internal val Scrim = Color(0x6B121824)

@Composable
internal fun BottomSheetHost() {
    val sheet = BottomSheet.now ?: return
    val close = { BottomSheet.close() }
    BackHandler(onBack = close)
    DisableSelection {
        Box(
            Modifier.fillMaxSize().zIndex(30f).background(Scrim).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = close),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).imePadding().clip(shape).background(sheetBack())
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .windowInsetsPadding(WindowInsets.navigationBars).verticalScroll(rememberScrollState()).padding(start = 17.dp, end = 17.dp, top = 20.dp, bottom = 20.dp),
            ) { key(sheet) { sheet.body(this, close) } }
        }
    }
}

/** The paper of a sheet and of the folder. */
internal fun sheetBack(): Color = if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh

@Composable
internal fun UndoHost() {
    val line = Undo.now ?: return
    LaunchedEffect(line) { delay(Undo.SHOWN_MS); if (Undo.now === line) Undo.now = null }
    DisableSelection {
        Box(Modifier.fillMaxSize().zIndex(31f).windowInsetsPadding(WindowInsets.navigationBars).imePadding().padding(start = 15.dp, end = 15.dp, bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
            val shape = RoundedCornerShape(17.dp)
            Row(
                Modifier.fillMaxWidth().shadow(10.dp, shape, clip = false).clip(shape).background(if (WhiteLook.on) Color(0xFF22252B) else Color(0xFF3A3F47)).heightIn(min = 52.dp).padding(start = 17.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                SvgIcon(line.icon, 18.dp, Color.White, 1.9f)
                Tx(line.text, 13.5, 500, Color.White, Modifier.weight(1f).padding(vertical = 8.dp), line = 19.0, lines = 2)
                Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable { Undo.now = null; line.back() }.padding(horizontal = 10.dp, vertical = 11.dp)) { Tx(line.word, 13.5, 600, Color(0xFF8DB4FF), line = 19.0, lines = 1) }
            }
        }
    }
}

/** A button of a sheet: [main] = the one that does it, else the quiet one; [danger] in red. */
@Composable
internal fun PillBtn(text: String, modifier: Modifier = Modifier, main: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val back = if (danger) (if (main) (if (WhiteLook.on) Color(0xFFD93025) else Kc.redBg) else Kc.redBg) else if (main) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else Kc.blueBg
    val ink = if (danger) (if (main && WhiteLook.on) Color.White else Kc.red) else if (main) (if (WhiteLook.on) Color.White else GColors.Ink) else Kc.blueInk
    Box(modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(back).clickable(onClick = onClick).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { Tx(text, 14.0, 600, ink, lines = 1) }
}

/** Two buttons side by side at the foot of a sheet. */
@Composable
internal fun PillTwo(no: String, yes: String, top: Double = 18.0, danger: Boolean = false, onNo: () -> Unit, onYes: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = top.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillBtn(no, Modifier.weight(1f), onClick = onNo)
        PillBtn(yes, Modifier.weight(1f), main = true, danger = danger, onClick = onYes)
    }
}

/**
 * Tiles in equal columns that can be put in another order: a tile that is held for a moment follows the finger and the others make room.
 * The new order is told once, when the finger is lifted ([onOrder]). [onHeld] is told when a tile was held but not moved. [tail] is a last
 * tile that never moves (the plus). [corner] is the side of the upper right corner that has a button of its own (the red minus): a touch
 * there never lifts the tile. Give [scroll] when the grid stands in a page that scrolls: near its edge the page goes on by itself.
 */
@Composable
internal fun <T> DragGrid(
    items: List<T>, id: (T) -> String, columns: Int, cell: Dp, gap: Dp, rowGap: Dp, modifier: Modifier = Modifier, hold: Long = 0L, corner: Dp = 0.dp, scroll: ScrollState? = null,
    onLift: () -> Unit = {}, onHeld: (T) -> Unit = {}, tail: (@Composable (Modifier) -> Unit)? = null, onOrder: (List<T>) -> Unit, tile: @Composable (T, Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var order by remember { mutableStateOf(items) }
    var lifted by remember { mutableStateOf<String?>(null) }
    var at by remember { mutableStateOf(Offset.Zero) }
    // A list that changed outside (a tile was added or taken away) is shown at once
    val seen = items.map(id)
    LaunchedEffect(items) { if (lifted == null) order = items }
    val shown = if (lifted == null && order.map(id) != seen) items else order
    val lift = rememberUpdatedState(onLift)
    val held = rememberUpdatedState(onHeld)
    val put = rememberUpdatedState(onOrder)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val wide = (maxWidth - gap * (columns - 1)) / columns
        val stepX = with(density) { (wide + gap).toPx() }
        val stepY = with(density) { (cell + rowGap).toPx() }
        val count = shown.size + (if (tail != null) 1 else 0)
        val rows = (count + columns - 1) / columns
        fun spot(i: Int) = IntOffset((stepX * (i % columns)).roundToInt(), (stepY * (i / columns)).roundToInt())
        fun settle() {
            val from = order.indexOfFirst { id(it) == lifted }
            if (from < 0) return
            val col = ((at.x + stepX / 2f) / stepX).toInt().coerceIn(0, columns - 1)
            val row = ((at.y + stepY / 2f) / stepY).toInt().coerceIn(0, maxOf(0, rows - 1))
            val to = (row * columns + col).coerceIn(0, order.size - 1)
            if (to != from) order = order.toMutableList().apply { add(to, removeAt(from)) }
        }
        // Near the upper or lower edge of what is seen, the page goes on while the tile is held there
        if (scroll != null && lifted != null) LaunchedEffect(lifted) {
            while (true) {
                delay(16)
                val top = at.y - scroll.value
                val by = if (top < stepY * 0.1f) -9f else if (top + stepY * 0.9f > scroll.viewportSize) 9f else 0f
                if (by != 0f) { val went = scroll.dispatchRawDelta(by); if (went != 0f) { at += Offset(0f, went); settle() } }
            }
        }
        Box(Modifier.fillMaxWidth().height(if (rows == 0) 0.dp else cell * rows + rowGap * (rows - 1))) {
            shown.forEachIndexed { i, item ->
                key(id(item)) {
                    val own = id(item)
                    val up = lifted == own
                    val place by animateIntOffsetAsState(spot(i), label = "tile")
                    val itemNow = rememberUpdatedState(item)
                    // These change while a tile is held (the tiles get smaller when the folder starts to be edited), so they are read anew each time
                    val spotNow = rememberUpdatedState<(Int) -> IntOffset> { n -> spot(n) }
                    val settleNow = rememberUpdatedState { settle() }
                    val holdNow = rememberUpdatedState(hold)
                    val cornerNow = rememberUpdatedState(corner)
                    tile(
                        item,
                        Modifier.zIndex(if (up) 2f else 0f).offset { if (up) IntOffset(at.x.roundToInt(), at.y.roundToInt()) else place }.size(width = wide, height = cell)
                            .pointerInput(own) {
                                awaitEachGesture {
                                    // Watched before the tile itself sees the touch: a short tap still reaches the tile, and after a hold
                                    // the rest of the touch is taken, so neither the tile nor the page under it answers to it
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    val free = cornerNow.value.toPx()
                                    if (free > 0f && down.position.x > size.width - free && down.position.y < free) return@awaitEachGesture
                                    val ended = withTimeoutOrNull(if (holdNow.value > 0L) holdNow.value else viewConfiguration.longPressTimeoutMillis) {
                                        while (true) {
                                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                                        }
                                        true
                                    }
                                    if (ended == null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val from = spotNow.value(order.indexOfFirst { id(it) == own }.coerceAtLeast(0))
                                        at = Offset(from.x.toFloat(), from.y.toFloat())
                                        lifted = own
                                        var moved = false
                                        var went = Offset.Zero
                                        try {
                                            lift.value()
                                            do {
                                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                val c = ev.changes.firstOrNull { it.id == down.id }
                                                if (c != null) {
                                                    val step = c.position - c.previousPosition
                                                    if (step != Offset.Zero) {
                                                        at += step
                                                        went += step
                                                        if (went.getDistance() > viewConfiguration.touchSlop) moved = true
                                                        if (moved) settleNow.value()
                                                    }
                                                }
                                                ev.changes.forEach { it.consume() }
                                            } while (ev.changes.any { it.pressed })
                                            if (moved) put.value(order) else held.value(itemNow.value)
                                        } finally { lifted = null }
                                    }
                                }
                            }.scale(if (up) 1.05f else 1f),
                    )
                }
            }
            if (tail != null) { val last = spot(shown.size); tail(Modifier.offset { last }.size(width = wide, height = cell)) }
        }
    }
}
