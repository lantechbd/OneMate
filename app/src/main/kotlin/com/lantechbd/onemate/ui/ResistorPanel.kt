package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.SafeChoice
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Electronics
import com.lantechbd.onemate.engine.ToolFmt

/** The choices made on the resistor part of the Ohm page; kept while the page is open. */
internal class ResistorState {
    /** Number of colour bands, 3 to 6. */
    var bands by mutableStateOf(4)
    /** Tolerance in percent: 1, 2, 5 or 10 (a 3-band resistor is always 20). */
    var tol by mutableStateOf(5.0)
    /** Unit of the main answer: 0 automatic, 1 Ω, 2 kΩ, 3 MΩ. */
    var unit by mutableStateOf(0)
    /** Index in [RES_TYPES]. */
    var type by mutableStateOf(0)
    /** Chosen power rating in watts; 0 means "pick the recommended one". */
    var watt by mutableStateOf(0.0)
}

/**
 * One kind of resistor: its names, a short note, the body colour, its look and its group.
 * Looks: 0 leaded with bands, 1 cement block, 2 SMD chip, 3 MELF, 4 case with pins, 5 metal strip (shunt), 6 potentiometer,
 * 7 trimmer, 8 rheostat, 9 disc on two legs, 10 light-dependent disc. Groups: 0 fixed, 1 variable, 2 special.
 */
internal class ResType(
    val en: String, val bn: String, val noteEn: String, val noteBn: String, val body: Long, val look: Int,
    val group: Int = 0, val pins: Int = 2, val infoEn: String = "", val infoBn: String = "",
) {
    /** Place in the type list: 0 popular, 1 fixed leaded, 2 power, 3 SMD, 4 network and precision, 5 variable, 6 special (set by [RES_TYPES]). */
    var cat: Int = 6
}

private val RES_TYPES_BASE = listOf(
    ResType("Carbon film", "কার্বন ফিল্ম", "General use · ±5%", "সাধারণ কাজ · ±5%", 0xFFD9BC8F, 0),
    ResType("Metal film", "মেটাল ফিল্ম", "Precise · ±1%", "নিখুঁত · ±1%", 0xFF5E9BD6, 0),
    ResType("Metal oxide", "মেটাল অক্সাইড", "Heat resistant · 1–5 W", "তাপ সহনশীল · 1–5 W", 0xFF9AA0A8, 0),
    ResType("Carbon composition", "কার্বন কম্পোজিশন", "Old style, takes surges", "পুরোনো ধরন, সার্জ সহ্য করে", 0xFF8A5A3C, 0),
    ResType("Wirewound", "ওয়্যারউন্ড", "High power", "বেশি ক্ষমতা", 0xFF3E7C4F, 0),
    ResType("Fusible", "ফিউজিবল", "Opens like a fuse on overload", "বেশি লোডে ফিউজের মতো কাটে", 0xFFC9C3B6, 0),
    ResType("Cement", "সিমেন্ট", "Power, ceramic case", "পাওয়ার, সিরামিক খোল", 0xFFE9E6DC, 1),
    ResType("SMD chip", "এসএমডি চিপ", "Surface mount on a PCB", "পিসিবির গায়ে বসে", 0xFF101010, 2),
    ResType("MELF", "মেলফ", "Round SMD with colour bands", "গোল এসএমডি, রঙের ব্যান্ডসহ", 0xFF8EC5E8, 3),
    ResType("Metal foil", "মেটাল ফয়েল", "Very precise and stable", "খুব নিখুঁত ও স্থির", 0xFF1F3A5F, 4),
    ResType("Resistor network", "রেজিস্টর নেটওয়ার্ক", "Several resistors in one case", "এক খোলে কয়েকটা রেজিস্টর", 0xFF2B2B2B, 4, pins = 6),
    ResType("Current sense (shunt)", "কারেন্ট সেন্স (শান্ট)", "Very low ohms, measures current", "খুব কম ওম, কারেন্ট মাপে", 0xFFB9BDC4, 5),
    ResType("Potentiometer", "পটেনশিওমিটার", "Adjust by knob", "নব ঘুরিয়ে বদলানো যায়", 0xFF5B6570, 6, group = 1),
    ResType("Trimmer", "ট্রিমার", "Adjust by screwdriver", "স্ক্রু-ড্রাইভারে বদলানো যায়", 0xFF2D6CDF, 7, group = 1),
    ResType("Rheostat", "রিওস্ট্যাট", "High-power adjustable", "বেশি ক্ষমতার, বদলানো যায়", 0xFF3E7C4F, 8, group = 1),
    ResType(
        "Thermistor (NTC)", "থার্মিস্টর (NTC)", "Resistance falls with heat", "গরমে রোধ কমে", 0xFFE07A2C, 9, group = 2,
        infoEn = "Its resistance falls as it warms up, so the value here is one working point only. Pick the part by its resistance at 25 °C.",
        infoBn = "গরম হলে এর রোধ কমে, তাই এখানকার মান শুধু একটা অবস্থার। ২৫ °C-এর রোধ দেখে পার্ট বাছুন।",
    ),
    ResType(
        "Thermistor (PTC)", "থার্মিস্টর (PTC)", "Resistance rises with heat", "গরমে রোধ বাড়ে", 0xFFD9B23A, 9, group = 2,
        infoEn = "Its resistance rises as it warms up, so the value here is one working point only. Pick the part by its resistance at 25 °C.",
        infoBn = "গরম হলে এর রোধ বাড়ে, তাই এখানকার মান শুধু একটা অবস্থার। ২৫ °C-এর রোধ দেখে পার্ট বাছুন।",
    ),
    ResType(
        "LDR", "এলডিআর", "Changes with light", "আলোতে রোধ বদলায়", 0xFFC9463D, 10, group = 2,
        infoEn = "Its resistance falls in light and rises in the dark. Pick the part by its light and dark resistance.",
        infoBn = "আলোতে এর রোধ কমে, অন্ধকারে বাড়ে। আলো ও অন্ধকারের রোধ দেখে পার্ট বাছুন।",
    ),
    ResType(
        "Varistor", "ভ্যারিস্টর", "Clamps voltage surges", "ভোল্টেজের ঝাপটা আটকায়", 0xFF2D6CDF, 9, group = 2,
        infoEn = "It stays at a very high resistance until its voltage is reached, then it conducts. Pick it by its clamping voltage, not by ohms.",
        infoBn = "নির্দিষ্ট ভোল্টেজ না আসা পর্যন্ত এর রোধ খুব বেশি থাকে, তারপর কারেন্ট যেতে দেয়। ওম নয়, ক্ল্যাম্পিং ভোল্টেজ দেখে বাছুন।",
    ),
)

