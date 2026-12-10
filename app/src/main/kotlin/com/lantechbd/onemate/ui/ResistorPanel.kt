package com.lantechbd.onemate.ui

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** One kind of resistor: its names, a short note, the body colour and its look (0 leaded, 1 cement block, 2 SMD chip). */
internal class ResType(val en: String, val bn: String, val noteEn: String, val noteBn: String, val body: Long, val look: Int)

internal val RES_TYPES = listOf(
    ResType("Carbon film", "কার্বন ফিল্ম", "General use · ±5%", "সাধারণ কাজ · ±5%", 0xFFD9BC8F, 0),
    ResType("Metal film", "মেটাল ফিল্ম", "Precise · ±1%", "নিখুঁত · ±1%", 0xFF5E9BD6, 0),
    ResType("Metal oxide", "মেটাল অক্সাইড", "Heat resistant · 1–5 W", "তাপ সহনশীল · 1–5 W", 0xFF9AA0A8, 0),
    ResType("Carbon composition", "কার্বন কম্পোজিশন", "Old style, takes surges", "পুরোনো ধরন, সার্জ সহ্য করে", 0xFF8A5A3C, 0),
    ResType("Wirewound", "ওয়্যারউন্ড", "High power", "বেশি ক্ষমতা", 0xFF3E7C4F, 0),
    ResType("Fusible", "ফিউজিবল", "Opens like a fuse on overload", "বেশি লোডে ফিউজের মতো কাটে", 0xFFC9C3B6, 0),
    ResType("Cement", "সিমেন্ট", "Power, ceramic case", "পাওয়ার, সিরামিক খোল", 0xFFE9E6DC, 1),
    ResType("SMD chip", "এসএমডি চিপ", "Surface mount on a PCB", "পিসিবির গায়ে বসে", 0xFF101010, 2),
)

/** Power ratings in watts of leaded resistors and of SMD chips (with their case sizes). */
private val LEAD_WATTS = listOf(0.125, 0.25, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 25.0, 50.0, 100.0)
private val SMD_WATTS = listOf(0.0625, 0.1, 0.125, 0.25, 0.5, 0.75, 1.0)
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
private fun CapLabel(text: String) {
    BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
}

/** A small dark chip with a text and a down arrow; a tap opens a list. */
@Composable
private fun DropChip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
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

/** Drawing of one resistor: a leaded body with its bands, a cement block or an SMD chip. */
@Composable
private fun ResistorDrawing(modifier: Modifier, type: ResType, bands: List<ResistorMath.Band>?, count: Int) {
    val lead = GColors.TextSecondary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = Color(type.body)
        if (type.look != 2) drawLine(lead, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
        if (type.look == 0) {
            val left = w * 0.18f
            val right = w * 0.82f
            val cap = w * 0.15f
            drawRoundRect(body, Offset(left + cap * 0.5f, h * 0.14f), Size(right - left - cap, h * 0.72f), CornerRadius(h * 0.2f))
            drawRoundRect(body, Offset(left, 0f), Size(cap, h), CornerRadius(h * 0.32f))
            drawRoundRect(body, Offset(right - cap, 0f), Size(cap, h), CornerRadius(h * 0.32f))
            if (bands != null) {
                val bandWidth = w * 0.034f
                // Bands before the tolerance band (figures and multiplier)
                val leading = bands.size - (if (count >= 4) 1 else 0) - (if (count == 6) 1 else 0)
                bands.forEachIndexed { i, band ->
                    val sixthInBody = count == 6 && i == leading
                    val inCap = i == 0 || (i >= leading && !sixthInBody)
                    val x = when {
                        i == 0 -> left + cap * 0.5f
                        i < leading -> left + cap + w * 0.05f + (i - 1) * w * 0.075f
                        sixthInBody -> right - cap - w * 0.05f
                        else -> right - cap * 0.5f
                    }
                    drawRect(band.color, Offset(x - bandWidth / 2f, if (inCap) 0f else h * 0.14f), Size(bandWidth, if (inCap) h else h * 0.72f))
                }
            }
            // A soft light line along the top of the body
            drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(left + cap * 0.6f, h * 0.2f), Size(right - left - cap * 1.2f, h * 0.08f), CornerRadius(h * 0.04f))
        } else if (type.look == 1) {
            drawRoundRect(body, Offset(w * 0.2f, h * 0.08f), Size(w * 0.6f, h * 0.84f), CornerRadius(h * 0.06f))
        } else {
            val left = w * 0.27f
            val chip = w * 0.46f
            drawRoundRect(body, Offset(left, h * 0.06f), Size(chip, h * 0.88f), CornerRadius(h * 0.08f))
            drawRoundRect(Color(0xFFC9CDD3), Offset(left, h * 0.06f), Size(chip * 0.18f, h * 0.88f), CornerRadius(h * 0.08f))
            drawRoundRect(Color(0xFFC9CDD3), Offset(left + chip * 0.82f, h * 0.06f), Size(chip * 0.18f, h * 0.88f), CornerRadius(h * 0.08f))
            drawRoundRect(Color(0xFF555555), Offset(left, h * 0.06f), Size(chip, h * 0.88f), CornerRadius(h * 0.08f), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/** A list to pick one row from, in its own window. [row] draws the inside of row i. */
@Composable
private fun PickDialog(title: String, note: String?, count: Int, selected: Int, onPick: (Int) -> Unit, onClose: () -> Unit, row: @Composable (Int) -> Unit) {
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
                    val on = i == selected
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(if (on) GColors.Amber.copy(alpha = 0.14f) else Color.Transparent)
                            .then(if (on) Modifier.border(1.5.dp, GColors.Amber, shape) else Modifier)
                            .clickable { onPick(i) }.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) { row(i) }
                }
            }
        }
    }
}

