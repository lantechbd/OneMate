package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.ArMath

/** The options of the camera measuring screen (Account > Settings > Measure); kept on the phone only. */
internal object ArPrefs {
    /** Height of the aim ring, in percent from the top of the screen (20..60); 28 sits a little above one third. */
    var ringPct by mutableStateOf(50)
    /** Size of the aim ring, 0..100 % (25 is small). */
    var ringSize by mutableStateOf(25)
    /** Size of the pin dot, 0..100 % (50 is medium). */
    var pinPct by mutableStateOf(50)
    /** Done button at the top (true) or at the bottom (false, easy to reach). */
    var doneTop by mutableStateOf(false)
    /** Show the total length at the top while measuring. */
    var showTotal by mutableStateOf(true)
    /** Take a picture at every pin (used for the result picture when no overview picture is taken). */
    var photos by mutableStateOf(true)
    /** The look of the screen: index into [STYLES]. 0 is the clear one (default). */
    var style by mutableStateOf(0)
    /** Two-finger pinch zoom on the camera view. */
    var pinchZoom by mutableStateOf(true)
    /** The floating zoom slider (comes up with a pinch or the zoom button). */
    var zoomSlider by mutableStateOf(true)
    /** The phone's tilt (pitch and roll) as a thin outlined text on the camera view, and in the result. */
    var showTilt by mutableStateOf(true)
    /** After Done the overview picture is taken at once when all pins are in view (no stepping back). */
    var autoShot by mutableStateOf(true)
    /** The unit chosen last; empty until one is chosen. */
    var unitName by mutableStateOf("")
    /** Look of a pin: index into [PIN_STYLES]; 0 (ring with a centre dot) is the default. */
    var pinStyle by mutableStateOf(0)
    /** Magnifier above the finger while a pin is dragged. */
    var loupe by mutableStateOf(true)
    /** Magnifier strength: index into [LOUPE_MAGS]; 0 (3x) is the default. */
    var loupeMag by mutableStateOf(0)
    /** Ask for a crop frame before a picture is saved. */
    var cropAsk by mutableStateOf(true)
    /** Counter: bumped by the "centre the ring" button so the camera screen puts the ring back in the middle. */
    var recentre by mutableStateOf(0)

    /** The pin looks, default first: name in English and Bangla. */
    val PIN_STYLES = listOf(
        "Ring + dot" to "রিং + ডট", "Dot" to "ডট", "Pin" to "পিন", "Crosshair" to "ক্রসহেয়ার",
    )

    /** The magnifier strengths, default first. */
    val LOUPE_MAGS = listOf(3f, 2f, 4f)

    /** Light buttons (the light looks) instead of dark glass buttons. */
    val light: Boolean get() = style == 1 || style == 6

    /** The looks, in the order of the design samples: name in English and Bangla. */
    val STYLES = listOf(
        "Clear" to "ক্লিন", "Clear light" to "ক্লিন লাইট", "Clean bar" to "ক্লিন বার", "Floating dock" to "ভাসমান ডক",
        "Side rail" to "সাইড রেল", "Pro readout" to "প্রো রিডআউট", "Light sheet" to "লাইট শিট", "Step guide" to "ধাপ-নির্দেশ",
    )

    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences("onemate_ar", Context.MODE_PRIVATE)

    /** Reads the saved options once. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        try {
            val p = prefs(context)
            ringPct = p.getInt("ring3", 50).coerceIn(20, 80)
            ringSize = p.getInt("ringSize", 25).coerceIn(0, 100)
            pinPct = p.getInt("pinPct", 50).coerceIn(0, 100)
            doneTop = p.getBoolean("doneTop", false)
            showTotal = p.getBoolean("total", true)
            photos = p.getBoolean("photos", true)
            style = p.getInt("style", 0).coerceIn(0, STYLES.size - 1)
            pinchZoom = p.getBoolean("pinch", true)
            zoomSlider = p.getBoolean("zslider", true)
            showTilt = p.getBoolean("tilt", true)
            autoShot = p.getBoolean("auto", true)
            unitName = p.getString("unit", "") ?: ""
            pinStyle = p.getInt("pinStyle", 0).coerceIn(0, PIN_STYLES.size - 1)
            loupe = p.getBoolean("loupe", true)
            loupeMag = p.getInt("loupeMag", 0).coerceIn(0, LOUPE_MAGS.size - 1)
            cropAsk = p.getBoolean("cropAsk", true)
        } catch (ex: Exception) { /* keep the defaults */ }
    }

    /** Writes all options. */
    fun save(context: Context) {
        try {
            prefs(context).edit().putInt("ring3", ringPct).putInt("ringSize", ringSize).putInt("pinPct", pinPct)
                .putBoolean("doneTop", doneTop).putBoolean("total", showTotal).putBoolean("photos", photos).putInt("style", style)
                .putBoolean("pinch", pinchZoom).putBoolean("zslider", zoomSlider).putBoolean("tilt", showTilt).putBoolean("auto", autoShot).putString("unit", unitName)
                .putInt("pinStyle", pinStyle).putBoolean("loupe", loupe).putInt("loupeMag", loupeMag).putBoolean("cropAsk", cropAsk).apply()
        } catch (ex: Exception) { /* ignore */ }
    }

    /** Back to the first values (the calibration is kept; it has its own reset). */
    fun reset(context: Context) {
        ringPct = 50; ringSize = 25; pinPct = 50; doneTop = false; showTotal = true; photos = true; style = 0
        pinchZoom = true; zoomSlider = true; showTilt = true; autoShot = true; unitName = ""
        pinStyle = 0; loupe = true; loupeMag = 0; cropAsk = true; recentre++
        save(context)
    }

    /** Pin dot radius in dp. */
    fun pinRadiusDp(): Float = ArMath.pinRadiusDp(pinPct)

    /** Aim ring radius in dp. */
    fun ringRadiusDp(): Float = ArMath.ringRadiusDp(ringSize)
}
