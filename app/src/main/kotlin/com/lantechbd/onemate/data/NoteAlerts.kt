package com.lantechbd.onemate.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.ui.UiSettings

/** v0.1.454: the reminders of the notes. Only the nearest one is given to Android; it comes at the minute when exact alarms are allowed. */
object NoteAlerts {
    private const val PREFS = "onemate_notes"
    private const val CHANNEL = "notes"
    private const val CODE = 4951
    const val FIRE = "com.lantechbd.onemate.NOTE_REMIND"

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(context, CODE, Intent(context, NoteReceiver::class.java).setAction(FIRE), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(context: Context) {
        try {
            NoteStore.ensure(context)
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            if (p.getLong("seen", 0L) == 0L) p.edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val at = NoteStore.live.map { it.remind }.filter { it > now }.minOrNull()
            am.cancel(pending(context))
            if (at != null) { if (IslamStore.exactAllowed(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context)) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context)) }
        } catch (ex: Exception) { }
    }

    /** Shows what came due since the last look; after a day with the phone switched off it still tells. */
    fun fire(context: Context) {
        try {
            NoteStore.ensure(context)
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val seen = p.getLong("seen", now)
            p.edit().putLong("seen", now).apply()
            NoteStore.live.filter { it.remind in (seen + 1)..now && now - it.remind < 86_400_000L }.forEach { n -> show(context, n.id) }
        } catch (ex: Exception) { }
        schedule(context)
    }

    private fun show(context: Context, id: Long) {
        val n = NoteStore.note(id) ?: return
        val bn = UiSettings.bangla
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, if (bn) "নোটের রিমাইন্ডার" else "Reminders of notes", NotificationManager.IMPORTANCE_HIGH))
        val body = NoteText.body(n)
        val title = if (n.locked) (if (bn) "তালা দেওয়া নোট" else "Locked note") else n.title.ifBlank { body.lineSequence().firstOrNull().orEmpty().take(60) }.ifBlank { if (bn) "নোট" else "Note" }
        val text = if (n.locked) (if (bn) "খুলতে চাপুন" else "Tap to open") else body.take(300)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            it.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            it.putExtra("openNote", id)
            PendingIntent.getActivity(context, CODE + 1 + (id % 40).toInt(), it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        try {
            nm.notify(
                49_001 + (id % 900).toInt(),
                NotificationCompat.Builder(context, CHANNEL).setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome).setContentTitle(title).setContentText(text.replace('\n', ' ')).setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(open).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER).build(),
            )
        } catch (ex: SecurityException) { }
    }
}

class NoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) NoteAlerts.schedule(context) else NoteAlerts.fire(context)
    }
}
