package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * v0.1.228: reads a typed sum of measures such as "10 ft + 11 in + 10 mm + 10 1/2 in" (or "১০ ফুট যোগ ১১ ইঞ্চি")
 * and shows it in one chosen unit. All groups of [UnitConvert] are known, and the money of [Currency] as one more group.
 * Rules: a number without a unit takes the unit of the term before it (the first one takes the "from" unit);
 * "10 1/2" (with a space) is ten and a half, "101/2" (no space) is 101 divided by 2.
 */
object UnitExpr {
    const val CURRENCY = "Currency"

    /** Output only: feet and inches together, for example 19 ft 2.89 in. It measures like the foot. */
    const val FT_IN = "ft+in"

    /** One chosen unit: the title of its group and its name. */
    data class Sel(val group: String, val unit: String)

    enum class Code { EMPTY, UNKNOWN_UNIT, CANNOT_READ, DIV0, MIXED, NO_ADD, KIND, NEED_RATES, MATH }

    sealed class Result {
        /** [load] is the plain number to put in the calculator, [log] the line for the history. */
        class Ok(val load: String, val log: String) : Result()
        class Err(val code: Code, val a: String = "", val b: String = "") : Result()
    }

    /** All group titles, A to Z. */
    fun titles(): List<String> = (UnitConvert.GROUPS.map { it.title } + CURRENCY).sortedBy { it.lowercase() }

    /** The unit names of a group in the order of the menu. */
    fun unitsOf(group: String): List<String> {
        if (group == CURRENCY) {
            val popular = Currency.POPULAR
            return popular + Currency.NAMES.keys.filter { it !in popular }.sorted()
        }
        val names = UnitConvert.GROUPS.firstOrNull { it.title == group }?.units?.map { it.name } ?: return emptyList()
        return if (group == "Length") names + FT_IN else names
    }

    /** Units that match the typed [query] (exact, then beginning, then containing; the kind of measure counts too); all of them when it is empty. */
    fun search(query: String): List<Sel> {
        val q = query.trim().lowercase()
        val out = ArrayList<Pair<Int, Sel>>()
        ALIASES[q]?.let { out.add(0 to it) }
        for (g in titles()) for (u in unitsOf(g)) {
            val l = u.lowercase()
            val r = when {
                q.isEmpty() -> 3
                l == q -> 0
                l.startsWith(q) -> 1
                l.contains(q) || g.lowercase().startsWith(q) -> 2
                else -> -1
            }
            if (r >= 0) out.add(r to Sel(g, u))
        }
        return out.sortedBy { it.first }.map { it.second }.distinct().take(60)
    }

    /** A pair of the unit [u] with another unit of the same group, used when the kind of measure changes. */
    fun partnerOf(group: String, u: String): String {
        if (group == CURRENCY) return if (u == "BDT") "USD" else "BDT"
        return unitsOf(group).firstOrNull { it != u && it != FT_IN } ?: u
    }

    private fun groupOf(title: String): UnitConvert.Group? = UnitConvert.GROUPS.firstOrNull { it.title == title }

    // Words people type for a unit (lower case); the second part is the group title and the unit name
    private val ALIASES: Map<String, Sel> = buildMap<String, Sel> {
        fun add(sel: Sel, vararg words: String) { for (w in words) put(w.lowercase(), sel) }
        add(Sel("Length", "ft"), "feet", "foot", "ফুট")
        add(Sel("Length", "in"), "inch", "inches", "\"", "ইঞ্চি", "ইঞ্চ")
        add(Sel("Length", "mm"), "মিমি", "মিলি", "মিলিমিটার")
        add(Sel("Length", "cm"), "সেমি")
        add(Sel("Length", "m"), "meter", "metre", "মি", "মিটার")
        add(Sel("Length", "km"), "কিমি")
        add(Sel("Length", "yd"), "yard")
        add(Sel("Length", "mi"), "mile")
        add(Sel("Mass", "kg"), "কেজি")
        add(Sel("Mass", "g"), "গ্রাম")
        add(Sel("Mass", "lb"), "lbs", "pound")
        add(Sel("Area", "m²"), "sqm")
        add(Sel("Area", "ft²"), "sqft")
        add(Sel("Area", "in²"), "sqin")
        add(Sel("Area", "km²"), "sqkm")
        add(Sel("Volume", "gal (US)"), "gal")
        add(Sel("Volume", "qt (US)"), "qt")
        add(Sel("Volume", "fl oz (US)"), "floz")
        add(Sel("Temperature", "°C"), "c")
        add(Sel("Temperature", "°F"), "f")
    }

