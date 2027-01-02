package com.lantechbd.onemate.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.Morse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * v0.1.454 (samples J1 to J5): the torch of the phone: steady, SOS, flashing or a text in Morse code, with an end by itself. Switching
 * the torch needs no permission. The steady light stays on when the page is left; the blinking ones end with the page.
 */
object TorchControl {
    const val STEADY = 0
    const val SOS = 1
    const val FLASH = 2
    const val MORSE = 3
    private const val PREFS = "onemate_torch"
    const val ACTION = "com.lantechbd.onemate.TORCH_OFF"

    var on by mutableStateOf(false)
        private set
    var mode by mutableStateOf(STEADY)
        private set
    /** Minutes until it goes off by itself, 0 = never. An SOS is never ended by the clock. */
    var minutes by mutableStateOf(10)
        private set
    /** The moment it goes off (elapsed time of the phone), 0 = none. */
    var endAt by mutableStateOf(0L)
        private set
    /** Brightness 0 to 1, for phones with Android 13 that can change it. */
    var level by mutableStateOf(0.7f)
        private set
    /** Flashes in one second: one to three. More would be a danger for people with epilepsy. */
    var speed by mutableStateOf(2)
        private set
    var text by mutableStateOf("")
        private set
    var sound by mutableStateOf(false)
        private set
    /** The sign of the code that is being sent, -1 = none. */
    var step by mutableStateOf(-1)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var camera: String? = null
    /** How many steps of brightness the phone has; 1 = it cannot be changed. */
    var steps = 1
        private set
    private var ready = false
    private var watching = false

    private fun manager(context: Context) = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    fun ensure(context: Context) {
        if (ready) return
        ready = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        minutes = p.getInt("minutes", 10)
        level = p.getFloat("level", 0.7f).coerceIn(0.05f, 1f)
        speed = p.getInt("speed", 2).coerceIn(1, 3)
        text = p.getString("text", null) ?: ""
        sound = p.getBoolean("sound", false)
        try {
            val m = manager(context)
            val all = m?.cameraIdList?.filter { m.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: emptyList()
            camera = all.firstOrNull { m!!.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK } ?: all.firstOrNull()
            val id = camera
            if (id != null && Build.VERSION.SDK_INT >= 33) steps = m!!.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } catch (ex: Exception) { }
        watch(context)
    }

    /** v0.1.455: Reset. How long, how bright and how fast, the words of the Morse code and the beep go back to the start. */
    fun reset(context: Context): () -> Unit { if (on) off(context); return resetKeys(context, PREFS, listOf("minutes", "level", "speed", "text", "sound")) { ready = false; ensure(context) } }
    fun changed(): Boolean = minutes != 10 || level != 0.7f || speed != 2 || text.isNotEmpty() || sound

    /** Is there a light at all? */
    fun has(context: Context): Boolean { ensure(context); return camera != null && context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) }

