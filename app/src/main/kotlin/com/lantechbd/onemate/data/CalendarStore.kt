package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.CalEvent
import com.lantechbd.onemate.engine.CalEvents
import com.lantechbd.onemate.engine.Holiday
import com.lantechbd.onemate.engine.Holidays

/**
 * v0.1.451: the choices of the calendar page. [weekStart] 0 Sunday, 1 Monday, 6 Saturday; [weekend] is the place in
 * [CalendarStore.WEEKENDS]; [adjust] is the user's own Hijri correction in days; [optional] 0 none, 1 to 5 a group of
 * optional holidays, 6 all of them; [usual] is the minute of the day at which whole-day reminders ring.
 */
data class CalSettings(
    val weekStart: Int = 0, val weekend: Int = 0, val bangla: Boolean = true, val hijri: Boolean = true, val adjust: Int = 0,
    val holidays: Boolean = true, val optional: Int = 0, val remindOn: Boolean = true, val holidayRemind: Boolean = false, val usual: Int = 540,
)

/** v0.1.451: the entries, the choices and the holiday list of the calendar page. Everything stays in this app on this phone. */
object CalendarStore {
    private const val PREFS = "onemate_calendar"

    /** Weekend choices as days of the week (1 Monday to 7 Sunday): Friday + Saturday, Friday, Saturday + Sunday, Sunday. */
    val WEEKENDS: List<Set<Int>> = listOf(setOf(5, 6), setOf(5), setOf(6, 7), setOf(7))

    var events by mutableStateOf<List<CalEvent>>(emptyList())
        private set
    var settings by mutableStateOf(CalSettings())
        private set
    var holidays by mutableStateOf<List<Holiday>>(emptyList())
        private set
    private var onlineAdjust by mutableStateOf(0)
    private var loaded = false

    /** How far the Hijri date of Bangladesh stands from the Umm al-Qura calendar: one day behind, plus the corrections. */
    val shift: Int get() = -1 + onlineAdjust + settings.adjust

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        events = CalEvents.decode(p.getString("events", "") ?: "") ?: emptyList()
        settings = CalSettings(
            p.getInt("weekStart", 0), p.getInt("weekend", 0).coerceIn(0, WEEKENDS.size - 1), p.getBoolean("bangla", true), p.getBoolean("hijri", true),
            p.getInt("adjust", 0), p.getBoolean("holidays", true), p.getInt("optional", 0), p.getBoolean("remindOn", true),
            p.getBoolean("holidayRemind", false), p.getInt("usual", 540),
        )
        readOnline(context)
    }

    private fun readOnline(context: Context) {
        val p = prefs(context)
        holidays = Holidays.merge(Holidays.parse(p.getString("onlineList", "") ?: ""))
        onlineAdjust = p.getInt("onlineAdjust", 0).coerceIn(-2, 2)
    }

    /** Saves the entries and sets the next reminder. A reminder that is already due is shown first, so none is lost. */
    fun saveEvents(context: Context, list: List<CalEvent>) {
        ensure(context)
        CalendarAlerts.fire(context)
        events = list.sortedBy { it.day }
        prefs(context).edit().putString("events", CalEvents.encode(events)).apply()
        CalendarAlerts.schedule(context, fresh = true)
    }

    fun saveSettings(context: Context, value: CalSettings) {
        ensure(context)
        CalendarAlerts.fire(context)
        settings = value
        prefs(context).edit()
            .putInt("weekStart", value.weekStart).putInt("weekend", value.weekend).putBoolean("bangla", value.bangla).putBoolean("hijri", value.hijri)
            .putInt("adjust", value.adjust).putBoolean("holidays", value.holidays).putInt("optional", value.optional)
            .putBoolean("remindOn", value.remindOn).putBoolean("holidayRemind", value.holidayRemind).putInt("usual", value.usual).apply()
        CalendarAlerts.schedule(context, fresh = true)
    }

    /** Ticks or unticks a bill or task on [day]; the last 60 ticks are kept. */
    fun toggleDone(context: Context, id: Long, day: Long) = saveEvents(context, events.map { e ->
        if (e.id != id) e else e.copy(done = if (day in e.done) e.done - day else (e.done + day).takeLast(60))
    })

    /** Keeps what came from the internet; true when it is different from what was saved. An empty or broken list is not taken. */
    fun keepOnline(context: Context, list: String, adjust: Int): Boolean {
        ensure(context)
        val p = prefs(context)
        val oldList = p.getString("onlineList", "") ?: ""
        val newList = if (Holidays.parse(list).isEmpty()) oldList else list
        val changed = newList != oldList || adjust != p.getInt("onlineAdjust", 0)
        if (changed) {
            p.edit().putString("onlineList", newList).putInt("onlineAdjust", adjust).apply()
            readOnline(context)
            CalendarAlerts.schedule(context)
        }
        return changed
    }
}
