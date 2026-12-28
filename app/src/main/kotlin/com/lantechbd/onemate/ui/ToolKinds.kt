package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.ComplexOps
import com.lantechbd.onemate.engine.Distributions
import com.lantechbd.onemate.engine.Inequality
import com.lantechbd.onemate.engine.NumberTools
import com.lantechbd.onemate.engine.Quartic
import com.lantechbd.onemate.engine.UnitConvert

/** The kinds of the Complex, Distribution, Number and Inequality tools. */

private fun numOrZero(text: String): String = if (parseToolNumber(text) == null) "0" else text

/** One term of a written polynomial: sign, number and unknown (a coefficient of 1 is left out). */
private fun polyTerm(text: String, unknown: String, first: Boolean): String {
    val c = numOrZero(text)
    val negative = c.startsWith(TOOL_MINUS)
    val abs = c.removePrefix(TOOL_MINUS)
    val body = if (abs == "1" && unknown.isNotEmpty()) unknown else abs + unknown
    return if (first) (if (negative) TOOL_MINUS + body else body) else (if (negative) " $TOOL_MINUS $body" else " + $body")
}

/** A complex number from two typed texts, for example "(3 − 2i)". */
private fun cxLine(re: String, im: String): String {
    val b = numOrZero(im)
    val negative = b.startsWith(TOOL_MINUS)
    val abs = b.removePrefix(TOOL_MINUS)
    return "(" + numOrZero(re) + (if (negative) " $TOOL_MINUS " else " + ") + (if (abs == "1") "" else abs) + "i)"
}

internal fun complexKinds(angle: Int): List<ToolKind> {
    val unit = when (angle) { 0 -> t("degrees", "ডিগ্রি"); 2 -> t("grads", "গ্রেড"); else -> t("radians", "রেডিয়ান") }
    val pair = listOf("a", "b", "c", "d")
    val single = listOf("a", "b")
    val anglesHint = t("The angle is in $unit, as in the calculator", "কোণ $unit এককে, ক্যালকুলেটরের মতো")
    return listOf(
        ToolKind("z₁ + z₂", pair, { v -> ComplexOps.solve(0, v, angle) }, { v -> cxLine(v[0], v[1]) + " + " + cxLine(v[2], v[3]) }),
        ToolKind("z₁ − z₂", pair, { v -> ComplexOps.solve(1, v, angle) }, { v -> cxLine(v[0], v[1]) + " − " + cxLine(v[2], v[3]) }),
        ToolKind("z₁ × z₂", pair, { v -> ComplexOps.solve(2, v, angle) }, { v -> cxLine(v[0], v[1]) + " × " + cxLine(v[2], v[3]) }),
        ToolKind("z₁ ÷ z₂", pair, { v -> ComplexOps.solve(3, v, angle) }, { v -> cxLine(v[0], v[1]) + " ÷ " + cxLine(v[2], v[3]) }),
        ToolKind("zⁿ", listOf("a", "b", "n"), { v -> ComplexOps.solve(4, v, angle) }, { v -> cxLine(v[0], v[1]) + "^" + numOrZero(v[2]) }),
        ToolKind(
            "ⁿ√z", listOf("a", "b", "n"), { v -> ComplexOps.solve(5, v, angle) }, { v -> "ⁿ√" + cxLine(v[0], v[1]) + ",  n = " + numOrZero(v[2]) },
            hint = t("All n roots (n from 2 to 12)", "n টি মূল সবগুলো (n = ২ থেকে ১২)"),
        ),
        ToolKind("conj, 1/z", single, { v -> ComplexOps.solve(6, v, angle) }, { v -> cxLine(v[0], v[1]) }, hint = anglesHint),
        ToolKind("eᶻ", single, { v -> ComplexOps.solve(7, v, angle) }, { v -> "e^" + cxLine(v[0], v[1]) }),
        ToolKind("ln z", single, { v -> ComplexOps.solve(8, v, angle) }, { v -> "ln " + cxLine(v[0], v[1]) }),
        ToolKind(
            "r∠θ", listOf("r", "θ"), { v -> ComplexOps.solve(9, v, angle) }, { v -> numOrZero(v[0]) + " ∠ " + numOrZero(v[1]) },
            hint = anglesHint,
        ),
    )
}

