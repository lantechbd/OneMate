package com.lantechbd.onemate.engine

import java.math.BigInteger

/** One chemical element. [category] indexes [Elements.CATEGORIES]; [group] is 0 for the lanthanides and actinides. */
class Element(val z: Int, val symbol: String, val name: String, val mass: Double, val category: Int, val period: Int, val group: Int) {
    /** True when the mass is the mass number of the longest-lived isotope, because the element has no stable isotope. */
    val unstable: Boolean get() = z == 43 || z == 61 || (z >= 84 && z != 90 && z != 91 && z != 92)
}

/** The 118 elements with their names, atomic masses, families and electron configurations. */
object Elements {
    val CATEGORIES = listOf(
        "Alkali metal", "Alkaline earth metal", "Transition metal", "Post-transition metal", "Metalloid",
        "Nonmetal", "Halogen", "Noble gas", "Lanthanide", "Actinide",
    )
    val CATEGORIES_BN = listOf(
        "ক্ষার ধাতু", "মৃৎ-ক্ষার ধাতু", "সংক্রমণ ধাতু", "পরবর্তী-সংক্রমণ ধাতু", "ধাতুকল্প",
        "অধাতু", "হ্যালোজেন", "নিষ্ক্রিয় গ্যাস", "ল্যান্থানাইড", "অ্যাক্টিনাইড",
    )

    private const val DATA = "H|Hydrogen|1.008,He|Helium|4.0026,Li|Lithium|6.94,Be|Beryllium|9.0122,B|Boron|10.81,C|Carbon|12.011,N|Nitrogen|14.007,O|Oxygen|15.999," +
        "F|Fluorine|18.998,Ne|Neon|20.180,Na|Sodium|22.990,Mg|Magnesium|24.305,Al|Aluminium|26.982,Si|Silicon|28.085,P|Phosphorus|30.974,S|Sulfur|32.06," +
        "Cl|Chlorine|35.45,Ar|Argon|39.948,K|Potassium|39.098,Ca|Calcium|40.078,Sc|Scandium|44.956,Ti|Titanium|47.867,V|Vanadium|50.942,Cr|Chromium|51.996," +
        "Mn|Manganese|54.938,Fe|Iron|55.845,Co|Cobalt|58.933,Ni|Nickel|58.693,Cu|Copper|63.546,Zn|Zinc|65.38,Ga|Gallium|69.723,Ge|Germanium|72.630," +
        "As|Arsenic|74.922,Se|Selenium|78.971,Br|Bromine|79.904,Kr|Krypton|83.798,Rb|Rubidium|85.468,Sr|Strontium|87.62,Y|Yttrium|88.906,Zr|Zirconium|91.224," +
        "Nb|Niobium|92.906,Mo|Molybdenum|95.95,Tc|Technetium|98,Ru|Ruthenium|101.07,Rh|Rhodium|102.91,Pd|Palladium|106.42,Ag|Silver|107.87,Cd|Cadmium|112.41," +
        "In|Indium|114.82,Sn|Tin|118.71,Sb|Antimony|121.76,Te|Tellurium|127.60,I|Iodine|126.90,Xe|Xenon|131.29,Cs|Caesium|132.91,Ba|Barium|137.33," +
        "La|Lanthanum|138.91,Ce|Cerium|140.12,Pr|Praseodymium|140.91,Nd|Neodymium|144.24,Pm|Promethium|145,Sm|Samarium|150.36,Eu|Europium|151.96,Gd|Gadolinium|157.25," +
        "Tb|Terbium|158.93,Dy|Dysprosium|162.50,Ho|Holmium|164.93,Er|Erbium|167.26,Tm|Thulium|168.93,Yb|Ytterbium|173.05,Lu|Lutetium|174.97,Hf|Hafnium|178.49," +
        "Ta|Tantalum|180.95,W|Tungsten|183.84,Re|Rhenium|186.21,Os|Osmium|190.23,Ir|Iridium|192.22,Pt|Platinum|195.08,Au|Gold|196.97,Hg|Mercury|200.59," +
        "Tl|Thallium|204.38,Pb|Lead|207.2,Bi|Bismuth|208.98,Po|Polonium|209,At|Astatine|210,Rn|Radon|222,Fr|Francium|223,Ra|Radium|226," +
        "Ac|Actinium|227,Th|Thorium|232.04,Pa|Protactinium|231.04,U|Uranium|238.03,Np|Neptunium|237,Pu|Plutonium|244,Am|Americium|243,Cm|Curium|247," +
        "Bk|Berkelium|247,Cf|Californium|251,Es|Einsteinium|252,Fm|Fermium|257,Md|Mendelevium|258,No|Nobelium|259,Lr|Lawrencium|266,Rf|Rutherfordium|267," +
        "Db|Dubnium|268,Sg|Seaborgium|269,Bh|Bohrium|270,Hs|Hassium|277,Mt|Meitnerium|278,Ds|Darmstadtium|281,Rg|Roentgenium|282,Cn|Copernicium|285," +
        "Nh|Nihonium|286,Fl|Flerovium|289,Mc|Moscovium|290,Lv|Livermorium|293,Ts|Tennessine|294,Og|Oganesson|294"

