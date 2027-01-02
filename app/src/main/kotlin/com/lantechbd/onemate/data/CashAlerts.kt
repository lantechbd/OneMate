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
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.ui.CashText
import com.lantechbd.onemate.ui.UiSettings
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * v0.1.453: the reminders of the cashbook: the line in the evening and the day before a bill. Like the calendar, only the next one is
 * set as an alarm, and it is inexact, so it can come some minutes late while the phone sleeps.
 */
object CashAlerts {
    private const val PREFS = "onemate_cash"
    private const val CHANNEL = "cashbook"
    private const val CODE = 4501
    const val ACTION = "com.lantechbd.onemate.CASH_REMINDER"
    private const val LATE_HOURS = 12L

    /** Set when the app was opened from a cashbook notification. */
    var openAsked by mutableStateOf(false)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun toMs(at: LocalDateTime): Long = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun toTime(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())

    /** The evening times and the bills (with their time) that are told after [after] and not later than [until]. */
    private fun times(after: LocalDateTime, until: LocalDateTime): Pair<List<LocalDateTime>, List<Pair<LocalDateTime, CashBill>>> {
        val s = CashStore.data.settings
        fun inside(x: LocalDateTime) = x.isAfter(after) && !x.isAfter(until)
        val days = generateSequence(after.toLocalDate()) { it.plusDays(1) }.takeWhile { !it.isAfter(until.toLocalDate()) }.take(400)
        val evenings = if (!s.daily) emptyList() else days.map { it.atStartOfDay().plusMinutes(s.dailyAt.toLong()) }.filter { inside(it) }.take(2).toList()
        val bills = if (!s.billRemind) emptyList() else CashStore.data.books.flatMap { it.bills }.filter { !it.income }.flatMap { bill ->
            generateSequence(CashMath.nextDue(bill, after.toLocalDate())) { CashMath.nextDue(bill, it) }.take(2)
                .map { it.minusDays(1).atStartOfDay().plusMinutes(s.billAt.toLong()) to bill }.filter { inside(it.first) }.toList()
        }
        return evenings to bills
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, CODE, Intent(context, CashAlertReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Sets the alarm of the next reminder, or clears it. */
    fun schedule(context: Context) {
        try {
            if (!CashStore.active(context)) return
            CashStore.ensure(context)
            val p = prefs(context)
            val now = System.currentTimeMillis()
            if (p.getLong("seen", 0L) == 0L) p.edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pending = alarm(context)
            am.cancel(pending)
            val (evenings, bills) = times(toTime(now), toTime(now).plusDays(400))
            val next = (evenings + bills.map { it.first }).minOrNull() ?: return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, toMs(next), pending)
        } catch (ex: Exception) { }
    }

    /** Shows what became due since the last time, then sets the next alarm. */
    fun fire(context: Context) {
        try {
            if (!CashStore.active(context)) return
            CashStore.ensure(context)
            CashStore.catchUp(context)
            val p = prefs(context)
            val now = toTime(System.currentTimeMillis())
            val seen = p.getLong("seen", 0L)
            p.edit().putLong("seen", toMs(now)).apply()
            if (seen != 0L && KhataAlerts.allowed(context)) {
                val late = now.minusHours(LATE_HOURS)
                val (evenings, bills) = times(toTime(seen).let { if (it.isBefore(late)) late else it }, now)
                val bn = UiSettings.bangla
                // With the lock on, no amount is shown outside the cashbook
                val hide = CashStore.data.settings.pin
                if (evenings.isNotEmpty()) {
                    val spent = CashStore.data.book?.let { CashMath.sums(it.entries, CashMath.today(), CashMath.today()).second } ?: 0L
                    show(
                        context, 4_510, if (bn) "আজকের খরচ লিখুন" else "Write today's costs",
                        if (hide) (if (bn) "ক্যাশবুক খুলতে চাপুন" else "Tap to open the cashbook")
                        else if (spent == 0L) (if (bn) "আজ এখনো কোনো খরচ লেখা হয়নি।" else "No expense has been written today.")
                        else if (bn) "আজ লিখেছেন ${CashText.taka(spent, true)}। কিছু বাদ পড়েছে?" else "Written today: ${CashText.taka(spent, false)}. Is anything missing?",
                    )
                }
                bills.take(10).forEach { (_, bill) ->
                    show(context, 45_000 + (bill.id % 100_000L).toInt(), bill.name, (if (bn) "কাল দিতে হবে" else "To pay tomorrow") + if (hide) "" else " · " + CashText.taka(bill.amount, bn))
                }
            }
        } catch (ex: Exception) { }
        schedule(context)
    }

    /** Tells that a budget is nearly used or used up. */
    fun budget(context: Context, title: String, body: String) { if (KhataAlerts.allowed(context)) show(context, 4_511, title, body) }

    private fun show(context: Context, id: Int, title: String, body: String) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null)
                nm.createNotificationChannel(NotificationChannel(CHANNEL, if (UiSettings.bangla) "ক্যাশবুক" else "Cashbook", NotificationManager.IMPORTANCE_DEFAULT))
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("openCash", true)
            }
            val tap = open?.let { PendingIntent.getActivity(context, 4503, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .apply { if (tap != null) setContentIntent(tap) }
                .build()
            nm.notify(id, n)
        } catch (ex: SecurityException) {
        } catch (ex: Exception) { }
    }
}

/** Receives the reminder alarm, the phone's restart (alarms are lost then) and a change of the clock. */
class CashAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CashAlerts.ACTION, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> CashAlerts.fire(context)
        }
    }
}
