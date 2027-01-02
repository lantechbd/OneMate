package com.lantechbd.onemate.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.lantechbd.onemate.engine.ClockAlarm
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.ClockTones
import com.lantechbd.onemate.ui.CalText
import com.lantechbd.onemate.ui.UiSettings
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * v0.1.454 (samples D4 to D8): the alarms and timers of the Clock page. Only the next alarm and the timer that ends first are given to
 * Android. They come at the exact minute when the user allowed exact alarms; without that Android may be some minutes late.
 */
object ClockAlerts {
    private const val PREFS = "onemate_clock"
    private const val CODE = 4601
    const val RING = "com.lantechbd.onemate.CLOCK_RING"
    const val TIMER = "com.lantechbd.onemate.CLOCK_TIMER"
    const val STOP = "com.lantechbd.onemate.CLOCK_STOP"
    const val LATER = "com.lantechbd.onemate.CLOCK_LATER"

    /** After this many minutes an alarm does not ring any more (the phone was off); it is told as missed. */
    private const val LATE_MS = 10 * 60_000L

    /** Set when the app was opened from a notification of the clock: "ev_alarm" or "ev_timer". */
    var openAsked by mutableStateOf("")

    private val handler = Handler(Looper.getMainLooper())
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun time(ms: Long): ZonedDateTime = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())

    /** The next time of [a] after [after] (ms), without its put-off time. */
    fun next(a: ClockAlarm, after: Long = System.currentTimeMillis()): Long? {
        val zone = if (a.prayer >= 0) IslamStore.place(IslamStore.settings).zone else ZoneId.systemDefault()
        return ClockMath.next(a, time(after), zone) { date, which -> ClockStore.prayer(date, which) }?.toInstant()?.toEpochMilli()
    }

    /** The alarm that rings first and when; a put-off alarm counts with its new time. */
    fun first(now: Long = System.currentTimeMillis()): Pair<ClockAlarm, Long>? {
        val all = ClockStore.alarms.filter { it.on }.mapNotNull { a -> next(a, now)?.let { a to it } } +
            ClockStore.later.entries.mapNotNull { (id, at) -> ClockStore.alarms.firstOrNull { it.id == id }?.let { it to at } }.filter { it.second > now }
        return all.minByOrNull { it.second }
    }

    private fun pending(context: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        context, code, Intent(context, ClockReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun open(context: Context, page: String, code: Int): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        it.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        it.putExtra("openClock", page)
        PendingIntent.getActivity(context, code, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Gives the next alarm and the next end of a timer to Android, or takes them back. */
    fun schedule(context: Context) {
        try {
            ClockStore.ensure(context)
            IslamStore.ensure(context)
            val p = prefs(context)
            val now = System.currentTimeMillis()
            if (p.getLong("seen", 0L) == 0L) p.edit().putLong("seen", now).apply()
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val exact = IslamStore.exactAllowed(context)
            val ring = pending(context, RING, CODE)
            am.cancel(ring)
            first(now)?.second?.let { at ->
                // With an exact alarm the phone shows the small clock at the top of the screen
                if (exact) am.setAlarmClock(AlarmManager.AlarmClockInfo(at, open(context, "ev_alarm", CODE + 2)), ring) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring)
            }
            val timer = pending(context, TIMER, CODE + 1)
            am.cancel(timer)
            val running = ClockStore.timers.filter { it.end > 0L }.minByOrNull { it.end }
            if (running != null) {
                val at = ClockStore.sinceBoot(context, running.end)
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, timer) else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, timer)
            }
            ClockNotes.timers(context, running)
            // Without exact alarms the app keeps the minute itself as long as it is open
            handler.removeCallbacksAndMessages(null)
            if (!exact) listOfNotNull(first(now)?.second?.minus(now), running?.end?.minus(ClockStore.beat(context))).minOrNull()?.takeIf { it < 86_400_000L }?.let { handler.postDelayed({ fire(context.applicationContext) }, it.coerceAtLeast(0L) + 60L) }
        } catch (ex: Exception) { }
    }

    /** After the clock or the time zone of the phone was changed. */
    fun moved(context: Context) {
        ClockStore.ensure(context)
        prefs(context).edit().putLong("seen", System.currentTimeMillis()).apply()
        schedule(context)
    }

    /** Rings what is due now, tells what was missed, and sets the next one. */
    fun fire(context: Context) {
        try {
            ClockStore.ensure(context)
            IslamStore.ensure(context)
            val now = System.currentTimeMillis()
            val seen = prefs(context).getLong("seen", now)
            prefs(context).edit().putLong("seen", now).apply()
            val due = ArrayList<Pair<ClockAlarm, Long>>()
            for (a in ClockStore.alarms) {
                if (!a.on) continue
                // Of an alarm that was missed on many days only the last time counts
                var at = next(a, maxOf(seen, a.from)) ?: continue
                if (at > now) continue
                var n = 0
                while (a.days != 0 && n < 400) { val after = next(a, at) ?: break; if (after > now) break; at = after; n++ }
                due.add(a to at)
            }
            ClockStore.off(context, due.filter { it.first.days == 0 }.map { it.first.id }.toSet())
            ClockStore.later.entries.filter { it.value <= now }.forEach { (id, at) -> ClockStore.dropLater(context, id); ClockStore.alarms.firstOrNull { it.id == id }?.let { due.add(it to at) } }
            due.sortedBy { it.second }.distinctBy { it.first.id }.forEach { (a, at) -> if (now - at <= LATE_MS) ClockRing.add(context, ClockRing.of(a, at)) else ClockNotes.missed(context, a, at) }
            val beat = ClockStore.beat(context)
            val ended = ClockStore.timers.filter { it.end in 1..(beat + 400L) }
            if (ended.isNotEmpty()) {
                val ids = ended.map { it.id }.toSet()
                ClockStore.keepTimers(context, ClockStore.timers.map { if (it.id in ids) it.copy(end = 0L, left = 0L, rang = true) else it })
                // One that ended long ago, while the phone was off, only shows on the page that it is over
                ended.filter { beat - it.end <= LATE_MS }.forEach { ClockRing.add(context, ClockRing.Item(true, it.id, it.name, now - (beat - it.end).coerceAtLeast(0L), it.total, "digital", "", false, true, 0, false)) }
            }
        } catch (ex: Exception) { }
        schedule(context)
    }
}