    /** The torch can also be switched in the quick settings of the phone, or the camera can take it; the page follows. */
    private fun watch(context: Context) {
        if (watching) return
        watching = true
        try {
            manager(context)?.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(id: String, enabled: Boolean) {
                    if (id != camera || mode != STEADY) return
                    if (enabled && !on) { on = true } else if (!enabled && on) { on = false; endAt = 0L }
                }
                override fun onTorchModeUnavailable(id: String) { if (id == camera && on) { job?.cancel(); job = null; on = false; endAt = 0L; step = -1 } }
            }, null)
        } catch (ex: Exception) { watching = false }
    }

    private fun keep(context: Context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("minutes", minutes).putFloat("level", level).putInt("speed", speed).putString("text", text).putBoolean("sound", sound).apply() }

    private fun light(context: Context, lit: Boolean) {
        val id = camera ?: return
        try {
            val m = manager(context) ?: return
            if (lit && Build.VERSION.SDK_INT >= 33 && steps > 1) m.turnOnTorchWithStrengthLevel(id, Math.round(level * steps).coerceIn(1, steps)) else m.setTorchMode(id, lit)
        } catch (ex: Exception) { }
    }

    fun toggle(context: Context) { if (on) off(context) else start(context) }

    fun start(context: Context) {
        ensure(context)
        if (camera == null) return
        val app = context.applicationContext
        job?.cancel()
        on = true
        step = -1
        endAt = if (minutes > 0 && mode != SOS) SystemClock.elapsedRealtime() + minutes * 60_000L else 0L
        plan(app)
        job = scope.launch {
            when (mode) {
                STEADY -> { light(app, true); while (isActive && on) { if (endAt > 0L && SystemClock.elapsedRealtime() >= endAt) { off(app); break }; delay(500L) } }
                FLASH -> while (isActive) { if (over(app)) break; val half = 500L / speed; light(app, true); delay(half); light(app, false); delay(half) }
                else -> {
                    val signs = Morse.signs(if (mode == SOS) "SOS" else text.ifEmpty { "HELP" })
                    val unit = 190L
                    while (isActive && signs.isNotEmpty()) {
                        for (i in signs.indices) {
                            if (over(app)) return@launch
                            step = i
                            val k = signs[i].kind
                            if (Morse.on(k) > 0) { light(app, true); if (sound) Beep.set(true); delay(unit * Morse.on(k)); light(app, false); Beep.set(false) }
                            delay(unit * Morse.off(k))
                        }
                        step = signs.size
                        delay(unit * 6)
                    }
                }
            }
        }
    }

    private fun over(context: Context): Boolean { if (endAt > 0L && SystemClock.elapsedRealtime() >= endAt) { off(context); return true }; return false }

    fun off(context: Context) {
        job?.cancel()
        job = null
        on = false
        endAt = 0L
        step = -1
        Beep.stop()
        light(context, false)
        plan(context.applicationContext)
    }

    /** The app is left: a steady light stays, the others would stop in the middle and end here. */
    fun left(context: Context) { if (on && mode != STEADY) off(context) }

    fun choose(context: Context, m: Int) { val run = on; if (run) off(context); mode = m; if (run) start(context) }
    fun after(context: Context, m: Int) { minutes = m; keep(context); if (on && mode != SOS) { endAt = if (m > 0) SystemClock.elapsedRealtime() + m * 60_000L else 0L; plan(context.applicationContext) } }
    fun bright(context: Context, v: Float) { level = v.coerceIn(0.05f, 1f); keep(context); if (on && mode == STEADY) light(context, true) }
    fun pace(context: Context, v: Int) { speed = v.coerceIn(1, 3); keep(context) }
    fun write(context: Context, s: String) { text = s; keep(context); if (on && mode == MORSE) start(context) }
    fun loud(context: Context, v: Boolean) { sound = v; keep(context); if (!v) Beep.stop() }

    /** While the app sleeps its own clock can stand still; an alarm of Android switches the light off then. */
    private fun plan(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val p = PendingIntent.getBroadcast(context, 4901, Intent(context, TorchReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(p)
            if (on && endAt > 0L) am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAt + 1500L, p)
        } catch (ex: Exception) { }
    }

    /** An even tone that is made silent and loud again, so each dot is as long as its light. */
    private object Beep {
        private var track: AudioTrack? = null
        fun set(loud: Boolean) {
            try {
                if (loud && track == null) {
                    val rate = 22_050
                    // A whole number of waves, so the loop has no click
                    val data = ShortArray(rate / 10) { i -> (Math.sin(2 * Math.PI * 700.0 * i / rate) * 15_000).toInt().toShort() }
                    track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(data.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().apply { write(data, 0, data.size); setLoopPoints(0, data.size, -1); setVolume(0f); play() }
                }
                track?.setVolume(if (loud) 1f else 0f)
            } catch (ex: Exception) { }
        }
        fun stop() { try { track?.pause(); track?.release() } catch (ex: Exception) { }; track = null }
    }
}

/** Switches the torch off when its time is over. */
class TorchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { if (intent.action == TorchControl.ACTION) TorchControl.off(context) }
}
