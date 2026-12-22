package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Names used by the Scientific mode. An expression is plain text, so every function, constant and
 * word operator is one fixed name that the tokenizer finds again (longest name first).
 */
object Sci {
    /** Functions: always written as name + "(". */
    val FUNCTIONS = listOf(
        "sin⁻¹", "cos⁻¹", "tan⁻¹",
        "sinh⁻¹", "cosh⁻¹", "tanh⁻¹",
        "sinh", "cosh", "tanh", "sin", "cos", "tan",
        "sec⁻¹", "csc⁻¹", "cot⁻¹", "sec", "csc", "cot",
        "ln", "log", "√", "∛", "abs", "floor", "ceil", "dms",
        "arg", "conj", "Re", "Im",
        "ƒ1", "ƒ2", "ƒ3", "ƒ4", "ƒ5", "ƒ6", "ƒ7",
    )

    /** Memory variables of the STO key (they hold 0 until a value is stored). */
    val VARIABLES = listOf("A", "B", "D", "F", "X", "Y")

    /** Constants, Ans (the last result) and the memory variables. */
    val CONSTANTS = listOf(
        "π", "e", "Ans", "g", "c", "h", "G", "q", "NA", "kB", "R",
        "ε₀", "μ₀", "me", "mp", "σ", "atm", "T₀",
        "Fd", "mn", "ħ", "a₀", "rₑ", "u", "μB", "μN", "α", "R∞", "mμ", "Vm", "Z₀", "Φ₀", "G₀",
        "λc", "γp", "λcp", "λcn", "μp", "μe", "μn", "μμ", "c₁", "c₂", "ke", "bW", "Rk", "Kj", "Mu",
        "PreAns", "i",
    ) + VARIABLES

    /** Operators written as words between two values. */
    val INFIX = listOf(
        "mod", "ʸ√", "P", "C", "logb", "gcd", "lcm", "ranint",
        "Polr", "Polθ", "Recx", "Recy",
        // Quotient and remainder (typed with a small-capital R so it never clashes with the constant R); polar complex number r∠θ
        "÷ʀ", "∠",
    )

    /** SI prefix letters written right after a number (5k = 5000); P, C and E are left out because they mean other things. */
    const val SI_CHARS = "kMGTmµμnpf"

    /** Power of ten of an SI prefix letter, or null. */
    fun siPower(c: Char): Int? = when (c) {
        'k' -> 3; 'M' -> 6; 'G' -> 9; 'T' -> 12
        'm' -> -3; 'µ', 'μ' -> -6; 'n' -> -9; 'p' -> -12; 'f' -> -15
        else -> null
    }

    private val ALL = (FUNCTIONS + CONSTANTS + INFIX).sortedByDescending { it.length }
    private val CONSTANTS_DESC = CONSTANTS.sortedByDescending { it.length }
    private val FUNCTIONS_DESC = FUNCTIONS.sortedByDescending { it.length }
    private val VALUE_NAMES_DESC = (FUNCTIONS + CONSTANTS).sortedByDescending { it.length }
    private val BINARY_END = (INFIX + "^").sortedByDescending { it.length }

    /** The name that starts at [i] in [s], or null. */
    fun matchName(s: String, i: Int): String? = ALL.firstOrNull { s.startsWith(it, i) }

    /** The memory variables (A B D F X Y) that an expression uses, in the order of [VARIABLES]. */
    fun variablesIn(expr: String): List<String> {
        val found = HashSet<String>()
        var i = 0
        while (i < expr.length) {
            val name = matchName(expr, i)
            if (name != null) {
                if (name in VARIABLES) found.add(name)
                i += name.length
            } else i++
        }
        return VARIABLES.filter { it in found }
    }

    /** The constant that [p] ends with, or null. */
    fun constantAtEnd(p: String): String? = CONSTANTS_DESC.firstOrNull { p.endsWith(it) }

    /** The function whose name [p] ends with, or null. */
    fun functionAtEnd(p: String): String? = FUNCTIONS_DESC.firstOrNull { p.endsWith(it) }

    /** True when [s] starts with a function or constant name (a value starts here). */
    fun startsWithValueName(s: String): Boolean = VALUE_NAMES_DESC.any { s.startsWith(it) }

    /** The binary operator ("^" or a word) that [p] ends with, or null. */
    fun danglingBinary(p: String): String? = BINARY_END.firstOrNull { p.endsWith(it) }