/** What rings now. The ringing page, the notification and the service all look at [now]. */
object ClockRing {
    /** One thing that rings; for a timer [timer] is true and [total] its length. */
    class Item(val timer: Boolean, val id: Int, val name: String, val at: Long, val total: Long, val tone: String, val toneName: String, val rise: Boolean, val buzz: Boolean, val snooze: Int, val sum: Boolean, val test: Boolean = false, val prayer: Int = -1, val shift: Int = 0)

    var now by mutableStateOf<Item?>(null)
        private set
    private val queue = ArrayList<Item>()

    fun of(a: ClockAlarm, at: Long, test: Boolean = false) = Item(false, a.id, a.name, at, 0L, a.tone, a.toneName, a.rise && !test, a.buzz, a.snooze, a.sum, test, a.prayer, a.shift)

    fun add(context: Context, item: Item) {
        if (now != null) { queue.add(item); return }
        now = item
        start(context)
    }

    private fun start(context: Context) {
        val i = Intent(context, ClockService::class.java)
        try { if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i) } catch (ex: Exception) {
            // Android did not let the service start (no permission for exact alarms): the notification rings by itself
            now?.let { ClockNotes.alone(context, it) }
        }
    }

    private fun after(context: Context) {
        val next = queue.removeFirstOrNull()
        now = next
        ClockNotes.clear(context)
        if (next == null) try { context.stopService(Intent(context, ClockService::class.java)) } catch (ex: Exception) { } else start(context)
    }

    /** The button or the right answer: it is over. An ended timer goes away. */
    fun stop(context: Context) {
        val n = now ?: return
        if (n.timer) ClockStore.dropTimer(context, n.id)
        after(context)
    }

    /** Again in some minutes; a timer gets one more minute. */
    fun later(context: Context, byHand: Boolean = true) {
        val n = now ?: return
        if (n.timer) ClockStore.moreTimer(context, n.id)
        else if (!n.test && n.snooze > 0) { ClockStore.setLater(context, n.id, System.currentTimeMillis() + n.snooze * 60_000L); ClockAlerts.schedule(context) }
        if (!byHand && !n.timer && n.snooze == 0) ClockStore.alarms.firstOrNull { it.id == n.id }?.let { ClockNotes.missed(context, it, n.at) }
        after(context)
    }
}

