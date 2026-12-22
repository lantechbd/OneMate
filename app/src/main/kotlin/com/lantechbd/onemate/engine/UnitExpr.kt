package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * v0.1.228: reads a typed sum of measures such as "10 ft + 11 in + 10 mm + 10 1/2 in" (or the same sum written in Bangla words and digits)
 * and shows it in one chosen unit. All groups of [UnitConvert] are known, and the money of [Currency] as one more group.
 * Rules: a number without a unit takes the unit of the term before it (a leading one takes the first unit written);
 * "10 1/2" (with a space) is ten and a half, "101/2" (no space) is 101 divided by 2.
 * v0.1.230: a line is read on its own (no "from" and "to" boxes): the written units decide the kind of measure, a measure can be
 * multiplied or divided by plain numbers, and the total can be shown in any unit of its kind. A line without units is a plain sum.
 */
object UnitExpr {
    const val CURRENCY = "Currency"

    /** Output only: feet and inches together, for example 19 ft 2.89 in. It measures like the foot. */
    const val FT_IN = "ft+in"

    /** One chosen unit: the title of its group and its name. */
    data class Sel(val group: String, val unit: String)

    enum class Code { EMPTY, UNKNOWN_UNIT, CANNOT_READ, DIV0, MIXED, NO_ADD, TIMES, NEED_RATES, MATH }

    /**
     * What a typed line comes to. [group] is null when no unit was written (a plain number); [base] is the total in the base
     * unit of the group (or the plain number); [written] are the units of the line in the order they were written; [expr] is the tidy line.
     */
    class Total(val group: String?, val base: Double, val written: List<String>, val expr: String)

    sealed class Read {
        class Ok(val total: Total) : Read()
        class Err(val code: Code, val a: String = "", val b: String = "") : Read()
    }

    /** One way to show a total: [parts] are pairs of number and unit, [text] is the whole in one line, [load] the plain number for the calculator. */
    class Shown(val sel: Sel?, val parts: List<Pair<String, String>>, val text: String, val load: String)

    /** v0.1.241: the kinds of measure in the order of the menu: everyday ones first, rare ones last. */
    private val GROUP_ORDER = listOf(
        "Length", "Mass", CURRENCY, "Temperature", "Area", "Volume", "Time", "Speed", "Data", "Energy", "Power", "Pressure",
        "Force", "Angle", "Fuel", "Flow", "Frequency", "Density", "Torque", "Acceleration", "Units and fractions",
        "Current", "Voltage", "Resistance", "Capacitance", "Charge", "Data transfer",
        "Data (1KB=1000B)", "Angular speed", "Dynamic viscosity", "Kinematic viscosity", "Mineralization", "Luminance",
        "Illuminance", "Radiation", "Radioactivity", "Magnetic flux density", "SI prefixes", "Astronomical distance", "Typography",
    )

    /** v0.1.241: the most used units of a kind first; the units that are not listed follow in their own order. */
    private val UNIT_ORDER: Map<String, List<String>> = mapOf(
        "Length" to listOf("in", "m", "km", "ft", "cm", "mm", "mi", "yd", "mil", "nmi"),
        "Mass" to listOf("kg", "lb", "g", "t", "oz", "mg", "st"),
        "Area" to listOf("m²", "ft²", "acre", "ha", "km²", "in²", "cm²", "mi²"),
        "Volume" to listOf("L", "mL", "gal (US)", "m³", "ft³", "fl oz (US)", "cm³", "qt (US)", "pt (US)"),
        "Time" to listOf("min", "h", "s", "day", "week", "year", "ms"),
        "Speed" to listOf("km/h", "m/s", "mph", "knot", "ft/s"),
        "Data" to listOf("MB", "GB", "KB", "TB", "B", "bit"),
        "Energy" to listOf("kWh", "kcal", "J", "kJ", "cal", "Wh", "BTU", "eV"),
        "Power" to listOf("kW", "W", "hp", "PS"),
        "Pressure" to listOf("psi", "bar", "kPa", "atm", "Pa", "mmHg"),
    )

    /** All group titles: the everyday kinds first, the rare ones last (A to Z inside the unlisted ones). */
    fun titles(): List<String> = (UnitConvert.GROUPS.map { it.title } + CURRENCY).sortedWith(
        compareBy<String>({ GROUP_ORDER.indexOf(it).let { i -> if (i < 0) 999 else i } }, { it.lowercase() }),
    )

    /** The unit names of a group in the order they were defined (the order the numbered tools use). */
    private fun definedUnits(group: String): List<String> {
        if (group == CURRENCY) {
            // US dollar and taka first, then the other everyday money
            val popular = Currency.POPULAR.sortedBy { c -> if (c == "USD") 0 else if (c == "BDT") 1 else 2 }
            return popular + Currency.NAMES.keys.filter { it !in popular }.sorted()
        }
        val names = UnitConvert.GROUPS.firstOrNull { it.title == group }?.units?.map { it.name } ?: return emptyList()
        return if (group == "Length") names + FT_IN else names
    }

