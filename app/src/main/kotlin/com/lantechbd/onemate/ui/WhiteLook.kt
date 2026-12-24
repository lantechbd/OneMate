package com.lantechbd.onemate.ui

import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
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
    // v0.1.403 (E161): the Flux Studio light palette: near-white page, ink #142033, grey #52627A, wells #EDF2F9, accent #3F74DE
    val Page = Color(0xFFFFFFFF)
    /** The ink of the answer (no box around it). */
    val LcdInk = Color(0xFF142033)
    /** The typed-line hint of the Convert page and other quiet texts. */
    val Muted = Color(0xFF8A8F98)
    /** Number keys: white. The value differs from pure white by one step so the key styles can recognise this look. */
    val Num = Color(0xFFFFFFFE)
    /** The sign on a white key. */
    val NumInk = Color(0xFF142033)
    /** Softer ink for the small editing signs (grid, undo, redo, M, CE). */
    val SoftInk = Color(0xFF52627A)
    /** Operator keys. */
    val Op = Color(0xFFEDF2F9)
    /** The equals key and every switched-on pill. */
    val Blue = Color(0xFF5E92F0)
    /** The equals key (v0.1.386, sample E105): the soft blue of the Next key, with a blue sign ([BlueDeep]). */
    val EqSoft = Color(0xFFE8F0FE)
    /** SHIFT while it is on (v0.1.369). */
    val BlueDeep = Color(0xFF3F74DE)
    /** Soft tint of the function keys of Scientific and Expand. */
    // v0.1.373: white like the small keys of Basic (was the blue-grey E6E9F0; samples E39, E41)
    val Fn = Color(0xFFFFFFFE)
    /** A function key that is switched on (Norm, Fix, ENG, STO). */
    val FnOn = Color(0xFFCBD5F3)
    /** AC, backspace (and CE on Expand). */
    val Red = Color(0xFFE0443F)
    /** Coloured signs on the small white keys (brackets, percent, plus-minus, the Convert units). */
    // v0.1.397 (samples E138, E139): the blue of the "=" sign (was the amber-brown B86E00)
    val SignInk = Color(0xFF3F74DE)
    /** Small second-function labels in the corner of a key. */
    val CornerGrey = Color(0xFF8A8F98)
    /** v0.1.364: the thin lines of the expanded Scientific keyboard. */
    // v0.1.373: half as strong (was 9AA0AA; sample E38)
    val ExpandLine = Color(0xFFC7CBD1)
    /** The word of the open page in the top row, and the other page words. */
    val PageOpen = Color(0xFF16181C)
    /** v0.1.398 (sample E148-A): the word of the open page in the page-word row: a little less black. */
    val PageWordOpen = Color(0xFF142033)
    /** v0.1.398 (sample E149-A): "Mate" in the logo and the four squares next to it: a lighter blue. */
    val LogoBlue = Color(0xFF3F74DE)
    val PageOther = Color(0xFF8A8F98)
    /** DEG / RAD / GRAD, INV, S-D and Expand boxes of the Scientific strip. */
    // v0.1.373: white (sample E40)
    val Chip = Color(0xFFFFFFFE)
    /** The bright amber (kept for the few places that still use it). */
    val Amber = Color(0xFFFFB020)
    val Digit = Color(0xFF142033)

    /**
     * v0.1.397 (samples E137.1, E138-E141): the accent of the calculator pages: the blue of the "=" sign in the simple
     * light look ("Mate", the four squares, the auto-rotate mark, the side dots, the expand arrows, the page dots), the
     * app accent in every other look.
     */
    val Accent: Color get() = if (on) BlueDeep else GColors.Amber
    /** v0.1.397 (sample E135.1): second-function labels in the key corners: the SHIFT blue, 20% lighter. */
    val CornerBlue = Color(0xFF3F74DE)
    /** v0.1.397 (sample E134-A): the words of the Scientific function keys, softer and a little smaller. */
    const val FnWordScale = 0.92f
}

/** A white key's soft shadow (the two-layer look of the samples). */
// v0.1.403 (E161): the soft blue-grey card shadow of the Flux Studio light style
internal fun Modifier.whiteSoft(shape: Shape): Modifier = this.shadow(5.dp, shape, false, Color(0x1F142033), Color(0x3D142033))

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

/** The words and icons on an [AccentFill] button: blue in the light look, the old dark ink otherwise. */
internal val AccentInk: Color get() = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink

/** v0.1.393: a chosen tile or chip that was tinted amber: soft blue in the light look, the amber tint ([alpha]) otherwise. */
internal fun accentTint(alpha: Float): Color = if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber.copy(alpha = alpha)

/** v0.1.393: the words or icon on an [accentTint] tile: blue in the light look, [old] otherwise. */
internal fun accentTintInk(old: Color): Color = if (WhiteLook.on) WhiteLook.BlueDeep else old

/**
 * v0.1.403 (E161): a card of the light look: the soft blue-grey shadow, the shape and the white surface. Other looks get
 * the shape and their surface colour only, as before.
 */
internal fun Modifier.lightCard(shape: Shape): Modifier =
    (if (WhiteLook.on) this.whiteSoft(shape) else this).clip(shape).background(GColors.Surface)
