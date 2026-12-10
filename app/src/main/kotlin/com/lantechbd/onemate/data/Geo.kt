package com.lantechbd.onemate.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Where the user is, only when the user has switched "Save place with records" on (off by default) and allowed the
 * approximate location permission. The position is rounded to about 1 km on purpose. The last known position is kept
 * (also on disk), so every saved record can carry a place stamp even when the phone is offline.
 * A stamp is one text: "lat;lon;CC;place".
 */
object Geo {
    data class Fix(val lat: Double, val lon: Double, val country: String, val place: String, val time: Long)

    @Volatile var fix: Fix? = null
        private set

    /** True while the user keeps "Save place with records" switched on. */
    @Volatile var enabled: Boolean = false
        private set

    private const val PREFS = "geo"

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Switches the place stamp on or off. Switching off forgets the saved position (records keep the place they already have). */
    fun setEnabled(context: Context, on: Boolean) {
        enabled = on
        val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("stamp_on", on)
        if (!on) {
            fix = null
            e.remove("lat").remove("lon").remove("cc").remove("place").remove("time")
        }
        e.apply()
    }

    /** Loads the switch and the position saved by the last run. */
    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        enabled = p.getBoolean("stamp_on", false)
        if (enabled && p.contains("lat")) {
            fix = Fix(
                java.lang.Double.longBitsToDouble(p.getLong("lat", 0)), java.lang.Double.longBitsToDouble(p.getLong("lon", 0)),
                p.getString("cc", "").orEmpty(), p.getString("place", "").orEmpty(), p.getLong("time", 0),
            )
        }
    }

    /** Text stamp for a saved record, or "" when no position is known yet. */
    fun stamp(): String {
        if (!enabled) return ""
        val f = fix ?: return ""
        return "%.2f;%.2f;%s;%s".format(Locale.US, f.lat, f.lon, f.country, f.place).take(280)
    }

    /** Human readable place of a stamp (without the coordinates). */
    fun placeOf(stamp: String): String = stamp.split(';', limit = 4).getOrNull(3).orEmpty()

    /** Google Maps link for a stamp, or null. */
    fun mapUrl(stamp: String): String? {
        val parts = stamp.split(';', limit = 4)
        if (parts.size < 2) return null
        return "https://www.google.com/maps?q=${parts[0]},${parts[1]}"
    }

    /** Two-letter country: GPS position first, then the SIM, then the phone's region setting. */
    fun countryCode(context: Context): String {
        fix?.country?.takeIf { it.length == 2 }?.let { return it.uppercase() }
        try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            val sim = tm.simCountryIso.orEmpty().ifEmpty { tm.networkCountryIso.orEmpty() }
            if (sim.length == 2) return sim.uppercase()
        } catch (ex: Exception) { /* no telephony */ }
        return Locale.getDefault().country.ifEmpty { "BD" }.uppercase()
    }

    /** Reads a fresh position (when allowed) and finds the place name. Safe to call often; skips when the last fix is recent. */
    suspend fun refresh(context: Context, force: Boolean = false) {
        if (!enabled || !hasPermission(context)) return
        val old = fix
        if (!force && old != null && System.currentTimeMillis() - old.time < 5 * 60_000L) return
        val loc = withTimeoutOrNull(20_000L) { currentLocation(context) } ?: return
        // Round to about 1 km: the app never needs an exact position
        val lat = Math.round(loc.latitude * 100.0) / 100.0
        val lon = Math.round(loc.longitude * 100.0) / 100.0
        val (cc, place) = withContext(Dispatchers.IO) { reverse(context, lat, lon) }
        val f = Fix(lat, lon, cc.ifEmpty { old?.country.orEmpty() }, place.ifEmpty { "%.2f, %.2f".format(Locale.US, lat, lon) }, System.currentTimeMillis())
        fix = f
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("lat", java.lang.Double.doubleToRawLongBits(f.lat)).putLong("lon", java.lang.Double.doubleToRawLongBits(f.lon))
            .putString("cc", f.country).putString("place", f.place).putLong("time", f.time).apply()
    }

    @Suppress("MissingPermission", "DEPRECATION")
    private suspend fun currentLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = lm.getProviders(true)
        if (providers.isEmpty()) return null
        // A position newer than two minutes is good enough.
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 2 * 60_000L) return last
        // Only the approximate permission is held, so the network provider is used (the GPS provider needs the precise permission)
        val provider = when {
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            LocationManager.PASSIVE_PROVIDER in providers -> LocationManager.PASSIVE_PROVIDER
            else -> return last
        }
        val fresh = try {
            suspendCancellableCoroutine<Location?> { cont ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { cont.resume(it) }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) { if (cont.isActive) cont.resume(location) }
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }
            }
        } catch (ex: SecurityException) {
            null
        }
        return fresh ?: last
    }

    /** Country code and a place text such as "City, District, Division, Country" (no street level). Needs internet; empty when it fails. */
    @Suppress("DEPRECATION")
    private fun reverse(context: Context, lat: Double, lon: Double): Pair<String, String> {
        return try {
            if (!Geocoder.isPresent()) return "" to ""
            val a = Geocoder(context, Locale.ENGLISH).getFromLocation(lat, lon, 1)?.firstOrNull() ?: return "" to ""
            val parts = listOf(a.locality, a.subAdminArea, a.adminArea, a.countryName)
                .filter { !it.isNullOrBlank() }.map { it!!.trim() }.distinct()
            a.countryCode.orEmpty() to parts.joinToString(", ")
        } catch (ex: Exception) {
            "" to ""
        }
    }
}
