package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer

/** The editing keys that stand around the number keys on every keyboard. */
internal enum class FnId { SWITCH, UNDO, REDO, TAG, OPEN, CLOSE, MEM, SIGN, PERCENT, AC, CE, BACK }

/** State of the mouse key (FnId.TAG): [tagOn] while the on-screen mouse is out. [onMore] opens the More page. */
internal class KeyTools(val tagOn: Boolean, val onMore: () -> Unit, val onTag: () -> Unit)

/**
 * v0.1.456 (sample "arrow and lines, both blue", chosen by the owner): the shortcuts, an arrow out of a box. It opens the folder of
 * shortcuts ([PageChooser]). The same sign in the same Mate blue on every keyboard and in the headers; line [SHORTCUT_LINE] of 24.
 */
internal val ShortcutIcon = listOf("M11 5H7.2A2.7 2.7 0 0 0 4.5 7.7v9.1a2.7 2.7 0 0 0 2.7 2.7h9.1a2.7 2.7 0 0 0 2.7-2.7V14", "M9.5 15c0-4.3 2.6-7 6.8-7h3.7", "M16.5 4.5L20 8l-3.5 3.5")
internal const val SHORTCUT_LINE = 1.7f
/** v0.1.456: the menu of all modes (Home): three lines, in Mate blue; line [MENU_LINE] of 24. */
internal val MenuLines = listOf("M4 6.5h16", "M4 12h16", "M4 17.5h16")
internal const val MENU_LINE = 1.8f
/** Four squares: the sign of a group of modes (a heading), not a key any more since v0.1.456. */
internal val GridIcon = listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z")
internal val UndoIcon = listOf("M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
internal val RedoIcon = listOf("M15 14l5-5-5-5", "M20 9H9.5a5.5 5.5 0 0 0 0 11H13")
/** One mouse sign: [body] can be filled, [cut] are lines cut out of the filled body (drawn as lines otherwise), [extra] are lines outside the body. */
internal class MouseShape(val body: List<String>, val cut: List<String> = emptyList(), val extra: List<String> = emptyList())

/** The twelve mouse signs the user can choose for the mouse key (the first is the computer mouse: body, wheel line and the split of the two buttons). */
internal object MouseIcons {
    val all: List<MouseShape> = listOf(
        MouseShape(listOf("M5.5 8.5a6.5 6.5 0 0 1 13 0v7a6.5 6.5 0 0 1-13 0z"), listOf("M5.5 10.5h13", "M12 5v3")),
        MouseShape(listOf("M5.5 8.5a6.5 6.5 0 0 1 13 0v7a6.5 6.5 0 0 1-13 0z"), listOf("M10.5 5h3v5h-3z")),
        MouseShape(listOf("M5 3l14 7-6 2-2 6z")),
        MouseShape(
            listOf(
                "M9 11V5a1.5 1.5 0 0 1 3 0v5", "M12 9.5a1.5 1.5 0 0 1 3 0V12",
                "M15 11a1.5 1.5 0 0 1 3 0v4a6 6 0 0 1-6 6h-1a5 5 0 0 1-4-2l-3-4a1.5 1.5 0 0 1 2.3-1.8L9 15z",
            ),
        ),
        MouseShape(listOf("M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z"), listOf("M3 14h18", "M12 14v5")),
        MouseShape(listOf("M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17z"), listOf("M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z")),
        MouseShape(listOf("M6 11.5a6 6 0 0 1 12 0v4.5a6 6 0 0 1-12 0z"), listOf("M6 13h12", "M12 9.5v3"), listOf("M9 4.5a4.5 4.5 0 0 1 6 0", "M7 2.5a7.5 7.5 0 0 1 10 0")),
        MouseShape(listOf("M7 7.5L9 3h6l2 4.5v9a5 5 0 0 1-10 0z"), listOf("M12 3v6", "M7 11h10"), listOf("M5 11v3", "M19 11v3")),
        MouseShape(listOf("M5 3l11 6-5 1.6-2.4 5z"), emptyList(), listOf("M16 14a4 4 0 0 1 4 4", "M14 17a1.5 1.5 0 0 1 1.5 1.5")),
        MouseShape(listOf("M6.5 12.5a5.5 5.5 0 0 1 11 0v3.5a5.5 5.5 0 0 1-11 0z"), listOf("M6.5 13.5h11", "M12 9v4.5"), listOf("M12 7V4a2 2 0 0 1 2-2h2")),
        MouseShape(listOf("M8 3h8a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z")),
        MouseShape(listOf("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z"), listOf("M9 7l6 4.2-2.6.8-1.2 2.6z")),
        // 12: vertical (ergonomic) mouse
        MouseShape(listOf("M9 3.5h3a5 5 0 0 1 5 5v7a5.5 5.5 0 0 1-5.5 5.5h-1A5.5 5.5 0 0 1 5 15.5V8a4.5 4.5 0 0 1 4-4.5z"), listOf("M5 11h6", "M11 3.5v7.5"), listOf("M19.5 9v6")),
        // 13: click-wave mouse
        MouseShape(listOf("M7.5 9a5.5 5.5 0 0 1 11 0v6a5.5 5.5 0 0 1-11 0z"), listOf("M7.5 11h11", "M13 3.5v7.5"), listOf("M4.5 6.5a4 4 0 0 1 2-3.4", "M2 8.5a7 7 0 0 1 3.2-5.8")),
        // 14: target cursor
        MouseShape(listOf("M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z"), listOf("M12 6v4", "M12 14v4", "M6 12h4", "M14 12h4")),
    )
}

private val CrossIcon = listOf("M5 5l14 14", "M19 5L5 19")
private val MOUSE_CLOSE_RED = Color(0xFFFF453A)
/** Hand with the first finger up; turned sideways for the one-hand keys. */
internal val PointHandIcon = listOf(
    "M22 14a8 8 0 0 1-8 8",
    "M18 11v-1a2 2 0 0 0-4 0",
    "M14 10V9a2 2 0 0 0-4 0v1",
    "M10 9.5V4a2 2 0 0 0-4 0v10",
    "M18 11a2 2 0 1 1 4 0v3a8 8 0 0 1-8 8h-2c-2.800 0-4.500-0.860-5.990-2.340l-3.600-3.600a2 2 0 0 1 2.830-2.820L7 15",
)

/** A tiny round marker that replaces the edge hand and arrow icons; the touch box around it is unchanged. */
@Composable
internal fun EdgeDot(color: Color, diameterDp: Float = 2.25f) {
    androidx.compose.foundation.Canvas(Modifier.size(diameterDp.dp)) { drawCircle(color) }
}

/** Sideways pointing hand, thumb down. [pointsRight] is the direction of the finger. */
@Composable
internal fun SideHand(pointsRight: Boolean, size: Dp, color: Color, stroke: Float = 2f) {
    Box(Modifier.graphicsLayer { scaleX = if (pointsRight) -1f else 1f }) {
        Box(Modifier.graphicsLayer { rotationZ = -90f }) { SvgIcon(PointHandIcon, size, color, stroke) }
    }
}

/** Text and icon sizes of the editing keys for one kind of keyboard. */
internal class FaceSize(val word: Int, val sign: Int, val symbol: Int, val icon: Dp)

/** v0.1.397: the backspace sign of the Convert page, shared with the Basic page in the light look. */
private val ConvertBackIcon = listOf("M9 5h11v14H9l-6-7z", "M13 10l4 4", "M17 10l-4 4")

/** What is drawn on one editing key. [mirrorBack] turns the backspace arrow to the right (left-hand keyboards). */
@Composable
internal fun FnFace(id: FnId, size: FaceSize, tagOn: Boolean = false, mirrorBack: Boolean = false, inkColor: Color? = null) {
    val ink = inkColor ?: GColors.TextPrimary
    // v0.1.375 (samples E49, E51): Basic page, simple light look: thinner lines and lighter words; the shortcut sign and the mouse a little bigger
    val thin = WhiteLook.on && !UiSettings.sci
    // v0.1.377 (sample E55): the small keys of the Scientific page, simple light look: one even, lighter line for all signs
    val sciThin = WhiteLook.on && UiSettings.sci
    val wordWeight = if (thin || sciThin) FontWeight.Medium else FontWeight.SemiBold
    val signWeight = if (sciThin) FontWeight.Normal else FontWeight.Medium
    when (id) {
        FnId.SWITCH -> BlinkingShortcut(if (thin) size.icon * 1.34f else size.icon)
        FnId.UNDO -> SvgIcon(UndoIcon, size.icon, ink, if (thin) 1.4f else if (sciThin) 1.5f else 2f)
        FnId.REDO -> SvgIcon(RedoIcon, size.icon, ink, if (thin) 1.4f else if (sciThin) 1.5f else 2f)
        // Sized like the other signs of each keypad; while the mouse is out a small red cross shows that this key closes it
        FnId.TAG -> Box(contentAlignment = Alignment.Center) {
            // While the mouse is away this key blinks now and then, in turn with the More button
            if (tagOn) MouseGlyph(size.icon * 0.9f, ink, 2.2f) else if (thin) BlinkingMouse(size.icon * 1.06f, ink, 1.5f) else if (sciThin) BlinkingMouse(size.icon, ink, 1.65f) else BlinkingMouse(size.icon, ink)
            if (tagOn) {
                val badge = size.icon * 0.56f
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = badge * 0.55f, y = badge * -0.3f)
                        .size(badge).clip(CircleShape).background(MOUSE_CLOSE_RED),
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(CrossIcon, badge * 0.62f, Color.White, 3.6f) }
            }
        }
        // v0.1.397: the Basic page in the light look draws the backspace of the Convert page (same shape, size and line)
        FnId.BACK -> Box(Modifier.graphicsLayer { scaleX = if (mirrorBack) -1f else 1f }) {
            if (thin) SvgIcon(ConvertBackIcon, size.icon * (24f / 22f), ink, 1.4f)
            else SvgIcon(Icons.Backspace, size.icon, ink, if (sciThin) 1.25f else 1.9f)
        }
        FnId.OPEN -> KeyLabel("(", size.symbol, signWeight, ink)
        FnId.CLOSE -> KeyLabel(")", size.symbol, signWeight, ink)
        FnId.PERCENT -> KeyLabel("%", size.symbol, signWeight, ink)
        FnId.SIGN -> KeyLabel("±", size.sign, signWeight, ink)
        FnId.MEM -> KeyLabel("M", size.word, wordWeight, ink)
        FnId.AC -> KeyLabel("AC", size.word, wordWeight, ink)
        FnId.CE -> KeyLabel("CE", size.word, wordWeight, ink)
    }
}

