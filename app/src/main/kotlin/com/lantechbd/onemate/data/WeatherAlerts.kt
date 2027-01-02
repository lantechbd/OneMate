package com.lantechbd.onemate.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.lantechbd.onemate.engine.Weather
import com.lantechbd.onemate.ui.UiSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.roundToInt

/**
 * v0.1.454 (sample G5): the reminders of the Weather page: the day at seven in the morning, rain an hour before it starts, and a cold or
 * heat wave on the evening before. They are made from the forecast that is kept on the phone; the service does not allow asking
 * for a new one while the app is closed. A forecast older than two days is not used. Like the calendar, only the next one is an alarm.
 */
object WeatherAlerts {
    private const val PREFS = "onemate_weather"
    private const val CHANNEL = "weather"
    private const val CODE = 4801
    const val ACTION = "com.lantechbd.onemate.WEATHER_REMINDER"
    private const val OLD_SECONDS = 48 * 3600L
    private const val LATE_MS = 3 * 3600_000L

    /** Set when the app was opened from a weather notification. */
    var openAsked by mutableStateOf(false)

    private class Note(val at: Long, val id: Int, val title: String, val text: String)
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun on() = WeatherStore.morning || WeatherStore.rain || WeatherStore.wave

    /** Everything that is to be told between two moments (ms). */
    private fun notes(context: Context, from: Long, to: Long): List<Note> {
        val (p, k) = WeatherStore.forAlerts(context) ?: return emptyList()
        val bn = UiSettings.bangla
        val out = ArrayList<Note>()
        val place = if (bn) p.bn else p.en
        fun ms(d: LocalDate, hour: Int) = d.atTime(hour, 0).atZone(p.zone).toInstant().toEpochMilli()
        fun fresh(at: Long) = at / 1000L - k.brought < OLD_SECONDS
        fun dg(x: Int) = if (bn) x.toString().map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else x.toString()
        val first = Instant.ofEpochMilli(from).atZone(p.zone).toLocalDate()
        val last = Instant.ofEpochMilli(to).atZone(p.zone).toLocalDate()
        for (n in 0L..(last.toEpochDay() - first.toEpochDay())) {
            val d = first.plusDays(n)
            if (WeatherStore.morning) {
                val at = ms(d, 7)
                if (fresh(at)) {
                    val now = d.atTime(7, 0).atZone(p.zone)
                    val day = Weather.days(k.hours.filter { it.at >= now.toEpochSecond() - 3600L }, now, 1).firstOrNull()
                    val (rise, set) = WeatherStore.sun(p, d)
                    val (a, b) = Weather.headline(k.hours, now, rise, set, bn)
                    if (day != null && (a + b).isNotBlank()) out.add(Note(at, 1, "$place ↑${dg(day.high.roundToInt())}° ↓${dg(day.low.roundToInt())}°", a + b))
                }
            }
            if (WeatherStore.wave) {
                val at = ms(d, 18)
                if (fresh(at)) Weather.days(k.hours, d.plusDays(1L).atStartOfDay(p.zone), 1).firstOrNull()?.let { day ->
                    Weather.wave(listOf(day), bn)?.let { (_, title, text) -> out.add(Note(at, 3, title, "$place · $text")) }
                }
            }
        }
        if (WeatherStore.rain) {
            // The start of each rain: a wet hour after at least three dry ones
            val h = k.hours.filter { it.span == 1 }
            for (i in 3 until h.size) if (h[i].rain >= 0.5 && (1..3).all { h[i - it].rain < 0.3 }) {
                val at = (h[i].at - 3600L) * 1000L
                val hour = Instant.ofEpochSecond(h[i].at).atZone(p.zone).hour
                if (fresh(at)) out.add(Note(at, 2, if (bn) "${Weather.hour(hour, true)}র দিকে বৃষ্টি হতে পারে" else "Rain is possible about ${Weather.hour(hour, false)}", if (bn) "$place · ছাতা সাথে নিন" else "$place · Take an umbrella"))
            }
        }
        return out.filter { it.at in (from + 1)..to }.sortedBy { it.at }
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, CODE, Intent(context, WeatherReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Sets the alarm of the next reminder, or clears it. [fresh]: a switch was just changed, so what is past now is not told later. */
    fun schedule(context: Context, fresh: Boolean = false) {
        try {
            WeatherStore.ensure(context)
            val now = System.currentTimeMillis()
            if (fresh || prefs(context).getLong("seen", 0L) == 0L) prefs(context).edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            am.cancel(alarm(context))
            if (!on()) return
            val next = notes(context, now, now + 50 * 3600_000L).firstOrNull() ?: return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, alarm(context))
        } catch (ex: Exception) { }
    }

    fun fire(context: Context) {
        try {
            WeatherStore.ensure(context)
            if (!on()) return
            val now = System.currentTimeMillis()
            val seen = prefs(context).getLong("seen", now)
            prefs(context).edit().putLong("seen", now).apply()
            if (KhataAlerts.allowed(context)) notes(context, maxOf(seen, now - LATE_MS), now).forEach { show(context, it) }
        } catch (ex: Exception) { }
        schedule(context)
    }

    private fun show(context: Context, n: Note) {
        try {
            val bn = UiSettings.bangla
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(NotificationChannel(CHANNEL, if (bn) "আবহাওয়া" else "Weather", NotificationManager.IMPORTANCE_DEFAULT))
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                it.putExtra("openWeather", true)
                PendingIntent.getActivity(context, 4802, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            nm.notify(48_000 + n.id, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(n.title).setContentText(n.text).setStyle(NotificationCompat.BigTextStyle().bigText(n.text)).setAutoCancel(true).apply { if (open != null) setContentIntent(open) }.build())
        } catch (ex: Exception) { }
    }
}

class WeatherReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) { WeatherAlerts.ACTION, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> WeatherAlerts.fire(context) }
    }
}
