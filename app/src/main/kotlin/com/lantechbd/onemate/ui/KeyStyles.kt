package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Keyboard styles: how the keys of the Basic and the Scientific keyboards are drawn. A style changes only the face of a key
// (shape of the corners, fill, edge, shadow). The size and the place of every key stay as they are, so the "0" key
// never moves, in the upright and in the sideways screens alike. Every style follows the light and the dark theme.
// ---------------------------------------------------------------------------------------------

/** The kind of a key: number and dot, operator, or equals. */
enum class KeyRole { DIGIT, OP, EQUALS }

/** Fill of number keys: BRIGHT the plain key colour, CARD a card colour, SOFT a soft grey, NONE no fill, GLASS see-through, CREAM warm. */
enum class DigitFill { BRIGHT, CARD, SOFT, NONE, GLASS, CREAM }

/** Fill of operator keys: GRADIENT amber to dark amber, SOLID amber, TINT a light amber, SAME like a number key (only the sign is amber). */
enum class OpFill { GRADIENT, SOLID, TINT, SAME }

/** The equals key: RING dark with an amber ring, SOLID amber, GRADIENT amber to dark amber, DARK the text colour. */
enum class EqFill { RING, SOLID, GRADIENT, DARK }

/** Shadow under a key: NONE flat, SOFT a light one, RAISED a deeper one, BEVEL a hard lower edge like a real calculator key. */
enum class Depth { NONE, SOFT, RAISED, BEVEL }

/**
 * One look of the keys. [round] makes number keys circles, otherwise they are rounded rectangles with [radius] dp corners.
 * [tinted] colours the groups of the scientific keys (trigonometry, hyperbolic, constants); [classic] is the look before the styles.
 */
class KeyStyle(
    val code: String, val en: String, val bn: String,
    val round: Boolean, val radius: Int,
    val digit: DigitFill, val op: OpFill, val eq: EqFill, val depth: Depth,
    val edge: Boolean = false, val tinted: Boolean = false, val classic: Boolean = false,
    /** Set for a Keyboard 1 design: the keys are then drawn from this design, not from the fields above. */
    val k1: K1Design? = null,
)

internal object KeyStyles {
    /** Until the user chooses: Soft Circles for the Basic keyboard and Sci Tinted for the Scientific keyboard. */
    const val DEFAULT_BASIC = 0
    const val DEFAULT_SCI = 9

    val all: List<KeyStyle> = listOf(
        KeyStyle("1", "Soft Circles", "সফট সার্কেল", true, 0, DigitFill.BRIGHT, OpFill.GRADIENT, EqFill.RING, Depth.SOFT, edge = true, tinted = true),
        KeyStyle("2", "Neumorph Soft", "নিউমরফ সফট", false, 22, DigitFill.SOFT, OpFill.SAME, EqFill.GRADIENT, Depth.RAISED),
        KeyStyle("3", "Glass Aurora", "গ্লাস অরোরা", false, 24, DigitFill.GLASS, OpFill.GRADIENT, EqFill.GRADIENT, Depth.NONE, edge = true),
        KeyStyle("4", "Flat Pro", "ফ্ল্যাট প্রো", false, 16, DigitFill.CARD, OpFill.TINT, EqFill.SOLID, Depth.NONE, edge = true),
        KeyStyle("5", "Minimal", "মিনিমাল", false, 14, DigitFill.NONE, OpFill.SAME, EqFill.SOLID, Depth.NONE, edge = true),
        KeyStyle("6", "Ops Capsule", "অপস ক্যাপসুল", false, 24, DigitFill.BRIGHT, OpFill.GRADIENT, EqFill.DARK, Depth.SOFT),
        KeyStyle("7", "Display Card", "ডিসপ্লে কার্ড", false, 18, DigitFill.NONE, OpFill.TINT, EqFill.SOLID, Depth.NONE),
        KeyStyle("8", "Bento Keys", "বেন্টো কি", false, 22, DigitFill.CARD, OpFill.TINT, EqFill.GRADIENT, Depth.NONE, edge = true, tinted = true),
        KeyStyle("9", "Retro Keys", "রেট্রো কি", false, 12, DigitFill.CREAM, OpFill.SOLID, EqFill.SOLID, Depth.BEVEL),
        KeyStyle("10", "Sci Tinted", "সায়েন্টিফিক টিন্টেড", false, 16, DigitFill.CARD, OpFill.SOLID, EqFill.SOLID, Depth.SOFT, tinted = true),
        KeyStyle("-", "Classic (earlier look)", "ক্লাসিক (আগের চেহারা)", true, 0, DigitFill.BRIGHT, OpFill.SOLID, EqFill.RING, Depth.SOFT, tinted = true, classic = true),
    )

