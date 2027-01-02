package com.lantechbd.onemate.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.ClockAlarm
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.ClockTimer
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import java.time.LocalDate

/** v0.1.454: what the Clock page keeps on the phone: alarms, timers, the stopwatch and the chosen cities. */
object ClockStore {
    private const val PREFS = "onemate_clock"
    private var loaded = false

    var alarms by mutableStateOf(emptyList<ClockAlarm>())
        private set
    var timers by mutableStateOf(emptyList<ClockTimer>())
        private set
    var cities by mutableStateOf(ClockMath.FIRST_CITIES)
        private set
    /** Digits only instead of the clock with hands. */
    var digital by mutableStateOf(false)
        private set
    /** Alarms that were put off with the button of the ringing page: the alarm and the moment it rings again. */
    var later by mutableStateOf(emptyMap<Int, Long>())
        private set

    /** The stopwatch: it runs since [start] (0 = it stands still), [sum] is the time before that, [laps] the whole times at each lap. */
    class Watch(val start: Long = 0L, val sum: Long = 0L, val laps: List<Long> = emptyList()) { fun total(now: Long): Long = sum + if (start > 0L) (now - start).coerceAtLeast(0L) else 0L }
    var watch by mutableStateOf(Watch())
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        alarms = lines(p.getString("alarms", null)).map { c ->
            ClockAlarm(
                c.int(0), c.int(1, 7).coerceIn(0, 23), c.int(2).coerceIn(0, 59), c.int(3).coerceIn(0, 127), c.text(4), c.text(5, ClockMath.TONES[0]), c.text(6), c.on(7, true), c.on(8, true), c.int(9, 10), c.on(10), c.on(11),
                c.int(12, -1).coerceIn(-1, 5), c.int(13), c.long(14),
            )
        }
        timers = lines(p.getString("timers", null)).map { c -> ClockTimer(c.int(0), c.text(1), c.long(2, 60_000L), c.long(3), c.long(4), c.on(5)) }
        cities = p.getString("cities", null)?.split('\n')?.filter { ClockMath.city(it) != null } ?: ClockMath.FIRST_CITIES
        digital = p.getBoolean("digital", false)
        later = lines(p.getString("later", null)).associate { it.int(0) to it.long(1) }
        watch = p.getString("watch", null)?.let { SavedCells(it) }?.let { c -> Watch(c.long(0), c.long(1), c.text(2).split(',').mapNotNull { it.toLongOrNull() }) } ?: Watch()
    }

    private fun lines(s: String?): List<SavedCells> = s?.split('\n')?.filter { it.isNotBlank() }?.map { SavedCells(it) } ?: emptyList()

    private fun keepAlarms(context: Context, list: List<ClockAlarm>) {
        alarms = list.sortedWith(compareBy({ it.prayer < 0 }, { if (it.prayer < 0) it.hour * 60 + it.minute else it.prayer * 1000 + it.shift }))
        prefs(context).edit().putString("alarms", alarms.joinToString("\n") { a ->
            SavedRow.row(a.id, a.hour, a.minute, a.days, a.name, a.tone, a.toneName, a.rise, a.buzz, a.snooze, a.sum, a.on, a.prayer, a.shift, a.from)
        }).apply()
    }

    fun newId(): Int = ((alarms.map { it.id } + timers.map { it.id }).maxOrNull() ?: 0) + 1

    /** Adds the alarm or puts it in the place of the one with the same number. */
    fun put(context: Context, a: ClockAlarm) { ensure(context); dropLater(context, a.id); keepAlarms(context, alarms.filter { it.id != a.id } + a); ClockAlerts.schedule(context) }
    fun remove(context: Context, id: Int) { ensure(context); dropLater(context, id); keepAlarms(context, alarms.filter { it.id != id }); ClockAlerts.schedule(context) }

    /** For the alarm receiver: the switch of an alarm for once goes off after it rang. */
    internal fun off(context: Context, ids: Set<Int>) { if (ids.isNotEmpty()) keepAlarms(context, alarms.map { if (it.id in ids) it.copy(on = false) else it }) }

    fun setLater(context: Context, id: Int, at: Long) { later = later + (id to at); keepLater(context) }
    fun dropLater(context: Context, id: Int) { if (id in later) { later = later - id; keepLater(context) } }
    private fun keepLater(context: Context) { prefs(context).edit().putString("later", later.entries.joinToString("\n") { SavedRow.row(it.key, it.value) }).apply() }

    fun keepTimers(context: Context, list: List<ClockTimer>) {
        timers = list
        prefs(context).edit().putString("timers", list.joinToString("\n") { SavedRow.row(it.id, it.name, it.total, it.end, it.left, it.rang) }).apply()
        ClockAlerts.schedule(context)
    }

    fun startTimer(context: Context, name: String, total: Long) { ensure(context); keepTimers(context, listOf(ClockTimer(newId(), name, total, beat(context) + total, total)) + timers) }
    fun pauseTimer(context: Context, id: Int) { val now = beat(context); keepTimers(context, timers.map { if (it.id == id && it.end > 0L) it.copy(end = 0L, left = (it.end - now).coerceAtLeast(1L)) else it }) }
    fun goTimer(context: Context, id: Int) { val now = beat(context); keepTimers(context, timers.map { if (it.id == id && it.end == 0L) it.copy(end = now + it.left.coerceAtLeast(1000L), rang = false) else it }) }
    fun dropTimer(context: Context, id: Int) = keepTimers(context, timers.filter { it.id != id })
    /** v0.1.455: puts a timer back that was just cancelled; it has gone on counting in between. */
    fun bring(context: Context, x: ClockTimer) { if (timers.none { it.id == x.id }) keepTimers(context, listOf(x) + timers) }
    fun nameTimer(context: Context, id: Int, name: String) = keepTimers(context, timers.map { if (it.id == id) it.copy(name = name) else it })

    /** One more minute, also for a timer that just ended. */
    fun moreTimer(context: Context, id: Int) {
        val now = beat(context)
        keepTimers(context, timers.map {
            if (it.id != id) it else if (it.end > 0L) it.copy(end = it.end + 60_000L, total = maxOf(it.total, it.end + 60_000L - now))
            else if (it.rang) it.copy(end = now + 60_000L, left = 60_000L, total = 60_000L, rang = false) else it.copy(left = it.left + 60_000L, total = maxOf(it.total, it.left + 60_000L))
        })
    }

    fun setCities(context: Context, list: List<String>) { cities = list; prefs(context).edit().putString("cities", list.joinToString("\n")).apply() }
    fun setDigital(context: Context, on: Boolean) { digital = on; prefs(context).edit().putBoolean("digital", on).apply() }
    fun setWatch(context: Context, w: Watch) { watch = w; prefs(context).edit().putString("watch", SavedRow.row(w.start, w.sum, w.laps.joinToString(","))).apply() }

    /**
     * The time for timers and the stopwatch, in ms. It goes on evenly when somebody sets the clock of the phone, and it goes on over a
     * restart of the phone by the clock of the wall.
     */
    fun beat(context: Context): Long {
        val run = SystemClock.elapsedRealtime()
        if (shift == Long.MIN_VALUE) {
            val p = prefs(context)
            val boot = try { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0) } catch (ex: Exception) { 0 }
            if (p.getInt("boot", -1) == boot && p.contains("shift")) shift = p.getLong("shift", 0L)
            else { shift = System.currentTimeMillis() - run; p.edit().putInt("boot", boot).putLong("shift", shift).apply() }
        }
        return run + shift
    }
    private var shift = Long.MIN_VALUE

    /** The moment of [beat] as the phone counts it since its start, for the alarm of a timer. */
    internal fun sinceBoot(context: Context, at: Long): Long { beat(context); return at - shift }

    /** The minute of a prayer on a date at the place of the Islamic page; 5 = the end of sehri. */
    fun prayer(date: LocalDate, which: Int): Int? {
        if (which == 5) return IslamStore.fast(date)?.first
        val day = IslamStore.day(date) ?: return null
        return day.minutes[intArrayOf(0, 2, 3, 4, 5)[which.coerceIn(0, 4)]]
    }
}
