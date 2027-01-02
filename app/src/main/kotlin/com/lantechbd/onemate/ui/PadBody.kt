package com.lantechbd.onemate.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ModKey
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadKeyAt
import com.lantechbd.onemate.engine.PadKind
import com.lantechbd.onemate.engine.PadOptions
import com.lantechbd.onemate.engine.PadRect
import com.lantechbd.onemate.engine.PadSheet
import com.lantechbd.onemate.engine.PadSheets
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Drawing of the mouse pad: every design is a list of keys (see PadSheets), drawn here
// ---------------------------------------------------------------------------------------------

/**
 * v0.1.413 (sample E184-A): the Paper pad in the light look uses a soft Mate blue in place of the amber, and the stretch
 * key has no round fill; every other look keeps the amber.
 */
// v0.1.419 (sample M1): Midnight blue (4) and Paper (9) take the Mate blue in place of the amber in the light look
internal fun padBlue(): Boolean = WhiteLook.on && UiSettings.padIndex().let { it == 4 || it == 9 }
internal val PadBlue = Color(0xFF5E8FE6)
private val PadAmber: Color get() = if (padBlue()) PadBlue else Color(0xFFFFB020)
private val PadInk = Color(0xFF0A0A0A)

/** The colours of one pad look. The pressed keys (amber with dark signs) and the wheel are the same in every look. */
internal class PadPalette(
    val panelTop: Color, val panelBottom: Color, val line: Color,
    val keyFill: Color, val keyLine: Color, val keyText: Color,
    val area: Color, val dot: Color,
    /** The two mouse buttons: fill, border, letter, and the veil laid over a pressed one. */
    val buttonTop: Color, val buttonBottom: Color, val buttonLine: Color, val letter: Color, val letterDown: Color, val buttonDown: Color,
    /** Round keys of the top bar and their signs; the keys that swap the keyboard and open the drawer. */
    val chip: Color, val chipSign: Color, val swap: Color, val drawer: Color,
    /** Amber signs on the pad (darker on a light pad so that they can be read). */
    val accent: Color, val modText: Color, val hint: Color, val resizeDown: Color, val tab: Color,
)