/** v0.1.243: the other kinds, so that the list covers the resistor world from A to Z. Looks 11 to 18 are drawn below. */
private val RES_TYPES_EXTRA = listOf(
    ResType("Thin film precision", "থিন ফিল্ম (নিখুঁত)", "Very precise · ±0.1 to 1%", "খুব নিখুঁত · ±০.১ থেকে ১%", 0xFF6AA6C8, 0),
    ResType("Thick film", "থিক ফিল্ম", "Cheap, general use", "সস্তা, সাধারণ কাজ", 0xFFCFA97B, 0),
    ResType("High-voltage glazed", "হাই-ভোল্টেজ গ্লেজড", "Long body, takes high voltage", "লম্বা দেহ, উঁচু ভোল্টেজ সহে", 0xFFB86A4A, 0),
    ResType("Pulse / surge proof", "পালস / সার্জ প্রুফ", "Takes short strong pulses", "ছোট জোরালো ঝাপটা সহে", 0xFF7A8F6A, 0),
    ResType("Aluminium housed", "অ্যালুমিনিয়াম খোল", "25–500 W, bolts on a heatsink", "২৫–৫০০ ওয়াট, হিটসিঙ্কে বসে", 0xFFB9BEC5, 12),
    ResType("Ceramic tube wirewound", "সিরামিক টিউব ওয়্যারউন্ড", "Wire on a ceramic tube", "সিরামিক নলে তার পেঁচানো", 0xFFC98A5A, 13),
    ResType("Braking / grid (steel)", "ব্রেকিং / গ্রিড (স্টিল)", "Motor braking, very high power", "মোটর ব্রেক, অনেক বেশি ক্ষমতা", 0xFF9AA0A8, 14),
    ResType("TO-220 power", "TO-220 পাওয়ার", "Screws on a heatsink like a transistor", "ট্রানজিস্টরের মতো হিটসিঙ্কে লাগে", 0xFF2B2B2B, 15),
    ResType("SMD thin film", "এসএমডি থিন ফিল্ম", "Precise SMD chip", "নিখুঁত এসএমডি চিপ", 0xFF1B2A3A, 2),
    ResType("SMD current sense", "এসএমডি কারেন্ট সেন্স", "Very low ohms on a board", "বোর্ডে খুব কম ওম", 0xFF6B4A2A, 2),
    ResType("Chip array", "চিপ অ্যারে", "Four SMD resistors in one chip", "এক চিপে চারটি এসএমডি রেজিস্টার", 0xFF101010, 16),
    ResType("Kelvin shunt (4-terminal)", "কেলভিন শান্ট (৪-টার্মিনাল)", "Exact current measuring", "নিখুঁত কারেন্ট মাপা", 0xFFB87333, 5),
    ResType("Multi-turn trimmer", "মাল্টি-টার্ন ট্রিমার", "Fine adjusting, many turns", "অনেক পাক, সূক্ষ্ম সেটিং", 0xFFC9A227, 7, group = 1),
    ResType("Slide potentiometer", "স্লাইড পটেনশিওমিটার", "Adjust by a slider", "স্লাইডার টেনে বদলানো", 0xFF5B6570, 17, group = 1),
    ResType("Digital potentiometer (IC)", "ডিজিটাল পটেনশিওমিটার (IC)", "Set by a chip, 8 pins", "চিপ দিয়ে সেট হয়, ৮ পিন", 0xFF222222, 4, group = 1, pins = 8),
    ResType(
        "Strain gauge", "স্ট্রেন গেজ", "Resistance changes when it bends", "বাঁকালে রোধ বদলায়", 0xFFD9A441, 18, group = 2,
        infoEn = "Its resistance changes a little when it is stretched, so it is read in a bridge circuit. Pick the part by its rest resistance (120 Ω or 350 Ω).",
        infoBn = "টানলে এর রোধ সামান্য বদলায়, তাই ব্রিজ সার্কিটে পড়া হয়। বিশ্রামের রোধ (১২০ Ω বা ৩৫০ Ω) দেখে পার্ট বাছুন।",
    ),
    ResType(
        "Zero-ohm jumper", "জিরো-ওম জাম্পার", "A wire in the shape of a resistor", "রেজিস্টারের আকারে একটা তার", 0xFFD9BC8F, 11, group = 2,
        infoEn = "It is only a wire link (under 0.05 Ω), so there is no value to calculate. Its current limit is printed on the part.",
        infoBn = "এটা শুধু তারের সংযোগ (০.০৫ Ω-এর কম), তাই হিসাব করার মান নেই। কারেন্টের সীমা পার্টের গায়ে লেখা থাকে।",
    ),
    ResType(
        "SMD 0 Ω jumper", "এসএমডি ০ Ω জাম্পার", "A link on a board", "বোর্ডের উপর সংযোগ", 0xFF222222, 2, group = 2,
        infoEn = "It is only a link on the board (under 0.05 Ω), so there is no value to calculate.",
        infoBn = "এটা বোর্ডের উপর শুধু সংযোগ (০.০৫ Ω-এর কম), তাই হিসাব করার মান নেই।",
    ),
)

/** The type list: the popular ones first, then fixed, power, SMD, network and precision, variable and special. */
private val RES_ORDER = listOf(
    "Carbon film" to 0, "Metal film" to 0, "SMD chip" to 0, "Metal oxide" to 0, "Wirewound" to 0, "Cement" to 0, "Potentiometer" to 0, "Trimmer" to 0,
    "Carbon composition" to 1, "Fusible" to 1, "Thin film precision" to 1, "Thick film" to 1, "Metal foil" to 1, "High-voltage glazed" to 1, "Pulse / surge proof" to 1,
    "Aluminium housed" to 2, "Ceramic tube wirewound" to 2, "Braking / grid (steel)" to 2, "TO-220 power" to 2,
    "MELF" to 3, "SMD thin film" to 3, "SMD current sense" to 3, "Chip array" to 3,
    "Resistor network" to 4, "Current sense (shunt)" to 4, "Kelvin shunt (4-terminal)" to 4,
    "Rheostat" to 5, "Multi-turn trimmer" to 5, "Slide potentiometer" to 5, "Digital potentiometer (IC)" to 5,
    "Thermistor (NTC)" to 6, "Thermistor (PTC)" to 6, "LDR" to 6, "Varistor" to 6, "Strain gauge" to 6, "Zero-ohm jumper" to 6, "SMD 0 Ω jumper" to 6,
)

internal val RES_TYPES: List<ResType> = run {
    val all = RES_TYPES_BASE + RES_TYPES_EXTRA
    val ordered = RES_ORDER.mapNotNull { (name, cat) -> all.firstOrNull { it.en == name }?.also { it.cat = cat } }
    // A kind missing from the order list still shows, at the end
    ordered + all.filter { a -> ordered.none { it === a } }
}

/** Heading of a group of the type list. */
internal fun resCatName(cat: Int): String = when (cat) {
    0 -> t("POPULAR", "বহুল ব্যবহৃত")
    1 -> t("FIXED · LEADED", "স্থির · তার-পা")
    2 -> t("POWER · HIGH WATT", "পাওয়ার · বেশি ওয়াট")
    3 -> t("SMD", "এসএমডি")
    4 -> t("NETWORK AND PRECISION", "নেটওয়ার্ক ও নিখুঁত")
    5 -> t("VARIABLE", "বদলানো যায়")
    else -> t("SPECIAL", "বিশেষ")
}

/** Power ratings in watts of leaded resistors and of SMD chips (with their case sizes). */
internal val LEAD_WATTS = listOf(0.125, 0.25, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 25.0, 50.0, 100.0)
internal val SMD_WATTS = listOf(0.0625, 0.1, 0.125, 0.25, 0.5, 0.75, 1.0)
private val POWER_WATTS = listOf(5.0, 10.0, 25.0, 50.0, 100.0, 150.0, 250.0, 500.0)

/** The power ratings the type comes in. */
internal fun wattsFor(type: ResType): List<Double> = when (type.look) {
    2 -> SMD_WATTS
    12, 13, 14 -> POWER_WATTS
    else -> LEAD_WATTS
}
private val SMD_SIZES = listOf("0402", "0603", "0805", "1206", "1210", "2010", "2512")
private val TOLERANCES = listOf(1.0, 2.0, 5.0, 10.0)

