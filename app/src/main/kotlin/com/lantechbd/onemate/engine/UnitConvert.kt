package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * One unit: a short name and its size in the base unit of its group.
 * An [inverse] unit measures "amount per distance" the other way round (for example L/100 km against km/L):
 * its value in the base unit is factor / value.
 */
class UnitDef(val name: String, val factor: Double, val inverse: Boolean = false)

/** Unit conversion groups. Temperature is special (offset), so it has its own code. */
object UnitConvert {
    class Group(val title: String, val units: List<UnitDef>, val temperature: Boolean = false) {
        /** True when some unit is the inverse of another, so values cannot simply be added or multiplied. */
        val hasInverse: Boolean get() = units.any { it.inverse }
    }

    private fun u(name: String, factor: Double) = UnitDef(name, factor)

    val GROUPS: List<Group> = listOf(
        Group("Length", listOf(UnitDef("m", 1.0), UnitDef("km", 1000.0), UnitDef("cm", 0.01), UnitDef("mm", 0.001), UnitDef("in", 0.0254), UnitDef("ft", 0.3048), UnitDef("yd", 0.9144), UnitDef("mi", 1609.344), UnitDef("nmi", 1852.0), UnitDef("mil", 0.0000254))),
        Group("Area", listOf(UnitDef("m²", 1.0), UnitDef("km²", 1e6), UnitDef("cm²", 1e-4), UnitDef("ha", 1e4), UnitDef("in²", 0.00064516), UnitDef("ft²", 0.09290304), UnitDef("acre", 4046.8564224), UnitDef("mi²", 2589988.110336))),
        Group("Volume", listOf(UnitDef("L", 1.0), UnitDef("mL", 0.001), UnitDef("m³", 1000.0), UnitDef("cm³", 0.001), UnitDef("gal (US)", 3.785411784), UnitDef("qt (US)", 0.946352946), UnitDef("pt (US)", 0.473176473), UnitDef("fl oz (US)", 0.0295735295625), UnitDef("ft³", 28.316846592))),
        Group("Mass", listOf(UnitDef("kg", 1.0), UnitDef("g", 0.001), UnitDef("mg", 1e-6), UnitDef("t", 1000.0), UnitDef("lb", 0.45359237), UnitDef("oz", 0.028349523125), UnitDef("st", 6.35029318))),
        Group("Time", listOf(UnitDef("s", 1.0), UnitDef("min", 60.0), UnitDef("h", 3600.0), UnitDef("day", 86400.0), UnitDef("week", 604800.0), UnitDef("ms", 0.001), UnitDef("year", 31557600.0))),
        Group("Speed", listOf(UnitDef("m/s", 1.0), UnitDef("km/h", 1.0 / 3.6), UnitDef("mph", 0.44704), UnitDef("knot", 1852.0 / 3600.0), UnitDef("ft/s", 0.3048))),
        Group("Pressure", listOf(UnitDef("Pa", 1.0), UnitDef("kPa", 1000.0), UnitDef("bar", 1e5), UnitDef("atm", 101325.0), UnitDef("mmHg", 133.322387415), UnitDef("psi", 6894.757293168))),
        Group("Energy", listOf(UnitDef("J", 1.0), UnitDef("kJ", 1000.0), UnitDef("cal", 4.184), UnitDef("kcal", 4184.0), UnitDef("Wh", 3600.0), UnitDef("kWh", 3.6e6), UnitDef("eV", 1.602176634e-19), UnitDef("BTU", 1055.05585262))),
        Group("Power", listOf(UnitDef("W", 1.0), UnitDef("kW", 1000.0), UnitDef("hp", 745.69987158227), UnitDef("PS", 735.49875))),
        Group("Force", listOf(UnitDef("N", 1.0), UnitDef("kN", 1000.0), UnitDef("kgf", 9.80665), UnitDef("lbf", 4.4482216152605), UnitDef("dyn", 1e-5))),
        Group("Angle", listOf(UnitDef("deg", 1.0), UnitDef("rad", 180.0 / Math.PI), UnitDef("grad", 0.9), UnitDef("turn", 360.0))),
        Group("Data", listOf(UnitDef("B", 1.0), UnitDef("KB", 1024.0), UnitDef("MB", 1048576.0), UnitDef("GB", 1073741824.0), UnitDef("TB", 1099511627776.0), UnitDef("bit", 0.125))),
        Group("Temperature", listOf(UnitDef("°C", 1.0), UnitDef("°F", 1.0), UnitDef("K", 1.0)), temperature = true),
        Group("Torque", listOf(UnitDef("N·m", 1.0), UnitDef("kN·m", 1000.0), UnitDef("kgf·m", 9.80665), UnitDef("lbf·ft", 1.3558179483314), UnitDef("lbf·in", 0.1129848290276))),
        Group("Frequency", listOf(UnitDef("Hz", 1.0), UnitDef("kHz", 1e3), UnitDef("MHz", 1e6), UnitDef("GHz", 1e9), UnitDef("rpm", 1.0 / 60.0), UnitDef("rad/s", 1.0 / (2 * Math.PI)))),
        Group("Density", listOf(UnitDef("kg/m³", 1.0), UnitDef("g/cm³", 1000.0), UnitDef("kg/L", 1000.0), UnitDef("lb/ft³", 16.01846337396), UnitDef("lb/in³", 27679.9047102))),
        Group("Acceleration", listOf(UnitDef("m/s²", 1.0), UnitDef("g", 9.80665), UnitDef("ft/s²", 0.3048), UnitDef("cm/s²", 0.01))),
        Group("Flow", listOf(UnitDef("L/s", 1.0), UnitDef("L/min", 1.0 / 60.0), UnitDef("m³/s", 1000.0), UnitDef("m³/h", 1000.0 / 3600.0), UnitDef("gal/min", 0.0630901964), UnitDef("ft³/min", 0.47194745))),
        Group("Charge", listOf(UnitDef("C", 1.0), UnitDef("mAh", 3.6), UnitDef("Ah", 3600.0), UnitDef("µC", 1e-6))),
        Group("Fuel", listOf(UnitDef("km/L", 1.0), UnitDef("L/100km", 100.0, true), UnitDef("mpg (US)", 0.425143707), UnitDef("mpg (UK)", 0.354006189), UnitDef("L/100mi", 160.9344, true), UnitDef("mi/L", 1.609344))),
        Group("Angular speed", listOf(u("rad/s", 1.0), u("deg/s", Math.PI / 180.0), u("rpm", 2 * Math.PI / 60.0), u("rev/s", 2 * Math.PI), u("rev/h", 2 * Math.PI / 3600.0), u("deg/h", Math.PI / 180.0 / 3600.0))),
        Group("Dynamic viscosity", listOf(u("Pa·s", 1.0), u("mPa·s", 1e-3), u("P", 0.1), u("cP", 1e-3), u("lb/(ft·s)", 1.4881639436))),
        Group("Kinematic viscosity", listOf(u("m²/s", 1.0), u("cm²/s", 1e-4), u("St", 1e-4), u("cSt", 1e-6), u("mm²/s", 1e-6), u("ft²/s", 0.09290304))),
        Group("Mineralization", listOf(u("ppm", 1.0), u("ppb", 1e-3), u("‰", 1000.0), u("%", 10000.0), u("mg/L", 1.0), u("g/L", 1000.0))),
        Group("Data (1KB=1000B)", listOf(u("B", 1.0), u("KB", 1e3), u("MB", 1e6), u("GB", 1e9), u("TB", 1e12), u("bit", 0.125), u("KiB", 1024.0), u("MiB", 1048576.0), u("GiB", 1073741824.0))),
        Group("Data transfer", listOf(u("bit/s", 1.0), u("kbit/s", 1e3), u("Mbit/s", 1e6), u("Gbit/s", 1e9), u("B/s", 8.0), u("KB/s", 8e3), u("MB/s", 8e6), u("GB/s", 8e9))),
        Group("Current", listOf(u("A", 1.0), u("mA", 1e-3), u("µA", 1e-6), u("nA", 1e-9), u("kA", 1e3))),
        Group("Resistance", listOf(u("Ω", 1.0), u("mΩ", 1e-3), u("kΩ", 1e3), u("MΩ", 1e6), u("GΩ", 1e9))),
        Group("Voltage", listOf(u("V", 1.0), u("mV", 1e-3), u("µV", 1e-6), u("kV", 1e3), u("MV", 1e6))),
        Group("Capacitance", listOf(u("F", 1.0), u("mF", 1e-3), u("µF", 1e-6), u("nF", 1e-9), u("pF", 1e-12))),
        Group("Luminance", listOf(u("cd/m²", 1.0), u("nit", 1.0), u("lambert", 10000.0 / Math.PI), u("stilb", 1e4), u("cd/ft²", 10.7639104167), u("ft-lambert", 3.4262590996))),
        Group("Illuminance", listOf(u("lx", 1.0), u("lm/m²", 1.0), u("phot", 1e4), u("fc", 10.7639104167))),
        Group("Radiation", listOf(u("Gy", 1.0), u("mGy", 1e-3), u("rad", 0.01), u("Sv", 1.0), u("mSv", 1e-3), u("rem", 0.01))),
        Group("Radioactivity", listOf(u("Bq", 1.0), u("kBq", 1e3), u("MBq", 1e6), u("Ci", 3.7e10), u("mCi", 3.7e7), u("µCi", 3.7e4), u("Rd", 1e6))),
        Group("Magnetic flux density", listOf(u("T", 1.0), u("mT", 1e-3), u("µT", 1e-6), u("G", 1e-4), u("gamma", 1e-9))),
        Group("Units and fractions", listOf(u("unit", 1.0), u("half", 0.5), u("quarter", 0.25), u("pair", 2.0), u("dozen", 12.0), u("score", 20.0), u("gross", 144.0), u("%", 0.01), u("‰", 0.001))),
        Group("SI prefixes", listOf(u("unit", 1.0), u("deca", 10.0), u("hecto", 100.0), u("kilo", 1e3), u("mega", 1e6), u("giga", 1e9), u("tera", 1e12), u("peta", 1e15), u("deci", 0.1), u("centi", 0.01), u("milli", 1e-3), u("micro", 1e-6), u("nano", 1e-9), u("pico", 1e-12), u("femto", 1e-15))),
        Group("Astronomical distance", listOf(u("m", 1.0), u("km", 1000.0), u("AU", 1.495978707e11), u("ly", 9.4607304725808e15), u("pc", 3.0856775814914e16), u("Mm", 1e6))),
        Group("Typography", listOf(u("pt", 1.0), u("pica", 12.0), u("px", 0.75), u("in", 72.0), u("mm", 72.0 / 25.4), u("cm", 720.0 / 25.4), u("twip", 0.05))),
    )

