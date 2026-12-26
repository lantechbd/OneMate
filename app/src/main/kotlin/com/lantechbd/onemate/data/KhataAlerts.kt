package com.lantechbd.onemate.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * v0.1.430: khata notifications on this phone.
 * 1. Return date: in the morning, the customers whose promised return date is today.
 * 2. Night summary: credit given and money received today.
 * The khata screen writes a small snapshot whenever the khata changes; the alarm reads only that snapshot,
 * so nothing is fetched in the background. Alarms are inexact (no exact-alarm permission is needed).
 */
object KhataAlerts {
    private const val PREFS = "khata_alerts"
    private const val CHANNEL = "khata_alerts"
    const val ACTION_DUE = "com.lantechbd.onemate.KHATA_DUE"
    const val ACTION_NIGHT = "com.lantechbd.onemate.KHATA_NIGHT"
    private const val DUE_HOUR = 9
    private const val NIGHT_HOUR = 21

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Set when the app was opened from a khata notification; the calculator screen then opens the khata. */
    var openAsked by androidx.compose.runtime.mutableStateOf(false)

    fun dueOn(context: Context): Boolean = prefs(context).getBoolean("dueOn", false)
    fun nightOn(context: Context): Boolean = prefs(context).getBoolean("nightOn", false)

    fun setDueOn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean("dueOn", on).apply()
        schedule(context)
    }

    fun setNightOn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean("nightOn", on).apply()
        schedule(context)
    }

    /** True when Android lets this app show notifications (Android 13+ asks the person). */
    fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** One person whose return date is set: name, ready amount text and the day (local midnight). */
    data class Due(val name: String, val amount: String, val day: Long)

    /**
     * Saves what the alarms will show. [days] holds, per day (local midnight), the ready texts of
     * credit given and money received; [bangla] is the language of the notification text.
     */
    fun writeSnapshot(context: Context, due: List<Due>, days: Map<Long, Pair<String, String>>, newToday: Int, today: Long, bangla: Boolean) {
        try {
            val d = JSONArray()
            due.take(200).forEach { d.put(JSONObject().put("n", it.name).put("a", it.amount).put("d", it.day)) }
            val s = JSONObject()
            days.forEach { (day, v) -> s.put(day.toString(), JSONObject().put("g", v.first).put("r", v.second)) }
            prefs(context).edit()
                .putString("due", d.toString()).putString("days", s.toString())
                .putInt("newCount", newToday).putLong("newDay", today).putBoolean("bn", bangla).apply()
        } catch (ex: Exception) { }
    }

    private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun nextAt(hour: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis() + 60_000L) cal.add(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    private fun pending(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code, Intent(context, KhataAlertReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Sets or clears the two daily alarms to match the switches. Called at app start, after a restart of the phone and when a switch changes. */
    fun schedule(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val due = pending(context, ACTION_DUE, 4301)
            val night = pending(context, ACTION_NIGHT, 4302)
            am.cancel(due)
            am.cancel(night)
            if (dueOn(context)) am.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextAt(DUE_HOUR), AlarmManager.INTERVAL_DAY, due)
            if (nightOn(context)) am.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextAt(NIGHT_HOUR), AlarmManager.INTERVAL_DAY, night)
        } catch (ex: Exception) { }
    }

    /** Builds and shows the notification for [action] from the saved snapshot. */
    fun fire(context: Context, action: String) {
        if (!allowed(context)) return
        val p = prefs(context)
        val bn = p.getBoolean("bn", false)
        val today = startOfDay(System.currentTimeMillis())
        val (title, body) = when (action) {
            ACTION_DUE -> {
                if (!dueOn(context)) return
                val list = try {
                    val arr = JSONArray(p.getString("due", "[]"))
                    (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optLong("d") == today }
                } catch (ex: Exception) { emptyList() }
                if (list.isEmpty()) return
                if (list.size == 1) {
                    val o = list[0]
                    (if (bn) "আজ ${o.optString("n")}-এর টাকা ফেরতের দিন" else "Return date today: ${o.optString("n")}") to
                        (if (bn) "${o.optString("a")} পাবেন" else "You will get ${o.optString("a")}")
                } else {
                    val names = list.take(4).joinToString(", ") { it.optString("n") } + if (list.size > 4) " …" else ""
                    (if (bn) "আজ ${list.size} জনের টাকা ফেরতের দিন" else "Return date today: ${list.size} customers") to names
                }
            }
            ACTION_NIGHT -> {
                if (!nightOn(context)) return
                val day = try { JSONObject(p.getString("days", "{}")).optJSONObject(today.toString()) } catch (ex: Exception) { null }
                val newCount = if (p.getLong("newDay", 0L) == today) p.getInt("newCount", 0) else 0
                val tomorrow = try {
                    val arr = JSONArray(p.getString("due", "[]"))
                    val next = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
                    (0 until arr.length()).count { arr.getJSONObject(it).optLong("d") == next }
                } catch (ex: Exception) { 0 }
                // Nothing happened today and nothing is due tomorrow: stay quiet
                if (day == null && newCount == 0 && tomorrow == 0) return
                val parts = mutableListOf<String>()
                if (day != null) {
                    parts += if (bn) "বাকি দিলেন ${day.optString("g")} · আদায় ${day.optString("r")}" else "Credit given ${day.optString("g")} · Received ${day.optString("r")}"
                }
                if (newCount > 0) parts += if (bn) "নতুন কাস্টমার $newCount" else "New customers: $newCount"
                if (tomorrow > 0) parts += if (bn) "কাল ফেরতের দিন $tomorrow জনের" else "Due tomorrow: $tomorrow"
                (if (bn) "আজকের হিসাব" else "Today's khata") to parts.joinToString("\n")
            }
            else -> return
        }
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, if (bn) "খাতা" else "Khata", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("openKhata", true)
            }
            val tap = open?.let { PendingIntent.getActivity(context, 4303, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(body.lineSequence().firstOrNull().orEmpty())
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .apply { if (tap != null) setContentIntent(tap) }
                .build()
            nm.notify(if (action == ACTION_DUE) 4301 else 4302, n)
        } catch (ex: SecurityException) {
        } catch (ex: Exception) { }
    }
}

/** Receives the two daily khata alarms, and the phone's restart (alarms are lost when the phone restarts). */
class KhataAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> KhataAlerts.schedule(context)
            KhataAlerts.ACTION_DUE, KhataAlerts.ACTION_NIGHT -> KhataAlerts.fire(context, intent.action.orEmpty())
        }
    }
}