    private val ALKALI = setOf(3, 11, 19, 37, 55, 87)
    private val EARTH = setOf(4, 12, 20, 38, 56, 88)
    private val POST = setOf(13, 31, 49, 50, 81, 82, 83, 84, 113, 114, 115, 116)
    private val METALLOID = setOf(5, 14, 32, 33, 51, 52)
    private val NONMETAL = setOf(1, 6, 7, 8, 15, 16, 34)
    private val HALOGEN = setOf(9, 17, 35, 53, 85, 117)
    private val NOBLE = setOf(2, 10, 18, 36, 54, 86, 118)

    private fun categoryOf(z: Int): Int = when {
        z in ALKALI -> 0
        z in EARTH -> 1
        z in POST -> 3
        z in METALLOID -> 4
        z in NONMETAL -> 5
        z in HALOGEN -> 6
        z in NOBLE -> 7
        z in 57..71 -> 8
        z in 89..103 -> 9
        else -> 2
    }

    private fun periodOf(z: Int): Int = when {
        z <= 2 -> 1
        z <= 10 -> 2
        z <= 18 -> 3
        z <= 36 -> 4
        z <= 54 -> 5
        z <= 86 -> 6
        else -> 7
    }

    private fun groupOf(z: Int): Int {
        if (z == 1) return 1
        if (z == 2) return 18
        return when (periodOf(z)) {
            2 -> { val i = z - 2; if (i <= 2) i else i + 10 }
            3 -> { val i = z - 10; if (i <= 2) i else i + 10 }
            4 -> z - 18
            5 -> z - 36
            6 -> { val i = z - 54; if (i <= 2) i else if (i <= 17) 0 else i - 14 }
            else -> { val i = z - 86; if (i <= 2) i else if (i <= 17) 0 else i - 14 }
        }
    }

    val ALL: List<Element> = DATA.split(",").mapIndexed { index, item ->
        val parts = item.split("|")
        val z = index + 1
        Element(z, parts[0], parts[1], parts[2].toDouble(), categoryOf(z), periodOf(z), groupOf(z))
    }

    private val BY_SYMBOL: Map<String, Element> = ALL.associateBy { it.symbol }

    fun bySymbol(symbol: String): Element? = BY_SYMBOL[symbol]

    // ---- Electron configuration ----

    private val ORDER = listOf("1s", "2s", "2p", "3s", "3p", "4s", "3d", "4p", "5s", "4d", "5p", "6s", "4f", "5d", "6p", "7s", "5f", "6d", "7p")

    private fun capacity(sub: String): Int = when (sub[1]) { 's' -> 2; 'p' -> 6; 'd' -> 10; else -> 14 }