internal fun distributionKinds(): List<ToolKind> {
    val noLimit = t("For no limit type −99999 or 99999", "সীমা না থাকলে −99999 বা 99999 লিখুন")
    return listOf(
        ToolKind("Normal PD", listOf("x", "σ", "μ"), Distributions::normalPd, hint = t("Height of the normal curve at x", "x বিন্দুতে নরমাল রেখার উচ্চতা"), defaults = listOf("", "1", "0")),
        ToolKind("Normal CD", listOf("lower", "upper", "σ", "μ"), Distributions::normalCd, hint = "P(lower ≤ X ≤ upper).  $noLimit", defaults = listOf("", "", "1", "0")),
        ToolKind("Inv Normal", listOf("area", "σ", "μ"), Distributions::inverseNormal, hint = t("The x with P(X ≤ x) = area", "যে x এর জন্য P(X ≤ x) = area"), defaults = listOf("", "1", "0")),
        ToolKind("Binomial PD", listOf("x", "N", "p"), Distributions::binomialPd, hint = "P(X = x)"),
        ToolKind("Binomial CD", listOf("x", "N", "p"), Distributions::binomialCd, hint = "P(X ≤ x)"),
        ToolKind("Poisson PD", listOf("x", "λ"), Distributions::poissonPd, hint = "P(X = x)"),
        ToolKind("Poisson CD", listOf("x", "λ"), Distributions::poissonCd, hint = "P(X ≤ x)"),
    )
}

internal fun numberKinds(): List<ToolKind> = listOf(
    ToolKind(t("Prime", "মৌলিক"), listOf("n"), NumberTools::prime, hint = t("Prime factors of a whole number up to 10¹²", "১০¹² পর্যন্ত পূর্ণসংখ্যার মৌলিক উৎপাদক")),
    ToolKind("a:b = c:x", listOf("a", "b", "c"), NumberTools::ratioX, { v -> numOrZero(v[0]) + " : " + numOrZero(v[1]) + " = " + numOrZero(v[2]) + " : x" }, hint = t("Finds x when a is to b as c is to x", "a:b এর মতো c:x হলে x কত")),
    ToolKind("a:b = x:d", listOf("a", "b", "d"), NumberTools::ratioFirst, { v -> numOrZero(v[0]) + " : " + numOrZero(v[1]) + " = x : " + numOrZero(v[2]) }, hint = t("Finds x when a is to b as x is to d", "a:b এর মতো x:d হলে x কত")),
    ToolKind("a ÷ b", listOf("a", "b"), NumberTools::remainder, { v -> numOrZero(v[0]) + " ÷ " + numOrZero(v[1]) }, hint = t("Whole quotient and remainder", "পূর্ণ ভাগফল ও ভাগশেষ")),
    ToolKind(t("Fraction", "ভগ্নাংশ"), listOf("n", "d"), NumberTools::fraction, { v -> numOrZero(v[0]) + " / " + numOrZero(v[1]) }, hint = t("Lowest terms, mixed number and decimal", "লঘিষ্ঠ রূপ, মিশ্র ভগ্নাংশ ও দশমিক")),
    ToolKind("a% of b", listOf("a", "b"), NumberTools::percentOf, { v -> numOrZero(v[0]) + "% of " + numOrZero(v[1]) }, hint = t("For example 15% of 200 = 30", "যেমন ২০০ এর ১৫% = ৩০")),
    ToolKind("a is ?% of b", listOf("a", "b"), NumberTools::whatPercent, { v -> numOrZero(v[0]) + " is what % of " + numOrZero(v[1]) }, hint = t("For example 30 is 15% of 200", "যেমন ৩০ হলো ২০০ এর ১৫%")),
    ToolKind("a → b %", listOf("a", "b"), NumberTools::percentChange, { v -> numOrZero(v[0]) + " → " + numOrZero(v[1]) }, hint = t("Change from a to b in percent", "a থেকে b তে শতকরা পরিবর্তন")),
    ToolKind("b ± a%", listOf("a", "b"), NumberTools::addSubtractPercent, { v -> numOrZero(v[1]) + " ± " + numOrZero(v[0]) + "%" }, hint = t("b plus and minus a percent of b", "b এর সাথে a% যোগ ও বিয়োগ")),
)

internal fun inequalityKinds(): List<ToolKind> {
    val kinds = ArrayList<ToolKind>()
    val powers = listOf("x²", "x³", "x⁴")
    val letters = listOf("a", "b", "c", "d", "e")
    for (degree in 2..4) {
        for (s in 0 until 4) {
            val sign = Inequality.SIGNS[s]
            val title = if (degree == 2) "ax²+bx+c $sign 0" else "a" + powers[degree - 2] + "+… $sign 0"
            kinds.add(
                ToolKind(
                    title, letters.take(degree + 1), { v -> Inequality.solve(s, v) },
                    { v ->
                        val sb = StringBuilder()
                        for (k in 0..degree) {
                            val p = degree - k
                            val unknown = when (p) { 0 -> ""; 1 -> "x"; else -> "x" + "⁰¹²³⁴"[p] }
                            sb.append(polyTerm(v[k], unknown, k == 0))
                        }
                        sb.append(" $sign 0").toString()
                    },
                    hint = t("Gives the x values that make it true, as ranges", "কোন x এর জন্য কথাটা সত্য হয়, রেঞ্জ আকারে দেয়"),
                ),
            )
        }
    }
    return kinds
}

