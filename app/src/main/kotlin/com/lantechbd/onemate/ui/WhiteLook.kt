package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// v0.1.362: the simple light look ("M" samples). It is the standard look of the app after install: a soft grey page, no
// box around the answer, white number keys with a soft shadow, light grey operator keys, a blue "=" key and small white
// editing keys with coloured signs. Every colour here was copied from the approved sample pictures
// (Basic M1, Scientific M2.4, Expand M2.4, Convert M3).
// ---------------------------------------------------------------------------------------------
internal object WhiteLook {
    /** True while the standard light look with Keyboard 2 is shown (no app theme, no skin, Keyboard 1 off). */
    val on: Boolean get() = !UiSettings.shownDark && !K1.active && AppThemes.active == null && SKINS[UiSettings.shownSkin] == null

    /** The page behind the calculator. */
    val Page = Color(0xFFF5F6F7)
    /** The ink of the answer (no box around it). */
    val LcdInk = Color(0xFF22252B)
    /** The typed-line hint of the Convert page and other quiet texts. */
    val Muted = Color(0xFF8A8F98)
    /** Number keys: white. The value differs from pure white by one step so the key styles can recognise this look. */
    val Num = Color(0xFFFFFFFE)
    /** The sign on a white key. */
    val NumInk = Color(0xFF2A2D33)
    /** Softer ink for the small editing signs (grid, undo, redo, M, CE). */
    val SoftInk = Color(0xFF4A4F59)
    /** Operator keys. */
    val Op = Color(0xFFE4E6EA)
    /** The equals key and every switched-on pill. */
    val Blue = Color(0xFF4D8DF7)
    /** The equals key (v0.1.386, sample E105): the soft blue of the Next key, with a blue sign ([BlueDeep]). */
    val EqSoft = Color(0xFFE3ECFD)
    /** SHIFT while it is on (v0.1.369). */
    val BlueDeep = Color(0xFF2F6FDB)
    /** Soft tint of the function keys of Scientific and Expand. */
    // v0.1.373: white like the small keys of Basic (was the blue-grey E6E9F0; samples E39, E41)
    val Fn = Color(0xFFFFFFFE)
    /** A function key that is switched on (Norm, Fix, ENG, STO). */
    val FnOn = Color(0xFFCBD5F3)
    /** AC, backspace (and CE on Expand). */
    val Red = Color(0xFFE0443F)
    /** Coloured signs on the small white keys (brackets, percent, plus-minus, the Convert units). */
    // v0.1.397 (samples E138, E139): the blue of the "=" sign (was the amber-brown B86E00)
    val SignInk = Color(0xFF2F6FDB)
    /** Small second-function labels in the corner of a key. */
    val CornerGrey = Color(0xFF8A8F98)
    /** v0.1.364: the thin lines of the expanded Scientific keyboard. */
    // v0.1.373: half as strong (was 9AA0AA; sample E38)
    val ExpandLine = Color(0xFFC7CBD1)
    /** The word of the open page in the top row, and the other page words. */
    val PageOpen = Color(0xFF16181C)
    val PageOther = Color(0xFF8A8F98)
    /** DEG / RAD / GRAD, INV, S-D and Expand boxes of the Scientific strip. */
    // v0.1.373: white (sample E40)
    val Chip = Color(0xFFFFFFFE)
    /** The bright amber (kept for the few places that still use it). */
    val Amber = Color(0xFFFFB020)
    val Digit = Color(0xFF25272C)

    /**
     * v0.1.397 (samples E137.1, E138-E141): the accent of the calculator pages: the blue of the "=" sign in the simple
     * light look ("Mate", the shortcut and menu signs, the auto-rotate mark, the side dots, the expand arrows, the page dots), the
     * app accent in every other look.
     */
    val Accent: Color get() = if (on) BlueDeep else GColors.Amber
    /** v0.1.397 (sample E135.1): second-function labels in the key corners: the SHIFT blue, 20% lighter. */
    val CornerBlue = Color(0xFF598CE2)
    /** v0.1.397 (sample E134-A): the words of the Scientific function keys, softer and a little smaller. */
    const val FnWordScale = 0.92f
}

/** A white key's soft shadow (the two-layer look of the samples). */
internal fun Modifier.whiteSoft(shape: Shape): Modifier = this.shadow(3.dp, shape, false, Color(0x1A141820), Color(0x29141820))

/** v0.1.455 (approved samples A1, C1): the soft shadow of a white tile, 0 2dp 9dp at 10 %, painted like [whiteLift]. */
internal fun Modifier.whiteTile(shape: Shape): Modifier =
    if (android.os.Build.VERSION.SDK_INT >= 28) this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }.asAndroidPath()
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            setShadowLayer(6.dp.toPx(), 0f, 2.dp.toPx(), android.graphics.Color.argb(0x1E, 0x1E, 0x28, 0x3C))
        }
        onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawPath(path, paint) } }
    } else this.shadow(3.dp, shape, false, Color(0x1A141820), Color(0x29141820))