internal val PAD_PALETTES = listOf(
    // 0 porcelain white
    PadPalette(
        Color(0xFFFBFAF7), Color(0xFFDCDAD2), Color(0xFFBDBAB0), Color(0xFFFFFFFF), Color(0xFFC6C3B9), Color(0xFF1D1D20),
        Color(0xFFEEECE5), Color(0xFFB4B1A8), Color(0xFFFFFFFF), Color(0xFFEFEDE6), Color(0xFFC6C3B9), Color(0x731D1D20), Color(0xE61D1D20),
        Color(0x47FFB020), Color(0xFFD3D0C6), Color(0xFF26262A), Color(0xFFFFE4AA), Color(0xFFD3D0C6),
        Color(0xFFA86200), Color(0xFF33333A), Color(0xFF66635B), Color(0xFF1D1D20), Color(0xF2F6F5F1),
    ),
    // 1 graphite black (the standard look)
    PadPalette(
        Color(0xFF2A2A2F), Color(0xFF151517), Color(0xFF4A4A52), Color(0xFF1E1E22), Color(0xFF44444B), Color(0xFFF2F2EE),
        Color(0xFF101013), Color(0xFF3A3A42), Color(0xFF1E1E22), Color(0xFF1E1E22), Color(0xFF44444B), Color(0x57FFFFFF), Color(0xD9FFFFFF),
        Color(0x38FFB020), Color(0xFF3A3A42), Color.White, Color(0xFF3A2E14), Color(0xFF3A3A42),
        Color(0xFFFFB020), Color(0xFFD8D8D4), Color(0xFF9A9AA2), Color.White, Color(0xE61E1E22),
    ),
    // 2 white with the amber ("Mate" colour) buttons
    PadPalette(
        Color(0xFFF8F7F3), Color(0xFFE2E0D8), Color(0xFFD3D1C8), Color(0xFFFFFFFF), Color(0xFFD3D1C8), Color(0xFF1D1D20),
        Color(0xFFECEAE3), Color(0xFFBBB8AF), Color(0xFFFFC84F), Color(0xFFF59A0B), Color(0xFFD9A13A), Color(0xC71D1304), Color(0xFF1D1304),
        Color(0x24000000), Color(0xFF1D1D20), Color(0xFFFFC84F), Color(0xFFFFDE96), Color(0xFFDEDBD2),
        Color(0xFF9C5700), Color(0xFF33333A), Color(0xFF66635B), Color(0xFF1D1D20), Color(0xF2F6F5F1),
    ),
    // 3..11: glass, midnight blue, forest, rose, sand, neon line, paper, violet, steel
    padLook(0xFF34343C, 0xFF2C2C33, 0xFF45454E, 0xFF7A7A86, 0xFFF2F2EE, false),
    padLook(0xFF0F1A2E, 0xFF16253F, 0xFF1F3459, 0xFF3B5D96, 0xFFE8EEFB, false),
    padLook(0xFF0C1A14, 0xFF13271E, 0xFF1C3A2B, 0xFF2F6B4C, 0xFFE6F4EC, false),
    padLook(0xFF2A1420, 0xFF3A1C2C, 0xFF4D2539, 0xFF9A4268, 0xFFFBE9F1, false),
    padLook(0xFFF3EAD8, 0xFFE8DCC3, 0xFFDBCCA8, 0xFFB9A77C, 0xFF2A2418, true),
    padLook(0xFF0A0A0A, 0xFF121212, 0xFF171717, 0xFFF59E0B, 0xFFF5F5F5, false),
    padLook(0xFFFFFFFF, 0xFFF2F2F2, 0xFFE0E0E0, 0xFF111111, 0xFF111111, true),
    padLook(0xFF1B1230, 0xFF271A46, 0xFF35235E, 0xFF7C5CD6, 0xFFEFE9FF, false),
    padLook(0xFF3A3D42, 0xFF464A50, 0xFF52565D, 0xFF8B9098, 0xFFF2F2F2, false),
    // 12..14: sunset brown, ice blue (light), black with green line
    padLook(0xFF2B1608, 0xFF3A1F0D, 0xFF4D2A12, 0xFFE8793A, 0xFFFFEBDD, false),
    padLook(0xFFE8F3FB, 0xFFD6E8F5, 0xFFC3DCEE, 0xFF5B9BD0, 0xFF12263A, true),
    padLook(0xFF07120A, 0xFF0B1A0F, 0xFF0F2214, 0xFF22C55E, 0xFFE6F8EC, false),
)

/** The colours of look [index], or of the chosen look when it is null; without stroke the outlines are clear. */
internal fun padPalette(index: Int? = null): PadPalette {
    val at = (index ?: UiSettings.padIndex()).coerceIn(0, PAD_PALETTES.size - 1)
    val look0 = PAD_PALETTES[at]
    // v0.1.413: Paper in the light look has the soft Mate blue signs in place of the amber
    val look = if ((at == 9 || at == 4) && WhiteLook.on) look0.withAccent(PadBlue) else look0
    return if (padOutlined) look else look.withoutStroke()
}

/** v0.1.455: outlines are drawn only when the build allows them (Features.padOutline) and the person wants them. */
private val padOutlined: Boolean get() = Features.padOutline && UiSettings.padStroke

/** The same look with [accent] signs. */
private fun PadPalette.withAccent(accent: Color): PadPalette = PadPalette(
    panelTop, panelBottom, line, keyFill, keyLine, keyText, area, dot,
    buttonTop, buttonBottom, buttonLine, letter, letterDown, buttonDown, chip, chipSign, swap, drawer,
    accent, modText, hint, resizeDown, tab,
)

/** The same look with clear outlines. */
private fun PadPalette.withoutStroke(): PadPalette = PadPalette(
    panelTop, panelBottom, Color.Transparent, keyFill, Color.Transparent, keyText, area, dot,
    buttonTop, buttonBottom, Color.Transparent, letter, letterDown, buttonDown, chip, chipSign, swap, drawer,
    accent, modText, hint, resizeDown, tab,
)