    /** Finds the unit that a typed word means; [prefer] is the group to look in first. */
    private fun resolve(word: String, prefer: String, rates: CurrencyRates?): Sel? {
        val w = word.trim()
        if (w.isEmpty()) return null
        val ordered = UnitConvert.GROUPS.sortedBy { if (it.title == prefer) 0 else 1 }
        if (prefer == CURRENCY) currencyOf(w, rates)?.let { return it }
        // Exact spelling first, then any capital letters
        for (g in ordered) g.units.firstOrNull { it.name == w }?.let { return Sel(g.title, it.name) }
        ALIASES[w.lowercase()]?.let { return it }
        currencyOf(w, rates)?.let { return it }
        for (g in ordered) g.units.firstOrNull { it.name.equals(w, ignoreCase = true) }?.let { return Sel(g.title, it.name) }
        return null
    }

    private fun currencyOf(word: String, rates: CurrencyRates?): Sel? {
        val code = word.uppercase()
        if (code.length != 3) return null
        val known = rates?.rates?.containsKey(code) ?: Currency.NAMES.containsKey(code)
        return if (known) Sel(CURRENCY, code) else null
    }

    private fun toBase(sel: Sel, v: Double, rates: CurrencyRates?): Double? {
        if (sel.group == CURRENCY) {
            val r = rates?.rates?.get(sel.unit) ?: return null
            return v / r
        }
        val g = groupOf(sel.group) ?: return null
        if (g.temperature) return when (sel.unit) { "°F" -> (v - 32.0) * 5.0 / 9.0; "K" -> v - 273.15; else -> v }
        val u = g.units.firstOrNull { it.name == (if (sel.unit == FT_IN) "ft" else sel.unit) } ?: return null
        if (u.inverse) return if (v == 0.0) null else u.factor / v
        return v * u.factor
    }

    private fun fromBase(sel: Sel, b: Double, rates: CurrencyRates?): Double? {
        if (sel.group == CURRENCY) {
            val r = rates?.rates?.get(sel.unit) ?: return null
            return b * r
        }
        val g = groupOf(sel.group) ?: return null
        if (g.temperature) return when (sel.unit) { "°F" -> b * 9.0 / 5.0 + 32.0; "K" -> b + 273.15; else -> b }
        val u = g.units.firstOrNull { it.name == (if (sel.unit == FT_IN) "ft" else sel.unit) } ?: return null
        if (u.inverse) return if (b == 0.0) null else u.factor / b
        return b / u.factor
    }

    private const val BANGLA_DIGITS = "০১২৩৪৫৬৭৮৯"

    private fun normalize(text: String): String {
        val sb = StringBuilder()
        for (c in text) { val i = BANGLA_DIGITS.indexOf(c); sb.append(if (i >= 0) ('0' + i) else c) }
        return sb.toString().replace("বিয়োগ", "-").replace("যোগ", "+").replace("সমান", " ").replace("=", " ").replace('−', '-')
    }

    private val FRACTION = Regex("^(\\d+(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)\\s*(.*)$")
    private val NUMBER = Regex("^(\\d+(?:\\.\\d+)?)(?:\\s+(\\d+)\\s*/\\s*(\\d+))?\\s*(.*)$")
    private val SPLIT = Regex("(?=[+-])")