/**
 * The mouse sign with the attention blink of the More button: a ring in the same colour spreads out and the sign nudges
 * upwards. The second look puts a purple circle behind it, like More. The word "Mouse" shows until the mouse was taken
 * out twice.
 */
@Composable
private fun BlinkingMouse(icon: Dp, ink: Color, stroke: Float = 2.2f) {
    val context = LocalContext.current
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(UiSettings.blink) {
        if (!UiSettings.blink) return@LaunchedEffect
        while (true) {
            // Every two minutes, at its own point of the cycle
            delay(com.lantechbd.onemate.engine.BlinkSchedule.cycleWaitMs(System.currentTimeMillis(), com.lantechbd.onemate.engine.BlinkSchedule.MOUSE_AT_MS))
            UiSettings.noteMouseBlink(context)
        }
    }
    LaunchedEffect(UiSettings.blink, UiSettings.mouseBlinkAt) {
        pulse.snapTo(0f)
        if (!UiSettings.blink || System.currentTimeMillis() - UiSettings.mouseBlinkAt > 500L) return@LaunchedEffect
        pulse.animateTo(1f, tween(1600, easing = LinearEasing))
        pulse.snapTo(0f)
    }
    val p = pulse.value
    val ringColor = BLINK_COLORS[UiSettings.blinkColor.coerceIn(0, BLINK_COLORS.size - 1)]
    val nudge = if (p in 0f..0.6f) sin(p / 0.6f * 3f * 3.14159f).coerceAtLeast(0f) * 3f else 0f
    val purple = UiSettings.mouseBlink == 1
    val shown = if (p <= 0f) 0f else minOf(p * 8f, (1f - p) * 8f, 1f).coerceAtLeast(0f)
    Box(
        Modifier.drawBehind {
            if (p > 0f && purple) drawCircle(MorePurple.copy(alpha = shown), 15.dp.toPx(), center)
            if (p > 0f && p < 0.9f) {
                val q = p / 0.9f
                drawCircle(ringColor.copy(alpha = (1f - q) * 0.85f), (14f + 8f * q).dp.toPx(), center, style = Stroke(width = 2.dp.toPx()))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.offset(y = (-nudge).dp)) { MouseGlyph(icon * 0.9f, if (purple && shown > 0.5f) Color.White else ink, stroke) }
    }
    val tip = if (UiSettings.mouseOpens >= 2) 0f else when {
        p < 0.25f -> 0f
        p < 0.4f -> (p - 0.25f) / 0.15f
        p < 0.85f -> 1f
        else -> ((1f - p) / 0.15f).coerceIn(0f, 1f)
    }
    if (tip > 0f && MouseUi.calcPage && MouseUi.contentFree) {
        val up = with(LocalDensity.current) { 34.dp.roundToPx() }
        AppPopup(alignment = Alignment.BottomCenter, offset = IntOffset(0, -up)) {
            // The same look as the word under the More button
            Box(
                Modifier.graphicsLayer { alpha = tip }.clip(RoundedCornerShape(10.dp)).background(Color(0xFF2E1E3E))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) { BasicText(tApp("Mouse", "মাউস"), maxLines = 1, style = TextStyle(color = Color(0xFFEBD7FA), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily)) }
        }
    }
}

/** The shortcut key: the same attention blink as the mouse key (a ring and a small nudge), at its own point of the two-minute cycle. */
@Composable
private fun BlinkingShortcut(icon: Dp) {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(UiSettings.blink) {
        if (!UiSettings.blink) return@LaunchedEffect
        while (true) {
            delay(com.lantechbd.onemate.engine.BlinkSchedule.cycleWaitMs(System.currentTimeMillis(), com.lantechbd.onemate.engine.BlinkSchedule.GRID_AT_MS))
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(1600, easing = LinearEasing))
            pulse.snapTo(0f)
        }
    }
    val p = pulse.value
    val ringColor = BLINK_COLORS[UiSettings.blinkColor.coerceIn(0, BLINK_COLORS.size - 1)]
    val nudge = if (p in 0f..0.6f) sin(p / 0.6f * 3f * 3.14159f).coerceAtLeast(0f) * 3f else 0f
    Box(
        Modifier.drawBehind {
            if (p > 0f && p < 0.9f) {
                val q = p / 0.9f
                drawCircle(ringColor.copy(alpha = (1f - q) * 0.85f), (14f + 8f * q).dp.toPx(), center, style = Stroke(width = 2.dp.toPx()))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.offset(y = (-nudge).dp)) { SvgIcon(ShortcutIcon, icon, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, SHORTCUT_LINE) }
    }
}

/** A still picture of one look of the blinking mouse key, for the settings. */
@Composable
internal fun MouseBlinkPicture(look: Int) {
    val ringColor = BLINK_COLORS[UiSettings.blinkColor.coerceIn(0, BLINK_COLORS.size - 1)]
    Box(
        Modifier.size(50.dp).drawBehind {
            if (look == 1) drawCircle(MorePurple, 15.dp.toPx(), center)
            drawCircle(ringColor.copy(alpha = 0.7f), 20.dp.toPx(), center, style = Stroke(width = 2.dp.toPx()))
        },
        contentAlignment = Alignment.Center,
    ) { MouseGlyph(20.dp, Color.White, 2.2f) }
}

/** The work of one editing key. */
@Composable
internal fun fnAction(id: FnId, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools): () -> Unit {
    return {
        when (id) {
            // v0.1.297: this key opens the chooser of pages, the folder of shortcuts since v0.1.455 (the three lines open the home menu)
            FnId.SWITCH -> PageChooser.show()
            FnId.UNDO -> onAction(CalcAction.Undo)
            FnId.REDO -> onAction(CalcAction.Redo)
            FnId.TAG -> tools.onTag()
            FnId.OPEN -> onAction(CalcAction.OpenBracket)
            FnId.CLOSE -> onAction(CalcAction.CloseBracket)
            FnId.MEM -> onMemory()
            FnId.SIGN -> onAction(CalcAction.ToggleSign)
            FnId.PERCENT -> onAction(CalcAction.Percent)
            FnId.AC -> onAction(CalcAction.AllClear)
            FnId.CE -> onAction(CalcAction.ClearEntry)
            FnId.BACK -> onAction(CalcAction.Backspace)
        }
    }
}

/** One pill-shaped box that holds several editing keys, split by thin lines of the page colour. */
@Composable
internal fun PillRow(
    ids: List<FnId>, height: Dp, size: FaceSize,
    onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools,
    modifier: Modifier = Modifier, mirrorBack: Boolean = false, sci: Boolean = false, moreLast: Boolean = false,
) {
    val view = LocalView.current
    // v0.1.358: the editing keys of the upright Scientific keypad have their own colours (as in the Expand keyboard), whatever key style is chosen
    if (sci) {
        val dark = UiSettings.shownDark
        // v0.1.370: simple light look: the gap beside a key equals the gap between the two rows (6 dp, was 2 dp; sample E31)
        Row(modifier.height(height), horizontalArrangement = Arrangement.spacedBy(if (WhiteLook.on) 6.dp else 2.dp)) {
            ids.forEachIndexed { idx, id ->
                // v0.1.423 (sample SC1): with [moreLast] the last key is the menu key (three lines in Mate blue)
                val more = moreLast && idx == ids.size - 1
                val act = if (more) ({ tools.onMore() }) else fnAction(id, onAction, onMemory, tools)
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val kind = when (id) {
                    FnId.AC -> 'a'
                    FnId.PERCENT -> 'p'
                    FnId.BACK -> 'v'
                    else -> 'e'
                }
                val base = kindFill(kind, dark)
                // v0.1.362: the simple light look has white pill keys with a soft shadow (sample M2.4); AC and backspace red, brackets dark
                val wl = WhiteLook.on
                val keyShape = if (wl) RoundedCornerShape(6.dp) else RoundedCornerShape(7.dp)
                Box(
                    Modifier.weight(1f).fillMaxHeight().then(if (wl) Modifier.whiteSoft(keyShape) else Modifier).clip(keyShape)
                        .background(if (pressed) androidx.compose.ui.graphics.lerp(base, Color.Black, 0.2f) else base)
                        .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                    contentAlignment = Alignment.Center,
                ) {
                    // v0.1.361: the light theme has solid keys, so the signs are white and the shortcut sign a light amber
                    if (wl && more) SvgIcon(MenuLines, size.icon, WhiteLook.BlueDeep, MENU_LINE)
                    else if (wl) FnFace(id, size, tools.tagOn, mirrorBack, if (id == FnId.AC || id == FnId.BACK) WhiteLook.Red else WhiteLook.SoftInk)
                    else if (!dark && id == FnId.SWITCH) SvgIcon(ShortcutIcon, size.icon, Color(0xFFFFC552), SHORTCUT_LINE)
                    else FnFace(id, size, tools.tagOn, mirrorBack, if (dark) null else Color.White)
                }
            }
        }
        return
    }
    val look = KeyStyles.basic
    val bar = BarStyles.current
    // Keyboard 1: every editing key is a button of its own, drawn from the chosen design
    val k1 = look.k1
    if (k1 != null) {
        val btnH = if (sci) 31.dp else 36.dp
        val btnShape = if (k1.fnCircle) CircleShape else RoundedCornerShape(k1.fnR.dp)
        Row(modifier.height(height), verticalAlignment = Alignment.CenterVertically) {
            ids.forEach { id ->
                val act = fnAction(id, onAction, onMemory, tools)
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val face = if (id == FnId.AC) k1.ac else k1.fn
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        (if (k1.fnCircle) Modifier.size(btnH) else Modifier.fillMaxWidth().padding(horizontal = 3.dp).height(btnH)).k1Face(face, btnShape, pressed),
                        contentAlignment = Alignment.Center,
                    ) { FnFace(id, size, tools.tagOn, mirrorBack, face.ink) }
                }
            }
        }
        return
    }
    // Anything but the earlier look (style 0) is drawn by the row and answer style that was chosen
    if (!bar.earlier) {
        val pal = BarPal.live()
        BarStyles.KeyRow(bar, pal, FnId.SWITCH in ids || FnId.TAG in ids, height, modifier, ids.size) { i ->
            val id = ids[i]
            val act = fnAction(id, onAction, onMemory, tools)
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                Modifier.fillMaxSize()
                    .background(if (pressed) pal.high else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                contentAlignment = Alignment.Center,
            ) { FnFace(id, size, tools.tagOn, mirrorBack) }
        }
        return
    }
    val pillShape = if (sci) RoundedCornerShape(8.dp) else KeyStyles.pillShape(look, height)
    // The capsule gets the shadow and the edge of its keyboard style (the classic look has neither)
    val lift = if (look.classic || look.depth == Depth.NONE || look.depth == Depth.BEVEL || UiSettings.shownDark) Modifier
    else Modifier.shadow(4.dp, pillShape, false, Color(0x22101114), Color(0x33101114))
    // No outline stroke on the editing rows (v0.1.202)
    val edge = Modifier
    Row(modifier.height(height).then(lift).clip(pillShape).background(KeyStyles.pillFill(look)).then(edge)) {
        ids.forEachIndexed { i, id ->
            if (i > 0) Box(Modifier.width(1.5.dp).fillMaxHeight().background(GColors.Background))
            val act = fnAction(id, onAction, onMemory, tools)
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (pressed) GColors.SurfaceHigh else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                contentAlignment = Alignment.Center,
            ) { FnFace(id, size, tools.tagOn, mirrorBack) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// One-hand keyboard
// ---------------------------------------------------------------------------------------------

private val ONE_HAND_KEY = 59.7.dp
private val ONE_HAND_GAP = 9.5.dp
private val ONE_HAND_PILL_W = ONE_HAND_KEY * 4 + ONE_HAND_GAP * 3   // as wide as the number keys
private val ONE_HAND_PILL_H = 44.dp

/** Smaller keyboard on one side of the screen: three rows of editing keys over the round number keys. */
@Composable
internal fun OneHandKeypad(side: HandSide, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, convert: Boolean = false, state: com.lantechbd.onemate.calc.CalcState? = null) {
    val context = LocalContext.current
    // v0.1.241: the Convert page on this keyboard. Its number keys write into the Convert line, and the page is marked
    // as the shown one while it is open. A wish for the Convert page from Scientific opens it here.
    remember { if (ConvUi.wantConvert) { ConvUi.oneHand = true; ConvUi.wantConvert = false }; true }
    androidx.compose.runtime.DisposableEffect(convert) {
        ConvUi.active = convert
        onDispose { ConvUi.active = false }
    }
    // A tap on the word "Basic" or "Convert", or a sideways move, changes the page of this keyboard
    val seenAsks = remember { intArrayOf(ConvUi.basicAsks, ConvUi.convertAsks) }
    androidx.compose.runtime.LaunchedEffect(ConvUi.basicAsks) {
        if (ConvUi.basicAsks != seenAsks[0]) { seenAsks[0] = ConvUi.basicAsks; ConvUi.oneHand = false }
    }
    androidx.compose.runtime.LaunchedEffect(ConvUi.convertAsks) {
        if (ConvUi.convertAsks != seenAsks[1]) { seenAsks[1] = ConvUi.convertAsks; ConvUi.oneHand = true }
    }
    val act: (CalcAction) -> Unit = if (convert) convAction(context, onAction) else onAction
    val left = side == HandSide.LEFT
    // Left hand: the same keys as the right hand, each row in the opposite order (digits stay 7 8 9)
    val pills = if (left) listOf(
        listOf(FnId.TAG, FnId.UNDO, FnId.REDO, FnId.SWITCH),
        listOf(FnId.OPEN, FnId.CLOSE, FnId.PERCENT, FnId.SIGN),
        listOf(FnId.BACK, FnId.CE, FnId.MEM, FnId.AC),
    ) else listOf(
        listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.TAG),
        listOf(FnId.SIGN, FnId.PERCENT, FnId.OPEN, FnId.CLOSE),
        listOf(FnId.AC, FnId.MEM, FnId.CE, FnId.BACK),
    )
    val faces = FaceSize(18, 28, 24, 24.dp)
    val edge = if (left) Alignment.Start else Alignment.End
    // A double tap beside the keyboard goes back to the standard keyboard; taps inside it are kept inside
    Box(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures(onDoubleTap = { ConvUi.resetKeys(context) }) }) {
        Column(
            Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd).width(ONE_HAND_KEY * 4 + ONE_HAND_GAP * 3)
                .pointerInput(Unit) { detectTapGestures { } },
            horizontalAlignment = edge,
        ) {
            // v0.1.391 (sample E116): the light look uses the small keys of the full Basic keyboard (shortcuts, undo, redo,
            // cursor arrows, menu; no mouse key), drawn at the ratio of this narrower keyboard
            if (convert) ConvTop(rowH = 34.dp, mirror = left)
            else if (WhiteLook.on) FnBasicPage(faces, onAction, onMemory, tools, state, scale = ONE_HAND_PILL_W / 340.dp, mirror = left)
            else Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                // The backspace arrow points left in both one-hand keyboards (right hand as it always was; left hand no longer mirrored)
                pills.forEach { ids -> PillRow(ids, ONE_HAND_PILL_H, faces, onAction, onMemory, tools, Modifier.width(ONE_HAND_PILL_W), mirrorBack = false) }
            }
            // A sideways move over the number keys turns the page to the Scientific keyboard (and back)
            // The gap under the last editing row equals the gap between the rows (7 dp); the number keys stay where they are
            if (convert && ConvUi.letters) ConvKeys(onAction, Modifier.padding(top = 7.dp).flipZone()) else Column(Modifier.padding(top = 7.dp).flipZone().fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ONE_HAND_GAP)) {
                val ops = listOf(CalcReducer.DIVIDE, CalcReducer.TIMES, CalcReducer.MINUS)
                listOf("789", "456", "123").forEachIndexed { r, digits ->
                    Row(horizontalArrangement = Arrangement.spacedBy(ONE_HAND_GAP)) {
                        if (left) RoundOp(ops[r], act)
                        digits.forEach { d -> RoundDigit(d, act) }
                        if (!left) RoundOp(ops[r], act)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ONE_HAND_GAP)) {
                    val eqKey: @Composable () -> Unit = {
                        RoundKeyBox(KeyStyles.eqBase(KeyStyles.basic), ring = true, role = KeyRole.EQUALS, onClick = { act(CalcAction.Equals) }) { OpGlyph('=', KeyStyles.eqInk(KeyStyles.basic), 22.dp) }
                    }
                    val dot: @Composable () -> Unit = {
                        RoundKeyBox(GColors.KeyDigit, onClick = { act(CalcAction.Dot) }) { KeyLabel(".", 30, FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
                    }
                    if (left) {
                        RoundOp(CalcReducer.PLUS, act); eqKey(); dot(); RoundDigit('0', act)
                    } else {
                        RoundDigit('0', act); dot(); eqKey(); RoundOp(CalcReducer.PLUS, act)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundKeyBox(container: Color, ring: Boolean = false, role: KeyRole = KeyRole.DIGIT, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val look = KeyStyles.basic
    // One-hand keys stay round in every style; the style gives them its fill, edge and shadow
    Key(modifier = Modifier.size(ONE_HAND_KEY), container = container, shape = CircleShape, height = ONE_HAND_KEY, role = role, style = look, onClick = onClick) {
        if (ring && KeyStyles.eqRing(look)) Box(Modifier.fillMaxSize().clip(CircleShape).chosen(true), contentAlignment = Alignment.Center, content = content)
        else content()
    }
}

@Composable
private fun RoundDigit(d: Char, onAction: (CalcAction) -> Unit) {
    RoundKeyBox(GColors.KeyDigit, onClick = { onAction(CalcAction.Digit(d)) }) { KeyLabel(d.toString(), 30, FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
}

@Composable
private fun RoundOp(op: Char, onAction: (CalcAction) -> Unit) {
    RoundKeyBox(GColors.Amber, role = KeyRole.OP, onClick = { onAction(CalcAction.Operator(op)) }) { OpGlyph(op, KeyStyles.opInk(KeyStyles.basic), 22.dp) }
}
