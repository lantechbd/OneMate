package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.UnitConvert

/**
 * v0.1.448: a box whose number is only a code (1 male, 2 female; 0 no, 1 yes; 1 steel, 2 copper ...) is picked from a list.
 * [value] is the number the calculator gets; [name] is what the user sees in the box and in the list.
 */
internal class Pick(val value: String, val name: String)

/** The pick lists shared by many tools, and small builders for the others. */
internal object Choice {
    /** Values 1, 2, 3 ... in order. */
    fun n(vararg names: String): List<Pick> = names.mapIndexed { i, s -> Pick((i + 1).toString(), s) }

    /** Values from [start] up, in order. */
    fun from(start: Int, vararg names: String): List<Pick> = names.mapIndexed { i, s -> Pick((start + i).toString(), s) }

    /** Values 1, 2, 3 ... for a list of names that comes from a calculator. */
    fun list(names: List<String>, start: Int = 1): List<Pick> = names.mapIndexed { i, s -> Pick((start + i).toString(), s) }

    /** Values given one by one. */
    fun v(vararg pairs: Pair<String, String>): List<Pick> = pairs.map { Pick(it.first, it.second) }

    /** Points of a bedside score: the name with its points after it, values from [low] up. */
    fun score(low: Int, vararg names: String): List<Pick> = names.mapIndexed { i, s -> Pick((low + i).toString(), s + " (" + (low + i) + ")") }

    fun yesNo(): List<Pick> = v("0" to t("No", "না"), "1" to t("Yes", "হ্যাঁ"))
    fun sex(): List<Pick> = v("1" to t("Male", "পুরুষ"), "2" to t("Female", "নারী"))
    fun child(): List<Pick> = v("1" to t("Boy", "ছেলে"), "2" to t("Girl", "মেয়ে"))
    fun area(): List<Pick> = n(t("Decimal", "শতাংশ"), t("Bigha", "বিঘা"), t("Acre", "একর"), t("Hectare", "হেক্টর"))
    fun metal(): List<Pick> = n(t("Copper", "তামা"), t("Aluminium", "অ্যালুমিনিয়াম"))
    fun phases(): List<Pick> = v("1" to t("Single-phase", "সিঙ্গেল ফেজ"), "3" to t("Three-phase", "থ্রি ফেজ"))
    fun layer(): List<Pick> = n(t("Outer layer", "বাইরের লেয়ার"), t("Inner layer", "ভেতরের লেয়ার"))
    fun layout(): List<Pick> = n(t("Square", "বর্গাকার"), t("Triangular", "ত্রিভুজাকার"))
    fun quizShow(): List<Pick> = n(t("Question only", "শুধু প্রশ্ন"), t("Question and answer", "প্রশ্ন ও উত্তর"))

    /** Answers of PHQ-9 and GAD-7 (last two weeks). */
    fun often(): List<Pick> = score(0, t("Not at all", "একদমই না"), t("Several days", "কয়েক দিন"), t("More than half the days", "অর্ধেকের বেশি দিন"), t("Nearly every day", "প্রায় প্রতিদিন"))

    /** NIHSS limb strength (arm or leg). */
    fun limb(): List<Pick> = score(0, t("No drift", "পড়ে যায় না"), t("Drifts down", "ধীরে নেমে যায়"), t("Some effort against gravity", "অভিকর্ষের বিপরীতে কিছুটা"), t("No effort against gravity", "অভিকর্ষের বিপরীতে একদম না"), t("No movement", "নড়ে না"))

    /** Unit groups of the unit +/− and ×/÷ pages. */
    fun groups(): List<Pick> = list(UnitConvert.GROUPS.map { it.title })

    /** Units of the group picked in another box ([group] is that box's text). */
    fun unitsOf(group: String): List<Pick>? = group.trim().toIntOrNull()?.let { UnitConvert.GROUPS.getOrNull(it - 1) }?.let { g -> list(g.units.map { it.name }) }
}
