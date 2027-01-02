package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.UnitPage

/** v0.1.454 (samples F1 to F7): what the Convert page remembers: the last topic, the units of each measure and the pairs used lately. */
object UnitStore {
    private const val PREFS = "onemate_units"
    private var loaded = false

    /** 0 = one unit into another, 1 = add or subtract, 2 = multiply or divide. */
    var work by mutableStateOf(0)
        private set
    /** The measure, by its title in the unit table. */
    var group by mutableStateOf("Length")
        private set
    /** The chosen units: a name of a box ("Length.from") and the key of the unit. */
    var units by mutableStateOf(emptyMap<String, String>())
        private set

    /** One pair of units. */
    data class Pair3(val group: String, val from: String, val to: String)
    /** Before anything was used the chips show these. */
    fun first(bn: Boolean): List<Pair3> = if (bn) listOf(Pair3("Length", "m", "ft"), Pair3("Area", "Shotok (decimal)", "Katha"), Pair3("Mass", "Bhori", "g")) else listOf(Pair3("Length", "m", "ft"), Pair3("Length", "in", "cm"), Pair3("Mass", "kg", "lb"))
    var recent by mutableStateOf(emptyList<Pair3>())
        private set
    /** Ten figures instead of six. */
    var fine by mutableStateOf(false)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        work = p.getInt("work", 0).coerceIn(0, 2)
        group = p.getString("group", null)?.takeIf { UnitPage.group(it) != null } ?: "Length"
        units = p.getString("units", null)?.split('\n')?.filter { '\t' in it }?.associate { it.substringBefore('\t') to it.substringAfter('\t') } ?: emptyMap()
        recent = p.getString("recent", null)?.split('\n')?.mapNotNull { l -> l.split('\t').takeIf { it.size == 3 }?.let { Pair3(it[0], it[1], it[2]) } }?.filter { r -> UnitPage.group(r.group)?.let { it.unit(r.from) != null && it.unit(r.to) != null } == true }?: emptyList()
        fine = p.getBoolean("fine", false)
    }

    /** v0.1.455: Reset. The measure, the chosen units and the number of figures go back; the units used lately stay. */
    fun reset(context: Context): () -> Unit = resetKeys(context, PREFS, listOf("work", "group", "units", "fine")) { loaded = false; ensure(context) }
    fun changed(): Boolean = work != 0 || group != "Length" || units.isNotEmpty() || fine

    fun open(context: Context, work: Int, group: String) { this.work = work; this.group = group; prefs(context).edit().putInt("work", work).putString("group", group).apply() }
    fun put(context: Context, box: String, key: String) { units = units + (box to key); prefs(context).edit().putString("units", units.entries.joinToString("\n") { it.key + "\t" + it.value }).apply() }
    fun setFine(context: Context, on: Boolean) { fine = on; prefs(context).edit().putBoolean("fine", on).apply() }

    /** The pair goes to the head of the list; five are kept. */
    fun used(context: Context, p: Pair3) {
        if (recent.firstOrNull() == p) return
        recent = (listOf(p) + recent.filter { it != p }).take(5)
        prefs(context).edit().putString("recent", recent.joinToString("\n") { it.group + "\t" + it.from + "\t" + it.to }).apply()
    }
}
