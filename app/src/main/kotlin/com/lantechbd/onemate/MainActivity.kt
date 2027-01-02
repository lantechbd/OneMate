package com.lantechbd.onemate

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lantechbd.onemate.data.ReviewPrompt
import com.lantechbd.onemate.ui.CalcScreen
import com.lantechbd.onemate.ui.GColors
import com.lantechbd.onemate.ui.UiSettings

/** FragmentActivity (a ComponentActivity) so the system lock screen / biometric prompt can be shown. */
class MainActivity : androidx.fragment.app.FragmentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        openAsked(intent)
    }

    /** A tap on a notification of the app opens its page: the mark is read by CalcScreen, the note by the Notes page. */
    private fun openAsked(intent: android.content.Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra("openKhata", false)) com.lantechbd.onemate.data.KhataAlerts.openAsked = true
        if (intent.getBooleanExtra("openCalendar", false)) com.lantechbd.onemate.data.CalendarAlerts.openAsked = true
        if (intent.getBooleanExtra("openIslam", false)) com.lantechbd.onemate.data.PrayerAlerts.openAsked = true
        if (intent.getBooleanExtra("openCash", false)) com.lantechbd.onemate.data.CashAlerts.openAsked = true
        // v0.1.454: the clock ("ev_alarm" or "ev_timer"), a rate that was reached, the weather and a note
        intent.getStringExtra("openClock")?.let { if (it == "ev_alarm" || it == "ev_timer") com.lantechbd.onemate.data.ClockAlerts.openAsked = it }
        if (intent.getBooleanExtra("openMoney", false)) com.lantechbd.onemate.data.MoneyStore.openAsked = true
        if (intent.getBooleanExtra("openWeather", false)) com.lantechbd.onemate.data.WeatherAlerts.openAsked = true
        // v0.1.455: a shortcut on the home screen of the phone; the link is checked before it is opened (see Places.opens)
        intent.getStringExtra(com.lantechbd.onemate.ui.PhoneShortcut.EXTRA)?.let { if (it.length < 120) com.lantechbd.onemate.ui.PlaceAsk.id = it }
        intent.getLongExtra("openNote", 0L).let { if (it != 0L) com.lantechbd.onemate.data.NoteStore.openAsked = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openAsked(intent)
        setContent {
            val dark = UiSettings.shownDark
            val fullScreen = UiSettings.shownFullScreen
            DisposableEffect(dark, fullScreen) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                applyFullScreen(fullScreen)
                onDispose {}
            }
            // Responsive: every dp and sp scales with the screen (reference 392 x 820 dp), so the whole app keeps the same
            // proportions on small and large screens. The smaller of the width and height ratios is used.
            val config = androidx.compose.ui.platform.LocalConfiguration.current
            val base = androidx.compose.ui.platform.LocalDensity.current
            // The short side is compared with 392 and the long side with 820 in either orientation, so a phone turned sideways keeps the same key size
            val shortDp = minOf(config.screenWidthDp, config.screenHeightDp)
            val longDp = maxOf(config.screenWidthDp, config.screenHeightDp)
            val ratio = minOf(shortDp / 392f, longDp / 820f).coerceIn(0.7f, 1.6f)
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(base.density * ratio, base.fontScale),
            ) {
                // Full screen keeps the content clear of the camera cut-out, which the hidden status bar no longer covers
                val frame: Modifier = if (fullScreen) Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.displayCutout) else Modifier
                // A tap on an empty place of any page (one no button or box took) closes the number keypad and drops the focus
                val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
                androidx.compose.foundation.layout.Box(
                    frame.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val before = com.lantechbd.onemate.ui.KeypadGuard.stamp
                            var moved = false
                            val start = currentEvent.changes.firstOrNull()?.position
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val c = event.changes.firstOrNull() ?: break
                                if (event.changes.size > 1) moved = true
                                if (start != null && (c.position - start).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (!c.pressed) {
                                    // A tap that touched no number box: the keypad closes (a button still does its own work)
                                    if (!moved && com.lantechbd.onemate.ui.KeypadGuard.stamp == before) {
                                        // v0.1.396.1: only a number box loses its focus here; a text box keeps the cursor and keyboard
                                        if (com.lantechbd.onemate.ui.KeypadGuard.anyPadFocused()) focusManager.clearFocus()
                                        com.lantechbd.onemate.ui.KeypadGuard.closeAll()
                                    }
                                    break
                                }
                            }
                        }
                    },
                ) {
                    // Every written text can be selected and copied by touching it for a moment
                    // Two-finger zoom for every page; one finger is left alone
                    com.lantechbd.onemate.ui.AppZoomHost {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            // v0.1.417: pull down from the top of any page that scrolls to reload it
                            com.lantechbd.onemate.ui.PullToRefresh(Modifier.fillMaxSize(), belowStatusBar = true) {
                                CalcScreen()
                            }
                        }
                    }
                    com.lantechbd.onemate.ui.PlaceStampRefresher()
                    com.lantechbd.onemate.ui.InAppWebHost()
                    com.lantechbd.onemate.ui.SettingsRestoreHost()
                    // The first-run guide covers the app until it is finished or skipped
                    com.lantechbd.onemate.ui.GuideHost()
                    // v0.1.454: an alarm or timer that rings while the app is open covers every page
                    com.lantechbd.onemate.ui.ClockRingHost()
                    // The on-screen mouse and its pointer, above every page, web page and question box
                    com.lantechbd.onemate.ui.MouseHost()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ReviewPrompt.opened(this)
    }

    /** A dialog or another app can bring the phone's bars back; full screen hides them again. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && UiSettings.shownFullScreen) applyFullScreen(true)
    }

    private fun applyFullScreen(on: Boolean) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (on) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }
}