/** The notifications of the clock. */
internal object ClockNotes {
    const val ID = 46_001
    private const val RUN = 46_002
    private const val MISSED = 46_100
    private const val LOUD = "clock_ring"
    private const val ALONE = "clock_ring_alone"
    private const val QUIET = "clock_timer"

    private fun nm(context: Context) = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun channel(context: Context, id: String) {
        val m = nm(context)
        if (m.getNotificationChannel(id) != null) return
        val bn = UiSettings.bangla
        val c = NotificationChannel(
            id, when (id) { LOUD -> if (bn) "অ্যালার্ম ও টাইমার" else "Alarms and timers"; ALONE -> if (bn) "অ্যালার্ম, নিজের শব্দে" else "Alarms with their own sound"; else -> if (bn) "চলতি টাইমার" else "Running timer" },
            if (id == QUIET) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_HIGH,
        )
        // The service plays the melody itself, so this notification is silent
        if (id == LOUD) { c.setSound(null, null); c.enableVibration(false); c.lockscreenVisibility = Notification.VISIBILITY_PUBLIC }
        if (id == ALONE) c.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        m.createNotificationChannel(c)
    }

    fun title(r: ClockRing.Item, bn: Boolean): String = if (r.timer) r.name.ifEmpty { if (bn) "টাইমার" else "Timer" } + (if (bn) ", সময় শেষ" else ", time is up") else {
        val at = Instant.ofEpochMilli(r.at).atZone(ZoneId.systemDefault())
        listOf(com.lantechbd.onemate.ui.islamTime(at.hour * 60 + at.minute, bn), ClockWords.name(r.name, r.prayer, r.shift, bn)).filter { it.isNotEmpty() }.joinToString(", ")
    }