    /** The unit names of a group in the order of the menu: the most used first. */
    fun unitsOf(group: String): List<String> {
        val all = definedUnits(group)
        val first = UNIT_ORDER[group] ?: return all
        return all.sortedBy { u -> first.indexOf(u).let { i -> if (i < 0) 999 else i } }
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
        return definedUnits(group).firstOrNull { it != u && it != FT_IN } ?: u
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
        // The kind of the unit before comes first, then the everyday kinds ("g" is the gram before it is the acceleration)
        val ordered = UnitConvert.GROUPS.sortedBy { g -> if (g.title == prefer) -1 else COMMON.indexOf(g.title).let { if (it < 0) 99 else it } }
        if (prefer == CURRENCY) currencyOf(w, rates)?.let { return it }
        // Exact spelling first, then any capital letters
        for (g in ordered) g.units.firstOrNull { it.name == w }?.let { return Sel(g.title, it.name) }
        ALIASES[w.lowercase()]?.let { return it }
        currencyOf(w, rates)?.let { return it }
        for (g in ordered) g.units.firstOrNull { it.name.equals(w, ignoreCase = true) }?.let { return Sel(g.title, it.name) }
        return null
    }

    private val COMMON = listOf("Length", "Mass", "Area", "Volume", "Temperature", "Time", "Speed")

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
        return sb.toString().replace("বিয়োগ", "-").replace("যোগ", "+").replace("গুণ", "*").replace("ভাগ", "÷")
            .replace("সমান", " ").replace("=", " ").replace('−', '-').replace('×', '*')
    }

    // A number may start with the point (.5 means 0.5)
    private val FRACTION = Regex("^(\\d+(?:\\.\\d+)?|\\.\\d+)\\s*/\\s*(\\d+(?:\\.\\d+)?|\\.\\d+)\\s*(.*)$")
    private val NUMBER = Regex("^(\\d+(?:\\.\\d+)?|\\.\\d+)(?:\\s+(\\d+)\\s*/\\s*(\\d+))?\\s*(.*)$")
    private val SPLIT = Regex("(?=[+-])")

    private class Term(val sign: Double, val value: Double, var sel: Sel?)

    /** A number, maybe with a fraction, and the word after it; null when it cannot be read. A zero below the line gives NaN. */
    private fun measure(p: String): Pair<Double, String>? {
        val f = FRACTION.matchEntire(p)
        if (f != null) {
            val den = f.groupValues[2].toDouble()
            return (if (den == 0.0) Double.NaN else f.groupValues[1].toDouble() / den) to f.groupValues[3]
        }
        val n = NUMBER.matchEntire(p) ?: return null
        val den = n.groupValues[3]
        if (den.isNotEmpty() && den.toDouble() == 0.0) return Double.NaN to n.groupValues[4]
        return (n.groupValues[1].toDouble() + if (n.groupValues[2].isNotEmpty()) n.groupValues[2].toDouble() / den.toDouble() else 0.0) to n.groupValues[4]
    }

    /**
     * Reads [text] and adds its terms. A sign that is still waiting for its number at the end is left out, so a line can be
     * read while it is typed. When no unit is written at all, the numbers count in [fallback] (the "from" unit); without it
     * the line is a plain sum.
     */
    fun read(text: String, rates: CurrencyRates?, fallback: Sel? = null): Read {
        val s = normalize(text).trim()
        if (s.isEmpty()) return Read.Err(Code.EMPTY)
        val terms = ArrayList<Term>()
        var hint = ""
        for (part in s.split(SPLIT)) {
            var p = part.trim()
            if (p.isEmpty()) continue
            var sign = 1.0
            if (p[0] == '+' || p[0] == '-') { sign = if (p[0] == '-') -1.0 else 1.0; p = p.substring(1).trim() }
            if (p.isEmpty()) continue
            // The factors of this term and the signs between them
            val factors = ArrayList<String>()
            val signs = ArrayList<Char>()
            var cur = StringBuilder()
            for (c in p) {
                if (c == '*' || c == '÷') { factors.add(cur.toString()); signs.add(c); cur = StringBuilder() } else cur.append(c)
            }
            factors.add(cur.toString())
            var value = 1.0
            var sel: Sel? = null
            for (i in factors.indices) {
                val f = factors[i].trim()
                if (f.isEmpty()) {
                    if (i > 0 && i == factors.size - 1) continue
                    return Read.Err(Code.CANNOT_READ, p)
                }
                val m = measure(f) ?: return Read.Err(Code.CANNOT_READ, f)
                if (m.first.isNaN()) return Read.Err(Code.DIV0)
                val divide = i > 0 && signs[i - 1] == '÷'
                if (m.second.isNotBlank()) {
                    // Only one factor of a term is a measure, and it is not what the term is divided by
                    if (sel != null || divide) return Read.Err(Code.TIMES)
                    val found = resolve(m.second, hint, rates) ?: return Read.Err(Code.UNKNOWN_UNIT, m.second.trim())
                    sel = found
                    hint = found.group
                }
                if (divide) {
                    if (m.first == 0.0) return Read.Err(Code.DIV0)
                    value /= m.first
                } else value *= m.first
            }
            terms.add(Term(sign, value, sel))
        }
        if (terms.isEmpty()) return Read.Err(Code.EMPTY)
        val expr = s.replace('*', '×').replace('-', '−').replace(Regex("\\s+"), " ").trim().trimEnd('+', '−', '×', '÷', ' ')
        val base = if (fallback?.unit == FT_IN) fallback.copy(unit = "ft") else fallback
        val first = terms.firstOrNull { it.sel != null }?.sel ?: base
        if (first == null) {
            var sum = 0.0
            for (t in terms) sum += t.sign * t.value
            if (sum.isNaN() || sum.isInfinite()) return Read.Err(Code.MATH)
            return Read.Ok(Total(null, sum, emptyList(), expr))
        }
        // A term without a unit takes the unit before it; the ones before the first unit take that first unit
        var last: Sel = first
        for (t in terms) { val own = t.sel; if (own == null) t.sel = last else last = own }
        val g = first.group
        for (t in terms) { val other = t.sel?.group ?: g; if (other != g) return Read.Err(Code.MIXED, g, other) }
        // Sums only make sense for units that scale: no temperature and no "per" units
        if (terms.size > 1 && (groupOf(g)?.temperature == true || groupOf(g)?.hasInverse == true)) return Read.Err(Code.NO_ADD)
        if (g == CURRENCY && rates == null) return Read.Err(Code.NEED_RATES)
        var total = 0.0
        for (t in terms) {
            val b = toBase(t.sel ?: first, t.sign * t.value, rates) ?: return Read.Err(Code.MATH)
            total += b
        }
        if (total.isNaN() || total.isInfinite()) return Read.Err(Code.MATH)
        return Read.Ok(Total(g, total, terms.mapNotNull { it.sel?.unit }.distinct(), expr))
    }

    /**
     * The units to show a total in: the main one first, then two more of the same kind. [kept] is the unit the person chose
     * for this kind before. Feet and inches written together are shown as feet and inches.
     */
    fun choices(total: Total, kept: String?): List<Sel> {
        val g = total.group ?: return emptyList()
        val all = unitsOf(g)
        val w = total.written
        if (w.isEmpty()) return emptyList()
        val feet = g == "Length" && w.all { it == "ft" || it == "in" }
        val main = when {
            kept != null && kept in all -> kept
            feet -> FT_IN
            w.size > 1 -> w[0]
            else -> partnerOf(g, w[0])
        }
        val order = ArrayList<String>()
        order.add(main)
        if (feet) { order.add(FT_IN); order.add("ft"); order.add("in") }
        order.addAll(w)
        order.addAll(all)
        return order.distinct().take(3).map { Sel(g, it) }
    }

    /** The total in the unit [sel], with at most [digits] significant digits; null when it cannot be shown in that unit. */
    fun show(total: Total, sel: Sel?, rates: CurrencyRates?, digits: Int = 10): Shown? {
        if (total.group == null || sel == null) {
            val n = plain(total.base, digits)
            return Shown(null, listOf(n to ""), n, plain(total.base))
        }
        if (sel.group != total.group) return null
        if (sel.unit == FT_IN) {
            // Rounded to a hundredth of an inch first, so 11.999 in becomes one more foot and not "12 in"
            val inches = Math.round(Math.abs(total.base) / 0.0254 * 100.0) / 100.0
            val ft = Math.floor(inches / 12.0 + 1e-9)
            val rest = inches - 12.0 * ft
            val restText = BigDecimal(rest).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            val ftText = (if (total.base < 0 && inches > 0.0) "−" else "") + ft.toLong()
            return Shown(sel, listOf(ftText to "ft", restText to "in"), "$ftText ft $restText in", plain(total.base / 0.3048))
        }
        val out = fromBase(sel, total.base, rates) ?: return null
        if (out.isNaN() || out.isInfinite()) return null
        val money = total.group == CURRENCY
        val n = if (money) money(out) else plain(out, digits)
        return Shown(sel, listOf(n to sel.unit), "$n ${sel.unit}", if (money) n else plain(out))
    }

    /** A plain decimal text of [x] with [digits] significant digits (ten as the standard); the minus sign is written as the calculator writes it. */
    fun plain(x: Double, digits: Int = 10): String {
        if (x.isNaN() || x.isInfinite()) return ""
        val s = BigDecimal(x).round(MathContext(digits)).stripTrailingZeros().toPlainString()
        return s.replace('-', '−')
    }

    /** Money text: two decimals (more for tiny amounts), without trailing zeros. */
    fun money(x: Double): String {
        if (x.isNaN() || x.isInfinite()) return ""
        val scale = if (x != 0.0 && Math.abs(x) < 0.01) 6 else if (Math.abs(x) < 1.0) 4 else 2
        return BigDecimal(x).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('-', '−')
    }
}