/** Colour code arithmetic of resistors: standard values, bands and SMD codes. */
internal object ResistorMath {
    private val E6 = doubleArrayOf(1.0, 1.5, 2.2, 3.3, 4.7, 6.8)
    private val E12 = doubleArrayOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
    private val E24 = doubleArrayOf(1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0, 3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1)
    private fun computed(n: Int) = DoubleArray(n) { Math.round(Math.pow(10.0, it.toDouble() / n) * 100.0) / 100.0 }
    private val E48 = computed(48)
    private val E96 = computed(96)

    private val DIGIT = listOf(
        Color(0xFF111111), Color(0xFF7A4A21), Color(0xFFD9342B), Color(0xFFF08A1C), Color(0xFFF2C811),
        Color(0xFF2E9E4F), Color(0xFF2D6CDF), Color(0xFF8E4EC6), Color(0xFF8E9299), Color(0xFFF5F5F5),
    )
    private val GOLD = Color(0xFFC9A227)
    private val SILVER = Color(0xFFB8BCC2)
    private val NAME_EN = listOf("Black", "Brown", "Red", "Orange", "Yellow", "Green", "Blue", "Violet", "Grey", "White")
    private val NAME_BN = listOf("কালো", "বাদামি", "লাল", "কমলা", "হলুদ", "সবুজ", "নীল", "বেগুনি", "ধূসর", "সাদা")
    private fun name(i: Int) = t(NAME_EN[i], NAME_BN[i])
    private fun gold() = t("Gold", "সোনালি")
    private fun silver() = t("Silver", "রুপালি")

    /** One band: its colour, what it stands for and the name of the colour. */
    class Band(val color: Color, val value: String, val name: String)

    /** Name of the E-series that goes with a tolerance and a number of figures. */
    fun seriesName(tolerance: Double, figures: Int): String = when {
        tolerance >= 20.0 -> "E6"
        tolerance >= 10.0 -> "E12"
        tolerance >= 5.0 || figures == 2 -> "E24"
        tolerance >= 2.0 -> "E48"
        else -> "E96"
    }

    private fun series(tolerance: Double, figures: Int): DoubleArray = when (seriesName(tolerance, figures)) {
        "E6" -> E6
        "E12" -> E12
        "E24" -> E24
        "E48" -> E48
        else -> E96
    }

    /** The standard value nearest to [ohms] (by ratio), or NaN when there is none. */
    fun nearest(ohms: Double, tolerance: Double, figures: Int): Double {
        if (ohms.isNaN() || ohms.isInfinite() || ohms <= 0.0) return Double.NaN
        val list = series(tolerance, figures)
        val base = Math.pow(10.0, Math.floor(Math.log10(ohms)))
        val m = ohms / base
        var best = list[0]
        var bestGap = Double.MAX_VALUE
        for (x in list) {
            val gap = Math.abs(Math.log(x / m))
            if (gap < bestGap) { bestGap = gap; best = x }
        }
        if (Math.abs(Math.log(10.0 / m)) < bestGap) best = 10.0
        return best * base
    }

    /** [value] as whole figures and a power of ten: value = figures × 10^exponent. */
    private fun split(value: Double, count: Int): Pair<Int, Int>? {
        if (value.isNaN() || value.isInfinite() || value <= 0.0) return null
        var exp = Math.floor(Math.log10(value)).toInt() - (count - 1)
        var digits = Math.round(value / Math.pow(10.0, exp.toDouble()))
        val top = if (count == 2) 100L else 1000L
        if (digits >= top) { digits /= 10; exp += 1 }
        return digits.toInt() to exp
    }

    private fun multiplierText(exp: Int): String = "×" + when (exp) {
        -2 -> "0.01"; -1 -> "0.1"; 0 -> "1"; 1 -> "10"; 2 -> "100"; 3 -> "1k"; 4 -> "10k"; 5 -> "100k"; 6 -> "1M"; 7 -> "10M"; 8 -> "100M"; else -> "1G"
    }

    /** The bands of a leaded resistor of [value] ohms with [count] bands, or null when the code cannot show it. */
    fun bands(value: Double, count: Int, tolerance: Double): List<Band>? {
        val figures = if (count >= 5) 3 else 2
        val parts = split(value, figures) ?: return null
        val exp = parts.second
        if (exp < -2 || exp > 9) return null
        val out = ArrayList<Band>()
        parts.first.toString().padStart(figures, '0').forEach { c ->
            val d = c - '0'
            out.add(Band(DIGIT[d], d.toString(), name(d)))
        }
        out.add(
            when (exp) {
                -1 -> Band(GOLD, multiplierText(exp), gold())
                -2 -> Band(SILVER, multiplierText(exp), silver())
                else -> Band(DIGIT[exp], multiplierText(exp), name(exp))
            },
        )
        if (count >= 4) {
            val text = "±" + percentText(tolerance) + "%"
            out.add(
                when {
                    tolerance <= 1.0 -> Band(DIGIT[1], text, name(1))
                    tolerance <= 2.0 -> Band(DIGIT[2], text, name(2))
                    tolerance <= 5.0 -> Band(GOLD, text, gold())
                    else -> Band(SILVER, text, silver())
                },
            )
        }
        // Sixth band: the temperature coefficient; brown (100 ppm/K) is the common one
        if (count == 6) out.add(Band(DIGIT[1], "100ppm", name(1)))
        return out
    }

    /** The printed code of an SMD chip: 3 signs for two figures, 4 for three; "R" marks the decimal point. */
    fun smdCode(value: Double, figures: Int): String? {
        val parts = split(value, figures) ?: return null
        val s = parts.first.toString().padStart(figures, '0')
        val exp = parts.second
        if (exp in 0..9) return s + exp.toString()
        val before = figures + exp
        return if (before in 0 until figures) s.substring(0, before) + "R" + s.substring(before) else null
    }

    fun percentText(tolerance: Double): String = if (tolerance == Math.rint(tolerance)) tolerance.toInt().toString() else tolerance.toString()

    /** The letter printed for a tolerance on power resistors. */
    fun toleranceLetter(tolerance: Double): String = when {
        tolerance <= 1.0 -> "F"
        tolerance <= 2.0 -> "G"
        tolerance <= 5.0 -> "J"
        tolerance <= 10.0 -> "K"
        else -> "M"
    }
}

/** A power rating as it is printed: "¼ W", "2 W". */
internal fun wattText(w: Double): String = when (w) {
    0.0625 -> "1/16 W"
    0.1 -> "1/10 W"
    0.125 -> "⅛ W"
    0.25 -> "¼ W"
    0.5 -> "½ W"
    0.75 -> "¾ W"
    else -> (if (w == Math.rint(w)) w.toInt().toString() else w.toString()) + " W"
}

/** The main answer of the Ohm page in the chosen unit: the number and the unit sign. */
internal fun resistorMain(ohms: Double, unit: Int): Pair<String, String> {
    val u = if (unit == 0) (if (ohms >= 1.0e6) 3 else if (ohms >= 1.0e3) 2 else 1) else unit
    val div = when (u) { 3 -> 1.0e6; 2 -> 1.0e3; else -> 1.0 }
    val text = try { ToolFmt.row("", ohms / div, 6).text } catch (e: ArithmeticException) { "?" }
    return text to (when (u) { 3 -> "MΩ"; 2 -> "kΩ"; else -> "Ω" })
}