    private fun build(context: Context, r: ClockRing.Item, channel: String): Notification {
        channel(context, channel)
        val bn = UiSettings.bangla
        val page = PendingIntent.getActivity(
            context, 4611, Intent(context, com.lantechbd.onemate.AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        fun act(action: String, code: Int) = PendingIntent.getBroadcast(context, code, Intent(context, ClockReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
            .setContentTitle(title(r, bn))
            .setContentText(if (r.timer) ClockMath.length(r.total / 60_000L, bn).takeIf { r.total >= 60_000L } ?: "" else if (r.sum) (if (bn) "চেপে অঙ্কটি মেলান, তাহলে বন্ধ হবে" else "Tap and solve the sum to stop it") else if (bn) "অ্যালার্ম" else "Alarm")
            .setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true).setAutoCancel(false).setContentIntent(page).setFullScreenIntent(page, true)
            .apply {
                if (!r.sum || r.timer) addAction(0, if (bn) "বন্ধ করুন" else "Stop", act(ClockAlerts.STOP, 4612))
                if (r.timer) addAction(0, if (bn) "+১ মিনিট" else "+1 minute", act(ClockAlerts.LATER, 4613))
                else if (r.snooze > 0) addAction(0, if (bn) CalText.num(r.snooze, true) + " মিনিট পরে" else "In ${r.snooze} minutes", act(ClockAlerts.LATER, 4613))
            }.build()
    }

    fun ringing(context: Context, r: ClockRing.Item): Notification = build(context, r, LOUD)

    /** When the service could not start: the sound of the phone again and again until the notification is seen. */
    fun alone(context: Context, r: ClockRing.Item) {
        try { nm(context).notify(ID, build(context, r, ALONE).apply { flags = flags or Notification.FLAG_INSISTENT }) } catch (ex: Exception) { }
    }

    fun clear(context: Context) { try { nm(context).cancel(ID) } catch (ex: Exception) { } }

    fun missed(context: Context, a: ClockAlarm, at: Long) {
        try {
            if (!KhataAlerts.allowed(context)) return
            channel(context, QUIET)
            val bn = UiSettings.bangla
            val r = ClockRing.of(a, at)
            nm(context).notify(MISSED + a.id, NotificationCompat.Builder(context, QUIET).setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(if (bn) "অ্যালার্ম শোনা হয়নি" else "Missed alarm").setContentText(title(r, bn)).setAutoCancel(true)
                .apply { ClockAlerts.open(context, "ev_alarm", 4614)?.let { setContentIntent(it) } }.build())
        } catch (ex: Exception) { }
    }

    /** The timer that ends first counts down in the notifications, also when the app is closed. */
    fun timers(context: Context, t: com.lantechbd.onemate.engine.ClockTimer?) {
        try {
            if (t == null || !KhataAlerts.allowed(context)) { nm(context).cancel(RUN); return }
            channel(context, QUIET)
            val bn = UiSettings.bangla
            val left = t.end - ClockStore.beat(context)
            nm(context).notify(RUN, NotificationCompat.Builder(context, QUIET).setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(t.name.ifEmpty { if (bn) "টাইমার" else "Timer" }).setContentText(if (bn) "টাইমার চলছে" else "The timer is running")
                .setWhen(System.currentTimeMillis() + left).setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true)
                .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setTimeoutAfter(left.coerceAtLeast(1000L))
                .apply { ClockAlerts.open(context, "ev_timer", 4615)?.let { setContentIntent(it) } }.build())
        } catch (ex: Exception) { }
    }
}

/** Words that the page and the notifications share. */
internal object ClockWords {
    private val EN = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "the end of sehri")
    private val OF = listOf("ফজরের", "যোহরের", "আসরের", "মাগরিবের", "এশার", "সেহরি শেষের")

    /** "ফজরের ১৫ মিনিট আগে". */
    fun prayer(which: Int, shift: Int, bn: Boolean): String {
        val m = Math.abs(shift)
        return if (shift == 0) (if (bn) OF[which] + " সময়ে" else "At ${EN[which]}") else if (bn) OF[which] + " " + ClockMath.length(m.toLong(), true) + (if (shift < 0) " আগে" else " পরে")
        else ClockMath.length(m.toLong(), false) + (if (shift < 0) " before " else " after ") + EN[which]
    }

    fun name(name: String, prayer: Int, shift: Int, bn: Boolean): String = name.ifEmpty { if (prayer >= 0) prayer(prayer, shift, bn) else "" }

    private val TONES = mapOf(
        "morning" to ("Morning melody" to "সকালের সুর"), "soft" to ("Soft melody" to "মৃদু সুর"), "bell" to ("Bell" to "ঘণ্টা"), "classic" to ("Table clock" to "টেবিল ঘড়ি"),
        "digital" to ("Digital" to "ডিজিটাল"), "birds" to ("Birds" to "পাখির ডাক"), "phone" to ("The phone's alarm" to "ফোনের অ্যালার্ম"),
    )
    fun tone(tone: String, name: String, bn: Boolean): String = TONES[tone]?.let { if (bn) it.second else it.first } ?: name.ifEmpty { if (bn) "নিজের বাছাই" else "My choice" }
}

/** Plays a melody again and again through the alarm volume of the phone. */
object ClockSound {
    private var track: AudioTrack? = null
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var level = 1f
    private val attributes: AudioAttributes get() = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    /** The melody that is heard now as a sample on the page, or an empty word. */
    var sample by mutableStateOf("")
        private set

