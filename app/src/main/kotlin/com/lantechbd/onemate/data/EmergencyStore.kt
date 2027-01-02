package com.lantechbd.onemate.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.ClockTones
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow

/**
 * v0.1.454 (samples H1 to H4): the own people and the health facts of the Emergency page. They stay on this phone: no cloud, no
 * backup of Android (allowBackup is off), no account.
 */
object EmergencyStore {
    private const val PREFS = "onemate_emergency"
    class Person(val id: Int, val name: String, val phone: String)
    data class Info(val name: String = "", val born: Int = 0, val blood: String = "", val illness: String = "", val medicine: String = "", val allergy: String = "", val contact: String = "", val phone: String = "") {
        val empty: Boolean get() = this == Info()
    }

    var people by mutableStateOf(listOf<Person>())
        private set
    var info by mutableStateOf(Info())
        private set
    private var loaded = false

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        people = (p.getString("people", null) ?: "").split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.map { Person(it.int(0), it.text(1), it.text(2)) }
        val i = SavedCells(p.getString("info", null) ?: "")
        info = Info(i.text(0), i.int(1), i.text(2), i.text(3), i.text(4), i.text(5), i.text(6), i.text(7))
    }

    private fun keep(context: Context) {
        val i = info
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("people", people.joinToString("\n") { SavedRow.row(it.id, it.name, it.phone) })
            .putString("info", if (i.empty) "" else SavedRow.row(i.name, i.born, i.blood, i.illness, i.medicine, i.allergy, i.contact, i.phone)).apply()
    }

    /** A new person ([id] = 0) or a changed one. */
    fun put(context: Context, id: Int, name: String, phone: String) {
        val p = Person(if (id > 0) id else (people.maxOfOrNull { it.id } ?: 0) + 1, name.trim(), phone.trim())
        people = if (people.any { it.id == p.id }) people.map { if (it.id == p.id) p else it } else people + p
        keep(context)
    }

    fun remove(context: Context, id: Int) { people = people.filter { it.id != id }; keep(context) }
    /** v0.1.455: puts a person back at the place in the list they had. */
    fun bring(context: Context, p: Person, at: Int) { if (people.none { it.id == p.id }) { people = people.toMutableList().apply { add(at.coerceIn(0, size), p) }; keep(context) } }

    fun save(context: Context, next: Info) { info = next; keep(context) }
}

/** The siren: as loud as the phone can, also when the ringing is switched off. The volume is put back afterwards. */
object Siren {
    var on by mutableStateOf(false)
        private set
    private var track: AudioTrack? = null
    private var before = -1

    fun toggle(context: Context) { if (on) stop(context) else start(context) }

    fun start(context: Context) {
        stop(context)
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            try { before = am.getStreamVolume(AudioManager.STREAM_ALARM); am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0) } catch (ex: Exception) { before = -1 }
            val data = ClockTones.make("siren")
            val a = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ClockTones.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(data.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            a.write(data, 0, data.size)
            a.setLoopPoints(0, data.size, -1)
            a.play()
            track = a
            on = true
        } catch (ex: Exception) { stop(context) }
    }

    fun stop(context: Context) {
        try { track?.pause(); track?.release() } catch (ex: Exception) { }
        track = null
        on = false
        if (before >= 0) try { (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).setStreamVolume(AudioManager.STREAM_ALARM, before, 0) } catch (ex: Exception) { }
        before = -1
    }
}