    private fun toCelsius(x: Double, unit: Int): Double = when (unit) { 1 -> (x - 32.0) * 5.0 / 9.0; 2 -> x - 273.15; else -> x }
    private fun fromCelsius(c: Double, unit: Int): Double = when (unit) { 1 -> c * 9.0 / 5.0 + 32.0; 2 -> c + 273.15; else -> c }

    /** Value in unit number [from] (1-based) of [group], shown in every unit; the unit [to] (1-based) comes first. */
    fun convert(group: Int, value: Double, from: Int, to: Int): EqResult {
        val g = GROUPS.getOrNull(group) ?: return EqResult(emptyList(), "Math error")
        val n = g.units.size
        if (from < 1 || from > n || to < 1 || to > n) return EqResult(emptyList(), "Unit number must be 1 to $n")
        val f = from - 1
        val t = to - 1
        fun toBase(x: Double, unit: Int): Double = if (g.units[unit].inverse) g.units[unit].factor / x else x * g.units[unit].factor
        fun fromBase(b: Double, unit: Int): Double = if (g.units[unit].inverse) g.units[unit].factor / b else b / g.units[unit].factor
        if (g.hasInverse) {
            // The inverse units cannot show zero: the answer would be infinite
            val b = toBase(value, f)
            if (value == 0.0 || b.isNaN() || b.isInfinite() || b == 0.0) return EqResult(emptyList(), "Math error")
        }
        fun inUnit(u: Int): Double = if (g.temperature) fromCelsius(toCelsius(value, f), u) else fromBase(toBase(value, f), u)
        val rows = ArrayList<EqRow>()
        rows.add(row(g.units[t].name, inUnit(t)))
        for (u in 0 until n) if (u != t) rows.add(row(g.units[u].name, inUnit(u)))
        return EqResult(rows, null)
    }

