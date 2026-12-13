package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt

private fun cn(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

/** One readout box of a component page. */
private class CStat(val name: String, val value: String, val note: String, val good: Boolean)

/** Everything a component page shows besides the picture: readouts, warnings and plain information lines. */
private class CCalc(
    val stats: List<CStat>, val warns: List<Pair<String, String>>, val infos: List<String>,
    val glow: Float, val rating: Double, val recommended: Double, val ratings: List<Double>, val unit: String,
)

private val AMPS = listOf(0.02, 0.05, 0.1, 0.2, 0.3, 0.5, 0.8, 1.0, 1.2, 1.5, 2.0, 3.0, 5.0, 6.0, 9.0, 10.0, 15.0, 16.0, 20.0, 25.0, 30.0, 32.0, 40.0, 45.0, 60.0, 90.0, 120.0)
private val FUSE_AMPS = listOf(0.05, 0.1, 0.2, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 5.0, 7.5, 10.0, 15.0, 20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0)
private val FET_AMPS = listOf(0.2, 2.0, 5.0, 10.0, 20.0, 30.0, 50.0, 75.0, 110.0)
private val WATTS = listOf(0.3, 0.5, 0.6, 1.0, 1.2, 2.0, 3.0, 5.0, 10.0)
private val SENSOR_VOLTS = listOf(3.6, 5.5, 6.0, 12.0, 20.0, 24.0, 30.0)

/** Names of the part pages, in English and Bengali, used for the type dialog title. */
private fun partName(id: String): String = when (id) {
    "diode" -> t("Diode type", "ডায়োডের ধরন")
    "bjt" -> t("Transistor type", "ট্রানজিস্টরের ধরন")
    "fet" -> t("MOSFET type", "MOSFET-এর ধরন")
    "ic" -> t("IC type", "IC-র ধরন")
    "relay" -> t("Relay type", "রিলের ধরন")
    "switch" -> t("Switch type", "সুইচের ধরন")
    "conn" -> t("Connector type", "কানেক্টরের ধরন")
    "prot" -> t("Protection part", "সুরক্ষা পার্ট")
    "time" -> t("Timing part", "টাইমিং পার্ট")
    else -> t("Sensor type", "সেন্সরের ধরন")
}

private fun ratingName(id: String): String = when (id) {
    "ic" -> t("LIMIT", "সীমা")
    "sensor" -> t("MAX V", "সর্বোচ্চ V")
    else -> t("RATING", "রেটিং")
}

private fun ratingUnit(id: String): String = when (id) {
    "ic" -> " W"
    "sensor" -> " V"
    else -> " A"
}

private fun ratingList(id: String): List<Double> = when (id) {
    "ic" -> WATTS
    "sensor" -> SENSOR_VOLTS
    "fet" -> FET_AMPS
    "prot" -> FUSE_AMPS
    else -> AMPS
}

/** The standard size of [list] that covers [need], or the largest one. */
private fun cover(list: List<Double>, need: Double): Double = list.firstOrNull { it >= need - 1e-9 } ?: list.last()

private fun compCalc(id: String, v: List<Double>, type: CompType, stored: Double): CCalc {
    val ratings = ratingList(id)
    val a = v.getOrElse(0) { Double.NaN }
    val b = v.getOrElse(1) { Double.NaN }
    val c = v.getOrElse(2) { Double.NaN }
    val stats = ArrayList<CStat>()
    val warns = ArrayList<Pair<String, String>>()
    val infos = ArrayList<String>()
    var load = 0.0
    var need = 0.0
    val ok = !(a.isNaN() || b.isNaN()) && (v.size < 3 || !c.isNaN())
    when (id) {
        "diode" -> if (ok && a > 0.0 && b > 0.0 && c >= 0.0) {
            val i = if (a > c) (a - c) / b else 0.0
            load = i
            need = i * 1.25
            val pd = c * i
            val pr = i * i * b
            val rate = if (stored > 0.0) stored else if (type.rate > 0.0) type.rate else cover(ratings, need)
            stats.add(CStat(t("CURRENT", "কারেন্ট"), cn(i * 1000.0) + " mA", cn(i / rate * 100.0) + "% " + t("of rating", "রেটিংয়ের"), i <= rate))
            stats.add(CStat(t("DIODE HEAT", "ডায়োডের তাপ"), cn(pd * 1000.0) + " mW", "V × I", true))
            stats.add(CStat(t("RESISTOR HEAT", "রেজিস্টরের তাপ"), cn(pr * 1000.0) + " mW", t("use ", "লাগাবেন ") + cn(cover(listOf(0.125, 0.25, 0.5, 1.0, 2.0, 5.0, 10.0, 25.0), pr * 2.0)) + " W", true))
            if (a <= c) warns.add(t("the supply is not above the diode drop, so it does not conduct", "সাপ্লাই ডায়োডের ড্রপের বেশি নয়, তাই চলবে না") to t("a supply above ", "সাপ্লাই অন্তত ") + cn(c) + " V")
            if (i > rate) warns.add(t("the current is above the rating of the part", "কারেন্ট পার্টের রেটিংয়ের বেশি") to t("a bigger resistor, or a part rated for at least ", "বড় রেজিস্টর, বা অন্তত ") + cn(cover(ratings, need)) + " A")
            if (type.look == 3 && b < 30.0) infos.add(t("An LED needs its own series resistor: never connect it straight to the supply.", "LED-র সাথে নিজের সিরিজ রেজিস্টর লাগবেই: সরাসরি সাপ্লাইয়ে লাগাবেন না।"))
            if (type.flag == 1) infos.add(t("Zener: it holds its voltage when the supply is above it; the resistor sets the current. Its power is V × I.", "জেনার: সাপ্লাই বেশি হলে নিজের ভোল্টেজ ধরে রাখে; কারেন্ট ঠিক করে রেজিস্টর। ক্ষমতা = V × I।"))
            if (type.look == 5) infos.add(t("A bridge drops about two diodes (1.4 V) and passes AC to DC.", "ব্রিজে প্রায় দুটি ডায়োডের ড্রপ (১.৪ V) হয়, AC থেকে DC দেয়।"))
        }
        "bjt" -> if (ok && a > 0.7 && b > 0.0 && c > 0.0) {
            val ic = b / 1000.0
            load = ic
            need = ic * 1.5
            val rate = if (stored > 0.0) stored else if (type.rate > 0.0) type.rate else cover(ratings, need)
            val ib = b / (c / 10.0)
            val rb = (a - 0.7) / (ib / 1000.0)
            val vce = if (type.flag == 1) 1.2 else 0.2
            stats.add(CStat(t("BASE CURRENT", "বেস কারেন্ট"), cn(ib) + " mA", t("forced gain ", "ফোর্সড গেইন ") + cn(c / 10.0), true))
            stats.add(CStat(t("BASE RESISTOR", "বেস রেজিস্টর"), cn(rb) + " Ω", t("or a bit lower", "বা সামান্য কম"), true))
            stats.add(CStat(t("HEAT", "তাপ"), cn(vce * b) + " mW", "Vce(sat) " + cn(vce) + " V", true))
            if (ic > rate) warns.add(t("the load current is above the rating of the part", "লোড কারেন্ট পার্টের রেটিংয়ের বেশি") to t("a part rated for at least ", "অন্তত ") + cn(cover(ratings, need)) + " A")
            if (type.flag == 1) infos.add(t("A Darlington drops about 1 V or more when on, so it runs hotter.", "ডার্লিংটন চালু অবস্থায় প্রায় ১ V বা বেশি ড্রপ করে, তাই বেশি গরম হয়।"))
            if (type.en.contains("PNP")) infos.add(t("PNP: the emitter goes to the + supply and the base is pulled low to switch on.", "PNP: এমিটার + সাপ্লাইয়ে যায়, চালু করতে বেস নিচে টানা হয়।"))
            if (ic > 0.02) infos.add(t("A microcontroller pin gives only about 20 mA, so the transistor sits between the pin and the load.", "মাইক্রোকন্ট্রোলার পিন মাত্র প্রায় ২০ mA দেয়, তাই পিন ও লোডের মাঝে ট্রানজিস্টর বসে।"))
        } else if (ok && a <= 0.7) warns.add(t("the drive voltage must be above 0.7 V", "ড্রাইভ ভোল্টেজ ০.৭ V-এর বেশি হতে হবে") to t("a drive of 3 V or more", "৩ V বা বেশি ড্রাইভ"))
        "fet" -> if (ok && a > 0.0 && b > 0.0 && c > 0.0) {
            load = b
            need = b * 1.5
            val rate = if (stored > 0.0) stored else if (type.rate > 0.0) type.rate else cover(ratings, need)
            val drop = b * c / 1000.0
            val p = b * b * c / 1000.0
            val free = when (type.look) { 0 -> 2.0; 1 -> 0.5; else -> 0.3 }
            stats.add(CStat(t("VOLTAGE LOST", "হারানো ভোল্টেজ"), cn(drop) + " V", t("of ", "সাপ্লাই ") + cn(a) + " V", drop < a * 0.1))
            stats.add(CStat(t("HEAT", "তাপ"), cn(p * 1000.0) + " mW", t("free air limit ", "খোলা বাতাসে সীমা ") + cn(free) + " W", p <= free))
            stats.add(CStat(t("LOAD", "লোড"), cn(b / rate * 100.0) + " %", cn(rate) + " A", b <= rate))
            if (b > rate) warns.add(t("the load current is above the rating of the part", "লোড কারেন্ট পার্টের রেটিংয়ের বেশি") to t("a part rated for at least ", "অন্তত ") + cn(cover(ratings, need)) + " A")
            if (p > free) warns.add(t("it gets too hot without a heat sink", "হিটসিংক ছাড়া খুব গরম হবে") to t("a heat sink, or a part with a lower Rds(on)", "হিটসিংক, বা কম Rds(on)-এর পার্ট"))
            if (type.en.contains("P-MOSFET")) infos.add(t("P-channel: used on the + side; the gate is pulled low to switch on.", "P-চ্যানেল: + দিকে বসে; চালু করতে গেট নিচে টানা হয়।"))
            infos.add(t("Check that the gate voltage you use is enough: Rds(on) is only valid for it.", "আপনার গেট ভোল্টেজ যথেষ্ট কি না দেখুন: Rds(on) শুধু সেই ভোল্টেজেই সত্য।"))
        }
        "ic" -> if (ok && a > 0.0 && b >= 0.0 && c > 0.0 && a >= b) {
            val heat = (a - b) * c / 1000.0
            load = heat
            need = heat * 1.3
            val rate = if (stored > 0.0) stored else type.rate
            stats.add(CStat(t("HEAT", "তাপ"), cn(heat * 1000.0) + " mW", t("limit ", "সীমা ") + cn(rate) + " W", heat <= rate))
            stats.add(CStat(t("INPUT POWER", "ইনপুট ক্ষমতা"), cn(a * c) + " mW", "V × I", true))
            stats.add(CStat(t("LOAD", "লোড"), cn(heat / rate * 100.0) + " %", t("of the limit", "সীমার"), heat <= rate))
            if (heat > rate) warns.add(t("the part gets hotter than its package can shed", "পার্ট প্যাকেজের সহ্যের চেয়ে বেশি গরম হবে") to t("a heat sink, a lower input voltage, or a buck converter", "হিটসিংক, কম ইনপুট ভোল্টেজ, বা বাক কনভার্টার"))
            if (b > 0.0 && heat > 0.5) infos.add(t("A linear regulator wastes (input − output) × current as heat; a buck converter wastes much less.", "লিনিয়ার রেগুলেটর (ইনপুট − আউটপুট) × কারেন্ট তাপ হিসেবে নষ্ট করে; বাক কনভার্টারে অনেক কম।"))
            infos.add(t("The limit is a guide for this package in free air, not a datasheet value.", "সীমাটি খোলা বাতাসে এই প্যাকেজের মোটামুটি নির্দেশ, ডেটাশিটের মান নয়।"))
        } else if (ok && a < b) warns.add(t("the input is below the output", "ইনপুট আউটপুটের কম") to t("an input above the output", "আউটপুটের বেশি ইনপুট"))
        "relay" -> if (ok && a > 0.0 && b > 0.0 && c >= 0.0) {
            val ma = a / b * 1000.0
            load = c
            need = c * 1.25
            val rate = if (stored > 0.0) stored else if (type.rate > 0.0) type.rate else cover(ratings, need)
            stats.add(CStat(t("COIL CURRENT", "কয়েল কারেন্ট"), cn(ma) + " mA", t("driver ≥ ", "ড্রাইভার ≥ ") + cn(ma * 2.0) + " mA", true))
            stats.add(CStat(t("COIL POWER", "কয়েল ক্ষমতা"), cn(a * a / b * 1000.0) + " mW", "V² / R", true))
            stats.add(CStat(t("CONTACT LOAD", "কন্টাক্ট লোড"), cn(c / rate * 100.0) + " %", cn(rate) + " A", c <= rate))
            if (c > rate) warns.add(t("the load is above the contact rating", "লোড কন্টাক্টের রেটিংয়ের বেশি") to t("a relay rated for at least ", "অন্তত ") + cn(cover(ratings, need)) + " A")
            if (ma > 20.0 && type.look != 2) infos.add(t("A microcontroller pin cannot drive this coil: use a transistor and a diode across the coil.", "মাইক্রোকন্ট্রোলার পিন এই কয়েল চালাতে পারবে না: ট্রানজিস্টর ও কয়েলের দুই মাথায় ডায়োড লাগান।"))
            if (type.look == 2) infos.add(t("A solid-state relay has no coil: its input needs only a few mA. Check if it is for AC or DC loads.", "সলিড-স্টেট রিলেতে কয়েল নেই: ইনপুটে মাত্র কয়েক mA লাগে। এটা AC না DC লোডের জন্য দেখে নিন।"))
            infos.add(t("The DC rating of a relay is often lower than its AC rating, and motors or transformers need extra margin.", "রিলের DC রেটিং প্রায়ই AC রেটিংয়ের চেয়ে কম, আর মোটর বা ট্রান্সফরমারে বাড়তি মার্জিন লাগে।"))
        }
        "switch", "conn" -> if (ok && a >= 0.0 && b >= 0.0) {
            load = b
            need = b * 1.25
            val rate = if (stored > 0.0) stored else if (type.rate > 0.0) type.rate else cover(ratings, need)
            stats.add(CStat(t("CURRENT", "কারেন্ট"), cn(b) + " A", cn(rate) + " A " + t("rating", "রেটিং"), b <= rate))
            stats.add(CStat(t("POWER", "ক্ষমতা"), cn(a * b) + " W", "V × I", true))
            stats.add(CStat(t("LOAD", "লোড"), cn(b / rate * 100.0) + " %", t("of the rating", "রেটিংয়ের"), b <= rate))
            if (b > rate) warns.add(t("the current is above the rating of the part", "কারেন্ট পার্টের রেটিংয়ের বেশি") to t("a part rated for at least ", "অন্তত ") + cn(cover(ratings, need)) + " A")
            if (id == "switch") infos.add(t("A DC load arcs more than AC, so the DC rating of a switch is lower than its AC rating.", "DC লোডে AC-র চেয়ে বেশি স্পার্ক হয়, তাই সুইচের DC রেটিং AC-র চেয়ে কম।"))
            else infos.add(t("The rating is typical for this kind: check the datasheet of your exact part.", "রেটিংটি এই ধরনের সাধারণ মান: আপনার নির্দিষ্ট পার্টের ডেটাশিট দেখুন।"))
            if (a > 50.0) infos.add(t("Above 50 V is dangerous to touch: only a qualified person should wire it.", "৫০ V-এর বেশি ছুঁলে বিপজ্জনক: শুধু দক্ষ ব্যক্তি তার লাগাবেন।"))
        }
        "prot" -> if (ok && a > 0.0 && b > 0.0) {
            need = b * 1.25
            load = b
            if (type.flag == 2) {
                infos.add(t("This part clamps surges; it does not limit current, so pair it with a fuse.", "এই পার্ট সার্জ আটকায়; কারেন্ট সীমা করে না, তাই ফিউজের সাথে ব্যবহার করুন।"))
            } else {
                val rate = if (stored > 0.0) stored else cover(ratings, need)
                stats.add(CStat(t("NORMAL CURRENT", "স্বাভাবিক কারেন্ট"), cn(b) + " A", t("least ", "কমপক্ষে ") + cn(need) + " A", true))
                stats.add(CStat(t("PART RATING", "পার্টের রেটিং"), cn(rate) + " A", t("standard size", "স্ট্যান্ডার্ড সাইজ"), rate >= need - 1e-9))
                stats.add(CStat(t("VOLTAGE RATING", "ভোল্টেজ রেটিং"), "≥ " + cn(a) + " V", t("not below supply", "সাপ্লাইয়ের কম নয়"), true))
                if (rate < b * 1.1) warns.add(t("it would blow or trip at the normal current", "স্বাভাবিক কারেন্টেই কেটে যাবে") to t("a rating of at least ", "কমপক্ষে ") + cn(cover(ratings, need)) + " A")
                infos.add(t("The wire behind it must also survive the fuse rating, or the fuse cannot protect it.", "পেছনের তারও ফিউজের রেটিং সহ্য করতে হবে, নইলে ফিউজ তাকে বাঁচাতে পারে না।"))
                if (type.look == 4 || a > 50.0) infos.add(t("Mains wiring: only a qualified person should install it.", "মেইনস ওয়্যারিং: শুধু দক্ষ ব্যক্তি লাগাবেন।"))
            }
        }
        "time" -> if (ok && a > 0.0 && b >= 0.0) {
            if (type.flag == 2) {
                infos.add(t("This part needs no loading capacitors.", "এই পার্টে লোডিং ক্যাপাসিটর লাগে না।"))
            } else {
                val cap = 2.0 * (a - b)
                stats.add(CStat(t("EACH CAPACITOR", "প্রতিটি ক্যাপাসিটর"), cn(cap) + " pF", t("use the nearest standard", "কাছের স্ট্যান্ডার্ড নিন"), cap > 0.0))
                stats.add(CStat(t("CRYSTAL CL", "ক্রিস্টালের CL"), cn(a) + " pF", t("from the datasheet", "ডেটাশিট থেকে"), true))
                stats.add(CStat(t("STRAY", "স্ট্রে"), cn(b) + " pF", t("board and pins, 2–5 pF", "বোর্ড ও পিন, ২–৫ pF"), true))
                if (cap <= 0.0) warns.add(t("the stray capacitance is too large for this crystal", "স্ট্রে ক্যাপাসিটেন্স এই ক্রিস্টালের জন্য বেশি") to t("a crystal with a higher CL", "বেশি CL-এর ক্রিস্টাল"))
            }
        }
        else -> if (ok && a > 0.0 && b >= 0.0) {
            val min = type.preset
            val max = if (stored > 0.0) stored else type.rate
            stats.add(CStat(t("POWER", "ক্ষমতা"), cn(a * b) + " mW", "V × I", true))
            stats.add(CStat(t("SUPPLY", "সাপ্লাই"), cn(a) + " V", cn(min) + "–" + cn(max) + " V", a >= min && a <= max))
            stats.add(CStat(t("PER HOUR", "প্রতি ঘণ্টায়"), cn(b) + " mAh", t("from the supply", "সাপ্লাই থেকে"), true))
            if (a > max) warns.add(t("the supply is above the highest the part takes", "সাপ্লাই পার্টের সর্বোচ্চ সীমার বেশি") to t("a supply of at most ", "সাপ্লাই বড়জোর ") + cn(max) + " V")
            if (a < min) warns.add(t("the supply is below the lowest the part needs", "সাপ্লাই পার্টের সর্বনিম্ন সীমার কম") to t("a supply of at least ", "সাপ্লাই অন্তত ") + cn(min) + " V")
            infos.add(t("Check the signal side too: a 5 V part can give a signal that is too high for a 3.3 V board.", "সিগন্যাল দিকটাও দেখুন: ৫ V পার্টের সিগন্যাল ৩.৩ V বোর্ডের জন্য বেশি হতে পারে।"))
        }
    }
    val recommended = if (id == "sensor") type.rate else cover(ratings, need)
    val rating = when {
        stored > 0.0 -> stored
        id == "prot" || id == "time" -> recommended
        type.rate > 0.0 -> type.rate
        else -> recommended
    }
    val glow = if (rating > 0.0 && id != "sensor") (load / rating).coerceIn(0.0, 1.0).toFloat() else 0.5f
    return CCalc(stats, warns, infos, glow, rating, recommended, ratings, ratingUnit(id))
}

/** v0.1.247: how much of its rating a part is loaded with, for the graph at the end of the page. */
internal class CompGauge(val fraction: Float, val rating: Double, val unit: String, val needed: Boolean)

internal fun compGauge(id: String, v: List<Double>, state: CompState): CompGauge? {
    val types = COMP_TYPES[id] ?: return null
    val type = types[(state.type[id] ?: 0).coerceIn(0, types.size - 1)]
    val calc = compCalc(id, v, type, state.rating[id] ?: 0.0)
    return CompGauge(calc.glow, calc.rating, calc.unit, type.flag != 2 && id != "sensor" && calc.rating > 0.0)
}

/**
 * v0.1.246: live page of a part of the Electronics list: a circuit with the part drawn, an On / Off switch, the kind and
 * rating as drop-downs, readouts and warnings. [id] names the page; [v] are the typed numbers; [setBox] fills a box of the
 * tool when a kind brings a typical value (drop of a diode, gain, Rds(on), load capacitance).
 */
@Composable
internal fun CompPanel(id: String, v: List<Double>, state: CompState, setBox: (Int, String) -> Unit) {
    var on by remember { mutableStateOf(false) }
    var dots by remember { mutableStateOf(0f) }
    var pick by remember { mutableStateOf(0) }
    val types = COMP_TYPES[id] ?: return
    val typeIndex = (state.type[id] ?: 0).coerceIn(0, types.size - 1)
    val type = types[typeIndex]
    val calc = compCalc(id, v, type, state.rating[id] ?: 0.0)
    val isTime = id == "time"
    LaunchedEffect(on) {
        if (on) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    if (last != 0L) {
                        dots = (dots + (now - last) / 1_000_000_000f * 0.4f) % 1f
                    }
                    last = now
                }
            }
        }
    }
    val amber = GColors.Amber
    val wire = GColors.TextSecondary
    val partColor = Color(type.col)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PowerSwitch(on) { on = !on }
            Box(Modifier.weight(1f))
            CapLabel(t("TYPE", "ধরন"))
            DropChip(type.en, Modifier.weight(2f, fill = false)) { pick = 1 }
            if (!isTime) {
                CapLabel(ratingName(id))
                DropChip(cn(calc.rating) + calc.unit) { pick = 2 }
            }
        }
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                val w = size.width
                val h = size.height
                val st = h * 0.025f
                val left = w * 0.1f
                val right = w * 0.9f
                val top = h * 0.3f
                val bottom = h * 0.82f
                val midY = (top + bottom) / 2f
                if (isTime) {
                    // Crystal at the top with a capacitor from each side to the ground rail
                    val xa = w * 0.3f
                    val xb = w * 0.7f
                    drawLine(wire, Offset(left, top), Offset(xa, top), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(xb, top), Offset(right, top), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(left, bottom), Offset(right, bottom), strokeWidth = st, cap = StrokeCap.Round)
                    for (x in listOf(xa, xb)) {
                        drawLine(wire, Offset(x, top), Offset(x, midY - h * 0.04f), strokeWidth = st, cap = StrokeCap.Round)
                        drawLine(amber, Offset(x - w * 0.04f, midY - h * 0.04f), Offset(x + w * 0.04f, midY - h * 0.04f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                        drawLine(amber, Offset(x - w * 0.04f, midY + h * 0.04f), Offset(x + w * 0.04f, midY + h * 0.04f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                        drawLine(wire, Offset(x, midY + h * 0.04f), Offset(x, bottom), strokeWidth = st, cap = StrokeCap.Round)
                    }
                    if (on) {
                        // A pulse that runs back and forth through the crystal
                        val px = xa + (xb - xa) * (0.5f + 0.5f * Math.sin(dots * 2.0 * Math.PI).toFloat())
                        drawCircle(amber, h * 0.03f, Offset(px, top))
                    }
                } else {
                    // Battery on the left, the part on the top wire, a plain zigzag load on the right
                    drawLine(wire, Offset(left, top), Offset(right, top), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(left, bottom), Offset(right, bottom), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(left, top), Offset(left, midY - h * 0.1f), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(left, midY + h * 0.1f), Offset(left, bottom), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(amber, Offset(left - w * 0.03f, midY - h * 0.1f), Offset(left + w * 0.03f, midY - h * 0.1f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                    drawLine(amber, Offset(left - w * 0.018f, midY - h * 0.03f), Offset(left + w * 0.018f, midY - h * 0.03f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                    drawLine(amber, Offset(left - w * 0.03f, midY + h * 0.03f), Offset(left + w * 0.03f, midY + h * 0.03f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                    drawLine(amber, Offset(left - w * 0.018f, midY + h * 0.1f), Offset(left + w * 0.018f, midY + h * 0.1f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                    drawLine(wire, Offset(right, top), Offset(right, midY - h * 0.14f), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(wire, Offset(right, midY + h * 0.14f), Offset(right, bottom), strokeWidth = st, cap = StrokeCap.Round)
                    val zig = Path()
                    zig.moveTo(right, midY - h * 0.14f)
                    for (i in 0 until 6) {
                        val py = midY - h * 0.14f + h * 0.28f * (i + 0.5f) / 6f
                        zig.lineTo(right + (if (i % 2 == 0) -1f else 1f) * h * 0.04f, py)
                    }
                    zig.lineTo(right, midY + h * 0.14f)
                    drawPath(zig, Color(0xFFD9BC8F), style = Stroke(width = st * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    if (on) {
                        val loop = (right - left) * 2f + (bottom - top) * 2f
                        val glow = 0.3f + 0.7f * calc.glow
                        for (i in 0 until 16) {
                            var d = (i / 16f + dots) % 1f * loop
                            val pos: Offset
                            if (d < right - left) pos = Offset(left + d, top)
                            else { d -= right - left; if (d < bottom - top) pos = Offset(right, top + d)
                                else { d -= bottom - top; if (d < right - left) pos = Offset(right - d, bottom) else { d -= right - left; pos = Offset(left, bottom - d) } } }
                            drawCircle(amber.copy(alpha = glow), radius = h * 0.016f + h * 0.012f * glow, center = pos)
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(width = 110.dp, height = 66.dp)) {
                CompDrawing(Modifier.fillMaxWidth().height(66.dp), id, type.look, partColor)
            }
        }
        if (!on) CompInfo(t("It is off. Switch it on to watch the current flow.", "অফ আছে। চালু করলে কারেন্ট চলা দেখা যাবে।"))
        if (calc.stats.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                calc.stats.forEach { s -> StatBox(s.name, s.value, s.note, s.good, Modifier.weight(1f)) }
            }
        }
        calc.warns.forEach { WarnLine(it.first, it.second) }
        calc.infos.forEach { CompInfo(it) }
        CompInfo(t(type.noteEn, type.noteBn))
    }
    if (pick == 1) {
        PickDialog(
            partName(id), null, types.size, typeIndex,
            { i ->
                state.type[id] = i
                state.rating[id] = 0.0
                val p = types[i].preset
                val target = when (id) { "diode", "bjt", "fet" -> 2; "time" -> 0; else -> -1 }
                if (target >= 0 && !p.isNaN()) setBox(target, cn(p))
                pick = 0
            }, { pick = 0 },
            header = { i -> if (i == 0 || types[i].cat != types[i - 1].cat) compCatName(types[i].cat) else null },
        ) { i ->
            val item = types[i]
            CompDrawing(Modifier.size(width = 46.dp, height = 30.dp), id, item.look, Color(item.col))
            PickText(item.en, t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        PickDialog(
            t("Rating", "রেটিং"), null, calc.ratings.size, calc.ratings.indexOf(calc.rating).coerceAtLeast(0),
            { state.rating[id] = calc.ratings[it]; pick = 0 }, { pick = 0 },
        ) { i ->
            PickText(cn(calc.ratings[i]) + calc.unit, if (calc.ratings[i] == calc.recommended) t("suits these numbers", "এই সংখ্যায় উপযুক্ত") else "")
        }
    }
}

@Composable
private fun CompInfo(text: String) {
    BasicText(text, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
}
