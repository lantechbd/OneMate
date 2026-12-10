package com.lantechbd.onemate.ui

import androidx.compose.ui.text.font.FontFamily

/**
 * Stand-in for the theme fonts, compiled when the Gradle property onemate.fonts is false: every theme uses Inter.
 * The real code and the font files are in src/fontsOn.
 */
internal object ThemeFonts {
    fun named(name: String): FontFamily = BaseInterFamily

    fun forTheme(index: Int): FontFamily = BaseInterFamily
}