    /** Reads [text], adds the terms and shows the sum in [to]; a term without a unit counts in [from]. */
    fun evaluate(text: String, from: Sel, to: Sel, rates: CurrencyRates?): Result {
        val s = normalize(text).trim()
        if (s.isEmpty()) return Result.Err(Code.EMPTY)
        var group: String? = null
        var last: Sel? = null
        var count = 0
        var total = 0.0
        val fromFixed = if (from.unit == FT_IN) from.copy(unit = "ft") else from
        for (part in s.split(SPLIT)) {
            var p = part.trim()
            if (p.isEmpty()) continue
            var sign = 1.0
            if (p[0] == '+' || p[0] == '-') { sign = if (p[0] == '-') -1.0 else 1.0; p = p.substring(1).trim() }
            if (p.isEmpty()) continue
            val value: Double
            val word: String
            val f = FRACTION.matchEntire(p)
            if (f != null) {
                val den = f.groupValues[2].toDouble()
                if (den == 0.0) return Result.Err(Code.DIV0)
                value = f.groupValues[1].toDouble() / den
                word = f.groupValues[3]
            } else {
                val n = NUMBER.matchEntire(p) ?: return Result.Err(Code.CANNOT_READ, p)
                val den = n.groupValues[3]
                if (den.isNotEmpty() && den.toDouble() == 0.0) return Result.Err(Code.DIV0)
                value = n.groupValues[1].toDouble() + if (n.groupValues[2].isNotEmpty()) n.groupValues[2].toDouble() / den.toDouble() else 0.0
                word = n.groupValues[4]
            }
            val sel = if (word.isBlank()) (last ?: fromFixed) else resolve(word, (last ?: fromFixed).group, rates) ?: return Result.Err(Code.UNKNOWN_UNIT, word.trim())
            if (group != null && sel.group != group) return Result.Err(Code.MIXED, group, sel.group)
            group = sel.group
            last = sel
            count++
            val b = (if (count == 1) toBase(sel, sign * value, rates) else toBase(sel, value, rates)?.times(sign))
                ?: return Result.Err(if (sel.group == CURRENCY && rates == null) Code.NEED_RATES else Code.MATH)
            total += b
        }
        val g = group ?: return Result.Err(Code.EMPTY)
        // Sums only make sense for units that scale: no temperature and no "per" units
        if (count > 1 && (groupOf(g)?.temperature == true || groupOf(g)?.hasInverse == true)) return Result.Err(Code.NO_ADD)
        if (to.group != g) return Result.Err(Code.KIND, g, to.group)
        if (g == CURRENCY && rates == null) return Result.Err(Code.NEED_RATES)
        val expr = s.replace(Regex("\\s+"), " ").trim()
        if (to.unit == FT_IN) {
            val inches = total / 0.0254
            val neg = inches < 0
            val ab = Math.abs(inches)
            val ft = Math.floor(ab / 12.0 + 1e-9)
            val rest = ab - 12.0 * ft
            val restText = BigDecimal(rest).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            val line = (if (neg) "−" else "") + ft.toLong() + " ft " + restText + " in"
            return Result.Ok(plain(total / 0.3048), "$expr = $line")
        }
        val out = fromBase(to, total, rates) ?: return Result.Err(Code.MATH)
        if (out.isNaN() || out.isInfinite()) return Result.Err(Code.MATH)
        val shownOut = if (g == CURRENCY) money(out) else plain(out)
        return Result.Ok(shownOut, "$expr = $shownOut ${to.unit}")
    }

    /** A plain decimal text of [x] with ten significant digits; the minus sign is written as the calculator writes it. */
    fun plain(x: Double): String {
        if (x.isNaN() || x.isInfinite()) return ""
        val s = BigDecimal(x).round(MathContext(10)).stripTrailingZeros().toPlainString()
        return s.replace('-', '−')
    }

    /** Money text: two decimals (more for tiny amounts), without trailing zeros. */
    fun money(x: Double): String {
        if (x.isNaN() || x.isInfinite()) return ""
        val scale = if (x != 0.0 && Math.abs(x) < 0.01) 6 else if (Math.abs(x) < 1.0) 4 else 2
        return BigDecimal(x).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('-', '−')
    }
}