/** Builds a look from a few colours: [panel], touch [area], [button], [line] (the outline) and [ink]; [light] for a light pad. */
private fun padLook(panel: Long, area: Long, button: Long, line: Long, ink: Long, light: Boolean): PadPalette {
    val p = Color(panel)
    val b = Color(button)
    val l = Color(line)
    val i = Color(ink)
    return PadPalette(
        p, androidx.compose.ui.graphics.lerp(p, Color.Black, 0.2f), l, b, l, i,
        Color(area), l, b, b, l, i.copy(alpha = 0.45f), i.copy(alpha = 0.9f), Color(if (light) 0x47FFB020 else 0x38FFB020),
        b, i, Color(if (light) 0xFFFFE4AA else 0xFF3A2E14), b,
        Color(if (light) 0xFFA86200 else 0xFFFFB020), i, i.copy(alpha = 0.6f), i, p.copy(alpha = 0.95f),
    )
}

private val MoveIcon = listOf("M12 3v18M3 12h18M12 3l-3 3M12 3l3 3M12 21l-3-3M12 21l3-3M3 12l3-3M3 12l3 3M21 12l-3-3M21 12l-3 3")
private val CrossIcon = listOf("M6 6l12 12M18 6L6 18")
private val FoldIcon = listOf("M6 12h12")
private val KeyboardIcon = listOf("M3 6h18v12H3z", "M6.5 9.5h1M10 9.5h1M14 9.5h1M17 9.5h1M7 14.5h10")
private val ExpandIcon = listOf("M14 4h6v6M20 4l-7 7M10 20H4v-6M4 20l7-7")
private val ResizeIcon = listOf("M5 5l14 14M5 12V5h7M19 12v7h-7")
private val BackspaceIcon = listOf("M9 5h12v14H9l-6-7z", "M12 9l6 6M18 9l-6 6")

private fun arrowIcon(kind: PadKind) = listOf(
    when (kind) {
        PadKind.UP -> "M6 15l6-6 6 6"
        PadKind.DOWN -> "M6 9l6 6 6-6"
        PadKind.BACK -> "M15 6l-6 6 6 6"
        else -> "M9 6l6 6-6 6"
    },
)

/** What is happening on the pad right now. */
internal class PadLook(
    val pressed: Set<PadKind> = emptySet(),
    val touched: Boolean = false,
    val wheelTurn: Float = 11f,
    val wheelDirection: Int = 0,
    val wheelStyle: Int = 0,
    /** Shift, Ctrl and Alt: 0 off, 1 for the next action, 2 locked. */
    val mods: List<Int> = emptyList(),
    /** A pad look shown as a sample (null = the chosen one). */
    val colour: Int? = null,
)

private fun Modifier.at(r: PadRect): Modifier = this.offset(r.x.dp, r.y.dp).size(r.w.dp, r.h.dp)

private fun padText(size: Float, color: Color) = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)

/** Draws one pad. */
@Composable
internal fun PadBody(sheet: PadSheet, look: PadLook) {
    Box(Modifier.size(sheet.width.dp, sheet.height.dp)) {
        val dock = sheet.form == PadForm.DOCK
        val shape = RoundedCornerShape(if (dock) 0.dp else 16.dp)
        val c = padPalette(look.colour)
        sheet.panels.forEach { panel ->
            Box(
                Modifier.at(panel).clip(shape)
                    .background(Brush.verticalGradient(listOf(c.panelTop, c.panelBottom)))
                    .border(1.dp, c.line, shape),
            )
        }
        // The dotted area first: keys may lie on it
        sheet.keys.sortedBy { if (it.kind == PadKind.DOTS) 0 else 1 }.forEach { PadKeyView(it, look) }
        if (dock) {
            sheet.find(PadKind.SWAP)?.let { r ->
                BasicText(t("Keyboard", "কিবোর্ড"), modifier = Modifier.offset((r.x + r.w + 7f).dp, (r.y + 2f).dp), maxLines = 1, style = padText(10.5f, c.hint))
            }
        }
    }
}