    /** Value and unit of the constants, for the "hold a constant" message. */
    fun constantInfo(name: String): String = when (name) {
        "g" -> "g = 9.80665 m/s²"
        "c" -> "c = 299792458 m/s"
        "h" -> "h = 6.62607015×10⁻³⁴ J·s"
        "G" -> "G = 6.6743×10⁻¹¹ m³/(kg·s²)"
        "q" -> "q = 1.602176634×10⁻¹⁹ C"
        "NA" -> "Nₐ = 6.02214076×10²³ /mol"
        "kB" -> "k = 1.380649×10⁻²³ J/K"
        "R" -> "R = 8.314462618 J/(mol·K)"
        "ε₀" -> "ε₀ = 8.8541878128×10⁻¹² F/m"
        "μ₀" -> "μ₀ = 1.25663706212×10⁻⁶ N/A²"
        "me" -> "mₑ = 9.1093837015×10⁻³¹ kg"
        "mp" -> "mₚ = 1.67262192369×10⁻²⁷ kg"
        "σ" -> "σ = 5.670374419×10⁻⁸ W/(m²·K⁴)"
        "atm" -> "atm = 101325 Pa"
        "T₀" -> "T₀ = 273.15 K"
        "Fd" -> "F = 96485.33212 C/mol"
        "mn" -> "mₙ = 1.67492749804×10⁻²⁷ kg"
        "ħ" -> "ħ = 1.054571817×10⁻³⁴ J·s"
        "a₀" -> "a₀ = 5.29177210903×10⁻¹¹ m"
        "rₑ" -> "rₑ = 2.8179403262×10⁻¹⁵ m"
        "u" -> "u = 1.6605390666×10⁻²⁷ kg"
        "μB" -> "μB = 9.2740100783×10⁻²⁴ J/T"
        "μN" -> "μN = 5.0507837461×10⁻²⁷ J/T"
        "α" -> "α = 7.2973525693×10⁻³"
        "R∞" -> "R∞ = 10973731.56816 /m"
        "mμ" -> "mμ = 1.883531627×10⁻²⁸ kg"
        "Vm" -> "Vm = 0.022413969545 m³/mol"
        "Z₀" -> "Z₀ = 376.730313668 Ω"
        "Φ₀" -> "Φ₀ = 2.067833848×10⁻¹⁵ Wb"
        "G₀" -> "G₀ = 7.748091729×10⁻⁵ S"
        "λc" -> "λc = 2.42631023867×10⁻¹² m"
        "γp" -> "γp = 2.6752218744×10⁸ /(s·T)"
        "λcp" -> "λcp = 1.32140985539×10⁻¹⁵ m"
        "λcn" -> "λcn = 1.31959090581×10⁻¹⁵ m"
        "μp" -> "μp = 1.41060679736×10⁻²⁶ J/T"
        "μe" -> "μe = −9.2847647043×10⁻²⁴ J/T"
        "μn" -> "μn = −9.6623651×10⁻²⁷ J/T"
        "μμ" -> "μμ = −4.4904483×10⁻²⁶ J/T"
        "c₁" -> "c₁ = 3.741771852×10⁻¹⁶ W·m²"
        "c₂" -> "c₂ = 1.438776877×10⁻² m·K"
        "ke" -> "kₑ = 8.9875517923×10⁹ N·m²/C²"
        "bW" -> "b = 2.897771955×10⁻³ m·K"
        "Rk" -> "R_K = 25812.80745 Ω"
        "Kj" -> "K_J = 4.835978484×10¹⁴ Hz/V"
        "Mu" -> "Mu = 9.9999999965×10⁻⁴ kg/mol"
        else -> name
    }

    /** Value of a constant. Ans is given by the caller. */
    fun constantValue(name: String, ans: BigDecimal): BigDecimal = when (name) {
        "π" -> BigDecimal("3.14159265358979323846264338327950288")
        "e" -> BigDecimal("2.71828182845904523536028747135266250")
        "Ans" -> ans
        "g" -> BigDecimal("9.80665")
        "c" -> BigDecimal("299792458")
        "h" -> BigDecimal("6.62607015E-34")
        "G" -> BigDecimal("6.6743E-11")
        "q" -> BigDecimal("1.602176634E-19")
        "NA" -> BigDecimal("6.02214076E23")
        "kB" -> BigDecimal("1.380649E-23")
        "R" -> BigDecimal("8.314462618")
        "ε₀" -> BigDecimal("8.8541878128E-12")
        "μ₀" -> BigDecimal("1.25663706212E-6")
        "me" -> BigDecimal("9.1093837015E-31")
        "mp" -> BigDecimal("1.67262192369E-27")
        "σ" -> BigDecimal("5.670374419E-8")
        "atm" -> BigDecimal("101325")
        "T₀" -> BigDecimal("273.15")
        "Fd" -> BigDecimal("96485.33212")
        "mn" -> BigDecimal("1.67492749804E-27")
        "ħ" -> BigDecimal("1.054571817E-34")
        "a₀" -> BigDecimal("5.29177210903E-11")
        "rₑ" -> BigDecimal("2.8179403262E-15")
        "u" -> BigDecimal("1.6605390666E-27")
        "μB" -> BigDecimal("9.2740100783E-24")
        "μN" -> BigDecimal("5.0507837461E-27")
        "α" -> BigDecimal("7.2973525693E-3")
        "R∞" -> BigDecimal("10973731.56816")
        "mμ" -> BigDecimal("1.883531627E-28")
        "Vm" -> BigDecimal("0.022413969545")
        "Z₀" -> BigDecimal("376.730313668")
        "Φ₀" -> BigDecimal("2.067833848E-15")
        "G₀" -> BigDecimal("7.748091729E-5")
        "λc" -> BigDecimal("2.42631023867E-12")
        "γp" -> BigDecimal("2.6752218744E8")
        "λcp" -> BigDecimal("1.32140985539E-15")
        "λcn" -> BigDecimal("1.31959090581E-15")
        "μp" -> BigDecimal("1.41060679736E-26")
        // v0.1.378 audit: the magnetic moments of the electron, neutron and muon are negative (CODATA 2018)
        "μe" -> BigDecimal("-9.2847647043E-24")
        "μn" -> BigDecimal("-9.6623651E-27")
        "μμ" -> BigDecimal("-4.4904483E-26")
        "c₁" -> BigDecimal("3.741771852E-16")
        "c₂" -> BigDecimal("1.438776877E-2")
        "ke" -> BigDecimal("8.9875517923E9")
        "bW" -> BigDecimal("2.897771955E-3")
        "Rk" -> BigDecimal("25812.80745")
        "Kj" -> BigDecimal("4.835978484E14")
        "Mu" -> BigDecimal("9.9999999965E-4")
        else -> throw CalcException("Unexpected token")
    }
}
