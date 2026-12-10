package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.CalibMath

/**
 * What the phone remembers for the calibration of the Measure tool: the last few checks of the camera scale (the factor is
 * their middle value), the zero errors of the tilt sensor, and whether the first-time cards were shown. All stays on the phone.
 */
internal object ArCalib {
    private const val FILE = "onemate_ar"

    /** Set by the first-time card: the camera view opens its calibration at once. */
    var startRequest by mutableStateOf(false)

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun samples(context: Context): List<Double> = try {
        prefs(context).getString("calSamples", "").orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }
    } catch (ex: Exception) {
        emptyList()
    }

    /** Adds one check and sets the camera factor to the middle value of the kept checks; returns the new factor. */
    fun addCheck(context: Context, factor: Double): Double {
        val list = CalibMath.addSample(samples(context), factor)
        val f = CalibMath.median(list) ?: 1.0
        try {
            prefs(context).edit().putString("calSamples", list.joinToString(",")).putLong("calDate", System.currentTimeMillis()).apply()
        } catch (ex: Exception) { /* ignore */ }
        writeScale(context, f)
        return f
    }

    fun lastDate(context: Context): Long = try { prefs(context).getLong("calDate", 0L) } catch (ex: Exception) { 0L }

    /** Back to the factor 1 with no checks kept. */
    fun resetCamera(context: Context) {
        try { prefs(context).edit().remove("calSamples").remove("calDate").apply() } catch (ex: Exception) { /* ignore */ }
        writeScale(context, 1.0)
    }

    fun elevZero(context: Context): Double = try { prefs(context).getFloat("tiltElevZero", 0f).toDouble() } catch (ex: Exception) { 0.0 }
    fun flatZero(context: Context): Double = try { prefs(context).getFloat("tiltFlatZero", 0f).toDouble() } catch (ex: Exception) { 0.0 }

    fun setElevZero(context: Context, v: Double) {
        try { prefs(context).edit().putFloat("tiltElevZero", v.toFloat()).apply() } catch (ex: Exception) { /* ignore */ }
    }

    fun setFlatZero(context: Context, v: Double) {
        try { prefs(context).edit().putFloat("tiltFlatZero", v.toFloat()).apply() } catch (ex: Exception) { /* ignore */ }
    }

    fun resetTilt(context: Context) {
        try { prefs(context).edit().remove("tiltElevZero").remove("tiltFlatZero").apply() } catch (ex: Exception) { /* ignore */ }
    }

    fun introShown(context: Context): Boolean = try { prefs(context).getBoolean("calIntro", false) } catch (ex: Exception) { true }
    fun markIntroShown(context: Context) {
        try { prefs(context).edit().putBoolean("calIntro", true).apply() } catch (ex: Exception) { /* ignore */ }
    }

    fun tiltIntroShown(context: Context): Boolean = try { prefs(context).getBoolean("calTiltIntro", false) } catch (ex: Exception) { true }
    fun markTiltIntroShown(context: Context) {
        try { prefs(context).edit().putBoolean("calTiltIntro", true).apply() } catch (ex: Exception) { /* ignore */ }
    }
}