/** Unit conversion: one kind per group; the units are numbered in the hint (value, from-unit number, to-unit number). */
internal fun convertKinds(): List<ToolKind> = UnitConvert.GROUPS.mapIndexed { g, group ->
    ToolKind(
        group.title, listOf("value", "from #", "to #"),
        { v -> UnitConvert.convert(g, v[0].toDouble(), v[1].toInt(), v[2].toInt()) },
        { v -> numOrZero(v[0]) + " " + group.units.getOrNull((parseToolNumber(v[1])?.toInt() ?: 1) - 1)?.name.orEmpty() + " → " + group.units.getOrNull((parseToolNumber(v[2])?.toInt() ?: 2) - 1)?.name.orEmpty() },
        hint = UnitConvert.hint(g),
        // Lengths start with the chosen default length unit (millimetre unless changed in Settings) as the unit to convert to
        defaults = listOf("", "1", if (group.title == "Length") group.units.indexOfFirst { it.name == UiSettings.lengthUnit && it.name != "m" }.let { if (it >= 0) (it + 1).toString() else "2" } else "2"),
    )
}

/** Adds or subtracts two quantities of the same group, for example 5 km + 300 m. */
internal fun unitArithmeticKind(): ToolKind = ToolKind(
    t("Unit +/−", "একক যোগ/বিয়োগ"), listOf("group", "value 1", "unit 1", "value 2", "unit 2", "answer in", "add or take away"), UnitConvert::arithmetic,
    hint = t("Two quantities of one group, added or taken away", "একই গ্রুপের দুটি রাশি যোগ বা বিয়োগ"),
    defaults = listOf("1", "", "1", "", "1", "1", "1"), columns = 4,
    // v0.1.448: group, units and the sign are picked from lists; the units follow the group picked
    pickFn = { i, v -> when (i) { 0 -> Choice.groups(); 2, 4, 5 -> Choice.unitsOf(v.getOrElse(0) { "" }); 6 -> Choice.v("1" to t("Add +", "যোগ +"), "-1" to t("Take away −", "বিয়োগ −")); else -> null } },
)

/** Multiplies or divides two quantities, for example length ÷ time = speed, and shows the answer in the units of the result. */
internal fun unitProductKind(): ToolKind = ToolKind(
    t("Unit ×/÷", "একক গুণ/ভাগ"), listOf("group 1", "value 1", "unit 1", "× or ÷", "group 2", "value 2", "unit 2"), UnitConvert::product,
    hint = t("Two quantities multiplied or divided; the answer comes in the units of the result", "দুটি রাশি গুণ বা ভাগ; উত্তর ফলাফলের এককে"),
    defaults = listOf("1", "", "1", "-1", "5", "", "1"), columns = 4,
    // v0.1.448: groups, units and × or ÷ are picked from lists; each unit list follows its group
    pickFn = { i, v -> when (i) { 0, 4 -> Choice.groups(); 2 -> Choice.unitsOf(v.getOrElse(0) { "" }); 6 -> Choice.unitsOf(v.getOrElse(4) { "" }); 3 -> Choice.v("1" to t("Multiply ×", "গুণ ×"), "-1" to t("Divide ÷", "ভাগ ÷")); else -> null } },
)

/** The equation of degree four. */
internal fun quarticKinds(): List<ToolKind> = listOf(
    ToolKind(
        "ax⁴+bx³+cx²+dx+e = 0", listOf("a", "b", "c", "d", "e"), { v -> Quartic.solve(v) },
        { v -> polyTerm(v[0], "x⁴", true) + polyTerm(v[1], "x³", false) + polyTerm(v[2], "x²", false) + polyTerm(v[3], "x", false) + polyTerm(v[4], "", false) + " = 0" },
        columns = 5,
        hint = t("Type the five numbers; the answer shows all four roots (i means an imaginary root)", "পাঁচটা সংখ্যা লিখুন; চারটা মূলই দেখাবে (i মানে কাল্পনিক মূল)"),
    ),
)
