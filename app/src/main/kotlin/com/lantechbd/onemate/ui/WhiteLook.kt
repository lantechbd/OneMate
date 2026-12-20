package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// v0.1.361: the white light look. It is the standard look of the app after install: a plain white page, an LCD-green
// answer box, charcoal number keys on Basic and Convert, and solid coloured keys with white signs on Scientific and
// on the Expand keyboard. Every colour here was copied from the approved sample pictures (Basic "Classic White",
// Convert "Classic White", Scientific "S2.1 Solid aligned", Expand "White").
// ---------------------------------------------------------------------------------------------
internal object WhiteLook {
    /** True while the standard light look with Keyboard 2 is shown (no app theme, no skin, Keyboard 1 off). */
    val on: Boolean get() = !UiSettings.shownDark && !K1.active && AppThemes.active == null && SKINS[UiSettings.shownSkin] == null

    /** The page behind the calculator. */
    val Page = Color(0xFFFFFFFF)
    /** The answer box and the text in it. */
    val Lcd = Color(0xFFD9E2D3)
    val LcdInk = Color(0xFF18251B)
    /** Number keys of Basic and Convert (white signs). */
    val Digit = Color(0xFF25272C)
    /** Operator keys and switched-on pills: the bright amber of the dark look, so the keys stand out on white. */
    val Amber = Color(0xFFFFB020)
    /** DEG / RAD / GRAD, INV, S-D and Expand boxes of the Scientific strip. */
    val Chip = Color(0xFFECEEF1)
    /** Small second-function labels in the corner of a solid key. */
    val Corner = Color(0xFFFFE3A8)
    /** The four squares on a solid teal key. */
    val GridOnSolid = Color(0xFFFFC552)

    /** The bright amber while this look is on, else the accent colour of the theme. */
    val keyAmber: Color get() = if (on) Amber else GColors.Amber

    /** The answer box of this look: LCD green with a soft shade under its upper edge (no outline). */
    fun lcd(shape: Shape): Modifier = Modifier.clip(shape).background(Lcd).drawBehind {
        val h = 7.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(Color(0x261E2D1E), Color.Transparent), 0f, h), Offset.Zero, Size(size.width, h))
    }
}