    private fun row(label: String, d: Double): EqRow {
        val x = if (d == 0.0) BigDecimal.ZERO else ToolFmt.fromDouble(ToolFmt.snap(d, d).let { it })
        return ToolFmt.row(label, x)
    }

    /** "1 m  2 km  3 cm ..." the numbered list of the units of a group. */
    fun hint(group: Int): String = GROUPS[group].units.mapIndexed { i, u -> "${i + 1} ${u.name}" }.joinToString("   ")

    /** Adds or subtracts two quantities of one group (v = group number, value 1, unit 1, value 2, unit 2, unit of the answer, sign 1 or −1). */
    fun arithmetic(v: List<BigDecimal>): EqResult {
        val g = v[0].toInt() - 1
        val group = GROUPS.getOrNull(g) ?: return EqResult(emptyList(), "Group number must be 1 to " + GROUPS.size)
        if (group.temperature) return EqResult(emptyList(), "Temperatures cannot be added")
        if (group.hasInverse) return EqResult(emptyList(), "These units cannot be added")
        val n = group.units.size
        val u1 = v[2].toInt(); val u2 = v[4].toInt(); val to = v[5].toInt()
        if (u1 !in 1..n || u2 !in 1..n || to !in 1..n) return EqResult(emptyList(), "Unit number must be 1 to $n")
        val sign = if (v[6].signum() < 0) -1.0 else 1.0
        val base = v[1].toDouble() * group.units[u1 - 1].factor + sign * v[3].toDouble() * group.units[u2 - 1].factor
        return EqResult(listOf(row(group.units[to - 1].name, base / group.units[to - 1].factor)), null)
    }