    /** The known exceptions to the filling order: element number to the subshells whose count differs. */
    private val EXCEPTIONS: Map<Int, Map<String, Int>> = mapOf(
        24 to mapOf("4s" to 1, "3d" to 5), 29 to mapOf("4s" to 1, "3d" to 10),
        41 to mapOf("5s" to 1, "4d" to 4), 42 to mapOf("5s" to 1, "4d" to 5), 44 to mapOf("5s" to 1, "4d" to 7),
        45 to mapOf("5s" to 1, "4d" to 8), 46 to mapOf("5s" to 0, "4d" to 10), 47 to mapOf("5s" to 1, "4d" to 10),
        57 to mapOf("4f" to 0, "5d" to 1), 58 to mapOf("4f" to 1, "5d" to 1), 64 to mapOf("4f" to 7, "5d" to 1),
        78 to mapOf("6s" to 1, "5d" to 9), 79 to mapOf("6s" to 1, "5d" to 10),
        89 to mapOf("5f" to 0, "6d" to 1), 90 to mapOf("5f" to 0, "6d" to 2), 91 to mapOf("5f" to 2, "6d" to 1),
        92 to mapOf("5f" to 3, "6d" to 1), 93 to mapOf("5f" to 4, "6d" to 1), 96 to mapOf("5f" to 7, "6d" to 1),
        103 to mapOf("6d" to 0, "7p" to 1),
    )

    private val SUPER = "⁰¹²³⁴⁵⁶⁷⁸⁹"

    private fun superscript(n: Int): String = n.toString().map { SUPER[it - '0'] }.joinToString("")

    private fun filled(z: Int): LinkedHashMap<String, Int> {
        var left = z
        val map = LinkedHashMap<String, Int>()
        for (sub in ORDER) {
            val put = minOf(left, capacity(sub))
            map[sub] = put
            left -= put
        }
        EXCEPTIONS[z]?.forEach { (sub, n) -> map[sub] = n }
        return map
    }

    /** The electron configuration with the noble gas core in brackets, for example [Ar] 3d⁶ 4s². */
    fun configuration(z: Int): String {
        val cores = listOf(86 to "Rn", 54 to "Xe", 36 to "Kr", 18 to "Ar", 10 to "Ne", 2 to "He")
        val core = cores.firstOrNull { it.first < z }
        val all = filled(z)
        val coreSubs = if (core == null) emptySet() else filled(core.first).filter { it.value > 0 }.keys
        val rest = all.filter { it.value > 0 && it.key !in coreSubs }.keys
            .sortedWith(compareBy({ it[0] }, { "spdf".indexOf(it[1]) }))
        val text = rest.joinToString(" ") { it + superscript(all.getValue(it)) }
        return if (core == null) text else "[" + core.second + "] " + text
    }
}

/** A formula such as Ca(OH)2 or CuSO4·5H2O: atom counts, molar mass and balancing of chemical equations. */
object Chemistry {
    private val SUB = "₀₁₂₃₄₅₆₇₈₉"

    /** Atom counts of a formula, or null when it cannot be read or holds an unknown symbol. */
    fun parse(formula: String): LinkedHashMap<String, Int>? {
        val text = formula.trim().replace(" ", "")
        if (text.isEmpty()) return null
        val total = LinkedHashMap<String, Int>()
        for (part in text.split('·', '*', '•')) {
            if (part.isEmpty()) return null
            // A hydrate part may start with a coefficient: CuSO4·5H2O
            var k = 0
            while (k < part.length && part[k].isDigit()) k++
            val factor = if (k > 0) part.substring(0, k).toIntOrNull() ?: return null else 1
            val counts = Reader(part.substring(k)).read() ?: return null
            for ((el, n) in counts) total[el] = (total[el] ?: 0) + n * factor
        }
        return total
    }

    private class Reader(val s: String) {
        var i = 0

        fun read(): LinkedHashMap<String, Int>? {
            val r = group(null) ?: return null
            return if (i == s.length && r.isNotEmpty()) r else null
        }

