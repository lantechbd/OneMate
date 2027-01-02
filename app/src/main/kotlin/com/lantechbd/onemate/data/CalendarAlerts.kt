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
import com.lantechbd.onemate.engine.CalEvents
import com.lantechbd.onemate.ui.UiSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * v0.1.451: the reminders of the calendar page. Only the next reminder is set as an alarm; when it rings the due ones are
 * shown and the following one is set. The alarm is inexact (no exact-alarm permission is asked for), so it can come some
 * minutes late while the phone sleeps.
 */
object CalendarAlerts {
    private const val PREFS = "onemate_calendar"
    private const val CHANNEL = "calendar"
    private const val CODE = 4401
    const val ACTION = "com.lantechbd.onemate.CALENDAR_REMINDER"

    /** Reminders missed while the phone was off are still shown for this long. */
    private const val LATE_HOURS = 12L

    /** Set when the app was opened from a calendar notification; the calculator screen then opens the calendar. */
    var openAsked by mutableStateOf(false)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun toMs(at: LocalDateTime): Long = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun toTime(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())

    /** The day before each national holiday at the usual time. */
    private fun holidayTimes(): List<Pair<LocalDateTime, com.lantechbd.onemate.engine.Holiday>> {
        val s = CalendarStore.settings
        if (!s.holidayRemind) return emptyList()
        return CalendarStore.holidays.filter { it.national }.map { it.date.minusDays(1).atStartOfDay().plusMinutes(s.usual.toLong()) to it }
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, CODE, Intent(context, CalendarAlertReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Sets the alarm of the next reminder, or clears it. [fresh]: the entries were just changed, so what is past now is not shown later. */
    fun schedule(context: Context, fresh: Boolean = false) {
        try {
            CalendarStore.ensure(context)
            val p = prefs(context)
            val now = System.currentTimeMillis()
            if (fresh || p.getLong("seen", 0L) == 0L) p.edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pending = alarm(context)
            am.cancel(pending)
            val s = CalendarStore.settings
            val from = toTime(now)
            val times = listOfNotNull(
                if (s.remindOn) CalEvents.nextReminder(CalendarStore.events, from, s.usual, CalendarStore.shift) else null,
                holidayTimes().map { it.first }.filter { it.isAfter(from) }.minOrNull(),
            )
            val next = times.minOrNull() ?: return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, toMs(next), pending)
        } catch (ex: Exception) { }
    }

    /** Shows every reminder that became due since the last time, then sets the next alarm. */
    fun fire(context: Context) {
        try {
            CalendarStore.ensure(context)
            val p = prefs(context)
            val now = toTime(System.currentTimeMillis())
            val seen = p.getLong("seen", 0L)
            p.edit().putLong("seen", toMs(now)).apply()
            if (seen != 0L && KhataAlerts.allowed(context)) {
                val late = now.minusHours(LATE_HOURS)
                val after = toTime(seen).let { if (it.isBefore(late)) late else it }
                val bn = UiSettings.bangla
                val s = CalendarStore.settings
                if (s.remindOn) CalEvents.due(CalendarStore.events, after, now, s.usual, CalendarStore.shift).take(10).forEach { (e, day) ->
                    val title = e.title.ifBlank { if (bn) "ক্যালেন্ডার" else "Calendar" }
                    show(context, 44_000 + (e.id % 1_000_000L).toInt(), title, whenText(day, e.minute, now.toLocalDate(), bn), bn)
                }
                holidayTimes().filter { it.first.isAfter(after) && !it.first.isAfter(now) }.forEach { (_, h) ->
                    val name = if (bn) h.bn else h.en
                    show(context, 4_402, name, if (bn) "কাল সরকারি ছুটি" else "Government holiday tomorrow", bn)
                }
            }
        } catch (ex: Exception) { }
        schedule(context)
    }

    private fun whenText(day: LocalDate, minute: Int, today: LocalDate, bn: Boolean): String {
        val away = ChronoUnit.DAYS.between(today, day).toInt()
        val date = com.lantechbd.onemate.ui.CalText.dateLong(day, bn)
        val near = when (away) {
            0 -> if (bn) "আজ" else "Today"
            1 -> if (bn) "কাল" else "Tomorrow"
            else -> null
        }
        val time = if (minute >= 0) com.lantechbd.onemate.ui.CalText.time(minute, bn) else null
        return listOfNotNull(near, date, time).joinToString(" · ")
    }

    private fun show(context: Context, id: Int, title: String, body: String, bn: Boolean) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null)
                nm.createNotificationChannel(NotificationChannel(CHANNEL, if (bn) "ক্যালেন্ডার" else "Calendar", NotificationManager.IMPORTANCE_HIGH))
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("openCalendar", true)
            }
            val tap = open?.let { PendingIntent.getActivity(context, 4403, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .apply { if (tap != null) setContentIntent(tap) }
                .build()
            nm.notify(id, n)
        } catch (ex: SecurityException) {
        } catch (ex: Exception) { }
    }
}

/** Receives the reminder alarm, the phone's restart (alarms are lost then) and a change of the clock. */
class CalendarAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CalendarAlerts.ACTION, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> CalendarAlerts.fire(context)
        }
    }
}