/** A few small choices side by side in one dark capsule; the chosen one is lighter. */
@Composable
internal fun SmallSeg(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(GColors.Background).padding(2.dp)) {
        options.forEachIndexed { i, option ->
            val on = i == selected
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(if (on) GColors.SurfaceHigh else Color.Transparent)
                    .clickable { onSelect(i) }.padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(option, maxLines = 1, style = TextStyle(color = if (on) GColors.TextPrimary else GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
        }
    }
}

/** The unit choice of the main answer (Auto, Ω, kΩ, MΩ), shown at the end of the RESULT line. */
@Composable
internal fun ResistorUnitSeg(state: ResistorState) {
    SmallSeg(listOf(t("Auto", "অটো"), "Ω", "kΩ", "MΩ"), state.unit) { state.unit = it }
}

@Composable
internal fun CapLabel(text: String) {
    BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
}

/** A small dark chip with a text and a down arrow; a tap opens a list. */
@Composable
internal fun DropChip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(GColors.Background)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        if (enabled) SvgIcon(listOf("M6 9l6 6 6-6"), 11.dp, GColors.TextSecondary, 2.4f)
    }
}

private fun DrawScope.legs(xs: List<Float>, top: Float, color: Color) {
    xs.forEach { x -> drawLine(color, Offset(x, top), Offset(x, size.height), strokeWidth = size.height * 0.06f, cap = StrokeCap.Round) }
}