        private fun number(): Int {
            val start = i
            while (i < s.length && s[i].isDigit()) i++
            return if (i == start) 1 else s.substring(start, i).toInt()
        }

        private fun group(close: Char?): LinkedHashMap<String, Int>? {
            val map = LinkedHashMap<String, Int>()
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '(' || c == '[' || c == '{' -> {
                        i++
                        val inner = group(if (c == '(') ')' else if (c == '[') ']' else '}') ?: return null
                        val n = number()
                        for ((el, v) in inner) map[el] = (map[el] ?: 0) + v * n
                    }
                    c == ')' || c == ']' || c == '}' -> {
                        if (close == null || c != close) return null
                        i++
                        return map
                    }
                    c.isUpperCase() -> {
                        var sym = c.toString()
                        i++
                        if (i < s.length && s[i].isLowerCase()) { sym += s[i]; i++ }
                        if (Elements.bySymbol(sym) == null) {
                            // A two-letter guess that is not an element: try the single letter
                            val single = sym.substring(0, 1)
                            if (sym.length == 2 && Elements.bySymbol(single) != null) { i--; sym = single } else return null
                        }
                        val n = number()
                        map[sym] = (map[sym] ?: 0) + n
                    }
                    else -> return null
                }
            }
            return if (close == null) map else null
        }
    }

    /** Molar mass in g/mol, or null for an unreadable formula. */
    fun molarMass(counts: Map<String, Int>): Double = counts.entries.sumOf { (Elements.bySymbol(it.key)?.mass ?: 0.0) * it.value }

    /** A formula written with subscript digits, for example H₂O. A coefficient after a dot stays a normal number. */
    fun pretty(formula: String): String {
        val sb = StringBuilder()
        var prev = ' '
        for (c in formula) {
            if (c.isDigit() && (prev.isLetter() || prev == ')' || prev == ']' || prev in SUB)) sb.append(SUB[c - '0']) else sb.append(c)
            prev = sb.last()
        }
        return sb.toString()
    }

    /** The result of balancing: the written equation and the coefficients, or a problem sentence. */
    class Balanced(val text: String?, val coefficients: List<Int>, val species: List<String>, val reactants: Int, val problem: String?)

    private fun gcd(a: BigInteger, b: BigInteger): BigInteger = a.gcd(b)

    /** A fraction of two big integers, kept in lowest terms. */
    private class Rat(n: BigInteger, d: BigInteger = BigInteger.ONE) {
        val n: BigInteger
        val d: BigInteger
        init {
            val g = gcd(n, d).let { if (it.signum() == 0) BigInteger.ONE else it }
            val sign = if (d.signum() < 0) BigInteger.valueOf(-1) else BigInteger.ONE
            this.n = n.divide(g).multiply(sign)
            this.d = d.divide(g).multiply(sign)
        }
        operator fun minus(o: Rat) = Rat(n.multiply(o.d).subtract(o.n.multiply(d)), d.multiply(o.d))
        operator fun times(o: Rat) = Rat(n.multiply(o.n), d.multiply(o.d))
        operator fun div(o: Rat) = Rat(n.multiply(o.d), d.multiply(o.n))
        fun isZero() = n.signum() == 0
    }

    /** Balances an equation such as "Fe + O2 -> Fe2O3" (the arrow may also be = or →). */
    fun balance(equation: String): Balanced {
        fun fail(msg: String) = Balanced(null, emptyList(), emptyList(), 0, msg)
        val arrow = Regex("->|→|⟶|=>|=")
        val sides = equation.split(arrow)
        if (sides.size != 2) return fail("Write the equation with one arrow, for example H2 + O2 -> H2O")
        fun species(side: String): List<String> = side.split("+").map { it.trim().trimStart { c -> c.isDigit() }.trim() }
        val left = species(sides[0])
        val right = species(sides[1])
        val all = left + right
        if (all.any { it.isEmpty() }) return fail("A substance is missing near a + sign")
        val parsed = all.map { parse(it) ?: return fail("Cannot read the formula " + it) }
        val elements = LinkedHashSet<String>().apply { parsed.forEach { addAll(it.keys) } }.toList()
        val cols = all.size
        // One row per element: atoms in a reactant count plus, in a product count minus
        val m = Array(elements.size) { r ->
            Array(cols) { c ->
                val v = BigInteger.valueOf((parsed[c][elements[r]] ?: 0).toLong())
                Rat(if (c < left.size) v else v.negate())
            }
        }
        // Gauss-Jordan elimination
        val pivotCol = ArrayList<Int>()
        var row = 0
        for (c in 0 until cols) {
            if (row >= m.size) break
            var p = -1
            for (r in row until m.size) if (!m[r][c].isZero()) { p = r; break }
            if (p < 0) continue
            val t = m[p]; m[p] = m[row]; m[row] = t
            val pv = m[row][c]
            for (k in 0 until cols) m[row][k] = m[row][k] / pv
            for (r in m.indices) if (r != row && !m[r][c].isZero()) {
                val f = m[r][c]
                for (k in 0 until cols) m[r][k] = m[r][k] - f * m[row][k]
            }
            pivotCol.add(c)
            row++
        }
        val free = (0 until cols).filter { it !in pivotCol }
        if (free.isEmpty()) return fail("This equation cannot be balanced")
        if (free.size > 1) return fail("Many answers fit this equation; check that every substance is needed")
        val f = free[0]
        val x = Array(cols) { Rat(BigInteger.ZERO) }
        x[f] = Rat(BigInteger.ONE)
        pivotCol.forEachIndexed { r, c -> x[c] = Rat(m[r][f].n.negate(), m[r][f].d) }
        var lcm = BigInteger.ONE
        for (v in x) lcm = lcm.multiply(v.d).divide(gcd(lcm, v.d))
        var ints = x.map { it.n.multiply(lcm).divide(it.d) }
        if (ints.all { it.signum() <= 0 }) ints = ints.map { it.negate() }
        if (ints.any { it.signum() <= 0 }) return fail("This equation cannot be balanced with positive numbers")
        var g = BigInteger.ZERO
        for (v in ints) g = gcd(g, v)
        ints = ints.map { it.divide(g) }
        val coef = ints.map { it.toInt() }
        fun term(i: Int) = (if (coef[i] == 1) "" else coef[i].toString()) + pretty(all[i])
        val text = left.indices.joinToString(" + ") { term(it) } + " → " + right.indices.joinToString(" + ") { term(left.size + it) }
        return Balanced(text, coef, all, left.size, null)
    }
}

