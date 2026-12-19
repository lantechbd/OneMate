package com.lantechbd.onemate.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * v0.1.327: the beep of the buzzer and the speaker on the Electronics board. The tone is made by code (a sine wave in a
 * small buffer that loops), so the app has no audio file. [set] starts and stops the two voices.
 */
object BoardSound {
    private const val RATE = 24000
    private const val FRAMES = 2400
    private const val PREFS = "elcn_board_sound"
    private var buzz: AudioTrack? = null
    private var speaker: AudioTrack? = null

    /** A looping track of [cycles] whole sine cycles in [FRAMES] frames: the pitch is cycles x RATE / FRAMES (270 = 2700 Hz, 44 = 440 Hz). */
    private fun make(cycles: Int, volume: Float): AudioTrack? = try {
        val data = ShortArray(FRAMES) { (sin(2.0 * PI * cycles * it / FRAMES) * 0.6 * Short.MAX_VALUE).toInt().toShort() }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(FRAMES * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, FRAMES)
        track.setLoopPoints(0, FRAMES, -1)
        track.setVolume(volume)
        track.play()
        track
    } catch (e: Exception) {
        null
    }

    private fun stop(track: AudioTrack?) {
        try { track?.stop() } catch (e: Exception) { /* already stopped */ }
        try { track?.release() } catch (e: Exception) { /* already released */ }
    }

    /** Turns the buzzer tone (2.7 kHz) and the speaker tone (440 Hz) on or off. */
    @Synchronized
    fun set(buzzer: Boolean, speakerOn: Boolean) {
        if (buzzer && buzz == null) buzz = make(270, 0.35f)
        if (!buzzer && buzz != null) { stop(buzz); buzz = null }
        if (speakerOn && speaker == null) speaker = make(44, 0.5f)
        if (!speakerOn && speaker != null) { stop(speaker); speaker = null }
    }

    fun isMuted(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("mute", false)

    fun setMuted(context: Context, muted: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("mute", muted).apply()
    }
}