/** Drawing of one resistor in the look of its type; leaded and MELF bodies carry their colour [bands]. */
@Composable
internal fun ResistorDrawing(modifier: Modifier, type: ResType, bands: List<ResistorMath.Band>?, count: Int) {
    val lead = GColors.TextSecondary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val body = Color(type.body)
        val metal = Color(0xFFC9CDD3)
        if (type.look == 0 || type.look == 1 || type.look == 11 || type.look == 12 || type.look == 13) drawLine(lead, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
        when (type.look) {
            0, 3 -> {
                val melf = type.look == 3
                val left = if (melf) w * 0.2f else w * 0.18f
                val right = if (melf) w * 0.8f else w * 0.82f
                val cap = if (melf) w * 0.06f else w * 0.15f
                val top = if (melf) h * 0.1f else h * 0.14f
                val tall = if (melf) h * 0.8f else h * 0.72f
                if (melf) {
                    drawRoundRect(body, Offset(left, top), Size(right - left, tall), CornerRadius(h * 0.2f))
                    drawRoundRect(metal, Offset(left, top), Size(cap, tall), CornerRadius(h * 0.12f))
                    drawRoundRect(metal, Offset(right - cap, top), Size(cap, tall), CornerRadius(h * 0.12f))
                } else {
                    drawRoundRect(body, Offset(left + cap * 0.5f, top), Size(right - left - cap, tall), CornerRadius(h * 0.2f))
                    drawRoundRect(body, Offset(left, 0f), Size(cap, h), CornerRadius(h * 0.32f))
                    drawRoundRect(body, Offset(right - cap, 0f), Size(cap, h), CornerRadius(h * 0.32f))
                }
                if (bands != null) {
                    val bandWidth = w * 0.034f
                    // Bands before the tolerance band (figures and multiplier)
                    val leading = bands.size - (if (count >= 4) 1 else 0) - (if (count == 6) 1 else 0)
                    bands.forEachIndexed { i, band ->
                        val innerSixth = count == 6 && i == leading
                        val x: Float
                        val inCap: Boolean
                        if (melf) {
                            inCap = false
                            x = when {
                                i < leading -> left + cap + w * 0.07f + i * w * 0.075f
                                innerSixth -> right - cap - w * 0.145f
                                else -> right - cap - w * 0.07f
                            }
                        } else {
                            inCap = i == 0 || (i >= leading && !innerSixth)
                            x = when {
                                i == 0 -> left + cap * 0.5f
                                i < leading -> left + cap + w * 0.05f + (i - 1) * w * 0.075f
                                innerSixth -> right - cap - w * 0.05f
                                else -> right - cap * 0.5f
                            }
                        }
                        drawRect(band.color, Offset(x - bandWidth / 2f, if (inCap) 0f else top), Size(bandWidth, if (inCap) h else tall))
                    }
                }
                // A soft light line along the top of the body
                drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(left + cap * 1.1f, top + h * 0.06f), Size(right - left - cap * 2.2f, h * 0.08f), CornerRadius(h * 0.04f))
            }
            1 -> drawRoundRect(body, Offset(w * 0.2f, h * 0.08f), Size(w * 0.6f, h * 0.84f), CornerRadius(h * 0.06f))
            2 -> {
                val left = w * 0.27f
                val chip = w * 0.46f
                drawRoundRect(body, Offset(left, h * 0.06f), Size(chip, h * 0.88f), CornerRadius(h * 0.08f))
                drawRoundRect(metal, Offset(left, h * 0.06f), Size(chip * 0.18f, h * 0.88f), CornerRadius(h * 0.08f))
                drawRoundRect(metal, Offset(left + chip * 0.82f, h * 0.06f), Size(chip * 0.18f, h * 0.88f), CornerRadius(h * 0.08f))
                drawRoundRect(Color(0xFF555555), Offset(left, h * 0.06f), Size(chip, h * 0.88f), CornerRadius(h * 0.08f), style = Stroke(width = 1.dp.toPx()))
            }
            4 -> {
                // A flat case standing on its pins
                val left = if (type.pins > 2) w * 0.2f else w * 0.3f
                val wide = w - left * 2f
                val pins = type.pins.coerceAtLeast(2)
                legs(List(pins) { left + wide * (0.14f + 0.72f * it / (pins - 1)) }, h * 0.6f, lead)
                drawRoundRect(body, Offset(left, 0f), Size(wide, h * 0.72f), CornerRadius(h * 0.06f))
            }
            5 -> {
                // A bare metal strip between two solder pads
                drawRoundRect(Color(0xFFB87333), Offset(w * 0.2f, h * 0.14f), Size(w * 0.1f, h * 0.72f), CornerRadius(h * 0.06f))
                drawRoundRect(Color(0xFFB87333), Offset(w * 0.7f, h * 0.14f), Size(w * 0.1f, h * 0.72f), CornerRadius(h * 0.06f))
                drawRoundRect(body, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), CornerRadius(h * 0.05f))
            }
            6 -> {
                val r = h * 0.4f
                legs(listOf(cx - r * 0.6f, cx, cx + r * 0.6f), h * 0.7f, lead)
                drawCircle(body, r, Offset(cx, r))
                drawCircle(metal, r * 0.42f, Offset(cx, r))
                drawLine(Color(0xFF333333), Offset(cx, r), Offset(cx + r * 0.3f, r - r * 0.3f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
            }
            7 -> {
                val side = h * 0.78f
                legs(listOf(cx - side * 0.3f, cx + side * 0.3f), h * 0.7f, lead)
                drawRoundRect(body, Offset(cx - side / 2f, 0f), Size(side, side), CornerRadius(h * 0.1f))
                drawCircle(Color(0xFFF2F2EE), side * 0.3f, Offset(cx, side / 2f))
                drawLine(Color(0xFF555555), Offset(cx - side * 0.2f, side / 2f), Offset(cx + side * 0.2f, side / 2f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
                drawLine(Color(0xFF555555), Offset(cx, side * 0.3f), Offset(cx, side * 0.7f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
            }
            8 -> {
                // A wound tube with a slider on a rail above it
                val left = w * 0.2f
                val wide = w * 0.6f
                drawLine(lead, Offset(left, h * 0.12f), Offset(left + wide, h * 0.12f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawRoundRect(body, Offset(left, h * 0.38f), Size(wide, h * 0.56f), CornerRadius(h * 0.2f))
                for (i in 1..7) {
                    val x = left + wide * i / 8f
                    drawLine(Color.Black.copy(alpha = 0.25f), Offset(x, h * 0.4f), Offset(x, h * 0.92f), strokeWidth = h * 0.03f)
                }
                drawRoundRect(metal, Offset(left + wide * 0.58f, h * 0.02f), Size(wide * 0.07f, h * 0.42f), CornerRadius(h * 0.04f))
            }
            11 -> {
                // A short body with one black bar: the zero-ohm link
                drawRoundRect(body, Offset(w * 0.34f, h * 0.2f), Size(w * 0.32f, h * 0.6f), CornerRadius(h * 0.2f))
                drawRect(Color(0xFF111111), Offset(cx - w * 0.015f, h * 0.2f), Size(w * 0.03f, h * 0.6f))
            }
            12 -> {
                // An aluminium bar with cooling fins and a mounting plate under it
                drawRoundRect(body, Offset(w * 0.14f, h * 0.06f), Size(w * 0.72f, h * 0.7f), CornerRadius(h * 0.06f))
                for (i in 0 until 9) {
                    val x = w * 0.19f + w * 0.62f * i / 8f
                    drawRoundRect(Color.Black.copy(alpha = 0.22f), Offset(x - w * 0.01f, h * 0.14f), Size(w * 0.02f, h * 0.54f), CornerRadius(h * 0.02f))
                }
                drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(w * 0.1f, h * 0.8f), Size(w * 0.8f, h * 0.16f), CornerRadius(h * 0.04f))
            }
            13 -> {
                // A ceramic tube with wire wound on it and metal end caps
                drawRoundRect(body, Offset(w * 0.18f, h * 0.1f), Size(w * 0.64f, h * 0.8f), CornerRadius(h * 0.2f))
                for (i in 1..9) {
                    val x = w * 0.18f + w * 0.64f * i / 10f
                    drawLine(Color.Black.copy(alpha = 0.28f), Offset(x, h * 0.14f), Offset(x + w * 0.012f, h * 0.86f), strokeWidth = h * 0.045f)
                }
                drawRoundRect(metal, Offset(w * 0.18f, h * 0.06f), Size(w * 0.07f, h * 0.88f), CornerRadius(h * 0.1f))
                drawRoundRect(metal, Offset(w * 0.75f, h * 0.06f), Size(w * 0.07f, h * 0.88f), CornerRadius(h * 0.1f))
            }
            14 -> {
                // A steel grid frame for motor braking
                drawRoundRect(body, Offset(w * 0.16f, h * 0.08f), Size(w * 0.68f, h * 0.84f), CornerRadius(h * 0.05f), style = Stroke(width = h * 0.1f))
                for (i in 1..5) {
                    val x = w * 0.16f + w * 0.68f * i / 6f
                    drawLine(body, Offset(x, h * 0.12f), Offset(x, h * 0.88f), strokeWidth = h * 0.07f)
                }
            }
            15 -> {
                // A TO-220 body with a mounting hole, standing on three legs
                legs(listOf(cx - w * 0.1f, cx, cx + w * 0.1f), h * 0.62f, lead)
                drawRoundRect(body, Offset(w * 0.3f, 0f), Size(w * 0.4f, h * 0.68f), CornerRadius(h * 0.05f))
                drawCircle(Color(0xFF0A0A0A), h * 0.1f, Offset(cx, h * 0.2f))
            }
            16 -> {
                // A small chip with four pads along its bottom edge
                drawRoundRect(body, Offset(w * 0.3f, h * 0.06f), Size(w * 0.4f, h * 0.66f), CornerRadius(h * 0.05f))
                for (i in 0 until 4) {
                    drawRect(metal, Offset(w * 0.32f + w * 0.095f * i, h * 0.66f), Size(w * 0.06f, h * 0.28f))
                }
            }
            17 -> {
                // A flat track with a slider knob
                drawRoundRect(body, Offset(w * 0.12f, h * 0.34f), Size(w * 0.76f, h * 0.32f), CornerRadius(h * 0.08f))
                drawLine(Color.Black.copy(alpha = 0.4f), Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
                drawRoundRect(metal, Offset(w * 0.5f, h * 0.06f), Size(w * 0.1f, h * 0.88f), CornerRadius(h * 0.05f))
            }
            18 -> {
                // A strain gauge: a thin foil with a zigzag grid
                drawRoundRect(body, Offset(w * 0.28f, h * 0.08f), Size(w * 0.44f, h * 0.84f), CornerRadius(h * 0.05f))
                for (i in 0 until 6) {
                    val y = h * 0.2f + h * 0.12f * i
                    drawLine(Color.Black.copy(alpha = 0.45f), Offset(w * 0.34f, y), Offset(w * 0.66f, y), strokeWidth = h * 0.045f, cap = StrokeCap.Round)
                }
            }
            else -> {
                val r = h * 0.4f
                legs(listOf(cx - r * 0.4f, cx + r * 0.4f), h * 0.7f, lead)
                drawCircle(body, r, Offset(cx, r))
                if (type.look == 10) {
                    // The winding track of a light-dependent resistor
                    val ink = Color(0xFFF2E3B0)
                    val a = r * 0.55f
                    val line = h * 0.045f
                    drawLine(ink, Offset(cx - a, r - a * 0.6f), Offset(cx + a, r - a * 0.6f), strokeWidth = line, cap = StrokeCap.Round)
                    drawLine(ink, Offset(cx + a, r - a * 0.6f), Offset(cx + a, r), strokeWidth = line, cap = StrokeCap.Round)
                    drawLine(ink, Offset(cx + a, r), Offset(cx - a, r), strokeWidth = line, cap = StrokeCap.Round)
                    drawLine(ink, Offset(cx - a, r), Offset(cx - a, r + a * 0.6f), strokeWidth = line, cap = StrokeCap.Round)
                    drawLine(ink, Offset(cx - a, r + a * 0.6f), Offset(cx + a, r + a * 0.6f), strokeWidth = line, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** A list to pick one row from, in its own window. [row] draws the inside of row i. */
@Composable
internal fun PickDialog(title: String, note: String?, count: Int, selected: Int, onPick: (Int) -> Unit, onClose: () -> Unit, header: (Int) -> String? = { null }, row: @Composable (Int) -> Unit) {
    MouseDialog(onClose, sidePadding = 12.dp) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).blockTaps().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(title, style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            if (note != null) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GColors.Background).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    BasicText(note, style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until count) {
                    val head = header(i)
                    if (head != null) CapLabel(head)
                    val on = i == selected
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(if (on) accentTint(0.14f) else Color.Transparent)
                            .then(if (on && !WhiteLook.on) Modifier.border(1.5.dp, GColors.Amber, shape) else Modifier)
                            .clickable { onPick(i) }.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) { row(i) }
                }
            }
        }
    }
}

@Composable
internal fun PickText(title: String, note: String, dim: Boolean = false, warn: Boolean = false) {
    Column {
        BasicText(title, style = TextStyle(color = GColors.TextPrimary.copy(alpha = if (dim) 0.45f else 1f), fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
        if (note.isNotEmpty()) {
            BasicText(note, style = TextStyle(color = if (warn) Color(0xFFE5645A) else GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily))
        }
    }
}

@Composable
private fun RowStat(name: String, value: String, modifier: Modifier) {
    Column(modifier) {
        BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontFamily = InterFamily))
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

/** The power ratings as a grid of four columns: the drawing grows with the rating, too-small ratings are dimmed. */
@Composable
internal fun WattDialog(
    type: ResType, sample: List<ResistorMath.Band>?, list: List<Double>, chosen: Double, recommended: Double, watts: Double,
    onPick: (Double) -> Unit, onClose: () -> Unit,
) {
    val smd = type.look == 2
    val need = try { ToolFmt.row("", watts, 3).text } catch (e: ArithmeticException) { "?" }
    MouseDialog(onClose, sidePadding = 12.dp) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).blockTaps().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(t("Power rating (watt)", "পাওয়ার রেটিং (ওয়াট)"), style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GColors.Background).padding(horizontal = 10.dp, vertical = 8.dp)) {
                BasicText(
                    if (UiSettings.shownBangla) "এই সার্কিটে লাগে " + need + " W। গরম না হতে " + wattText(recommended) + " বা তার বেশি নিন।"
                    else "This circuit needs " + need + " W. Pick " + wattText(recommended) + " or more so it does not overheat.",
                    style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontFamily = InterFamily),
                )
            }
            list.chunked(4).forEachIndexed { line, items ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items.forEachIndexed { at, w ->
                        val i = line * 4 + at
                        val small = w < watts
                        val on = w == chosen
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            Modifier.weight(1f).height(70.dp).clip(shape).background(if (on) accentTint(0.14f) else GColors.Background)
                                .then(if (on && !WhiteLook.on) Modifier.border(1.5.dp, GColors.Amber, shape) else Modifier)
                                .clickable { onPick(w) }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                                ResistorDrawing(
                                    Modifier.size(width = (24 + i * 3).coerceAtMost(54).dp, height = (8f + i * 1.4f).coerceAtMost(22f).dp)
                                        .then(if (small) Modifier.alpha(0.4f) else Modifier),
                                    type, sample, 4,
                                )
                            }
                            BasicText(wattText(w), maxLines = 1, style = TextStyle(color = GColors.TextPrimary.copy(alpha = if (small) 0.45f else 1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            BasicText(
                                if (small) t("too small", "ছোট") else if (smd) SMD_SIZES[i.coerceAtMost(SMD_SIZES.size - 1)] else if (w == recommended) t("best", "উপযুক্ত") else "",
                                maxLines = 1, style = TextStyle(color = if (small) Color(0xFFE5645A) else GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily),
                            )
                        }
                    }
                    repeat(4 - items.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The smallest common track value (1, 2 or 5 times a power of ten) that is not below [ohms]. */
private fun trackValue(ohms: Double): Double {
    val base = Math.pow(10.0, Math.floor(Math.log10(ohms)))
    for (m in doubleArrayOf(1.0, 2.0, 5.0)) if (m * base >= ohms * 0.999) return m * base
    return 10.0 * base
}

/**
 * The resistor part of the Ohm page: a drawing of the resistor in the look of its type, its colour bands or printed
 * code with what they mean, and the choices of type, power rating, number of bands and tolerance.
 * [ohms] is the calculated resistance and [watts] the power it has to carry.
 */
@Composable
internal fun ResistorPanel(state: ResistorState, ohms: Double, watts: Double) {
    val typeIndex = state.type.coerceIn(0, RES_TYPES.size - 1)
    val type = RES_TYPES[typeIndex]
    val banded = type.look == 0 || type.look == 3
    val smd = type.look == 2
    val fixed = type.group == 0
    val threeBands = banded && state.bands == 3
    val tol = if (threeBands) 20.0 else state.tol
    val figures = if (banded) (if (state.bands >= 5) 3 else 2) else (if (tol <= 2.0) 3 else 2)
    val standard = if (fixed) ResistorMath.nearest(ohms, tol, figures) else Double.NaN
    val wattList = wattsFor(type)
    val recommended = wattList.firstOrNull { it >= watts * 1.5 } ?: wattList.last()
    val watt = if (state.watt > 0.0 && wattList.contains(state.watt)) state.watt else recommended
    // 0 nothing open, 1 type list, 2 power grid, 3 tolerance list
    var pick by remember { mutableStateOf(0) }
    val sampleBands = remember(UiSettings.shownBangla) { ResistorMath.bands(240.0, 4, 5.0) }

    // v0.1.401 (sample E154-B): the light look has a big drawing, tiles and a power check
    if (WhiteLook.on) ResistorLightBody(state, type, ohms, watts, standard, tol, figures, banded, smd, fixed, threeBands, watt, wattList) { pick = it }
    else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val bands = if (banded && !standard.isNaN()) ResistorMath.bands(standard, state.bands, tol) else null
        // What is printed on the body of the types that carry text instead of bands
        val code = if (standard.isNaN()) null else when (type.look) {
            2 -> ResistorMath.smdCode(standard, figures)
            1 -> wattText(watt).replace(" ", "") + " " + Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
            12, 13, 14 -> wattText(watt).replace(" ", "") + " " + Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
            4, 5, 15, 16 -> Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
            else -> null
        }
        Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
            ResistorDrawing(Modifier.fillMaxWidth(0.78f).fillMaxHeight(), type, bands, state.bands)
            if (code != null) {
                BasicText(
                    code, maxLines = 1, modifier = if (type.look == 4) Modifier.padding(bottom = 10.dp) else Modifier,
                    style = TextStyle(
                        color = if (Color(type.body).luminance() < 0.4f) Color.White else Color(0xFF222222),
                        fontSize = if (smd) 20.sp else 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = if (smd) 2.sp else 0.sp, fontFamily = InterFamily,
                    ),
                )
            }
        }
        if (bands != null) {
            // What each band stands for, left to right
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                bands.forEach { band ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(GColors.Background).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Box(Modifier.size(width = 22.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(band.color))
                        BasicText(band.value, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = if (bands.size >= 5) 11.sp else 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText(band.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily))
                    }
                }
            }
        } else if (fixed && (banded || smd) && code == null) {
            BasicText(t("This value is outside what the code can show", "এই মান কোডে দেখানো যায় না"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        }
        if (type.group == 1) {
            // An adjustable part is set to the value; its track only has to be large enough
            val track = Electronics.ohmText(trackValue(ohms))
            val set = Electronics.ohmText(ohms)
            BasicText(
                if (UiSettings.shownBangla) set + "-এ ঠিক করুন; " + track + " বা তার বেশি মানের পার্ট নিন।" else "Set it to " + set + "; use a " + track + " part or larger.",
                style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
            )
        }
        if (type.group == 2) {
            BasicText(t(type.infoEn, type.infoBn), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        }
        // Type and power rating
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CapLabel(t("TYPE", "ধরন"))
            DropChip(t(type.en, type.bn), Modifier.weight(1f, fill = false)) { pick = 1 }
            if (type.group != 2) {
                Spacer(Modifier.width(2.dp))
                CapLabel(if (smd) t("SIZE", "সাইজ") else t("WATT", "ওয়াট"))
                DropChip(if (smd) SMD_SIZES[SMD_WATTS.indexOf(watt).coerceAtLeast(0)] + " · " + wattText(watt) else wattText(watt)) { pick = 2 }
            }
        }
        // Number of bands and tolerance
        if (fixed) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (banded) {
                    CapLabel(t("BANDS", "ব্যান্ড"))
                    SmallSeg(listOf("3", "4", "5", "6"), state.bands - 3) { state.bands = it + 3 }
                }
                Spacer(Modifier.weight(1f))
                CapLabel(t("TOLERANCE", "টলারেন্স"))
                DropChip("±" + ResistorMath.percentText(tol) + "%", enabled = !threeBands) { pick = 3 }
            }
        }
        if (!standard.isNaN()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RowStat(t("Standard value", "বাজারের মান") + " (" + ResistorMath.seriesName(tol, figures) + ")", Electronics.ohmText(standard), Modifier.weight(1f))
                RowStat(t("Range", "সীমা"), Electronics.ohmText(standard * (1.0 - tol / 100.0)) + " – " + Electronics.ohmText(standard * (1.0 + tol / 100.0)), Modifier.weight(1.4f))
            }
        }
        if (type.group != 2 && watt < watts) {
            BasicText(
                t("This rating is too small for the power here; it will overheat", "এই ওয়াট এখানকার ক্ষমতার জন্য ছোট; গরম হয়ে যাবে"),
                style = TextStyle(color = Color(0xFFE5645A), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
            // v0.1.250: the nearest good rating and the one below which it will overheat, tap to set
            val minW = SafeChoice.atLeast(wattList, watts)
            val goodW = SafeChoice.atLeast(wattList, watts * 2.0)
            if (minW < watts) {
                BasicText(
                    t("No single resistor of this type is big enough. See Split the power in step 7.", "এই ধরনের কোনো একটা রেজিস্টর যথেষ্ট বড় নয়। ধাপ ৭-এ পাওয়ার ভাগ করা দেখুন।"),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                )
            } else {
                BasicText(
                    wattText(goodW) + t(" is good. Below ", " ভালো। ") + wattText(minW) + t(" it will overheat.", " এর নিচে হলে গরম হয়ে যাবে।"),
                    style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(minW, goodW).distinct().forEach { w ->
                        BasicText(
                            wattText(w),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (w == goodW) AccentFill else GColors.SurfaceHigh)
                                .clickable { state.watt = w }.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = TextStyle(color = if (w == goodW) AccentInk else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                        )
                    }
                }
            }
        }
    }

    if (pick == 1) {
        PickDialog(
            t("Resistor type", "রেজিস্টারের ধরন"), null, RES_TYPES.size, typeIndex, { state.type = it; pick = 0 }, { pick = 0 },
            header = { i -> if (i == 0 || RES_TYPES[i].cat != RES_TYPES[i - 1].cat) resCatName(RES_TYPES[i].cat) else null },
        ) { i ->
            val item = RES_TYPES[i]
            ResistorDrawing(Modifier.size(width = 46.dp, height = 20.dp), item, if (item.look == 0 || item.look == 3) sampleBands else null, 4)
            PickText(t(item.en, item.bn), t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        WattDialog(type, if (banded) sampleBands else null, wattList, watt, recommended, watts, { state.watt = it; pick = 0 }, { pick = 0 })
    }
    if (pick == 3) {
        PickDialog(t("Tolerance", "টলারেন্স"), null, TOLERANCES.size, TOLERANCES.indexOf(state.tol), { state.tol = TOLERANCES[it]; pick = 0 }, { pick = 0 }) { i ->
            val value = TOLERANCES[i]
            PickText("±" + ResistorMath.percentText(value) + "%", ResistorMath.seriesName(value, figures))
        }
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.401 (sample E154-B): the light look of the resistor card. The drawing with what each band means under it, two
// tiles (market value, range), two tiles to tap (type, watt), bands and tolerance, and a power check with a bar.
// ---------------------------------------------------------------------------------------------------------------------

private val ResInk = Color(0xFF22252B)
private val ResGrey = Color(0xFF6B7079)
private val ResTile = Color(0xFFF3F5F8)
private val ResCard = Color(0xFFFFFFFE)
private val ResOk = Color(0xFF1E8E3E)
private val ResWarn = Color(0xFFC77700)
private val ResBad = Color(0xFFD93025)

@Composable
private fun ResCardBox(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(ResCard).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun ResTileBox(name: String, value: String, sub: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.whiteSoft(shape).clip(shape).background(ResCard).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(name, maxLines = 1, modifier = Modifier.weight(1f), style = TextStyle(color = ResGrey, fontSize = 11.sp, fontFamily = InterFamily))
            if (onClick != null) SvgIcon(listOf("M6 9l6 6 6-6"), 14.dp, WhiteLook.BlueDeep, 2.2f)
        }
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = if (onClick != null) WhiteLook.BlueDeep else ResInk, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        if (sub.isNotEmpty()) BasicText(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = ResGrey, fontSize = 10.5.sp, fontFamily = InterFamily))
    }
}

/** A row of choices in the light look: a grey track, the chosen one white with blue text. */
@Composable
private fun ResSegLight(options: List<String>, selected: Int, enabled: Boolean = true, onSelect: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(ResTile).padding(3.dp)) {
        options.forEachIndexed { i, option ->
            val on = i == selected
            Box(
                Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                    .background(if (on) ResCard else Color.Transparent)
                    .then(if (enabled) Modifier.clickable { onSelect(i) } else Modifier).padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(option, maxLines = 1, style = TextStyle(color = if (on) WhiteLook.BlueDeep else ResGrey, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
        }
    }
}

@Composable
private fun ResistorLightBody(
    state: ResistorState, type: ResType, ohms: Double, watts: Double, standard: Double, tol: Double, figures: Int,
    banded: Boolean, smd: Boolean, fixed: Boolean, threeBands: Boolean, watt: Double, wattList: List<Double>, onPick: (Int) -> Unit,
) {
    val bands = if (banded && !standard.isNaN()) ResistorMath.bands(standard, state.bands, tol) else null
    val code = if (standard.isNaN()) null else when (type.look) {
        2 -> ResistorMath.smdCode(standard, figures)
        1, 12, 13, 14 -> wattText(watt).replace(" ", "") + " " + Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
        4, 5, 15, 16 -> Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
        else -> null
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // The drawing and what each band means
        ResCardBox {
            // v0.1.407 (owner picture load_resistor.png): a big drawing, the value of each band above it, its role under it
            if (bands != null && !smd) ResBandsDrawing(bands, figures)
            else Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                ResistorDrawing(Modifier.fillMaxWidth(0.86f).fillMaxHeight(), type, bands, state.bands)
                if (code != null) BasicText(
                    code, maxLines = 1, modifier = if (type.look == 4) Modifier.padding(bottom = 10.dp) else Modifier,
                    style = TextStyle(
                        color = if (Color(type.body).luminance() < 0.4f) Color.White else Color(0xFF222222),
                        fontSize = if (smd) 22.sp else 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = if (smd) 2.sp else 0.sp, fontFamily = InterFamily,
                    ),
                )
            }
            if (bands != null && smd) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                bands.forEach { band ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).border(1.dp, Color(0xFFE4E6EA), RoundedCornerShape(7.dp)).background(band.color))
                        BasicText(band.value, maxLines = 1, style = TextStyle(color = ResInk, fontSize = if (bands.size >= 5) 12.sp else 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                        BasicText(band.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = ResGrey, fontSize = 9.5.sp, fontFamily = InterFamily))
                    }
                }
            } else if (fixed && (banded || smd) && code == null) {
                BasicText(t("This value is outside what the code can show", "এই মান কোডে দেখানো যায় না"), style = TextStyle(color = ResGrey, fontSize = 12.sp, fontFamily = InterFamily))
            }
            if (type.group == 1) BasicText(
                if (UiSettings.shownBangla) Electronics.ohmText(ohms) + "-এ ঠিক করুন; " + Electronics.ohmText(trackValue(ohms)) + " বা তার বেশি মানের পার্ট নিন।"
                else "Set it to " + Electronics.ohmText(ohms) + "; use a " + Electronics.ohmText(trackValue(ohms)) + " part or larger.",
                style = TextStyle(color = ResGrey, fontSize = 12.sp, fontFamily = InterFamily),
            )
            if (type.group == 2) BasicText(t(type.infoEn, type.infoBn), style = TextStyle(color = ResGrey, fontSize = 12.sp, fontFamily = InterFamily))
        }
        // Market value and range
        if (!standard.isNaN()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ResTileBox(t("Market value", "বাজারের মান"), Electronics.ohmText(standard), ResistorMath.seriesName(tol, figures) + t(" · nearest to ", " · কাছের মান ") + Electronics.ohmText(ohms), Modifier.weight(1f))
            ResTileBox(
                t("Range", "সীমা"), Electronics.ohmText(standard * (1.0 - tol / 100.0)) + "–" + Electronics.ohmText(standard * (1.0 + tol / 100.0)),
                t("with ±", "±") + ResistorMath.percentText(tol) + "%", Modifier.weight(1f),
            )
        }
        // Type and watt, a tap opens the list
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ResTileBox(t("Type", "ধরন"), t(type.en, type.bn), t("tap to change", "বদলাতে চাপুন"), Modifier.weight(1f)) { onPick(1) }
            if (type.group != 2) ResTileBox(
                if (smd) t("Size", "সাইজ") else t("Watt", "ওয়াট"),
                if (smd) SMD_SIZES[SMD_WATTS.indexOf(watt).coerceAtLeast(0)] + " · " + wattText(watt) else wattText(watt),
                t("tap to change", "বদলাতে চাপুন"), Modifier.weight(1f),
            ) { onPick(2) }
        }
        // Bands and tolerance
        if (fixed) ResCardBox {
            if (banded) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("BANDS", "ব্যান্ড"), modifier = Modifier.weight(1f), style = TextStyle(color = ResGrey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                ResSegLight(listOf("3", "4", "5", "6"), state.bands - 3) { state.bands = it + 3 }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("TOLERANCE", "টলারেন্স"), modifier = Modifier.weight(1f), style = TextStyle(color = ResGrey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                // v0.1.407: the four tolerances in one row, like the bands (a 3-band resistor is always ±20 %)
                if (threeBands) BasicText("±20%", style = TextStyle(color = ResGrey, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                else ResSegLight(TOLERANCES.map { "±" + ResistorMath.percentText(it) }, TOLERANCES.indexOf(tol)) { state.tol = TOLERANCES[it] }
            }
        }
        // Power check: the power of the load against the watt rating
        if (type.group != 2 && watt > 0.0) ResCardBox {
            val f = watts / watt
            val color = if (f > 1.0) ResBad else if (f > 2.0 / 3.0) ResWarn else ResOk
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("POWER CHECK", "পাওয়ার যাচাই"), modifier = Modifier.weight(1f), style = TextStyle(color = ResGrey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                BasicText(
                    "● " + if (f > 1.0) t("overheats", "গরম হবে") else if (f > 2.0 / 3.0) t("warm", "গরম থাকবে") else t("safe", "নিরাপদ"),
                    style = TextStyle(color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(wattText(watts), style = TextStyle(color = ResInk, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                BasicText(
                    t("of a ", "") + wattText(watt) + t(" rating · ", " রেটিংয়ের · ") + Math.round(f * 100.0) + "%",
                    modifier = Modifier.padding(bottom = 3.dp), style = TextStyle(color = ResGrey, fontSize = 12.sp, fontFamily = InterFamily),
                )
            }
            Box(Modifier.fillMaxWidth().height(14.dp)) {
                Box(Modifier.fillMaxWidth().height(8.dp).align(Alignment.Center).clip(RoundedCornerShape(4.dp)).background(Color(0xFFEEF0F3))) {
                    Box(Modifier.fillMaxWidth(f.toFloat().coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
                }
                // The two-thirds mark: below it the resistor stays cool enough
                Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                    val x = size.width * (2f / 3f)
                    drawLine(ResWarn, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                }
            }
            // The rating below which it overheats, and a good one; a tap sets it
            val minW = SafeChoice.atLeast(wattList, watts)
            val goodW = SafeChoice.atLeast(wattList, watts * 2.0)
            if (minW < watts) {
                BasicText(
                    t("No single resistor of this type is big enough. See Split the power in Safe choices.", "এই ধরনের কোনো একটা রেজিস্টর যথেষ্ট বড় নয়। Safe choices-এ Split দেখুন।"),
                    style = TextStyle(color = ResGrey, fontSize = 12.sp, fontFamily = InterFamily),
                )
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(minW, goodW).distinct().forEach { w ->
                    val good = w == goodW
                    BasicText(
                        wattText(w) + " · " + if (good) t("good ✓", "ভালো ✓") else t("min", "সর্বনিম্ন"),
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (good) WhiteLook.EqSoft else ResTile).clickable { state.watt = w }.padding(horizontal = 13.dp, vertical = 7.dp),
                        style = TextStyle(color = if (good) WhiteLook.BlueDeep else ResInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        }
    }
}


/**
 * v0.1.407 (owner picture load_resistor.png): a through-hole resistor drawn big, with the value of each band above it on
 * a thin line and its role under it (digit, multiplier, tolerance). The digit bands and the multiplier sit on the left
 * part of the body, the tolerance (and the temperature band) on the right part.
 */
@Composable
private fun ResBandsDrawing(bands: List<ResistorMath.Band>, figures: Int) {
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val nc = drawContext.canvas.nativeCanvas
        val w = size.width
        val bodyL = w * 0.20f
        val bodyR = w * 0.80f
        val bodyW = bodyR - bodyL
        val bodyH = 44.dp.toPx()
        val top = 46.dp.toPx()
        val cy = top + bodyH / 2f
        // Leads
        drawLine(Color(0xFFA9AEB6), Offset(w * 0.03f, cy), Offset(w * 0.97f, cy), 4.dp.toPx())
        // Body with a soft top-to-bottom shade
        drawRoundRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFF1DDB8), Color(0xFFDCC096), Color(0xFFBFA071)), top, top + bodyH),
            Offset(bodyL, top), androidx.compose.ui.geometry.Size(bodyW, bodyH), androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
        )
        // Where each band sits on the body
        val left = (figures + 1).coerceAtMost(bands.size)
        val right = bands.size - left
        val pos = ArrayList<Float>()
        for (i in 0 until left) pos.add(if (left == 1) 0.13f else 0.13f + 0.40f * i / (left - 1))
        for (i in 0 until right) pos.add(if (right == 1) 0.90f else 0.78f + 0.14f * i / (right - 1))
        val bandW = 12.dp.toPx()
        val ink = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(34, 37, 43); textSize = 15.sp.toPx(); isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER }
        val soft = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(107, 112, 121); textSize = 11.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER }
        bands.forEachIndexed { i, band ->
            val x = bodyL + bodyW * pos[i]
            drawRect(band.color, Offset(x - bandW / 2f, top), androidx.compose.ui.geometry.Size(bandW, bodyH))
            // The value above, on a thin line
            drawLine(Color(0xFFC7CBD1), Offset(x, 22.dp.toPx()), Offset(x, top - 2.dp.toPx()), 1.dp.toPx())
            nc.drawText(band.value, x, 16.dp.toPx(), ink)
            // The role under
            val role = when {
                i < figures -> t("digit", "অঙ্ক")
                else -> band.value
            }
            nc.drawText(role, x, top + bodyH + 24.dp.toPx(), soft)
        }
    }
}
