package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * v0.1.454 (sample B2): the place of the phone for the Islamic and the Weather page. A page asks for it when it opens; the place is
 * rounded to about 1 km, kept on this phone only, and never read while the app is closed.
 */
object AutoPlace {
    enum class State { IDLE, SEARCHING, OFF, DENIED, MISSING }

    /** What the search is doing: OFF = Location is switched off in the phone, DENIED = the app may not read it, MISSING = nothing was found. */
    var state by mutableStateOf(State.IDLE)

    class Spot(val lat: Double, val lon: Double, val at: Long)

    /** The last place that was found, also from an earlier day. */
    var spot by mutableStateOf<Spot?>(null)
        private set
    private var loaded = false
    private const val PREFS = "onemate_place"

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lat = p.getString("lat", null)?.toDoubleOrNull()
        val lon = p.getString("lon", null)?.toDoubleOrNull()
        if (lat != null && lon != null) spot = Spot(lat, lon, p.getLong("at", 0L))
    }

    /** Was the permission question shown before? Android asks at most twice, so the app itself asks only once without being pressed. */
    fun asked(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("asked", false)
    fun noteAsked(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply() }

    fun clear(context: Context) {
        spot = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("lat").remove("lon").remove("at").apply()
    }

    /** Looks for the place once. A place found less than ten minutes ago is used again unless [force]. */
    suspend fun find(context: Context, force: Boolean = false): Spot? {
        ensure(context)
        if (!Geo.hasPermission(context)) { state = State.DENIED; return null }
        val old = spot
        if (!force && old != null && System.currentTimeMillis() - old.at < 10 * 60_000L) { state = State.IDLE; return old }
        if (!Geo.isOn(context)) { state = State.OFF; return null }
        if (state == State.SEARCHING) return null
        state = State.SEARCHING
        try {
            val at = Geo.once(context)
            if (at == null) { state = State.MISSING; return null }
            val now = Spot(at.first, at.second, System.currentTimeMillis())
            spot = now
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lat", at.first.toString()).putString("lon", at.second.toString()).putLong("at", now.at).apply()
            state = State.IDLE
            return now
        } finally {
            // Leaving the page stops the search; the next visit begins again
            if (state == State.SEARCHING) state = State.IDLE
        }
    }
}