    /** Pairs of groups whose product or quotient is another group: (first, "*" or "/", second) -> result. */
    private val COMBOS = mapOf(
        Triple("Length", '/', "Time") to "Speed", Triple("Speed", '*', "Time") to "Length", Triple("Length", '/', "Speed") to "Time",
        Triple("Mass", '*', "Acceleration") to "Force", Triple("Force", '/', "Mass") to "Acceleration", Triple("Force", '/', "Acceleration") to "Mass",
        Triple("Force", '*', "Length") to "Energy", Triple("Power", '*', "Time") to "Energy", Triple("Energy", '/', "Time") to "Power",
        Triple("Energy", '/', "Length") to "Force", Triple("Force", '/', "Area") to "Pressure", Triple("Pressure", '*', "Area") to "Force",
        Triple("Mass", '/', "Volume") to "Density", Triple("Density", '*', "Volume") to "Mass", Triple("Speed", '/', "Time") to "Acceleration",
        Triple("Acceleration", '*', "Time") to "Speed", Triple("Length", '*', "Length") to "Area", Triple("Area", '/', "Length") to "Length",
        Triple("Area", '*', "Length") to "Volume", Triple("Volume", '/', "Area") to "Length", Triple("Volume", '/', "Time") to "Flow",
        Triple("Voltage", '*', "Current") to "Power", Triple("Power", '/', "Voltage") to "Current", Triple("Power", '/', "Current") to "Voltage",
        Triple("Current", '*', "Resistance") to "Voltage", Triple("Voltage", '/', "Current") to "Resistance", Triple("Voltage", '/', "Resistance") to "Current",
        Triple("Flow", '*', "Time") to "Volume", Triple("Power", '/', "Force") to "Speed", Triple("Force", '*', "Speed") to "Power",
    )

    /** The same list for the Convert page (v0.1.454). */
    val PAIRS: Map<Triple<String, Char, String>, String> get() = COMBOS

    /** Multiplies or divides two quantities (v = group 1, value 1, unit 1, 1 = multiply or −1 = divide, group 2, value 2, unit 2). */
    fun product(v: List<BigDecimal>): EqResult {
        val g1 = GROUPS.getOrNull(v[0].toInt() - 1); val g2 = GROUPS.getOrNull(v[4].toInt() - 1)
        if (g1 == null || g2 == null) return EqResult(emptyList(), "Group number must be 1 to " + GROUPS.size)
        if (g1.temperature || g2.temperature) return EqResult(emptyList(), "Temperatures cannot be multiplied")
        if (g1.hasInverse || g2.hasInverse) return EqResult(emptyList(), "These units cannot be multiplied")
        val u1 = g1.units.getOrNull(v[2].toInt() - 1); val u2 = g2.units.getOrNull(v[6].toInt() - 1)
        if (u1 == null || u2 == null) return EqResult(emptyList(), "Unit number is outside the group")
        val divide = v[3].signum() < 0
        val a = v[1].toDouble() * u1.factor
        val b = v[5].toDouble() * u2.factor
        if (divide && b == 0.0) return EqResult(emptyList(), "Cannot divide by zero")
        val value = if (divide) a / b else a * b
        // v0.1.454: volumes and flows are counted in litres here but the other measures in metres, so an answer across the two is brought together
        fun size(title: String) = if (title == "Volume" || title == "Flow") 0.001 else 1.0
        val base1 = g1.units[0].name; val base2 = g2.units[0].name
        val text = if (divide) "$base1/$base2" else "$base1·$base2"
        val rows = arrayListOf(row(text, value))
        val target = COMBOS[Triple(g1.title, if (divide) '/' else '*', g2.title)]?.let { name -> GROUPS.firstOrNull { it.title == name } }
        if (target != null) {
            rows.add(EqRow("", target.title + ":", null))
            val fit = (if (divide) size(g1.title) / size(g2.title) else size(g1.title) * size(g2.title)) / size(target.title)
            for (u in target.units) rows.add(row(u.name, value * fit / u.factor))
        }
        return EqResult(rows, null)
    }
}

