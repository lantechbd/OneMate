package com.lantechbd.onemate.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.lantechbd.onemate.engine.IslamDays
import com.lantechbd.onemate.ui.CalText
import com.lantechbd.onemate.ui.UiSettings
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * v0.1.452: the reminders of the Islam page: the prayers whose bell is on, sehri and iftar in Ramadan, and the evening before a
 * special day. Only the next one is set as an alarm. It is exact when the user switched that on and Android allows it, otherwise
 * it can come some minutes late while the phone sleeps. No recorded adhan is played: a notification sound, or for sehri the alarm sound.
 */
object PrayerAlerts {
    private const val PREFS = "onemate_islam_alerts"
    private const val SOUND = "prayer_sound"
    private const val QUIET = "prayer_quiet"
    private const val WAKE = "sehri_alarm"
    private const val CODE = 4501
    const val ACTION = "com.lantechbd.onemate.PRAYER_REMINDER"

    /** Sent by Android when the user allows or forbids exact alarms. */
    const val EXACT_CHANGED = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

    /** A reminder that is older than this is not shown any more (a special day is shown for twelve hours). */
    private const val LATE_MS = 25 * 60_000L
    private const val LATE_DAY_MS = 12 * 3600_000L
    private const val EVENING = 20 * 60

    /** Set when the app was opened from one of these notifications. */
    var openAsked by mutableStateOf(false)

    /** One reminder: [kind] 0 to 4 a prayer, 5 sehri, 6 iftar, 7 a special day. [minute] is the time it speaks of. */
    private class Ring(val at: Long, val kind: Int, val date: LocalDate, val minute: Int, val en: String = "", val bn: String = "")

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun on(s: IslamSettings) = s.ready && (s.bells != 0 || s.sehri || s.iftar || s.special)

