package com.lantechbd.onemate.ui

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.lantechbd.onemate.R

/**
 * The fonts of the app themes (all free Google Fonts under the SIL Open Font License). Most are one variable font file used
 * at three weights; Poppins has a file for each weight. A theme names its font in AppTheme.font; an unknown name gives Inter.
 */
@OptIn(ExperimentalTextApi::class)
internal object ThemeFonts {
    private fun variable(res: Int): FontFamily = FontFamily(
        Font(res, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(res, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(res, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    )

    private val manrope by lazy { variable(R.font.font_manrope) }
    private val jakarta by lazy { variable(R.font.font_plusjakartasans) }
    private val outfit by lazy { variable(R.font.font_outfit) }
    private val sora by lazy { variable(R.font.font_sora) }
    private val nunito by lazy { variable(R.font.font_nunito) }
    private val dmSans by lazy { variable(R.font.font_dmsans) }
    private val spaceGrotesk by lazy { variable(R.font.font_spacegrotesk) }
    private val poppins by lazy {
        FontFamily(
            Font(R.font.font_poppins_regular, FontWeight.Normal),
            Font(R.font.font_poppins_medium, FontWeight.Medium),
            Font(R.font.font_poppins_semibold, FontWeight.SemiBold),
        )
    }

    /** The family for a font name as written in the theme list. */
    fun named(name: String): FontFamily = when (name) {
        "Manrope" -> manrope
        "Plus Jakarta Sans" -> jakarta
        "Outfit" -> outfit
        "Sora" -> sora
        "Poppins" -> poppins
        "Nunito" -> nunito
        "DM Sans" -> dmSans
        "Space Grotesk" -> spaceGrotesk
        else -> BaseInterFamily
    }

    /** The family of the app theme with this number (0 is the standard look, n is AppThemes.all[n - 1]). */
    fun forTheme(index: Int): FontFamily {
        val th = AppThemes.all.getOrNull(index - 1) ?: return BaseInterFamily
        return named(th.font)
    }
}
