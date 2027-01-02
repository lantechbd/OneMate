package com.lantechbd.onemate

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.lantechbd.onemate.data.ClockRing
import com.lantechbd.onemate.ui.ClockRingPage
import com.lantechbd.onemate.ui.GColors
import com.lantechbd.onemate.ui.UiSettings

/** v0.1.454 (sample D7): the page of a ringing alarm or timer. It opens over the lock screen and closes by itself when nothing rings any more. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val style = if (UiSettings.shownDark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        setContent {
            // The same scaling as the pages of the app
            val config = LocalConfiguration.current
            val base = LocalDensity.current
            val ratio = minOf(minOf(config.screenWidthDp, config.screenHeightDp) / 392f, maxOf(config.screenWidthDp, config.screenHeightDp) / 820f).coerceIn(0.7f, 1.6f)
            CompositionLocalProvider(LocalDensity provides Density(base.density * ratio, base.fontScale)) {
                Box(Modifier.fillMaxSize().background(GColors.Background).safeDrawingPadding()) {
                    val ring = ClockRing.now
                    // The back key does not silence an alarm by accident
                    BackHandler(enabled = ring != null) { }
                    if (ring != null) ClockRingPage(ring) else LaunchedEffect(Unit) { finish() }
                }
            }
        }
    }
}