/** v0.1.414.1: a clearer soft shadow for white boxes that sit on a white card (the Circuit Lab blocks), as in sample E187. */
internal fun Modifier.whiteLift(shape: Shape): Modifier =
    // v0.1.417.1: the elevation shadow came out too faint on the phone (Android dims its colour), so the boxes did not stand
    // out. From Android 9 the shadow is painted directly, like the approved samples: 0 4dp 14dp, dark blue-grey at 14 %.
    if (android.os.Build.VERSION.SDK_INT >= 28) this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }.asAndroidPath()
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            setShadowLayer(7.dp.toPx(), 0f, 4.dp.toPx(), android.graphics.Color.argb(0x24, 0x1E, 0x28, 0x3C))
        }
        onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawPath(path, paint) } }
    } else this.shadow(7.dp, shape, false, Color(0x24141820), Color(0x3D141820))

/** v0.1.419 (sample ST2): the amber of the Settings pages is the Mate blue in the light look. */
internal val SetAmber: Color get() = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber
internal val SetAmberText: Color get() = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText
/** v0.1.419: an outline colour of the Settings pages; the light look draws no outlines. */
internal fun setEdge(c: Color): Color = if (WhiteLook.on) Color.Transparent else c

/**
 * v0.1.455 (the owner's rule: no outline anywhere in the app). The box that is chosen or typed in is shown by a soft fill: blue in the light
 * look, faint amber in the others. It goes after the fill of the box and keeps inside its clip.
 */
internal fun Modifier.chosen(on: Boolean): Modifier = if (on) this.background(if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber.copy(alpha = 0.24f)) else this

/** v0.1.455: a small tick in the upper right corner of a chosen picture; on a colour dot ([middle]) it stands in the middle. */
internal fun Modifier.chosenTick(on: Boolean, middle: Boolean = false): Modifier = if (!on) this else this.drawWithContent {
    drawContent()
    val r = (if (middle) minOf(size.width, size.height) * 0.34f else 10.dp.toPx())
    val c = if (middle) androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f) else androidx.compose.ui.geometry.Offset(size.width - r - 6.dp.toPx(), r + 6.dp.toPx())
    val round = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber
    drawCircle(if (middle) Color.White else round, r, c)
    val tick = androidx.compose.ui.graphics.Path().apply { moveTo(c.x - r * 0.45f, c.y + r * 0.02f); lineTo(c.x - r * 0.1f, c.y + r * 0.38f); lineTo(c.x + r * 0.5f, c.y - r * 0.35f) }
    drawPath(tick, if (middle) Color(0xFF22252B) else if (WhiteLook.on) Color.White else GColors.Ink, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.24f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

/** v0.1.415: a white box with a light shadow, in place of a grey fill (no stroke). */
internal fun Modifier.whiteBox(shape: Shape): Modifier = this.whiteLift(shape).clip(shape).background(Color(0xFFFFFFFE))

/** The blue "=" key's shadow. */
internal fun Modifier.blueGlow(shape: Shape): Modifier = this.shadow(6.dp, shape, false, Color(0x473C78F0), Color(0x473C78F0))

/**
 * v0.1.392: a tap anywhere on a search box (not only on its words) puts the cursor in the field and opens the keyboard.
 * Put it on the box that holds the field; give the field itself `.focusRequester(req)`.
 */
@androidx.compose.runtime.Composable
internal fun Modifier.focusOnTap(req: androidx.compose.ui.focus.FocusRequester): Modifier {
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val source = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    return this.then(Modifier.clickable(interactionSource = source, indication = null) { req.requestFocus(); keyboard?.show() })
}

/**
 * v0.1.392 (pinned rule, ONEMATE_DESIGN_RULES.md): a button that was filled amber is soft blue in the light look, with blue
 * words and icons ([AccentInk]); every other look keeps the amber fill and its old ink.
 */
internal val AccentFill: Color get() = if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber

/** v0.1.455: the place of a tick that is not set, round or square, without an outline: soft blue in the light look, a faint tint otherwise. */
internal val RestFill: Color get() = if (WhiteLook.on) WhiteLook.EqSoft else GColors.TextPrimary.copy(alpha = 0.16f)

/** The words and icons on an [AccentFill] button: blue in the light look, the old dark ink otherwise. */
internal val AccentInk: Color get() = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink

/** v0.1.393: a chosen tile or chip that was tinted amber: soft blue in the light look, the amber tint ([alpha]) otherwise. */
internal fun accentTint(alpha: Float): Color = if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber.copy(alpha = alpha)

/** v0.1.393: the words or icon on an [accentTint] tile: blue in the light look, [old] otherwise. */
internal fun accentTintInk(old: Color): Color = if (WhiteLook.on) WhiteLook.BlueDeep else old