/** The facts PubChem gives about a substance. */
class Substance(val cid: Long, val formula: String, val weight: String, val iupac: String, val exactMass: String, val xlogp: String)

/** Reads the answer of the PubChem property service. */
object PubChem {
    private val FIELDS = "MolecularFormula,MolecularWeight,IUPACName,ExactMass,XLogP"

    /** The address that asks PubChem for the properties of a substance by name. */
    fun url(name: String): String =
        "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/" + java.net.URLEncoder.encode(name.trim(), "UTF-8").replace("+", "%20") + "/property/" + FIELDS + "/JSON"

    private fun text(v: Any?): String = when (v) {
        null -> ""
        is Double -> if (v == Math.floor(v) && Math.abs(v) < 1e15) v.toLong().toString() else v.toString()
        else -> v.toString()
    }

    /** Reads the answer; gives null when it holds no substance. */
    fun parse(json: String): Substance? {
        val root = Json.parse(json) as? Map<*, *> ?: return null
        val table = root["PropertyTable"] as? Map<*, *> ?: return null
        val first = (table["Properties"] as? List<*>)?.firstOrNull() as? Map<*, *> ?: return null
        val cid = (first["CID"] as? Double)?.toLong() ?: 0L
        return Substance(cid, text(first["MolecularFormula"]), text(first["MolecularWeight"]), text(first["IUPACName"]), text(first["ExactMass"]), text(first["XLogP"]))
    }
}