@Composable
private fun PickText(title: String, note: String, dim: Boolean = false, warn: Boolean = false) {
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

/**
 * The resistor part of the Ohm page (v0.1.222): a drawing of the resistor with its colour bands (or printed code),
 * what each band means, and the choices of type, power rating, number of bands and tolerance.
 * [ohms] is the calculated resistance and [watts] the power it has to carry.
 */
@Composable
internal fun ResistorPanel(state: ResistorState, ohms: Double, watts: Double) {
    val typeIndex = state.type.coerceIn(0, RES_TYPES.size - 1)
    val type = RES_TYPES[typeIndex]
    val leaded = type.look == 0
    val smd = type.look == 2
    val threeBands = leaded && state.bands == 3
    val tol = if (threeBands) 20.0 else state.tol
    val figures = if (leaded) (if (state.bands >= 5) 3 else 2) else (if (tol <= 2.0) 3 else 2)
    val standard = ResistorMath.nearest(ohms, tol, figures)
    val wattList = if (smd) SMD_WATTS else LEAD_WATTS
    val recommended = wattList.firstOrNull { it >= watts * 1.5 } ?: wattList.last()
    val watt = if (state.watt > 0.0 && wattList.contains(state.watt)) state.watt else recommended
    // 0 nothing open, 1 type list, 2 power list, 3 tolerance list
    var pick by remember { mutableStateOf(0) }
    val sampleBands = remember(UiSettings.shownBangla) { ResistorMath.bands(240.0, 4, 5.0) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!standard.isNaN()) {
            val bands = if (leaded) ResistorMath.bands(standard, state.bands, tol) else null
            val code = when (type.look) {
                2 -> ResistorMath.smdCode(standard, figures)
                1 -> wattText(watt).replace(" ", "") + " " + Electronics.ohmText(standard).replace(" ", "") + ResistorMath.toleranceLetter(tol)
                else -> null
            }
            Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) {
                ResistorDrawing(Modifier.fillMaxWidth(0.78f).fillMaxHeight(), type, bands, state.bands)
                if (code != null) {
                    BasicText(code, maxLines = 1, style = TextStyle(color = if (smd) Color.White else Color(0xFF222222), fontSize = if (smd) 22.sp else 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = if (smd) 2.sp else 0.sp, fontFamily = InterFamily))
                }
            }
            if (bands != null) {
                // What each band stands for, left to right
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    bands.forEach { band ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(GColors.Background).padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(Modifier.size(width = 22.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(band.color))
                            BasicText(band.value, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = if (bands.size >= 5) 11.sp else 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            BasicText(band.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily))
                        }
                    }
                }
            } else if (leaded || (smd && code == null)) {
                BasicText(t("This value is outside what the code can show", "এই মান কোডে দেখানো যায় না"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
        }
        // Type and power rating
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CapLabel(t("TYPE", "ধরন"))
            DropChip(t(type.en, type.bn), Modifier.weight(1f, fill = false)) { pick = 1 }
            Spacer(Modifier.width(2.dp))
            CapLabel(if (smd) t("SIZE", "সাইজ") else t("WATT", "ওয়াট"))
            DropChip(if (smd) SMD_SIZES[SMD_WATTS.indexOf(watt).coerceAtLeast(0)] + " · " + wattText(watt) else wattText(watt)) { pick = 2 }
        }
        // Number of bands and tolerance
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (leaded) {
                CapLabel(t("BANDS", "ব্যান্ড"))
                SmallSeg(listOf("3", "4", "5", "6"), state.bands - 3) { state.bands = it + 3 }
            }
            Spacer(Modifier.weight(1f))
            CapLabel(t("TOLERANCE", "টলারেন্স"))
            DropChip("±" + ResistorMath.percentText(tol) + "%", enabled = !threeBands) { pick = 3 }
        }
        if (!standard.isNaN()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RowStat(t("Standard value", "বাজারের মান") + " (" + ResistorMath.seriesName(tol, figures) + ")", Electronics.ohmText(standard), Modifier.weight(1f))
                RowStat(t("Range", "সীমা"), Electronics.ohmText(standard * (1.0 - tol / 100.0)) + " – " + Electronics.ohmText(standard * (1.0 + tol / 100.0)), Modifier.weight(1.4f))
            }
        }
        if (watt < watts) {
            BasicText(
                t("This rating is too small for the power here; it will overheat", "এই ওয়াট এখানকার ক্ষমতার জন্য ছোট; গরম হয়ে যাবে"),
                style = TextStyle(color = Color(0xFFE5645A), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
        }
    }

    if (pick == 1) {
        PickDialog(t("Resistor type", "রেজিস্টারের ধরন"), null, RES_TYPES.size, typeIndex, { state.type = it; pick = 0 }, { pick = 0 }) { i ->
            val item = RES_TYPES[i]
            ResistorDrawing(Modifier.size(width = 46.dp, height = 20.dp), item, if (item.look == 0) sampleBands else null, 4)
            PickText(t(item.en, item.bn), t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        val need = try { ToolFmt.row("", watts, 3).text } catch (e: ArithmeticException) { "?" }
        PickDialog(
            t("Power rating (watt)", "পাওয়ার রেটিং (ওয়াট)"),
            t("This circuit needs ", "এই সার্কিটে লাগে ") + need + " W. " + t("Pick ", "বাছুন ") + wattText(recommended) + t(" or more so it does not overheat.", " বা তার বেশি, যাতে গরম না হয়।"),
            wattList.size, wattList.indexOf(watt), { state.watt = wattList[it]; pick = 0 }, { pick = 0 },
        ) { i ->
            val w = wattList[i]
            val small = w < watts
            // The drawing grows with the rating
            Box(Modifier.size(width = 50.dp, height = 22.dp), contentAlignment = Alignment.Center) {
                ResistorDrawing(Modifier.size(width = (22 + i * 3).coerceAtMost(50).dp, height = (8 + i * 1.4f).coerceAtMost(22f).dp), type, if (leaded) sampleBands else null, 4)
            }
            PickText(
                if (smd) SMD_SIZES[i] + " · " + wattText(w) else wattText(w),
                if (small) t("too small", "ছোট") else if (w == recommended) t("recommended", "প্রস্তাবিত") else "",
                dim = small, warn = small,
            )
        }
    }
    if (pick == 3) {
        PickDialog(t("Tolerance", "টলারেন্স"), null, TOLERANCES.size, TOLERANCES.indexOf(state.tol), { state.tol = TOLERANCES[it]; pick = 0 }, { pick = 0 }) { i ->
            val value = TOLERANCES[i]
            PickText("±" + ResistorMath.percentText(value) + "%", ResistorMath.seriesName(value, figures))
        }
    }
}