    /** The keyboard styles now chosen for the theme that is on (the dark theme follows the light choice until it gets its own). */
    val basic: KeyStyle get() = if (K1.active) K1.style(K1.design) else all.getOrElse(if (UiSettings.shownDark && UiSettings.basicKeysDark >= 0) UiSettings.basicKeysDark else UiSettings.basicKeys) { all[DEFAULT_BASIC] }
    val sci: KeyStyle get() = if (K1.active) K1.style(K1.design) else all.getOrElse(if (UiSettings.shownDark && UiSettings.sciKeysDark >= 0) UiSettings.sciKeysDark else UiSettings.sciKeys) { all[DEFAULT_SCI] }

    val dark: Boolean get() = UiSettings.shownDark

    /** The colour of a number key (and of the editing capsules in the looks that fill them like number keys). */
    fun digitFill(s: KeyStyle, pal: BarPal = BarPal.live()): Color = if (s.k1 != null) s.k1.key.top else when (s.digit) {
        DigitFill.BRIGHT -> pal.keyDigit
        DigitFill.CARD -> if (pal.dark) pal.high else pal.keyDigit
        DigitFill.SOFT -> if (pal.dark) Color(0xFF202228) else Color(0xFFE9ECF2)
        DigitFill.NONE -> Color.Transparent
        DigitFill.GLASS -> if (pal.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.62f)
        DigitFill.CREAM -> if (pal.dark) Color(0xFF2A2C31) else Color(0xFFF4F1E8)
    }

    /** True when the number keys of [pal] are the white keys of the simple light look. */
    private fun charcoal(pal: BarPal): Boolean = !pal.dark && pal.keyDigit == WhiteLook.Num

    /** The colour of the number on a number key. [old] is what the caller used before the styles. */
    fun digitInk(s: KeyStyle, old: Color, pal: BarPal = BarPal.live()): Color = when {
        s.k1 != null -> s.k1.key.ink
        s.classic -> old
        // An app theme brings its own key colour, so the number is drawn in the text colour of the theme
        s.digit == DigitFill.BRIGHT -> if (AppThemes.active != null) pal.ink else if (charcoal(pal)) WhiteLook.NumInk else pal.onAccent
        s.digit == DigitFill.CARD && charcoal(pal) -> WhiteLook.NumInk
        s.digit == DigitFill.CREAM && !pal.dark -> Color(0xFF2B2A25)
        else -> pal.ink
    }

    /** The fill a caller used for number keys, or the style's own. */
    fun digitBg(s: KeyStyle, old: Color): Color = if (s.classic) old else digitFill(s)

    /** The colour of an operator sign: dark on a solid amber key, amber on a light key. */
    fun opInk(s: KeyStyle, pal: BarPal = BarPal.live()): Color = if (s.k1 != null) s.k1.op.ink else if (charcoal(pal)) WhiteLook.NumInk else if (s.classic || s.op == OpFill.GRADIENT || s.op == OpFill.SOLID) pal.onAccent else pal.amberText

    /** The colour of the equals sign. */
    fun eqInk(s: KeyStyle, pal: BarPal = BarPal.live()): Color = when {
        s.k1 != null -> s.k1.eq.ink
        // Simple light look: a blue sign on the soft blue key (v0.1.386, sample E105)
        charcoal(pal) -> WhiteLook.BlueDeep
        s.classic || s.eq == EqFill.RING -> pal.amber
        s.eq == EqFill.DARK -> pal.bg
        else -> pal.onAccent
    }

    /** Fill of the equals key as a caller should pass it to a key (for the ring look the dark key colour, as before). */
    fun eqBase(s: KeyStyle, pal: BarPal = BarPal.live()): Color = if (charcoal(pal)) WhiteLook.EqSoft else if (s.classic || s.eq == EqFill.RING) pal.card else pal.amber

    /** True when the equals key is drawn with an amber ring. */
    fun eqRing(s: KeyStyle, pal: BarPal = BarPal.live()): Boolean = (s.classic || s.eq == EqFill.RING) && !charcoal(pal)

    private fun amberBrush(pal: BarPal): Brush = Brush.linearGradient(listOf(pal.amber, lerp(pal.amber, Color(0xFF8A3A00), 0.28f)))

    private fun edgeColor(pal: BarPal): Color = if (pal.dark) Color.White.copy(alpha = 0.07f) else Color(0xFFEFF2F7)

    /** Fill and ink of a scientific function key; [tint] is the group colour pair of the key (or null) and [on] a key that is switched on. */
    fun sciFill(s: KeyStyle, on: Boolean, tint: Pair<Color, Color>?): Color =
        if (on) (if (WhiteLook.on) WhiteLook.FnOn else GColors.Amber) else if (s.k1 != null) (tint?.first ?: K1.misc.fill) else if (s.classic) tint?.first ?: GColors.SurfaceHigh
        else if (s.tinted && tint != null) tint.first
        else if (s.digit == DigitFill.CARD || s.digit == DigitFill.BRIGHT || s.digit == DigitFill.NONE) GColors.SurfaceHigh
        else digitFill(s)