    fun play(context: Context, tone: String, rise: Boolean, quiet: Boolean = false) {
        stop()
        level = if (rise) 0.06f else 1f
        val top = if (quiet) 0.15f else 1f
        val own = tone != "phone" && ":" !in tone
        if (!own) try {
            val uri = if (tone == "phone") RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) else Uri.parse(tone)
            val m = MediaPlayer()
            m.setAudioAttributes(attributes)
            m.setDataSource(context, uri)
            m.isLooping = true
            m.prepare()
            m.start()
            player = m
        } catch (ex: Exception) { player = null }
        // Also when the chosen sound of the phone is not there any more
        if (player == null) try {
            val data = ClockTones.make(if (own) tone else "morning")
            val a = AudioTrack.Builder().setAudioAttributes(attributes)
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ClockTones.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(data.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            a.write(data, 0, data.size)
            a.setLoopPoints(0, data.size, -1)
            track = a
            loud(level * top)
            a.play()
        } catch (ex: Exception) { track = null }
        loud(level * top)
        // From soft to loud in about half a minute
        if (rise) handler.post(object : Runnable { override fun run() { if (track == null && player == null) return; level = (level + 0.03f).coerceAtMost(1f); loud(level * top); if (level < 1f) handler.postDelayed(this, 1000L) } })
    }

    private fun loud(v: Float) { try { track?.setVolume(v); player?.setVolume(v, v) } catch (ex: Exception) { } }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        try { track?.pause(); track?.release() } catch (ex: Exception) { }
        try { player?.stop() } catch (ex: Exception) { }
        try { player?.release() } catch (ex: Exception) { }
        track = null
        player = null
        sample = ""
    }

    /** Lets the user hear a melody for some seconds; the same one again stops it. */
    fun listen(context: Context, tone: String) {
        if (sample == tone) { stop(); return }
        play(context, tone, false)
        sample = tone
        handler.postDelayed({ if (sample == tone) stop() }, 8000L)
    }
}

/** Rings while the app is closed: the melody, the shaking and the notification that opens the ringing page over the lock screen. */
class ClockService : Service() {
    private var wake: PowerManager.WakeLock? = null
    private var focus: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val r = ClockRing.now
        if (r == null) { stopSelf(); return START_NOT_STICKY }
        try {
            val note = ClockNotes.ringing(this, r)
            if (Build.VERSION.SDK_INT >= 34) startForeground(
                ClockNotes.ID, note,
                // The type for alarm clocks needs the permission for exact alarms; without it the short one is allowed
                if (IslamStore.exactAllowed(this)) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE,
            ) else startForeground(ClockNotes.ID, note)
        } catch (ex: Exception) { ClockNotes.alone(this, r); stopSelf(); return START_NOT_STICKY }
        try {
            if (wake == null) wake = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "onemate:clock").apply { acquire(12 * 60_000L) }
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (focus == null) focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()).build().also { am.requestAudioFocus(it) }
            // During a phone call it is only heard softly
            ClockSound.play(this, r.tone, r.rise, quiet = am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION)
        } catch (ex: Exception) { }
        if (r.buzz) shake(this, longArrayOf(0L, 600L, 500L, 600L, 1100L), 0)
        // Nobody is there: it is put off by itself
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ if (ClockRing.now === r) ClockRing.later(this, false) }, if (r.timer) 2 * 60_000L else 5 * 60_000L)
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int) { ClockRing.later(this, false); stopSelf() }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        ClockSound.stop()
        try { vibrator(this)?.cancel() } catch (ex: Exception) { }
        try { focus?.let { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) } } catch (ex: Exception) { }
        try { wake?.let { if (it.isHeld) it.release() } } catch (ex: Exception) { }
        wake = null
        focus = null
        super.onDestroy()
    }

    companion object {
        @Suppress("DEPRECATION")
        internal fun vibrator(context: Context): Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        internal fun shake(context: Context, pattern: LongArray, repeat: Int) {
            try { vibrator(context)?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createWaveform(pattern, repeat), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()) } catch (ex: Exception) { }
        }
    }
}

/** Receives the alarm of Android, the buttons of the notification, the restart of the phone and a change of the clock. */
class ClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ClockAlerts.RING, ClockAlerts.TIMER, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> ClockAlerts.fire(context)
            // The clock was set: nothing rings for the time that was jumped over
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> ClockAlerts.moved(context)
            PrayerAlerts.EXACT_CHANGED -> ClockAlerts.schedule(context)
            ClockAlerts.STOP -> ClockRing.stop(context)
            ClockAlerts.LATER -> ClockRing.later(context)
        }
    }
}