@Composable
private fun PadKeyView(key: PadKeyAt, look: PadLook) {
    val r = key.rect
    val down = key.kind in look.pressed
    val c = padPalette(look.colour)
    when (key.kind) {
        PadKind.GRIP -> Row(Modifier.at(r), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            SvgIcon(MoveIcon, 12.dp, c.accent, 2f)
            if (r.w >= 30f) Box(Modifier.padding(start = 4.dp).size(minOf(30f, r.w - 18f).dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.line))
        }
        PadKind.CLOSE, PadKind.FOLD -> Box(
            Modifier.at(r).clip(RoundedCornerShape(50)).background(
                if (down) (if (key.kind == PadKind.CLOSE) Color(0xFFFF453A) else PadAmber) else c.chip,
            ),
            contentAlignment = Alignment.Center,
        ) {
            val sign = if (!down) c.chipSign else if (key.kind == PadKind.FOLD) PadInk else Color.White
            SvgIcon(if (key.kind == PadKind.CLOSE) CrossIcon else FoldIcon, 10.dp, sign, 3f)
        }
        PadKind.SWAP, PadKind.DRAWER -> Box(
            Modifier.at(r).clip(RoundedCornerShape(6.dp)).background(if (down) PadAmber else if (key.kind == PadKind.SWAP) c.swap else c.drawer),
            contentAlignment = Alignment.Center,
        ) { SvgIcon(if (key.kind == PadKind.SWAP) KeyboardIcon else ExpandIcon, 14.dp, if (down) PadInk else c.accent, 1.9f) }
        // Dragged to change the size of the pad. A true circle like the other keys of the bar; the touch area stays wider.
        PadKind.RESIZE -> Box(Modifier.at(r), contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier.size(minOf(r.w, r.h).dp).clip(RoundedCornerShape(50)).background(if (down) c.resizeDown else if (padBlue()) Color.Transparent else PadAmber),
                contentAlignment = Alignment.Center,
            ) { SvgIcon(ResizeIcon, if (padBlue()) 16.dp else 13.dp, if (padBlue()) PadBlue else if (down && c.resizeDown != Color.White) PadAmber else PadInk, 2.6f) }
        }
        PadKind.LEFT, PadKind.RIGHT -> {
            val cap = RoundedCornerShape(12.dp)
            // The letters swap when the main button is set to the right side
            val name = if ((key.kind == PadKind.LEFT) != UiSettings.mouseRight) "L" else "R"
            Box(
                Modifier.at(r).clip(cap).background(Brush.verticalGradient(listOf(c.buttonTop, c.buttonBottom)))
                    .background(if (down) c.buttonDown else Color.Transparent).border(1.dp, c.buttonLine, cap),
                contentAlignment = Alignment.Center,
            ) { BasicText(name, style = padText(13f, if (down) c.letterDown else c.letter)) }
        }
        PadKind.WHEEL -> Box(Modifier.at(r), contentAlignment = Alignment.Center) {
            WheelBody(look.wheelStyle, look.wheelTurn, look.wheelDirection, Modifier)
        }
        PadKind.DOTS -> {
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier.at(r).clip(shape).background(c.area).border(1.dp, if (look.touched && padOutlined) PadAmber.copy(alpha = 0.6f) else c.line, shape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val step = 13.dp.toPx()
                    var y = step / 2f
                    while (y < size.height) {
                        var x = step / 2f
                        while (x < size.width) {
                            drawCircle(c.dot, radius = 1.1.dp.toPx(), center = Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
                SvgIcon(MoveIcon, 20.dp, c.accent, 2f)
            }
        }
        PadKind.UP, PadKind.DOWN, PadKind.BACK, PadKind.FORWARD -> KeyCap(r, down, c) { ink -> SvgIcon(arrowIcon(key.kind), 15.dp, ink, 2.6f) }
        PadKind.SHIFT, PadKind.CTRL, PadKind.ALT -> {
            val mod = key.kind.mod ?: ModKey.SHIFT
            val on = look.mods.getOrElse(mod.ordinal) { 0 }
            val cap = RoundedCornerShape(9.dp)
            Box(
                Modifier.at(r).clip(cap).background(if (on == 2) PadAmber else c.keyFill).then(if (on == 1) Modifier.background(PadAmber.copy(alpha = 0.35f)) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    when (mod) { ModKey.SHIFT -> "Shift"; ModKey.CTRL -> "Ctrl"; ModKey.ALT -> "Alt" }, maxLines = 1,
                    style = padText(11f, if (on == 2) PadInk else if (on == 1) c.accent else c.modText),
                )
            }
        }
        PadKind.ENTER, PadKind.TAB, PadKind.ESC, PadKind.HOME, PadKind.END, PadKind.DEL -> KeyCap(r, down, c) { ink ->
            val name = when (key.kind) {
                PadKind.ENTER -> "Enter"
                PadKind.TAB -> "Tab"
                PadKind.ESC -> "Esc"
                PadKind.HOME -> "Home"
                PadKind.END -> "End"
                else -> "Del"
            }
            BasicText(name, maxLines = 1, style = padText(if (r.w < 32f) 8.5f else 10.5f, ink))
        }
        PadKind.BACKSPACE -> KeyCap(r, down, c) { ink -> SvgIcon(BackspaceIcon, 15.dp, ink, 1.9f) }
        PadKind.EXPAND -> KeyCap(r, down, c) { ink -> SvgIcon(ExpandIcon, 15.dp, ink, 2f) }
        PadKind.CUT, PadKind.COPY, PadKind.PASTE, PadKind.UNDO, PadKind.REDO, PadKind.ALL -> KeyCap(r, down, c) { ink ->
            val icon = when (key.kind) {
                PadKind.CUT -> MenuIcons.Cut
                PadKind.COPY -> MenuIcons.Copy
                PadKind.PASTE -> MenuIcons.Paste
                PadKind.UNDO -> MenuIcons.Undo
                PadKind.REDO -> MenuIcons.Redo
                else -> MenuIcons.SelectAll
            }
            SvgIcon(icon, 15.dp, if (down) ink else c.accent, 1.9f)
        }
    }
}

@Composable
private fun KeyCap(r: PadRect, down: Boolean, c: PadPalette, content: @Composable (Color) -> Unit) {
    val cap = RoundedCornerShape(8.dp)
    Box(
        Modifier.at(r).clip(cap).background(if (down) PadAmber else c.keyFill).border(1.dp, c.keyLine, cap),
        contentAlignment = Alignment.Center,
    ) { content(if (down) PadInk else c.keyText) }
}

/** Angles (degrees, -180..180) of the 16 ridges of the wheel after it was turned by [turn]. */
private fun ridgeAngles(turn: Float): List<Float> = (0 until 16).map { k ->
    var angle = (k * 22.5f + turn) % 360f
    if (angle > 180f) angle -= 360f
    if (angle < -180f) angle += 360f
    angle
}

/**
 * The wheel between the buttons, seen from above: [style] 0 grey ribs, 1 amber gear, 2 lines of light. [turn] (degrees)
 * rolls its ridges; [direction] (-1 up, 1 down, 0 still) lights the rim and the arrow on that end.
 */
@Composable
internal fun WheelBody(style: Int, turn: Float, direction: Int, modifier: Modifier) {
    Canvas(modifier.size(24.dp, 52.dp)) {
        val u = 1.dp.toPx()
        val outer = CornerRadius(size.width / 2f)
        drawRoundRect(Color(0xFF08080A), cornerRadius = outer)
        // v0.1.368: the grey outline of the wheel belongs to the outlines switch; the amber glow while it turns stays
        if (direction != 0) drawRoundRect(PadAmber.copy(alpha = 0.16f), cornerRadius = outer)
        else if (padOutlined) drawRoundRect(Color(0xFF55555E), cornerRadius = outer, style = Stroke(width = u))
        val inset = 3f * u
        val inner = Size(size.width - 2f * inset, size.height - 2f * inset)
        val barrel = Path().apply { addRoundRect(RoundRect(Rect(Offset(inset, inset), inner), CornerRadius(inner.width / 2.6f))) }
        clipPath(barrel) { wheelSurface(style, turn, direction, u, inset, inner) }
        // Gear teeth on both sides move with the surface
        if (style == 1) {
            for (angle in ridgeAngles(turn)) {
                if (abs(angle) > 70f) continue
                val facing = cos(angle * PI.toFloat() / 180f)
                val y = size.height / 2f + inner.height / 2f * sin(angle * PI.toFloat() / 180f)
                for (x in floatArrayOf(inset - 1.7f * u, inset + inner.width - 0.1f * u)) {
                    drawRect(PadAmber.copy(alpha = facing), Offset(x, y + 1.6f * u * facing), Size(1.8f * u, 3.4f * u * facing))
                }
            }
        }
        if (direction != 0) {
            val cx = size.width / 2f
            val y = if (direction > 0) size.height - 7f * u else 7f * u
            val tipUp = direction * 1.8f * u
            val arrow = Path().apply { moveTo(cx - 4f * u, y - tipUp); lineTo(cx, y + tipUp); lineTo(cx + 4f * u, y - tipUp) }
            drawPath(arrow, Color.Black.copy(alpha = 0.7f), style = Stroke(width = 3.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(arrow, Color(0xFFFFD27A), style = Stroke(width = 1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.wheelSurface(style: Int, turn: Float, direction: Int, u: Float, inset: Float, inner: Size) {
    val stops: Array<Pair<Float, Color>> = when (style) {
        1 -> arrayOf(
            0f to Color(0xFF2A1900), 0.2f to Color(0xFF8A5700), 0.45f to Color(0xFFFFB020), 0.52f to Color(0xFFFFE3A8),
            0.62f to Color(0xFFE89A10), 0.84f to Color(0xFF7A4B00), 1f to Color(0xFF241500),
        )
        2 -> arrayOf(0f to Color(0xFF050506), 0.5f to Color(0xFF1D1A14), 1f to Color(0xFF050506))
        else -> arrayOf(0f to Color(0xFF0B0B0D), 0.22f to Color(0xFF2C2C32), 0.5f to Color(0xFF6A6A74), 0.78f to Color(0xFF2C2C32), 1f to Color(0xFF0B0B0D))
    }
    drawRect(Brush.verticalGradient(*stops, startY = inset, endY = inset + inner.height), Offset(inset, inset), inner)
    val middle = size.height / 2f
    val radius = inner.height / 2f
    // Only the ridges facing up are seen, narrower towards the ends
    for (angle in ridgeAngles(turn)) {
        if (abs(angle) > 84f) continue
        val facing = cos(angle * PI.toFloat() / 180f)
        val y = middle + radius * sin(angle * PI.toFloat() / 180f)
        when (style) {
            1 -> {
                val thick = 2.4f * u * facing
                val bend = 1.6f * u * facing
                val ridge = Path().apply {
                    moveTo(inset, y - thick / 2f)
                    quadraticTo(size.width / 2f, y - thick / 2f + bend, inset + inner.width, y - thick / 2f)
                    lineTo(inset + inner.width, y + thick / 2f)
                    quadraticTo(size.width / 2f, y + thick / 2f + bend, inset, y + thick / 2f)
                    close()
                }
                drawPath(ridge, Color(0xFF3A2300).copy(alpha = 0.45f + 0.5f * facing))
                val shine = Path().apply {
                    moveTo(inset, y + thick / 2f + 0.2f * u)
                    quadraticTo(size.width / 2f, y + thick / 2f + bend + 0.2f * u, inset + inner.width, y + thick / 2f + 0.2f * u)
                }
                drawPath(shine, Color(0xFFFFF1CC).copy(alpha = 0.8f * facing), style = Stroke(width = 0.55f * u * facing))
            }
            2 -> {
                val thick = 1.7f * u * facing
                val glow = if (direction != 0) 1f else 0.5f
                drawRect(PadAmber.copy(alpha = 0.28f * glow * facing), Offset(inset + 1.5f * u, y - thick * 1.4f), Size(inner.width - 3f * u, thick * 2.8f))
                drawRect(PadAmber.copy(alpha = (0.5f + 0.5f * glow) * facing), Offset(inset + 2.5f * u, y - thick / 2f), Size(inner.width - 5f * u, thick))
                drawRect(Color(0xFFFFE6B0).copy(alpha = facing * facing), Offset(inset + 3f * u, y - thick / 4f), Size(inner.width - 6f * u, thick / 2f))
            }
            else -> {
                val thick = 2.7f * u * facing
                drawRect(Color(0xFF0A0A0C).copy(alpha = 0.35f + 0.6f * facing), Offset(inset, y - thick / 2f), Size(inner.width, thick))
                drawRect(Color.White.copy(alpha = 0.3f * facing), Offset(inset, y + thick / 2f), Size(inner.width, 0.8f * u * facing))
            }
        }
    }
    drawRect(
        Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0.62f), 0.3f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.62f),
            startX = inset, endX = inset + inner.width,
        ),
        Offset(inset, inset), inner,
    )
}

/** The frame and handles shown while the pad is being resized. */
@Composable
internal fun ResizeFrame(width: Float, height: Float) {
    Canvas(Modifier.size(width.dp, height.dp)) {
        val u = 1.dp.toPx()
        drawRoundRect(Color(0xFF000000).copy(alpha = 0.35f), cornerRadius = CornerRadius(16f * u))
        drawRoundRect(
            PadAmber, Offset(u, u), Size(size.width - 2f * u, size.height - 2f * u), CornerRadius(15f * u),
            style = Stroke(width = 2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * u, 5f * u))),
        )
        val bar = 34f * u
        val thick = 7f * u
        drawRoundRect(PadAmber, Offset(0f, (size.height - bar) / 2f), Size(thick, bar), CornerRadius(thick / 2f))
        drawRoundRect(PadAmber, Offset(size.width - thick, (size.height - bar) / 2f), Size(thick, bar), CornerRadius(thick / 2f))
        drawRoundRect(PadAmber, Offset((size.width - bar) / 2f, 0f), Size(bar, thick), CornerRadius(thick / 2f))
        // The corner marks follow the outline, so that they never run into the round keys in the top corners
        val corner = Stroke(width = 3f * u, cap = StrokeCap.Round)
        val turn = Size(30f * u, 30f * u)
        drawArc(PadAmber, 195f, 60f, false, Offset(u, u), turn, style = corner)
        drawArc(PadAmber, 285f, 60f, false, Offset(size.width - 31f * u, u), turn, style = corner)
    }
}

/** A small picture of a pad design for the settings page: the real pad, drawn at a smaller scale. */
@Composable
internal fun PadPicture(form: PadForm, scale: Float, options: PadOptions = PadOptions(), colour: Int? = null) {
    val density = LocalDensity.current
    val size = PadSheets.standard(form)
    val sheet = PadSheets.sheet(form, size.w, size.h, options)
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
        PadBody(sheet, PadLook(wheelStyle = UiSettings.wheelStyle, colour = colour))
    }
}

/** A folded pad: a small round button with a pointer on it. */
@Composable
internal fun PadBubble() {
    val round = RoundedCornerShape(50)
    val c = padPalette()
    Box(
        Modifier.size(52.dp).clip(round).background(Brush.verticalGradient(listOf(c.panelTop, c.panelBottom))),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(listOf("M6 3l13 8-6 1.2-3 6z"), 24.dp, c.accent, 1.6f, fill = true) }
}

/** A pad hidden at an edge: a thin tab that brings it back. */
@Composable
internal fun PadTab(leftEdge: Boolean) {
    val shape = if (leftEdge) RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp) else RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
    Box(
        Modifier.size(18.dp, 76.dp).clip(shape).background(padPalette().tab),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(listOf(if (leftEdge) "M9 6l6 6-6 6" else "M15 6l-6 6 6 6"), 14.dp, padPalette().accent, 2.6f) }
}

/** A short looping picture of one extra feature (1 to 8), 220 x 86 dp. */
@Composable
internal fun FeaturePreview(feature: Int) {
    val loop = rememberInfiniteTransition(label = "feature")
    val p by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "p")
    // Rises from 0 to 1 and falls back once in every loop
    val wave = (1f - cos(p * 2f * PI.toFloat())) / 2f
    val box = RoundedCornerShape(12.dp)
    Box(Modifier.size(220.dp, 86.dp).clip(box).background(Color(0xFF0C0C0E))) {
        if (feature == 2 || feature == 3) {
            val kinds = if (feature == 2) listOf(PadKind.ESC, PadKind.TAB, PadKind.HOME, PadKind.END, PadKind.DEL, PadKind.BACKSPACE)
            else listOf(PadKind.CUT, PadKind.COPY, PadKind.PASTE, PadKind.UNDO, PadKind.REDO, PadKind.ALL)
            val lit = (p * kinds.size).toInt().coerceIn(0, kinds.size - 1)
            kinds.forEachIndexed { i, kind ->
                PadKeyView(PadKeyAt(kind, PadRect(8f + i * 34.5f, 29f, 32f, 28f)), PadLook(pressed = if (i == lit) setOf(kind) else emptySet()))
            }
        } else {
            Canvas(Modifier.fillMaxSize()) { featureDrawing(feature, p, wave) }
        }
    }
}

private fun DrawScope.miniPointer(x: Float, y: Float) {
    val u = 1.dp.toPx()
    val arrow = Path().apply { moveTo(x, y); lineTo(x + 13f * u, y + 6.5f * u); lineTo(x + 7.5f * u, y + 8f * u); lineTo(x + 5f * u, y + 14f * u); close() }
    drawPath(arrow, PadAmber)
}

private fun DrawScope.featureDrawing(feature: Int, p: Float, wave: Float) {
    val u = 1.dp.toPx()
    fun box(x: Float, y: Float, w: Float, h: Float, color: Color, radius: Float = 10f, alpha: Float = 1f) =
        drawRoundRect(color.copy(alpha = alpha), Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(radius * u))
    val body = Color(0xFF2A2A2F)
    when (feature) {
        // Fold away: the pad shrinks into a bubble
        1 -> {
            val w = 70f - 40f * wave
            val h = 70f - 40f * wave
            box(110f - w / 2f, 43f - h / 2f, w, h, body, 10f + 20f * wave)
            drawCircle(PadAmber, radius = (4f + 6f * wave) * u, center = Offset(110f * u, 43f * u))
        }
        // Fine pointer with a magnifier
        4 -> {
            val x = 60f + 70f * p
            for (i in 0 until 6) box(30f + i * 28f, 50f, 18f, 18f, Color(0xFF3A3A42), 4f)
            miniPointer(x * u, 52f * u)
            drawCircle(Color(0xFF1D1D21), radius = 20f * u, center = Offset((x + 4f) * u, 24f * u))
            drawCircle(PadAmber, radius = 20f * u, center = Offset((x + 4f) * u, 24f * u), style = Stroke(width = 2f * u))
            box(x - 8f, 14f, 24f, 20f, Color(0xFF5A5A64), 5f)
        }
        // Fades while it rests
        5 -> {
            val a = 1f - 0.75f * wave
            box(76f, 10f, 68f, 66f, body, 12f, a)
            box(84f, 18f, 22f, 16f, Color(0xFF55555E), 5f, a)
            box(114f, 18f, 22f, 16f, Color(0xFF55555E), 5f, a)
            box(84f, 40f, 52f, 28f, Color(0xFF101013), 6f, a)
        }
        // Hides at the edge and leaves a tab
        6 -> {
            val x = 90f + 118f * wave
            box(x, 10f, 62f, 66f, body, 12f)
            if (x > 170f) box(212f, 26f, 6f, 34f, PadAmber, 3f)
        }
        // Two fingers tap: the right-click menu appears
        7 -> {
            box(14f, 12f, 108f, 62f, Color(0xFF17171B), 10f)
            val tap = p < 0.35f || (p > 0.45f && p < 0.5f)
            val a = if (tap) 0.75f else 0.2f
            drawCircle(Color.White.copy(alpha = a), radius = 11f * u, center = Offset(52f * u, 43f * u))
            drawCircle(Color.White.copy(alpha = a), radius = 11f * u, center = Offset(86f * u, 43f * u))
            if (p > 0.35f) {
                box(140f, 12f, 64f, 62f, Color(0xFF242428), 8f)
                for (i in 0 until 4) box(148f, 20f + i * 13f, 44f, 5f, Color(0xFFD8D8D4), 2.5f)
            }
        }
        // The pointer jumps to the nearest key
        else -> {
            box(58f, 20f, 46f, 46f, Color(0xFF3A3A42), 12f)
            box(132f, 20f, 46f, 46f, Color(0xFF3A3A42), 12f)
            val caught = p > 0.55f
            val x = if (caught) 81f else 30f + p * 60f
            val y = if (caught) 43f else 70f - p * 30f
            if (caught) drawRoundRect(PadAmber.copy(alpha = 0.4f), Offset(54f * u, 16f * u), Size(54f * u, 54f * u), CornerRadius(15f * u))
            miniPointer(x * u, y * u)
        }
    }
}