    /** Ink of a scientific function key. */
    fun sciInk(s: KeyStyle, tint: Pair<Color, Color>?, fallback: Color): Color = if (s.k1 != null) (tint?.second ?: K1.misc.ink) else if (s.classic || (s.tinted && tint != null)) tint?.second ?: fallback else fallback

    /** The shape of the editing capsule rows. */
    fun pillShape(s: KeyStyle, height: androidx.compose.ui.unit.Dp): Shape =
        RoundedCornerShape(if (s.classic || s.round) height / 2 else s.radius.dp.coerceAtMost(height / 2))

    /** The colour of the editing capsule rows. */
    fun pillFill(s: KeyStyle): Color = when {
        s.classic -> GColors.Surface
        s.digit == DigitFill.SOFT || s.digit == DigitFill.GLASS || s.digit == DigitFill.CREAM -> digitFill(s)
        else -> GColors.Surface
    }

    /**
     * Draws the face of a key: shadow, fill and edge for [s]. [base] is the colour the caller asked for (used by the classic look and
     * the ring look of equals). [pressed] darkens the key a little.
     */
    fun face(m: Modifier, s: KeyStyle, role: KeyRole, shape: Shape, base: Color, pressed: Boolean, pal: BarPal = BarPal.live()): Modifier {
        val dark = pal.dark
        // A Keyboard 1 design draws its own face for every kind of key
        if (s.k1 != null) return m.k1Face(when (role) { KeyRole.DIGIT -> s.k1.key; KeyRole.OP -> s.k1.op; KeyRole.EQUALS -> s.k1.eq }, shape, pressed)
        // Simple light look: white number keys with a soft shadow, light grey operators, a blue equals key
        if (charcoal(pal)) {
            var w = when (role) {
                KeyRole.DIGIT -> m.whiteSoft(shape).clip(shape).background(WhiteLook.Num)
                KeyRole.OP -> m.clip(shape).background(WhiteLook.Op)
                KeyRole.EQUALS -> m.whiteSoft(shape).clip(shape).background(WhiteLook.EqSoft)
            }
            if (pressed) w = w.drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = 0.10f)) }
            return w
        }
        if (s.classic) return m.softShadow(shape).clip(shape).background(if (pressed) lerp(base, Color.Black, 0.2f) else base)
        var r = m
        r = when (s.depth) {
            Depth.NONE -> r
            Depth.SOFT -> if (dark) r else r.shadow(5.dp, shape, false, Color(0x33101114), Color(0x44101114))
            Depth.RAISED -> r.shadow(7.dp, shape, false, if (dark) Color(0xB3000000) else Color(0x4D5A6480), if (dark) Color(0xB3000000) else Color(0x4D5A6480))
            Depth.BEVEL -> r.drawBehind {
                drawRoundRect(if (dark) Color(0xFF0E0F11) else Color(0xFFB9B3A1), Offset(0f, 3.dp.toPx()), size, CornerRadius(s.radius.dp.toPx()))
            }
        }
        r = r.clip(shape)
        r = when (role) {
            KeyRole.DIGIT -> r.background(digitFill(s, pal))
            KeyRole.OP -> when (s.op) {
                OpFill.GRADIENT -> r.background(amberBrush(pal))
                OpFill.SOLID -> r.background(pal.amber)
                OpFill.TINT -> r.background(pal.amber.copy(alpha = if (dark) 0.18f else 0.22f))
                OpFill.SAME -> r.background(digitFill(s, pal))
            }
            KeyRole.EQUALS -> when (s.eq) {
                EqFill.RING -> r.background(base)
                EqFill.SOLID -> r.background(pal.amber)
                EqFill.GRADIENT -> r.background(amberBrush(pal))
                EqFill.DARK -> r.background(pal.ink)
            }
        }
        val edged = s.edge && (role == KeyRole.DIGIT || (role == KeyRole.OP && s.op == OpFill.SAME))
        // v0.1.455: no outline (the owner's rule); a key whose own fill would not show gets a faint one in place of the line
        if (edged && (s.digit == DigitFill.NONE || s.digit == DigitFill.GLASS)) r = r.background(edgeColor(pal))
        if (pressed) r = r.drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = 0.16f)) }
        return r
    }
}

// ---------------------------------------------------------------------------------------------
// The choice of a keyboard style in the Settings: a small keyboard for every style, a tap opens a bigger one with Enable.
// ---------------------------------------------------------------------------------------------

/** The name of the keyboard style now chosen, for the line in the Settings. */
internal fun keyStyleName(sci: Boolean): String {
    val s = if (sci) KeyStyles.sci else KeyStyles.basic
    return (if (s.classic) "" else s.code + " · ") + tApp(s.en, s.bn)
}
