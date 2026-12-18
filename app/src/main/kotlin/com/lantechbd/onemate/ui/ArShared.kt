package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

// Parts of the camera tool that do not need ARCore. They stay compiled when the camera measuring is switched off,
// because the other measure tabs and the calibration use them.

/** True while the camera is in full screen: the page above it (OneMate bar, header, tabs) and the phone's bars step aside. */
/** v0.1.309: the Electronics board in full screen hides the OneMate row on top. */
internal object BoardFull {
    var on by mutableStateOf(false)
}

internal object ArFull {
    var on by mutableStateOf(false)
    /** Set by the camera screen: handles a Back press itself (menu, result, review, full screen) and says whether it did. */
    var backHook: (() -> Boolean)? = null
}

/** While [on], the phone's status and navigation bars are hidden (a swipe brings them back for a moment); used by every measure tab's full screen. */
@Composable
internal fun FullScreenBars(on: Boolean) {
    val context = LocalContext.current
    DisposableEffect(on) {
        val window = arActivity(context)?.window
        if (window != null && on) {
            val bars = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null && on && !UiSettings.shownFullScreen) {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

/** Finds the activity behind a (possibly wrapped) context. */
internal fun arActivity(c: android.content.Context): android.app.Activity? {
    var x: android.content.Context? = c
    while (x is android.content.ContextWrapper) { if (x is android.app.Activity) return x; x = x.baseContext }
    return null
}

/** The correction factor found with a known object is kept on the phone only. */
internal fun readScale(context: Context): Double = try {
    context.getSharedPreferences("onemate_ar", Context.MODE_PRIVATE).getFloat("scale", 1f).toDouble().let { if (it in 0.5..2.0) it else 1.0 }
} catch (ex: Exception) {
    1.0
}

internal fun writeScale(context: Context, v: Double) {
    try { context.getSharedPreferences("onemate_ar", Context.MODE_PRIVATE).edit().putFloat("scale", v.toFloat()).apply() } catch (ex: Exception) { /* ignore */ }
}