    /** Every reminder from the day [from] on, for [days] days, in order of time. */
    private fun rings(s: IslamSettings, from: LocalDate, days: Int): List<Ring> {
        val zone = IslamStore.place(s).zone
        fun ms(date: LocalDate, minute: Int): Long = date.atStartOfDay(zone).toInstant().toEpochMilli().let { start ->
            // The clock of the place is used, also on a day when it is moved
            if (minute in 0..1439) date.atTime(minute / 60, minute % 60).atZone(zone).toInstant().toEpochMilli() else start + minute * 60_000L
        }
        val out = ArrayList<Ring>()
        val shift = CalendarStore.shift
        val special = if (s.special) IslamDays.coming(from, shift) else emptyList()
        for (n in 0 until days) {
            val date = from.plusDays(n.toLong())
            val day = IslamStore.day(date, s) ?: continue
            intArrayOf(0, 2, 3, 4, 5).forEachIndexed { i, at ->
                if (s.bells and (1 shl i) != 0) out.add(Ring(ms(date, day.minutes[at] - s.before), i, date, day.minutes[at]))
            }
            val month = com.lantechbd.onemate.engine.CalendarMath.hijri(date, shift)?.month
            if (month == 8 && (s.sehri || s.iftar)) IslamStore.fast(date, s)?.let { (sehri, iftar) ->
                if (s.sehri) out.add(Ring(ms(date, sehri - s.sehriBefore), 5, date, sehri))
                if (s.iftar) out.add(Ring(ms(date, iftar), 6, date, iftar))
            }
            special.filter { it.date == date.plusDays(1) }.forEach { out.add(Ring(ms(date, EVENING), 7, it.date, -1, it.en, it.bn)) }
        }
        return out.sortedBy { it.at }
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, CODE, Intent(context, PrayerAlertReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Sets the alarm of the next reminder, or clears it. [fresh]: the choices were just changed, so what is past now is not shown later. */
    fun schedule(context: Context, fresh: Boolean = false) {
        try {
            IslamStore.ensure(context)
            CalendarStore.ensure(context)
            val p = prefs(context)
            val now = System.currentTimeMillis()
            if (fresh || p.getLong("seen", 0L) == 0L) p.edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pending = alarm(context)
            am.cancel(pending)
            val s = IslamStore.settings
            if (!on(s)) return
            val today = IslamStore.now(s).toLocalDate()
            // Most reminders come within two days; for a special day or Ramadan the wait can be long, then the app looks again tomorrow
            val next = rings(s, today, 3).firstOrNull { it.at > now }?.at ?: (now + 20 * 3600_000L)
            if (s.exact && IslamStore.exactAllowed(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        } catch (ex: Exception) { }
    }

    /** Shows what became due since the last time, then sets the next alarm. */
    fun fire(context: Context) {
        try {
            IslamStore.ensure(context)
            CalendarStore.ensure(context)
            val s = IslamStore.settings
            if (!on(s)) return
            val p = prefs(context)
            val now = System.currentTimeMillis()
            val seen = p.getLong("seen", 0L)
            p.edit().putLong("seen", now).apply()
            if (seen != 0L && KhataAlerts.allowed(context)) {
                rings(s, IslamStore.now(s).toLocalDate().minusDays(1), 3)
                    .filter { it.at in (seen + 1)..now && now - it.at <= (if (it.kind == 7) LATE_DAY_MS else LATE_MS) }
                    .forEach { show(context, s, it) }
            }
        } catch (ex: Exception) { }
        schedule(context)
    }

    private val PRAYERS_EN = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    private val PRAYERS_BN = listOf("ফজর", "যোহর", "আসর", "মাগরিব", "এশা")

    /** The name of a prayer, 0 Fajr to 4 Isha; on a Friday Dhuhr is Jumu'ah. */
    fun name(prayer: Int, date: LocalDate, bn: Boolean): String =
        if (prayer == 1 && date.dayOfWeek == DayOfWeek.FRIDAY) (if (bn) "জুমা" else "Jumu'ah") else (if (bn) PRAYERS_BN else PRAYERS_EN)[prayer]

    private fun show(context: Context, s: IslamSettings, r: Ring) {
        val bn = UiSettings.bangla
        val place = IslamStore.place(s).let { if (bn) it.bn else it.en }
        val time = if (r.minute >= 0) CalText.time(((r.minute % 1440) + 1440) % 1440, bn) else ""
        val title: String
        val body: String
        when (r.kind) {
            5 -> { title = if (bn) "সেহরির সময়" else "Time for sehri"; body = (if (bn) "শেষ সময় " else "Ends at ") + time + " · " + place }
            6 -> { title = if (bn) "ইফতারের সময় হয়েছে" else "It is time for iftar"; body = "$time · $place" }
            7 -> { title = if (bn) r.bn else r.en; body = if (bn) "আগামীকাল, চাঁদ অনুযায়ী" else "Tomorrow, by the moon" }
            else -> {
                title = name(r.kind, r.date, bn) + ", " + time
                body = if (s.before == 0) place else (if (bn) CalText.num(s.before, true) + " মিনিট পরে" else "in ${s.before} minutes") + " · " + place
            }
        }
        post(context, if (r.kind == 5) WAKE else if (s.sound) SOUND else QUIET, 45_000 + r.kind, title, body, bn)
    }

    private fun post(context: Context, channel: String, id: Int, title: String, body: String, bn: Boolean) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channel) == null) {
                val name = when (channel) {
                    WAKE -> if (bn) "সেহরির অ্যালার্ম" else "Sehri alarm"
                    QUIET -> if (bn) "নামাজ, শব্দ ছাড়া" else "Prayer, silent"
                    else -> if (bn) "নামাজ" else "Prayer"
                }
                val c = NotificationChannel(channel, name, NotificationManager.IMPORTANCE_HIGH)
                if (channel == QUIET) c.setSound(null, null)
                if (channel == WAKE) c.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                nm.createNotificationChannel(c)
            }
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("openIslam", true)
            }
            val tap = open?.let { PendingIntent.getActivity(context, 4503, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val n = NotificationCompat.Builder(context, channel)
                .setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .apply { if (tap != null) setContentIntent(tap) }
                .build()
            // The sehri alarm sounds again and again until it is seen
            if (channel == WAKE) n.flags = n.flags or Notification.FLAG_INSISTENT
            nm.notify(id, n)
        } catch (ex: SecurityException) {
        } catch (ex: Exception) { }
    }
}

/** Receives the reminder alarm, the phone's restart (alarms are lost then), a change of the clock and of the exact-alarm permission. */
class PrayerAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PrayerAlerts.ACTION, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, PrayerAlerts.EXACT_CHANGED -> PrayerAlerts.fire(context)
        }
    }
}
