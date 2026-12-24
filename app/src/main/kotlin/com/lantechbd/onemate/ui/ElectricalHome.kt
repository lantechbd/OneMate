package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.composed
import androidx.compose.ui.zIndex
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlin.math.abs
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Electrical
import java.util.Locale

// v0.1.287: the Electrical page for a house. A live circuit (Ohm's law) that moves with the numbers, the load of the
// house row by row, what follows from it, and tiles that open the electrical calculators the app already has.

private val ElecGreen = Color(0xFF2FBF71)
private val ElecRed = Color(0xFFF0553F)
private val ElecBlue = Color(0xFF2F6FE0)
private val ElecBlueSoft = Color(0xFF8FB4F0)

/** One appliance of the house: what the person typed, kept as text so a half-typed number is not lost. */
/** [kind] (v0.1.347): 0 other, 1 lights, 2 sockets, 3 cooking / laundry, 4 AC / heater, 5 storage water heater, 6 motor (see HouseDemand). */
private data class LoadItem(val name: String, val count: String, val watts: String, val hours: String, val kind: Int = 0)

/** One slab of the bill (v0.1.349): the upper limit in units (empty for the last slab) and the rate of its units. */
private data class SlabRow(val to: String, val rate: String)

/** The rows of the house load, kept on the phone between visits. */
private object ElecHomeStore {
    private const val PREFS = "elec_home"
    private const val KEY = "rows"

    fun defaults(): List<LoadItem> = listOf(
        LoadItem(t("Lights (LED)", "লাইট (LED)"), "8", "12", "6", 1),
        LoadItem(t("Ceiling fans", "সিলিং ফ্যান"), "4", "75", "10"),
        LoadItem(t("Fridge", "ফ্রিজ"), "1", "150", "10"),
        LoadItem(t("TV", "টিভি"), "1", "100", "5"),
        LoadItem(t("Air conditioner", "এসি"), "1", "1500", "6", 4),
        LoadItem(t("Iron", "আয়রন"), "1", "1000", "0.5"),
        LoadItem(t("Water pump", "পানির পাম্প"), "1", "750", "1", 6),
        LoadItem(t("Sockets, other", "সকেট, অন্যান্য"), "1", "400", "3", 2),
    )

    fun load(context: Context): List<LoadItem> {
        val text = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return defaults()
        val rows = text.split('\n').mapNotNull { line ->
            val f = line.split('\t')
            if (f.size == 4) LoadItem(f[0], f[1], f[2], f[3]) else if (f.size == 5) LoadItem(f[0], f[1], f[2], f[3], (f[4].toIntOrNull() ?: 0).coerceIn(0, 6)) else null
        }
        return if (rows.isEmpty()) defaults() else rows
    }

    /** v0.1.349: the slab tariff: whether it is on, and its rows (the last row has no upper limit). */
    /** v0.1.351: the Bangladesh home rates (BERC, June 2026), the starting tariff until the person changes it. */
    fun bdSlabs(): List<SlabRow> = listOf(
        SlabRow("75", "5.26"), SlabRow("200", "8.5"), SlabRow("300", "9.1"), SlabRow("400", "9.62"), SlabRow("600", "15.01"), SlabRow("", "17.35"),
    )

    fun loadTariff(context: Context): Triple<Boolean, List<SlabRow>, Pair<String, String>> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Nothing saved yet: the slab bill is on with the Bangladesh home rates and the lifeline
        if (!sp.contains("slabs")) return Triple(true, bdSlabs(), "50" to "4.63")
        val rows = (sp.getString("slabs", null) ?: "").split('\n').mapNotNull { line ->
            val f = line.split('\t')
            if (f.size == 2) SlabRow(f[0], f[1]) else null
        }
        return Triple(
            sp.getBoolean("slab_on", false),
            if (rows.size >= 2) rows else bdSlabs(),
            (sp.getString("life_to", "") ?: "") to (sp.getString("life_rate", "") ?: ""),
        )
    }

    /** v0.1.352: extra bill lines (demand charge per kW, fixed charge, VAT %); all blank = zero = not added. */
    fun loadExtras(context: Context): List<String> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return listOf("x_demand", "x_fixed", "x_vat").map { sp.getString(it, "") ?: "" }
    }

    fun saveExtras(context: Context, demand: String, fixed: String, vat: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("x_demand", demand).putString("x_fixed", fixed).putString("x_vat", vat).apply()
    }

    fun saveTariff(context: Context, on: Boolean, rows: List<SlabRow>, lifeTo: String, lifeRate: String) {
        val text = rows.joinToString("\n") { r -> listOf(r.to, r.rate).joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("slab_on", on).putString("slabs", text).putString("life_to", lifeTo).putString("life_rate", lifeRate).apply()
    }

    fun save(context: Context, rows: List<LoadItem>) {
        val text = rows.joinToString("\n") { r ->
            listOf(r.name, r.count, r.watts, r.hours, r.kind.toString()).joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, text).apply()
    }
}

/** v0.1.342: volts, amperes, watts and ohms of a load, handed from a card to the sections below it. */
private data class LiveVals(val volts: Double, val amps: Double, val watts: Double, val ohms: Double)

/** A typed number (Bangla digits and a comma are accepted); anything else, and a number below zero, counts as 0. */
private fun elecNum(text: String): Double {
    val ascii = StringBuilder()
    for (c in text.trim()) {
        when {
            c in '\u09E6'..'\u09EF' -> ascii.append('0' + (c - '\u09E6'))
            c == ',' -> ascii.append('.')
            else -> ascii.append(c)
        }
    }
    val d = ascii.toString().toDoubleOrNull() ?: return 0.0
    return if (d.isNaN() || d.isInfinite() || d < 0.0) 0.0 else d
}

/** A number with at most [digits] decimals and no trailing zeros. */
private fun elecFmt(d: Double, digits: Int = 2): String {
    val s = String.format(Locale.US, "%." + digits + "f", d)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

@Composable
private fun ElecCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().lightCard(RoundedCornerShape(18.dp)).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
)

@Composable
private fun ElecCardTitle(title: String, note: String) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    BasicText(title, modifier = Modifier.weight(1f), maxLines = 1, style = label(15, GColors.TextPrimary, FontWeight.Bold))
    BasicText(note, maxLines = 1, style = label(11, GColors.TextSecondary))
}

/** A small box with a word over a number. */
@Composable
private fun RowScope.ElecStat(name: String, value: String, color: Color) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
) {
    BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(17, color, FontWeight.Bold))
}

/** v0.1.340: a stat box that is typed in (the number keypad opens), with its name over it and the colour of the value. */
@Composable
private fun RowScope.ElecStatEdit(name: String, value: String, color: Color, hint: String, onChange: (String) -> Unit) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(1.dp),
) {
    BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    ElecField(value, onChange, Modifier.fillMaxWidth(), hint = hint, color = color)
}

/** A small box to type in; [number] opens the number keyboard. */
@Composable
private fun ElecField(value: String, onChange: (String) -> Unit, modifier: Modifier, number: Boolean = true, hint: String = "", color: Color = GColors.TextPrimary) {
    // v0.1.333: a number box takes its digits from the tools' keypad
    val pad = rememberNumberPad()
    NumberPadHost(pad, number, value, onChange, allowDot = true)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true, readOnly = number,
        textStyle = TextStyle(color = color, fontSize = if (color == GColors.TextPrimary) 12.sp else 16.sp, fontWeight = if (color == GColors.TextPrimary) FontWeight.Normal else FontWeight.Bold, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
        modifier = modifier.numberPadFocus(pad, number).height(32.dp).clip(RoundedCornerShape(8.dp)).background(GColors.SurfaceHigh).padding(horizontal = 7.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(hint, maxLines = 1, style = label(12, GColors.TextSecondary))
                inner()
            }
        },
    )
}

/**
 * v0.1.341: a number box with a small up and down button on its right side. One press steps once; holding runs on.
 * [step] gets the typed value and whether it goes up, and returns the new value.
 */
@Composable
private fun ElecStepField(value: String, onChange: (String) -> Unit, modifier: Modifier, step: (Double, Boolean) -> Double) {
    val current = rememberUpdatedState(value)
    val apply = rememberUpdatedState(onChange)
    val rule = rememberUpdatedState(step)
    val scope = rememberCoroutineScope()
    fun bump(up: Boolean) { apply.value(elecFmt(rule.value(elecNum(current.value), up))) }
    @Composable
    fun Arrow(up: Boolean, mod: Modifier) {
        Box(
            mod.clip(RoundedCornerShape(6.dp)).background(Color(0xFF333333)).pointerInput(up) {
                detectTapGestures(onPress = {
                    bump(up)
                    val job = scope.launch { delay(400); while (true) { bump(up); delay(90) } }
                    tryAwaitRelease()
                    job.cancel()
                })
            },
            contentAlignment = Alignment.Center,
        ) { SvgIcon(listOf(if (up) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 12.dp, GColors.Amber, 2.6f) }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        ElecField(value, onChange, Modifier.weight(1f))
        Column(Modifier.width(18.dp).height(32.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Arrow(true, Modifier.fillMaxWidth().weight(1f))
            Arrow(false, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

/** A bar to drag: the value follows the finger between [min] and [max]. */
@Composable
private fun ElecSlider(value: Float, min: Float, max: Float, color: Color, onChange: (Float) -> Unit) {
    val latest = rememberUpdatedState(onChange)
    Canvas(
        Modifier.fillMaxWidth().height(30.dp).pointerInput(min, max) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pad = 10.dp.toPx()
                val width = (size.width - 2 * pad).coerceAtLeast(1f)
                latest.value(min + (max - min) * ((down.position.x - pad) / width).coerceIn(0f, 1f))
                down.consume()
                do {
                    val event = awaitPointerEvent()
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    latest.value(min + (max - min) * ((c.position.x - pad) / width).coerceIn(0f, 1f))
                    c.consume()
                } while (c.pressed)
            }
        },
    ) {
        val pad = 10.dp.toPx()
        val y = size.height / 2f
        val f = ((value - min) / (max - min)).coerceIn(0f, 1f)
        val x = pad + (size.width - 2 * pad) * f
        drawLine(GColors.SurfaceHigh, Offset(pad, y), Offset(size.width - pad, y), 6.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(pad, y), Offset(x, y), 6.dp.toPx(), StrokeCap.Round)
        drawCircle(Color(0xFFF2F2EE), 9.dp.toPx(), Offset(x, y))
        drawCircle(color, 4.dp.toPx(), Offset(x, y))
    }
}

/**
 * The live circuit: a source, a load and the wire between them. The dots on the wire run faster with more current and
 * the lamp glows with the power, so a change of the voltage or of the resistance is seen at once (I = V / R).
 */
@Composable
private fun LiveCircuitCard(onValues: (LiveVals) -> Unit) {
    var volt by remember { mutableStateOf(220f) }
    var ohmText by remember { mutableStateOf("40") }
    // v0.1.340: which of the three stat boxes (1 volts, 2 amperes, 3 watts) is being typed in, and what it holds; 0 = none
    var editing by remember { mutableStateOf(0) }
    var editText by remember { mutableStateOf("") }
    var breaker by remember { mutableStateOf(0) }
    val breakers = listOf(6.0, 10.0, 16.0, 20.0, 32.0)
    val ohm = elecNum(ohmText)
    val ready = ohm > 0.0
    val cur = if (ready) volt / ohm else 0.0
    val power = volt * cur
    val limit = breakers[breaker]
    // v0.1.342: the page below the card (wire, cost, protection) follows these numbers
    SideEffect { onValues(LiveVals(volt.toDouble(), if (ready) cur else 0.0, if (ready) power else 0.0, ohm)) }
    val over = cur > limit
    val near = !over && cur > limit * 0.8
    val tone = if (over) ElecRed else if (near) GColors.Amber else ElecGreen

    // The place of the dots on the wire; it moves on with every frame, faster with more current
    val speed = rememberUpdatedState(cur)
    var phase by remember { mutableStateOf(0f) }
    // v0.1.340: a calm running time in seconds that moves the wave of the source and the beat of the load
    var tick by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
            last = now
            phase = (phase + dt * (speed.value.coerceIn(0.0, 40.0).toFloat() * 9f)) % 100_000f
            tick = (tick + dt) % 3600f
        }
    }

    ElecCard {
        ElecCardTitle(t("Live circuit", "লাইভ সার্কিট"), "I = V ÷ R")
        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
            val x1 = 34.dp.toPx()
            val x2 = size.width - 34.dp.toPx()
            val ya = 14.dp.toPx()
            val yb = size.height - 14.dp.toPx()
            val ym = (ya + yb) / 2f
            drawRoundRect(GColors.SurfaceHigh, Offset(x1, ya), Size(x2 - x1, yb - ya), CornerRadius(12.dp.toPx()), style = Stroke(4.dp.toPx()))
            if (ready && cur > 0.0) {
                val wide = x2 - x1
                val high = yb - ya
                val around = 2 * wide + 2 * high
                val count = 16
                for (k in 0 until count) {
                    val d = (phase * 1.dp.toPx() + k * around / count) % around
                    val at = when {
                        d < wide -> Offset(x1 + d, ya)
                        d < wide + high -> Offset(x2, ya + (d - wide))
                        d < 2 * wide + high -> Offset(x2 - (d - wide - high), yb)
                        else -> Offset(x1, yb - (d - 2 * wide - high))
                    }
                    drawCircle(tone, 3.dp.toPx(), at)
                }
            }
            // The source, with the sign of alternating voltage
            drawCircle(GColors.Surface, 20.dp.toPx(), Offset(x1, ym))
            drawCircle(ElecBlue, 20.dp.toPx(), Offset(x1, ym), style = Stroke(2.5.dp.toPx()))
            // v0.1.340: a soft ring breathes round the source and the wave runs inside it
            drawCircle(ElecBlue.copy(alpha = 0.22f), (26f + 5f * Math.abs(Math.sin(tick * 1.6))).toFloat().dp.toPx(), Offset(x1, ym), style = Stroke(2.dp.toPx()))
            val wave = Path()
            for (k in 0..24) {
                val wx = x1 - 12.dp.toPx() + 24.dp.toPx() * k / 24f
                val wy = ym - 8.dp.toPx() * Math.sin(k / 24.0 * 2.0 * Math.PI * 1.5 - tick * 4.0).toFloat()
                if (k == 0) wave.moveTo(wx, wy) else wave.lineTo(wx, wy)
            }
            drawPath(wave, ElecBlueSoft, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            // The load: a lamp whose glow follows the power (full at 2 kW)
            val glowBase = (power / 2000.0).coerceIn(0.0, 1.0).toFloat()
            // the glow breathes, quicker with more power; with no current it stays still
            val glow = if (ready && cur > 0.0) (glowBase * (0.85f + 0.15f * Math.sin(tick * (2.0 + 4.0 * glowBase)).toFloat())).coerceIn(0f, 1f) else glowBase
            drawCircle(GColors.Amber.copy(alpha = 0.08f + 0.20f * glow), (22f + 20f * glow).dp.toPx(), Offset(x2, ym))
            drawCircle(GColors.Amber.copy(alpha = 0.16f + 0.30f * glow), (19f + 9f * glow).dp.toPx(), Offset(x2, ym))
            drawCircle(GColors.Surface, 18.dp.toPx(), Offset(x2, ym))
            drawCircle(GColors.Amber, 18.dp.toPx(), Offset(x2, ym), style = Stroke(2.5.dp.toPx()))
            drawCircle(GColors.Amber.copy(alpha = 0.25f + 0.75f * glow), 7.dp.toPx(), Offset(x2, ym))
            if (ready && cur > 0.0) {
                // small spokes turn round the centre while the load works
                val turn = tick * (1.5 + 4.0 * glowBase)
                for (k in 0 until 4) {
                    val a = turn + k * Math.PI / 2.0
                    drawLine(GColors.Amber.copy(alpha = 0.6f), Offset(x2 + (9.dp.toPx() * Math.cos(a)).toFloat(), ym + (9.dp.toPx() * Math.sin(a)).toFloat()), Offset(x2 + (14.dp.toPx() * Math.cos(a)).toFloat(), ym + (14.dp.toPx() * Math.sin(a)).toFloat()), 2.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // v0.1.340: all three are typed; the volts keep the resistance, the amperes and the watts change the resistance (R = V ÷ A, R = V² ÷ W)
            ElecStatEdit(t("VOLTAGE (V)", "ভোল্টেজ (V)"), if (editing == 1) editText else elecFmt(volt.toDouble()), ElecBlueSoft, "V") { typed ->
                editing = 1; editText = typed.take(8)
                val n = elecNum(editText)
                if (n > 0.0) volt = n.toFloat()
            }
            ElecStatEdit(t("CURRENT (A)", "কারেন্ট (A)"), if (editing == 2) editText else if (ready) elecFmt(cur) else "", tone, "A") { typed ->
                editing = 2; editText = typed.take(8)
                val n = elecNum(editText)
                if (n > 0.0 && volt > 0f) ohmText = elecFmt(volt / n, 4)
            }
            ElecStatEdit(t("POWER (W)", "পাওয়ার (W)"), if (editing == 3) editText else if (ready) elecFmt(power) else "", GColors.AmberText, "W") { typed ->
                editing = 3; editText = typed.take(8)
                val n = elecNum(editText)
                if (n > 0.0 && volt > 0f) ohmText = elecFmt(volt.toDouble() * volt / n, 4)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Drag the voltage", "ভোল্টেজ টানুন"), modifier = Modifier.weight(1f), style = label(11, GColors.TextSecondary))
            BasicText("100 V – 280 V", style = label(11, GColors.TextSecondary))
        }
        ElecSlider(volt, 100f, 280f, ElecBlue) { volt = Math.round(it).toFloat(); editing = 0 }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(t("Load resistance (Ω)", "লোডের রেজিস্ট্যান্স (Ω)"), modifier = Modifier.weight(1f), style = label(12, GColors.TextPrimary))
            ElecField(ohmText, { ohmText = it.take(8); editing = 0 }, Modifier.width(84.dp), hint = "Ω")
        }
        BasicText(t("Breaker (MCB)", "ব্রেকার (MCB)"), style = label(11, GColors.TextSecondary))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            breakers.forEachIndexed { i, a ->
                val chosen = i == breaker
                Box(
                    Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh).clickable { breaker = i },
                    contentAlignment = Alignment.Center,
                ) { BasicText(elecFmt(a, 0) + " A", maxLines = 1, style = label(12, if (chosen) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
            }
        }
        // The current against the chosen breaker; the white mark is the rating
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val y = size.height / 2f
            val full = (limit * 1.5).toFloat()
            val f = (cur.toFloat() / full).coerceIn(0f, 1f)
            drawLine(GColors.SurfaceHigh, Offset(4.dp.toPx(), y), Offset(size.width - 4.dp.toPx(), y), 8.dp.toPx(), StrokeCap.Round)
            if (f > 0f) drawLine(tone, Offset(4.dp.toPx(), y), Offset(4.dp.toPx() + (size.width - 8.dp.toPx()) * f, y), 8.dp.toPx(), StrokeCap.Round)
            val mark = 4.dp.toPx() + (size.width - 8.dp.toPx()) * (limit.toFloat() / full)
            drawLine(GColors.TextPrimary, Offset(mark, 0f), Offset(mark, size.height), 2.dp.toPx())
        }
        BasicText(
            when {
                !ready -> t("Type a resistance above zero", "শূন্যের বেশি রেজিস্ট্যান্স লিখুন")
                over -> t("Above the rating: this breaker opens", "রেটিংয়ের বেশি: এই ব্রেকার ট্রিপ করবে")
                near -> t("Close to the rating of this breaker", "এই ব্রেকারের রেটিংয়ের কাছাকাছি")
                else -> t("Below the rating of this breaker", "এই ব্রেকারের রেটিংয়ের নিচে")
            },
            style = label(12, if (ready) tone else GColors.TextSecondary, FontWeight.SemiBold),
        )
    }
}

/** The load of the house, row by row, and what follows from it. The breaker follows the same rule as the House load calculator (E7). */
@Composable
private fun HouseLoadCards(onTotals: (LiveVals) -> Unit) {
    val context = LocalContext.current
    val rows = remember { mutableStateListOf<LoadItem>().apply { addAll(ElecHomeStore.load(context)) } }
    var voltText by remember { mutableStateOf("220") }
    // v0.1.347: the method of a country (0 USA, 1 UK, 2 Australia, 3 own percent); the own percent starts at 100
    var method by remember { mutableStateOf(0) }
    var ownText by remember { mutableStateOf("100") }
    // v0.1.348: an air conditioner is bought by tons; watts per ton of three kinds (typical estimates; the old figure is the 1500 W of a 12000 BTU/h window unit in BNBC Table 8.1.16)
    var acClass by remember { mutableStateOf(1) }
    val acPerTon = listOf(1500.0, 1200.0, 900.0)
    val acClassNames = listOf(t("Old / window", "পুরনো / উইন্ডো"), t("Normal split", "সাধারণ স্প্লিট"), t("Inverter", "ইনভার্টার"))
    val acTons = listOf(0.75, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0)
    var priceText by remember { mutableStateOf("") }
    // v0.1.349: a price for each block of units
    val tariff0 = remember { ElecHomeStore.loadTariff(context) }
    var slabOn by remember { mutableStateOf(tariff0.first) }
    val slabs = remember { mutableStateListOf<SlabRow>().apply { addAll(tariff0.second) } }
    // v0.1.350: a lifeline rate for the whole bill when the units stay at or below a limit (blank = none)
    var lifeTo by remember { mutableStateOf(tariff0.third.first) }
    var lifeRate by remember { mutableStateOf(tariff0.third.second) }
    // v0.1.352: optional extra lines of the bill, blank = 0
    val extras0 = remember { ElecHomeStore.loadExtras(context) }
    var demandText by remember { mutableStateOf(extras0[0]) }
    var fixedText by remember { mutableStateOf(extras0[1]) }
    var vatText by remember { mutableStateOf(extras0[2]) }
    fun saveExtras() = ElecHomeStore.saveExtras(context, demandText, fixedText, vatText)
    fun saveSlabs() = ElecHomeStore.saveTariff(context, slabOn, slabs.toList(), lifeTo, lifeRate)
    fun change(i: Int, item: LoadItem) {
        rows[i] = item
        ElecHomeStore.save(context, rows.toList())
    }

    val watts = rows.map { elecNum(it.count) * elecNum(it.watts) }
    val connected = watts.sum()
    val biggest = (watts.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val volt = elecNum(voltText)
    val used = com.lantechbd.onemate.engine.HouseDemand.demandWatts(
        method, rows.map { com.lantechbd.onemate.engine.HouseDemand.Row(it.kind, elecNum(it.count), elecNum(it.watts)) }, volt, elecNum(ownText),
    )
    val amp = if (volt > 0.0) used / volt else 0.0
    val mainSize = if (volt > 0.0 && amp > 0.0) Electrical.nextSize(Electrical.BREAKER_SIZES, amp * 1.25) else null
    val kindOrder = listOf(1, 2, 3, 4, 5, 6, 0)
    val kindNames = listOf(t("Other", "অন্যান্য"), t("Lights", "বাতি"), t("Sockets", "সকেট"), t("Cooking/laundry", "রান্না/ধোয়া"), t("AC/heater", "এসি/হিটার"), t("Water heater", "গিজার"), t("Motor", "মোটর"))
    val units = rows.sumOf { elecNum(it.count) * elecNum(it.watts) * elecNum(it.hours).coerceAtMost(24.0) } * 30.0 / 1000.0
    val price = elecNum(priceText)
    val slabTos = slabs.dropLast(1).map { elecNum(it.to) }
    val slabRates = slabs.map { elecNum(it.rate) }
    val slabUnits = com.lantechbd.onemate.engine.SlabBill.unitsIn(units, slabTos)
    val lifeLimit = elecNum(lifeTo)
    val lifePrice = elecNum(lifeRate)
    val lifeApplies = slabOn && lifeLimit > 0.0 && lifePrice > 0.0 && units <= lifeLimit
    val energyBill: Double? = if (slabOn) (if (lifeApplies) units * lifePrice else if (slabRates.any { it > 0.0 }) com.lantechbd.onemate.engine.SlabBill.bill(units, slabTos, slabRates) else null)
        else if (price > 0.0) units * price else null
    // v0.1.352: demand charge (per kW of the demand above), fixed charge, then VAT on the sum
    val demandCharge = elecNum(demandText) * used / 1000.0
    val fixedCharge = elecNum(fixedText)
    val vatPct = elecNum(vatText)
    val beforeVat = (energyBill ?: 0.0) + demandCharge + fixedCharge
    val billText = if (energyBill == null && demandCharge <= 0.0 && fixedCharge <= 0.0) "–" else elecFmt(beforeVat * (1.0 + vatPct / 100.0), 0)
    // v0.1.342: the max demand of the house goes to the protection and UPS sections below
    SideEffect { onTotals(LiveVals(volt, amp, used, if (amp > 0.0) volt / amp else 0.0)) }
    val bars = listOf(Color(0xFF2F6FE0), Color(0xFF0E9E94), Color(0xFF1E9E58), Color(0xFF6E9A12), Color(0xFFB78A1E), Color(0xFFC03FB6), Color(0xFFE8641B), Color(0xFF6D45D1))

    // v0.1.400 (sample E152): the light look: summary on top, a clean list, a sheet to change a row, the settings behind the gear
    var showSettings by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf(-1) }
    if (WhiteLook.on) {
        val ruleName = listOf("USA (NEC)", "UK", t("Australia", "অস্ট্রেলিয়া"), t("Own %", "নিজের %"))[method.coerceIn(0, 3)]
        val breakerText = when {
            volt <= 0.0 || amp <= 0.0 -> "–"
            mainSize == null -> "> " + elecFmt(Electrical.BREAKER_SIZES.last(), 0) + " A"
            else -> elecFmt(mainSize, 0) + " A"
        }
        HouseSummaryCard(
            used, connected, ruleName, watts, rows.map { it.name }, bars,
            if (volt > 0.0) elecFmt(amp, 1) + " A" else "–", breakerText, elecFmt(units, 0) + " kWh", billText,
            showSettings, { showSettings = !showSettings },
        )
        HouseListCard(
            rows.toList(), watts, biggest, bars,
            onOpen = { editIndex = it },
            onAdd = { item ->
                rows.add(item)
                ElecHomeStore.save(context, rows.toList())
                editIndex = rows.size - 1
            },
            onSample = {
                rows.clear()
                rows.addAll(ElecHomeStore.defaults())
                ElecHomeStore.save(context, rows.toList())
            },
        )
        HouseMainBoardCard(volt, amp, mainSize)
        val open = editIndex
        if (open in rows.indices) {
            HouseEditSheet(
                rows[open], bars[open % bars.size], kindOrder, kindNames, acTons, acPerTon, acClass, acClassNames,
                onAcClass = { c ->
                    // The rows that sit exactly on a ton keep their ton when the kind changes
                    val old = acClass
                    acClass = c
                    for (j in rows.indices) {
                        val row = rows[j]
                        if (row.kind != 4) continue
                        val ton = acTons.firstOrNull { Math.abs(elecNum(row.watts) - it * acPerTon[old]) < 1.0 } ?: continue
                        change(j, row.copy(watts = elecFmt(ton * acPerTon[c], 0).replace(",", "")))
                    }
                },
                onChange = { change(open, it) },
                onDelete = {
                    rows.removeAt(open)
                    ElecHomeStore.save(context, rows.toList())
                    editIndex = -1
                },
                onClose = { editIndex = -1 },
            )
        }
    }

    if (!WhiteLook.on) ElecCard {
        ElecCardTitle(t("House load", "বাসার লোড"), t("type in any box", "যেকোনো ঘরে লিখুন"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Appliance", "যন্ত্র"), modifier = Modifier.weight(1f), style = label(9, GColors.TextSecondary, FontWeight.Bold))
            BasicText(t("No.", "সংখ্যা"), modifier = Modifier.width(60.dp), style = label(9, GColors.TextSecondary, FontWeight.Bold))
            BasicText("W", modifier = Modifier.width(74.dp), style = label(9, GColors.TextSecondary, FontWeight.Bold))
            BasicText(t("h/day", "ঘ/দিন"), modifier = Modifier.width(62.dp), style = label(9, GColors.TextSecondary, FontWeight.Bold))
            Spacer(Modifier.width(26.dp))
        }
        rows.forEachIndexed { i, item ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    ElecField(item.name, { change(i, item.copy(name = it.take(40))) }, Modifier.weight(1f), number = false, hint = t("name", "নাম"))
                    // v0.1.341: up and down buttons: the number of appliances by 1, the watts by 10 (50 above 500), the hours by 0.5
                    ElecStepField(item.count, { change(i, item.copy(count = it.take(4))) }, Modifier.width(60.dp)) { v, up -> if (up) v + 1.0 else (v - 1.0).coerceAtLeast(0.0) }
                    ElecStepField(item.watts, { change(i, item.copy(watts = it.take(6))) }, Modifier.width(74.dp)) { v, up ->
                        if (up) v + (if (v >= 500.0) 50.0 else 10.0) else (v - (if (v > 500.0) 50.0 else 10.0)).coerceAtLeast(0.0)
                    }
                    ElecStepField(item.hours, { change(i, item.copy(hours = it.take(4))) }, Modifier.width(62.dp)) { v, up -> if (up) (v + 0.5).coerceAtMost(24.0) else (v - 0.5).coerceAtLeast(0.0) }
                    Box(
                        Modifier.size(width = 26.dp, height = 32.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            rows.removeAt(i)
                            ElecHomeStore.save(context, rows.toList())
                        },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 14.dp, GColors.TextSecondary, 2.2f) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(Modifier.weight(1f).height(5.dp)) {
                        val y = size.height / 2f
                        val f = (watts[i] / biggest).toFloat().coerceIn(0f, 1f)
                        drawLine(GColors.SurfaceHigh, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                        if (f > 0f) drawLine(bars[i % bars.size], Offset(0f, y), Offset(size.width * f, y), size.height, StrokeCap.Round)
                    }
                    BasicText(elecFmt(watts[i], 0) + " W", maxLines = 1, style = label(11, GColors.TextPrimary, FontWeight.SemiBold))
                }
                // v0.1.347: the type of the appliance (the USA and Australia rules use it; v0.1.348: it also opens the ton helper of an air conditioner)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kindOrder.forEach { k ->
                        val chosen = item.kind == k
                        Box(
                            Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh).clickable { change(i, item.copy(kind = k)) }.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(kindNames[k], maxLines = 1, style = label(11, if (chosen) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
                    }
                }
                // v0.1.348: an air conditioner by tons: the ton sets the watts of the row; the kind says how many watts one ton takes
                if (item.kind == 4) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(t("Ton", "টন"), style = label(11, GColors.TextSecondary, FontWeight.Bold))
                        acTons.forEach { ton ->
                            val chosen = Math.abs(elecNum(item.watts) - ton * acPerTon[acClass]) < 1.0
                            Box(
                                Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh)
                                    .clickable { change(i, item.copy(watts = elecFmt(ton * acPerTon[acClass], 0).replace(",", ""))) }.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { BasicText(if (ton == Math.floor(ton)) ton.toInt().toString() else ton.toString(), maxLines = 1, style = label(11, if (chosen) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        acClassNames.forEachIndexed { c, name ->
                            val chosen = acClass == c
                            Box(
                                Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh).clickable {
                                    // The rows that sit exactly on a ton keep their ton when the kind changes
                                    val old = acClass
                                    acClass = c
                                    for (j in rows.indices) {
                                        val row = rows[j]
                                        if (row.kind != 4) continue
                                        val ton = acTons.firstOrNull { Math.abs(elecNum(row.watts) - it * acPerTon[old]) < 1.0 } ?: continue
                                        change(j, row.copy(watts = elecFmt(ton * acPerTon[c], 0).replace(",", "")))
                                    }
                                }.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { BasicText(name + " · " + elecFmt(acPerTon[c], 0) + " W", maxLines = 1, style = label(11, if (chosen) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
                        }
                    }
                    BasicText(
                        t("1 ton = 12,000 BTU/h of cooling. The watts per ton are typical estimates of the power it takes; the power on the nameplate of your AC is better, type it in the W box.", "১ টন = ১২,০০০ BTU/h ঠান্ডা করার ক্ষমতা। টন প্রতি ওয়াট বিদ্যুৎ খরচের সাধারণ আন্দাজ; আপনার এসির গায়ে লেখা পাওয়ার থাকলে সেটাই ভালো, W ঘরে লিখুন।"),
                        style = label(10, GColors.TextSecondary),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefButton(t("+ Add a row", "+ সারি যোগ"), {
                rows.add(LoadItem("", "1", "", "1"))
                ElecHomeStore.save(context, rows.toList())
            }, Modifier.weight(1f), filled = false)
            RefButton(t("Sample list", "নমুনা তালিকা"), {
                rows.clear()
                rows.addAll(ElecHomeStore.defaults())
                ElecHomeStore.save(context, rows.toList())
            }, Modifier.weight(1f), filled = false)
        }
    }

    // v0.1.402 (sample E160): the house settings in six steps in the light look
    if (WhiteLook.on && showSettings) {
        val ink = Color(0xFF142033)
        val grey = Color(0xFF52627A)
        val tile = Color(0xFFEDF2F9)
        val shape = RoundedCornerShape(18.dp)
        @Composable
        fun Step(n: Int, title: String, sub: String, content: @Composable () -> Unit) {
            Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(WhiteLook.BlueDeep), contentAlignment = Alignment.Center) {
                        BasicText(n.toString(), style = label(11, Color.White, FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f)) {
                        BasicText(title, style = label(15, ink, FontWeight.Bold))
                        if (sub.isNotEmpty()) BasicText(sub, style = label(11, grey))
                    }
                }
                content()
            }
        }
        @Composable
        fun Seg(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tile).padding(3.dp)) {
                options.forEachIndexed { i, o ->
                    val on = i == selected
                    Box(
                        Modifier.weight(1f).then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                            .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { onSelect(i) }.padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) { BasicText(o, maxLines = 1, style = label(12, if (on) WhiteLook.BlueDeep else grey, FontWeight.SemiBold)) }
                }
            }
        }
        // The head of the settings with a close button
        Row(
            Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(t("House settings", "বাসার সেটিং"), style = label(16, ink, FontWeight.Bold))
                BasicText(t("supply, demand rule, bill and charges", "সাপ্লাই, চাহিদার নিয়ম, বিল ও চার্জ"), style = label(11, grey))
            }
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(WhiteLook.EqSoft).clickable { showSettings = false }, contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 14.dp, WhiteLook.BlueDeep, 2.4f)
            }
        }
        // 1. Supply
        Step(1, t("Supply", "সাপ্লাই"), t("the voltage at your main board", "মেইন বোর্ডের ভোল্টেজ")) {
            val presets = listOf("220", "230", "240")
            val own = voltText !in presets
            Seg(listOf("220 V", "230 V", "240 V", t("Own", "নিজের")), if (own) 3 else presets.indexOf(voltText)) { i -> if (i < 3) voltText = presets[i] else if (!own) voltText = "" }
            if (own) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Your voltage", "আপনার ভোল্টেজ"), modifier = Modifier.weight(1f), style = label(13, ink))
                ElecField(voltText, { voltText = it.take(5) }, Modifier.width(78.dp), hint = "V")
            }
        }
        // 2. Demand rule
        Step(2, t("Demand rule", "চাহিদার নিয়ম"), t("how much of the load runs at once", "একসাথে কতটা লোড চলে")) {
            listOf(
                Triple(0, "USA (NEC)", t("first 10 kVA at 100 %, the rest at 40 %; AC and heaters 100 %", "প্রথম 10 kVA ১০০%, বাকিটা ৪০%; এসি ও হিটার ১০০%")),
                Triple(1, "UK (BS 7671)", t("the biggest load 100 %, every other 40 %", "সবচেয়ে বড় লোড ১০০%, বাকি প্রতিটি ৪০%")),
                Triple(2, t("Australia", "অস্ট্রেলিয়া"), t("by the type of each load, AS/NZS 3000 Table C1", "প্রতিটি লোডের ধরন অনুযায়ী, AS/NZS 3000 Table C1")),
                Triple(3, t("Own %", "নিজের %"), t("your own percentage, not a code value", "আপনার নিজের শতাংশ, কোডের মান নয়")),
            ).forEach { (m, name, about) ->
                val on = method == m
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) WhiteLook.EqSoft else tile)
                        .then(if (on) Modifier.border(1.5.dp, WhiteLook.BlueDeep, RoundedCornerShape(12.dp)) else Modifier)
                        .clickable { method = m }.padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(if (on) WhiteLook.BlueDeep else Color.Transparent)
                            .border(2.dp, if (on) WhiteLook.BlueDeep else Color(0xFFC7CBD1), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White)) }
                    Column(Modifier.weight(1f)) {
                        BasicText(name, style = label(13, if (on) WhiteLook.BlueDeep else ink, FontWeight.SemiBold))
                        BasicText(about, style = label(10, grey))
                    }
                }
            }
            if (method == 3) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Demand %", "চাহিদা %"), modifier = Modifier.weight(1f), style = label(13, ink))
                ElecField(ownText, { ownText = it.take(4) }, Modifier.width(78.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF3E0)).padding(horizontal = 11.dp, vertical = 8.dp)) {
                    BasicText(t("Demand used", "ধরা চাহিদা"), style = label(10, Color(0xFFC77700)))
                    BasicText(if (connected > 0.0) elecFmt(used / connected * 100.0, 0) + " %" else "–", style = label(16, ink, FontWeight.Bold))
                    BasicText(t("of ", "") + elecFmt(connected, 0) + t(" W connected", " W সংযুক্তের"), maxLines = 1, style = label(10, grey))
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(tile).padding(horizontal = 11.dp, vertical = 8.dp)) {
                    BasicText(t("Max demand", "সর্বোচ্চ চাহিদা"), style = label(10, grey))
                    BasicText(elecFmt(used / 1000.0) + " kW", style = label(16, ink, FontWeight.Bold))
                    BasicText((if (volt > 0.0) elecFmt(amp, 1) + " A" else "–") + (if (mainSize != null) t(" · breaker ", " · ব্রেকার ") + elecFmt(mainSize, 0) + " A" else ""), maxLines = 1, style = label(10, grey))
                }
            }
            BasicText(
                "ⓘ " + t("Short summaries from the web, not the text of the codes. Check your local code (in Bangladesh: BNBC) and ask a licensed electrician.", "ওয়েব থেকে নেওয়া সংক্ষিপ্ত সারাংশ, কোডের মূল লেখা নয়। স্থানীয় কোড (বাংলাদেশে BNBC) দেখুন ও লাইসেন্সধারী ইলেকট্রিশিয়ানকে জিজ্ঞাসা করুন।"),
                style = label(11, grey),
            )
        }
        // 3. Electricity bill
        Step(3, t("Electricity bill", "বিদ্যুৎ বিল"), elecFmt(units, 0) + t(" kWh a month", " kWh মাসে")) {
            Seg(listOf(t("One price", "একই দাম"), t("By slabs", "স্ল্যাব অনুযায়ী")), if (slabOn) 1 else 0) { slabOn = it == 1; saveSlabs() }
            if (!slabOn) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Price of one unit (kWh)", "এক ইউনিটের (kWh) দাম"), modifier = Modifier.weight(1f), style = label(13, ink))
                ElecField(priceText, { priceText = it.take(7) }, Modifier.width(84.dp), hint = t("optional", "ঐচ্ছিক"))
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WhiteLook.EqSoft).clickable {
                        slabs.clear(); slabs.addAll(ElecHomeStore.bdSlabs()); lifeTo = "50"; lifeRate = "4.63"; saveSlabs()
                    }.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SvgIcon(listOf("M20 6L9 17l-5-5"), 16.dp, WhiteLook.BlueDeep, 2.2f)
                    BasicText(t("Bangladesh home rates · BERC 2026", "বাংলাদেশ আবাসিক রেট · BERC ২০২৬"), modifier = Modifier.weight(1f), style = label(12, WhiteLook.BlueDeep, FontWeight.SemiBold))
                    BasicText(t("reset", "আবার বসান"), style = label(11, WhiteLook.BlueDeep, FontWeight.SemiBold))
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                    BasicText(t("UNITS", "ইউনিট"), modifier = Modifier.width(96.dp), style = label(10, grey, FontWeight.SemiBold))
                    BasicText(t("৳ / UNIT", "৳ / ইউনিট"), modifier = Modifier.width(70.dp), style = label(10, grey, FontWeight.SemiBold))
                    BasicText(t("USED", "খরচ"), modifier = Modifier.weight(1f), style = label(10, grey, FontWeight.SemiBold))
                    BasicText("৳", modifier = Modifier.width(52.dp), style = label(10, grey, FontWeight.SemiBold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.End))
                }
                slabs.forEachIndexed { i, row ->
                    val last = i == slabs.size - 1
                    val from = if (i == 0) 0.0 else slabTos.getOrElse(i - 1) { 0.0 }
                    val usedHere = slabUnits.getOrElse(i) { 0.0 }
                    val size = if (last) Math.max(usedHere, 1.0) else Math.max(slabTos.getOrElse(i) { 0.0 } - from, 1.0)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.width(96.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (last) BasicText(t("above ", "উপরে ") + elecFmt(slabTos.maxOrNull() ?: 0.0, 0), style = label(12, ink, FontWeight.SemiBold))
                            else {
                                BasicText(elecFmt(from, 0) + "–", style = label(12, ink, FontWeight.SemiBold))
                                ElecField(row.to, { slabs[i] = row.copy(to = it.take(6)); saveSlabs() }, Modifier.width(52.dp), hint = t("to", "পর্যন্ত"))
                            }
                        }
                        ElecField(row.rate, { slabs[i] = row.copy(rate = it.take(7)); saveSlabs() }, Modifier.width(62.dp), hint = t("price", "দাম"))
                        Spacer(Modifier.width(8.dp))
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEEF0F3))) {
                                val f = (usedHere / size).toFloat().coerceIn(0f, 1f)
                                if (f > 0f) Box(Modifier.fillMaxWidth(f).height(6.dp).background(WhiteLook.BlueDeep))
                            }
                            BasicText(elecFmt(usedHere, 0), style = label(10, grey))
                        }
                        val amount = usedHere * slabRates.getOrElse(i) { 0.0 }
                        BasicText(
                            if (!lifeApplies && amount > 0.0) elecFmt(amount, 0) else "—",
                            modifier = Modifier.width(52.dp),
                            style = label(12, if (amount > 0.0) ink else grey, FontWeight.Bold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.End),
                        )
                        if (!last && slabs.size > 2) Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).clickable { slabs.removeAt(i); saveSlabs() }, contentAlignment = Alignment.Center) {
                            SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 11.dp, grey, 2.2f)
                        } else Spacer(Modifier.width(22.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tile).padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(t("Lifeline: up to", "লাইফলাইন: পর্যন্ত"), style = label(11, ink))
                    ElecField(lifeTo, { lifeTo = it.take(6); saveSlabs() }, Modifier.width(52.dp), hint = t("units", "ইউনিট"))
                    BasicText(t("units at", "ইউনিট, দাম"), style = label(11, ink))
                    ElecField(lifeRate, { lifeRate = it.take(7); saveSlabs() }, Modifier.width(58.dp), hint = t("price", "দাম"))
                    Spacer(Modifier.weight(1f))
                    BasicText(if (lifeApplies) t("used", "চালু") else t("not used", "লাগেনি"), style = label(10, if (lifeApplies) Color(0xFF1E8E3E) else grey, FontWeight.SemiBold))
                }
                BasicText(
                    t("+ Add a slab", "+ স্ল্যাব যোগ"),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.5.dp, Color(0xFFC7CBD1), RoundedCornerShape(12.dp)).clickable {
                        val before = slabs.dropLast(1).map { elecNum(it.to) }.maxOrNull() ?: 0.0
                        slabs.add(slabs.size - 1, SlabRow(elecFmt(before + 100.0, 0), ""))
                        saveSlabs()
                    }.padding(vertical = 9.dp),
                    style = label(13, WhiteLook.BlueDeep, FontWeight.SemiBold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                )
            }
        }
        // 4. Other charges
        Step(4, t("Other charges", "অন্য চার্জ"), t("optional, blank = 0", "ঐচ্ছিক, ফাঁকা = ০")) {
            listOf(
                Triple(t("Demand charge per kW", "ডিমান্ড চার্জ প্রতি কিলোওয়াট"), demandText, 0),
                Triple(t("Fixed charge a month", "ফিক্সড চার্জ মাসে"), fixedText, 1),
                Triple(t("VAT %", "ভ্যাট %"), vatText, 2),
            ).forEach { (name, value, k) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(name, modifier = Modifier.weight(1f), style = label(13, ink))
                    ElecField(value, {
                        val v = it.take(7)
                        when (k) { 0 -> demandText = v; 1 -> fixedText = v; else -> vatText = v }
                        saveExtras()
                    }, Modifier.width(84.dp), hint = "0")
                }
            }
        }
        // 5. The bill like a receipt
        Step(5, t("Your bill", "আপনার বিল"), t("a month, 30 days", "মাসে, ৩০ দিন")) {
            listOf(
                (if (slabOn) t("Energy (by slabs)", "ইউনিট চার্জ (স্ল্যাব)") else t("Energy", "ইউনিট চার্জ")) to (energyBill ?: 0.0),
                (t("Demand ", "ডিমান্ড ") + elecFmt(used / 1000.0) + " kW × " + elecFmt(elecNum(demandText))) to demandCharge,
                t("Fixed charge", "ফিক্সড চার্জ") to fixedCharge,
                (t("VAT ", "ভ্যাট ") + elecFmt(vatPct) + " %") to beforeVat * vatPct / 100.0,
            ).forEach { (name, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(name, modifier = Modifier.weight(1f), style = label(12, grey))
                    BasicText("৳ " + elecFmt(v, 0), style = label(13, ink, FontWeight.SemiBold))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEEF0F3)))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                BasicText(t("Total", "মোট"), modifier = Modifier.weight(1f), style = label(14, ink, FontWeight.Bold))
                BasicText(if (billText == "–") "–" else "৳ " + billText, style = label(26, ink, FontWeight.Bold))
            }
            BasicText(t("Check the rates and the rule on your own bill.", "রেট ও নিয়ম নিজের বিলের সাথে মিলিয়ে নিন।"), style = label(11, grey))
        }
        // 6. Safety check
        Step(6, t("Safety check", "নিরাপত্তা যাচাই"), "") {
            val allAmp = if (volt > 0.0) connected / volt else 0.0
            val over = mainSize != null && allAmp > mainSize
            if (allAmp > 0.0) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (over) Color(0xFFFDECEA) else Color(0xFFFFF3E0)).padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText("!", style = label(15, if (over) Color(0xFFD93025) else Color(0xFFC77700), FontWeight.Bold))
                BasicText(
                    t("If everything runs together: ", "সব একসাথে চললে: ") + elecFmt(connected, 0) + " W = " + elecFmt(allAmp, 1) + " A. " +
                        if (over) t("That is above the main breaker, so it can trip after some time.", "এটা মেইন ব্রেকারের উপরে, তাই কিছুক্ষণ পরে ট্রিপ করতে পারে।")
                        else if (mainSize != null) t("Below the ", "") + elecFmt(mainSize, 0) + t(" A main breaker, so it holds.", " A মেইন ব্রেকারের নিচে, তাই টিকে যাবে।") else "",
                    modifier = Modifier.weight(1f), style = label(12, ink),
                )
            }
            listOf(
                t("Main current = max demand ÷ supply", "মেইন কারেন্ট = সর্বোচ্চ চাহিদা ÷ সাপ্লাই"),
                t("Main breaker = the first size at or above 125 % of it", "মেইন ব্রেকার = এর ১২৫%-এর সমান বা বড় প্রথম মাপ"),
                t("The breaker is never bigger than the wire can carry", "ব্রেকার কখনো তারের ক্ষমতার চেয়ে বড় হবে না"),
                t("Units = watts × hours a day × 30 ÷ 1000", "ইউনিট = ওয়াট × দিনে ঘণ্টা × ৩০ ÷ ১০০০"),
            ).forEach { rule ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFE6F4EA)), contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M20 6L9 17l-5-5"), 11.dp, Color(0xFF1E8E3E), 3f)
                    }
                    BasicText(rule, style = label(11, grey))
                }
            }
        }
    }
    if (!WhiteLook.on) ElecCard {
        if (WhiteLook.on) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("House settings", "বাসার সেটিং"), modifier = Modifier.weight(1f), style = label(15, GColors.TextPrimary, FontWeight.Bold))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(WhiteLook.EqSoft).clickable { showSettings = false }, contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 14.dp, WhiteLook.BlueDeep, 2.2f)
            }
        } else ElecCardTitle(t("What this house needs", "এই বাসার যা লাগবে"), t("first estimate", "প্রাথমিক হিসাব"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Supply (V)", "সাপ্লাই (V)"), modifier = Modifier.weight(1f), style = label(12, GColors.TextPrimary))
            ElecField(voltText, { voltText = it.take(5) }, Modifier.width(64.dp))
        }
        // v0.1.347: which rule gives the max demand
        BasicText(t("Demand rule", "চাহিদার নিয়ম"), style = label(10, GColors.TextSecondary, FontWeight.Bold))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "USA (NEC)", 1 to "UK", 2 to t("Australia", "অস্ট্রেলিয়া"), 3 to t("Own %", "নিজের %")).forEach { (m, name) ->
                Box(
                    Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (method == m) AccentFill else GColors.SurfaceHigh).clickable { method = m },
                    contentAlignment = Alignment.Center,
                ) { BasicText(name, maxLines = 1, style = label(12, if (method == m) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
            }
        }
        if (method == 3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Demand %", "চাহিদা %"), modifier = Modifier.weight(1f), style = label(12, GColors.TextPrimary))
            ElecField(ownText, { ownText = it.take(4) }, Modifier.width(64.dp))
        }
        BasicText(
            t("Demand used: ", "ধরা চাহিদা: ") + (if (connected > 0.0) elecFmt(used / connected * 100.0, 0) + " %" else "–") + t(" of the connected load", " সংযুক্ত লোডের"),
            style = label(12, GColors.AmberText, FontWeight.Bold),
        )
        BasicText(
            when (method) {
                0 -> t("NEC dwelling method: the first 10 kVA at 100 %, the rest at 40 %; air conditioners and heaters at 100 %. Watts are taken as VA. Pick the type of each appliance above.", "NEC বাসার পদ্ধতি: প্রথম 10 kVA ১০০%, বাকিটা ৪০%; এসি ও হিটার ১০০%। ওয়াটকে VA ধরা হয়েছে। উপরে প্রতিটি যন্ত্রের ধরন বাছুন।")
                1 -> t("UK style (BS 7671): the biggest load at 100 %, every other at 40 %. Each row is taken as one circuit, so this is rough.", "ইউকে ধরন (BS 7671): সবচেয়ে বড় লোড ১০০%, বাকি প্রতিটি ৪০%। প্রতিটি সারিকে একটা সার্কিট ধরা হয়েছে, তাই মোটামুটি হিসাব।")
                2 -> t("AS/NZS 3000 Table C1, one home, in amps: lights 3 A for 20 points (+2 A per further 20), sockets 10 A for 20 points (+5 A per further 20), cooking/laundry 50 %, AC/heaters 75 %, storage water heater 100 %. Other appliances of 5 A or less are not counted; motors and bigger ones at 100 % (safe side). Pick the type of each appliance above.", "AS/NZS 3000 Table C1, একটি বাসা, অ্যাম্পিয়ারে: বাতি 20 পয়েন্টে 3 A (আরও প্রতি 20-এ +2 A), সকেট 20 পয়েন্টে 10 A (আরও প্রতি 20-এ +5 A), রান্না/ধোয়া ৫০%, এসি/হিটার ৭৫%, স্টোরেজ গিজার ১০০%। 5 A বা কম অন্য যন্ত্র ধরা হয় না; মোটর ও বড় যন্ত্র ১০০% (নিরাপদ দিক)। উপরে প্রতিটি যন্ত্রের ধরন বাছুন।")
                else -> t("Your own percentage. It is not a value of any code.", "আপনার নিজের শতাংশ। এটা কোনো কোডের মান নয়।")
            },
            style = label(11, GColors.TextSecondary),
        )
        BasicText(
            t("These are short summaries from the web, not the text of the codes. Check your local code (in Bangladesh: BNBC) and ask a licensed electrician.", "এগুলো ওয়েব থেকে নেওয়া সংক্ষিপ্ত সারাংশ, কোডের মূল লেখা নয়। স্থানীয় কোড (বাংলাদেশে BNBC) দেখুন ও লাইসেন্সধারী ইলেকট্রিশিয়ানকে জিজ্ঞাসা করুন।"),
            style = label(11, GColors.TextSecondary),
        )
        // v0.1.400: in the light look these numbers stand in the summary card on top
        if (!WhiteLook.on) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ElecStat(t("CONNECTED", "সংযুক্ত"), elecFmt(connected, 0) + " W", GColors.TextPrimary)
            ElecStat(t("MAX DEMAND", "সর্বোচ্চ চাহিদা"), elecFmt(used / 1000.0) + " kW", GColors.AmberText)
            ElecStat(t("MAIN CURRENT", "মেইন কারেন্ট"), if (volt > 0.0) elecFmt(amp, 1) + " A" else "–", ElecGreen)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The same rule as the House load calculator: the first standard size at or above 125 % of the current
            val size = mainSize
            ElecStat(t("MAIN BREAKER", "মেইন ব্রেকার"), when {
                volt <= 0.0 || amp <= 0.0 -> "–"
                size == null -> "> " + elecFmt(Electrical.BREAKER_SIZES.last(), 0) + " A"
                else -> elecFmt(size, 0) + " A"
            }, ElecBlueSoft)
            ElecStat(t("UNITS / MONTH", "ইউনিট / মাস"), elecFmt(units, 0) + " kWh", GColors.TextPrimary)
            ElecStat(t("BILL / MONTH", "বিল / মাস"), billText, GColors.AmberText)
        }
        }
        // v0.1.349: one price for every unit, or a price for each block of units (slabs)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(false to t("One price", "একই দাম"), true to t("By slabs", "স্ল্যাব অনুযায়ী")).forEach { (on, name) ->
                Box(
                    Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (slabOn == on) AccentFill else GColors.SurfaceHigh).clickable { slabOn = on; saveSlabs() },
                    contentAlignment = Alignment.Center,
                ) { BasicText(name, maxLines = 1, style = label(12, if (slabOn == on) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
            }
        }
        if (!slabOn) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Price of one unit (kWh)", "এক ইউনিটের (kWh) দাম"), modifier = Modifier.weight(1f), style = label(12, GColors.TextPrimary))
            ElecField(priceText, { priceText = it.take(7) }, Modifier.width(84.dp), hint = t("optional", "ঐচ্ছিক"))
        } else {
            // v0.1.350: the residential rates of Bangladesh (BERC order of 3 June 2026, the first two tiers as kept on 4 June 2026)
            RefButton(t("Bangladesh home rates (BERC 2026)", "বাংলাদেশ আবাসিক রেট (BERC ২০২৬)"), {
                slabs.clear()
                slabs.addAll(ElecHomeStore.bdSlabs())
                lifeTo = "50"; lifeRate = "4.63"
                saveSlabs()
            }, Modifier.fillMaxWidth(), filled = false)
            BasicText(t("Type the last unit of each slab and its price. The last row has no limit.", "প্রতিটি স্ল্যাবের শেষ ইউনিট ও তার দাম লিখুন। শেষ সারির কোনো সীমা নেই।"), style = label(11, GColors.TextSecondary))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Lifeline: up to", "লাইফলাইন: পর্যন্ত"), style = label(12, GColors.TextSecondary), modifier = Modifier.width(96.dp))
                ElecField(lifeTo, { lifeTo = it.take(6); saveSlabs() }, Modifier.width(58.dp), hint = t("units", "ইউনিট"))
                BasicText(t("units, whole bill at", "ইউনিট, পুরো বিল"), style = label(11, GColors.TextSecondary), modifier = Modifier.weight(1f))
                ElecField(lifeRate, { lifeRate = it.take(7); saveSlabs() }, Modifier.width(72.dp), hint = t("price", "দাম"))
                Spacer(Modifier.width(26.dp))
            }
            slabs.forEachIndexed { i, row ->
                val last = i == slabs.size - 1
                val from = if (i == 0) 0.0 else slabTos.getOrElse(i - 1) { 0.0 }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(if (last) t("Above ", "এর উপরে ") + elecFmt(slabTos.maxOrNull() ?: 0.0, 0) else elecFmt(from, 0) + " → ", style = label(12, GColors.TextSecondary), modifier = Modifier.width(if (last) 96.dp else 52.dp))
                    if (!last) ElecField(row.to, { slabs[i] = row.copy(to = it.take(6)); saveSlabs() }, Modifier.width(66.dp), hint = t("to", "পর্যন্ত"))
                    BasicText(t("units at", "ইউনিট, দাম"), style = label(11, GColors.TextSecondary), modifier = Modifier.weight(1f))
                    ElecField(row.rate, { slabs[i] = row.copy(rate = it.take(7)); saveSlabs() }, Modifier.width(72.dp), hint = t("price", "দাম"))
                    if (!last && slabs.size > 2) Box(
                        Modifier.size(width = 26.dp, height = 32.dp).clip(RoundedCornerShape(8.dp)).clickable { slabs.removeAt(i); saveSlabs() },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 14.dp, GColors.TextSecondary, 2.2f) }
                    else Spacer(Modifier.width(26.dp))
                }
                if (!lifeApplies && units > 0.0 && slabUnits.getOrElse(i) { 0.0 } > 0.0 && slabRates.getOrElse(i) { 0.0 } > 0.0) BasicText(
                    elecFmt(slabUnits[i], 1) + " × " + elecFmt(slabRates[i], 2) + " = " + elecFmt(slabUnits[i] * slabRates[i], 0),
                    style = label(11, GColors.TextSecondary), modifier = Modifier.padding(start = 6.dp),
                )
            }
            RefButton(t("+ Add a slab", "+ স্ল্যাব যোগ"), {
                // The new slab goes before the last one, with a limit 100 units above the one before it
                val before = slabs.dropLast(1).map { elecNum(it.to) }.maxOrNull() ?: 0.0
                slabs.add(slabs.size - 1, SlabRow(elecFmt(before + 100.0, 0), ""))
                saveSlabs()
            }, Modifier.fillMaxWidth(), filled = false)
            if (lifeApplies) BasicText(elecFmt(units, 1) + " × " + elecFmt(lifePrice, 2) + " = " + elecFmt(units * lifePrice, 0) + t("  (lifeline: the whole bill at one price)", "  (লাইফলাইন: পুরো বিল এক দামে)"), style = label(11, GColors.AmberText, FontWeight.SemiBold))
            BasicText(t("Each block of units is charged at the price of its own slab. Demand charge, fixed charge and VAT can be added below.", "ইউনিটের প্রতিটি অংশ নিজের স্ল্যাবের দামে ধরা হয়। ডিমান্ড চার্জ, ফিক্সড চার্জ ও ভ্যাট নিচে যোগ করা যায়।"), style = label(11, GColors.TextSecondary))
        }
        // v0.1.352: optional extra lines of the bill (all start at zero)
        BasicText(t("Other charges (optional, blank = 0)", "অন্য চার্জ (ঐচ্ছিক, ফাঁকা = ০)"), style = label(12, GColors.TextPrimary, FontWeight.SemiBold))
        listOf(
            Triple(t("Demand charge per kW", "ডিমান্ড চার্জ প্রতি কিলোওয়াট"), demandText, 0),
            Triple(t("Fixed charge (meter rent etc.) per month", "ফিক্সড চার্জ (মিটার ভাড়া ইত্যাদি) মাসে"), fixedText, 1),
            Triple(t("VAT %", "ভ্যাট %"), vatText, 2),
        ).forEach { (name, value, k) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(name, modifier = Modifier.weight(1f), style = label(12, GColors.TextSecondary))
                ElecField(value, {
                    val v = it.take(7)
                    when (k) { 0 -> demandText = v; 1 -> fixedText = v; else -> vatText = v }
                    saveExtras()
                }, Modifier.width(84.dp), hint = "0")
            }
        }
        if (demandCharge > 0.0 || fixedCharge > 0.0 || vatPct > 0.0) BasicText(
            t("Energy ", "ইউনিট চার্জ ") + elecFmt(energyBill ?: 0.0, 0) + t(" + demand ", " + ডিমান্ড ") + elecFmt(demandCharge, 0) + t(" + fixed ", " + ফিক্সড ") + elecFmt(fixedCharge, 0) +
                t(" + VAT ", " + ভ্যাট ") + elecFmt(beforeVat * vatPct / 100.0, 0) + " = " + billText,
            style = label(11, GColors.AmberText, FontWeight.SemiBold),
        )
        BasicText(t("Demand charge uses the demand of the house shown above (kW). VAT is added on the energy, demand and fixed charges together. Check the rates and the rule on your own bill.", "ডিমান্ড চার্জ ধরা হয় উপরে দেখানো বাড়ির ডিমান্ড (কিলোওয়াট) দিয়ে। ভ্যাট ধরা হয় ইউনিট, ডিমান্ড ও ফিক্সড চার্জের যোগফলের উপর। রেট ও নিয়ম নিজের বিলের সাথে মিলিয়ে নিন।"), style = label(11, GColors.TextSecondary))
        BasicText(
            t(
                "Max demand = the connected load after the rule above. Main current = max demand ÷ supply. Main breaker = first standard size at or above 125 % of that current. Units = watts × hours a day × 30 ÷ 1000. For the cable use the Cable size calculator below.",
                "সর্বোচ্চ চাহিদা = উপরের নিয়ম মেনে সংযুক্ত লোড থেকে পাওয়া মান। মেইন কারেন্ট = সর্বোচ্চ চাহিদা ÷ সাপ্লাই। মেইন ব্রেকার = ওই কারেন্টের ১২৫ %-এর সমান বা বড় প্রথম প্রচলিত মাপ। ইউনিট = ওয়াট × দিনে ঘণ্টা × ৩০ ÷ ১০০০। কেবলের জন্য নিচের কেবল সাইজ ক্যালকুলেটর ব্যবহার করুন।",
            ),
            style = label(11, GColors.TextSecondary),
        )
        // v0.1.347: what happens when everything runs together, and the rule of the wire
        val allAmp = if (volt > 0.0) connected / volt else 0.0
        if (allAmp > 0.0) BasicText(
            t("If everything runs together: ", "সব একসাথে চললে: ") + elecFmt(connected, 0) + " W = " + elecFmt(allAmp, 1) + " A" +
                (if (mainSize != null && allAmp > mainSize) t(". That is above the main breaker, so it can open after some time.", "। এটা মেইন ব্রেকারের উপরে, তাই কিছুক্ষণ পরে ট্রিপ করতে পারে।") else ""),
            style = label(12, if (mainSize != null && allAmp > mainSize) GColors.AmberText else GColors.TextPrimary, FontWeight.SemiBold),
        )
        BasicText(
            t("The breaker must never be bigger than the wire can carry. If the wire cannot be changed, the wire sets the biggest breaker: cut the load instead.", "ব্রেকার কখনো তারের বহনক্ষমতার চেয়ে বড় হবে না। তার বদলানো না গেলে তারই সর্বোচ্চ ব্রেকার ঠিক করে দেয়: তখন লোড কমান।"),
            style = label(11, GColors.TextSecondary),
        )
    }
}

/** Tiles that open the electrical calculators of the app; names, icons and links come from the catalog. */
@Composable
private fun ElecToolTiles(onTool: (String) -> Unit, onAll: () -> Unit) {
    val context = LocalContext.current
    val items = remember {
        val catalog = CatalogStore.get(context)
        listOf("E1", "E4", "E5", "E6", "E8", "E9", "E10", "E31", "E41").mapNotNull { catalog.items[it] }.filter { it.target.isNotEmpty() }
    }
    // v0.1.404: the light page has its own heading above the tiles
    if (!WhiteLook.on) BasicText(t("EVERYTHING ELECTRICAL", "ইলেকট্রিক্যালের সব কিছু"), style = label(10, GColors.TextSecondary, FontWeight.Bold))
    items.chunked(3).forEach { line ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            line.forEach { item ->
                Column(
                    Modifier.weight(1f).height(72.dp).lightCard(RoundedCornerShape(14.dp)).clickable { onTool(item.target) }.padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    SvgIcon(CatalogIcons.of(item.icon), 20.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, 1.8f)
                    BasicText(t(item.en, item.bn), maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(11, GColors.TextPrimary, FontWeight.SemiBold))
                }
            }
            repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    RefButton(t("All electrical calculators", "সব ইলেকট্রিক্যাল ক্যালকুলেটর"), onAll, filled = false)
}

/**
 * v0.1.294: the row of page words on the two full pages of the ring: Basic, Scientific, Convert, Electrical, Electronics.
 * The word of the open page ([active]: "elec" or "elcn") is amber; a tap on another calls [onPick] with "basic", "sci",
 * "conv", "elec", "elcn" or "cnc".
 */
@Composable
internal fun PageWords(active: String, onPick: (String) -> Unit) {
    val words = listOf(
        "basic" to t("Basic", "বেসিক"), "sci" to t("Scientific", "সায়েন্টিফিক"), "conv" to t("Convert", "কনভার্ট"),
        "elec" to t("Electrical", "ইলেকট্রিক্যাল"), "elcn" to t("Electronics", "ইলেকট্রনিক্স"), "cnc" to "CNC",
    )
    Row(Modifier.fillMaxWidth().height(30.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        words.forEach { word ->
            Box(Modifier.height(30.dp).clickable { if (word.first != active) onPick(word.first) }.padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                // v0.1.298.1: as in the row of the calculator screen: only the open page is amber, the others keep the grey of that row, same weight
                BasicText(word.second, maxLines = 1, style = label(11, if (word.first == active) GColors.Amber else GColors.TabText.copy(alpha = 0.5f)))
            }
        }
    }
}


/** v0.1.297: the chooser of pages, opened by the four squares on the keyboards. */
internal object PageChooser {
    var open by mutableStateOf(false)
    fun show() { open = true }
}

/**
 * The chooser of pages: Basic, Scientific, Convert, Electrical, Electronics, one under the other. The page that is
 * open is amber; a tap on a page calls [onPick] with its word ("basic", "sci", "conv", "elec", "elcn"), a tap beside
 * the list closes it.
 */
@Composable
internal fun PageChooserSheet(onPick: (String) -> Unit, current: String? = null) {
    // v0.1.300: the system Back key closes the list before anything else
    androidx.activity.compose.BackHandler { PageChooser.open = false }
    // v0.1.317: [current] is the full page that is open (Electrical, Electronics, CNC); the list then hangs under the icon at the top right
    val here = current ?: if (UiSettings.sci) "sci" else if (ConvUi.active) "conv" else "basic"
    val words = listOf(
        "basic" to t("Basic", "বেসিক"), "sci" to t("Scientific", "সায়েন্টিফিক"), "conv" to t("Convert", "কনভার্ট"),
        "elec" to t("Electrical", "ইলেকট্রিক্যাল"), "elcn" to t("Electronics", "ইলেকট্রনিক্স"), "cnc" to "CNC",
        // v0.1.370: a fourth row: the Khata on the left, the theme switch on the right (it names the theme a tap changes to)
        "khata" to t("Khata", "খাতা"), "theme" to if (UiSettings.dark) t("Light", "লাইট") else t("Dark", "ডার্ক"),
    )
    Box(
        Modifier.fillMaxSize().zIndex(6f).background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { PageChooser.open = false },
        contentAlignment = if (current != null) Alignment.TopEnd else Alignment.Center,
    ) {
        // v0.1.323: the pages as 2 x 3 tiles; the icon and the name stand in the middle of each tile, the open page is amber
        Column(
            (if (current != null) Modifier.padding(top = 150.dp, end = 16.dp) else Modifier).width(310.dp).lightCard(RoundedCornerShape(24.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // v0.1.387 (sample E106): no "Choose a page" title; the 14 dp padding is the same on all four sides
            val icons = mapOf(
                "basic" to listOf("M5 12h14", "M12 5v14"),
                "sci" to listOf("M3 13l4 6 5-14h9"),
                "conv" to listOf("M4 8h14", "M14 4l4 4-4 4", "M20 16H6", "M10 12l-4 4 4 4"),
                "elec" to listOf("M13 2L5 14h7l-1 8 8-12h-7z"),
                "elcn" to listOf("M8 8h8v8H8z", "M10 4v4", "M14 4v4", "M10 16v4", "M14 16v4", "M4 10h4", "M4 14h4", "M16 10h4", "M16 14h4"),
                "khata" to Icons.LedgerFlat,
                "theme" to if (UiSettings.dark) listOf("M12 8a4 4 0 1 0 0.01 0", "M12 2v2.5", "M12 19.5V22", "M2 12h2.5", "M19.5 12H22", "M4.9 4.9l1.8 1.8", "M17.3 17.3l1.8 1.8", "M4.9 19.1l1.8-1.8", "M17.3 6.7l1.8-1.8")
                else listOf("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"),
                "cnc" to listOf("M12 9a3 3 0 1 0 0.01 0", "M12 3v3", "M12 18v3", "M3 12h3", "M18 12h3", "M5.6 5.6l2.1 2.1", "M16.3 16.3l2.1 2.1", "M5.6 18.4l2.1-2.1", "M16.3 7.7l2.1-2.1"),
            )
            words.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { word ->
                        val open = word.first == here
                        Column(
                            Modifier.weight(1f).height(92.dp).clip(RoundedCornerShape(18.dp)).background(if (open) AccentFill else GColors.SurfaceHigh)
                                .clickable { PageChooser.open = false; if (!open) onPick(word.first) },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            SvgIcon(icons[word.first] ?: emptyList(), 28.dp, if (open) AccentInk else GColors.Amber, 2f)
                            Spacer(Modifier.height(8.dp))
                            BasicText(word.second, maxLines = 1, style = label(14, if (open) AccentInk else GColors.TextPrimary, FontWeight.Bold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                        }
                    }
                }
            }
        }
    }
}

/**
 * v0.1.294: a sideways move of one finger over a full page turns to the next page ([onLeft]) or the one before
 * ([onRight]). A move that something on the page has used (a bar, the board, a row that moves sideways) does not count.
 */
internal fun Modifier.pageSwipe(onLeft: () -> Unit, onRight: () -> Unit): Modifier = composed {
    val left = rememberUpdatedState(onLeft)
    val right = rememberUpdatedState(onRight)
    pointerInput(Unit) {
        val need = 64.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var used = down.isConsumed
            var done = false
            do {
                val event = awaitPointerEvent()
                val c = event.changes.firstOrNull { it.id == down.id } ?: break
                if (c.isConsumed) used = true
                val dx = c.position.x - down.position.x
                val dy = c.position.y - down.position.y
                if (!done && !used && abs(dx) >= need && abs(dx) > abs(dy) * 2f) {
                    done = true
                    if (dx < 0f) left.value() else right.value()
                }
            } while (event.changes.any { it.pressed })
        }
    }
}

/**
 * The Electrical page. [onTool] opens a calculator by its catalog link ("eng@23"), [onAll] the list of all electrical
 * calculators.
 */
@Composable
internal fun ElectricalHomeScreen(onBack: () -> Unit, onTool: (String) -> Unit, onAll: () -> Unit, onPage: (String) -> Unit) {
    // This page has no result picture; an older one from another tool is cleared
    ReportResult(null)
    val help = t(
        "Live circuit: drag the voltage or type the resistance of the load; the dots on the wire run with the current and the lamp glows with the power. House load: type the number, the watts and the hours a day of each appliance; the totals, the main current, a first size for the main breaker and the units of a month follow at once. The tiles open the electrical calculators. A sideways move over the page turns to Electronics (to the left) or back to Convert (to the right).",
        "লাইভ সার্কিট: ভোল্টেজ টানুন বা লোডের রেজিস্ট্যান্স লিখুন; তারের বিন্দুগুলো কারেন্ট অনুযায়ী চলে আর বাতি পাওয়ার অনুযায়ী জ্বলে। বাসার লোড: প্রতিটি যন্ত্রের সংখ্যা, ওয়াট ও দিনে কত ঘণ্টা চলে লিখুন; মোট লোড, মেইন কারেন্ট, মেইন ব্রেকারের প্রাথমিক মাপ ও মাসের ইউনিট সাথে সাথে আসে। টাইলগুলো ইলেকট্রিক্যাল ক্যালকুলেটর খোলে। পেজের উপর আঙুল পাশে টানলে Electronics (বাঁয়ে) বা Convert (ডানে) আসে।",
    )
    val exportPage = rememberChromePage()
    var live by remember { mutableStateOf(LiveVals(220.0, 0.0, 0.0, 0.0)) }
    var house by remember { mutableStateOf(LiveVals(220.0, 0.0, 0.0, 0.0)) }
    val safeLive = remember { SafeState() }
    val safeHouse = remember { SafeState() }
    val proEdit = remember { LabEdit() }
    // v0.1.354.1: a tap on an empty place of the page closes the number keypad (the Lab keypad and the keypad of a number box)
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LabEditPad(proEdit)
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background).exportPageRect(exportPage)
            .pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // v0.1.317: no row of page words; the four squares right of the download icon open the list of pages
        // v0.1.404 (sample E161): the light look has the big title and the three big cards; a card opens its section
        var section by remember { mutableStateOf<String?>(null) }
        if (WhiteLook.on) {
            androidx.activity.compose.BackHandler(enabled = section != null) { section = null }
            FluxPageHead(t("Electrical", "ইলেকট্রিক্যাল"), t("for a house, a circuit or a single part", "বাসা, সার্কিট বা একটা যন্ত্রের জন্য"), help, { exportPage.exportOpen = true })
        } else ToolHeader(t("Electrical", "ইলেকট্রিক্যাল"), onBack, help, onExport = { exportPage.exportOpen = true }, showBack = false, onPages = { PageChooser.show() }, oneBox = true)
        if (WhiteLook.on) Column(
            Modifier.weight(1f).fillMaxWidth().exportScrollBody(exportPage)
                .pointerInput(Unit) { detectTapGestures { proEdit.key = null; proEdit.text = ""; focusManager.clearFocus() } },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (section) {
                null -> {
                    FluxBigCard(listOf("M13 2L5 14h7l-1 8 8-12h-7z"), t("Live circuit", "লাইভ সার্কিট"), t("Drag the voltage, the lamp glows with the power.", "ভোল্টেজ টানুন, বাতি পাওয়ার অনুযায়ী জ্বলে।"), listOf("V", "A", "Ω", "W"), { section = "live" }, inset = 0.dp)
                    FluxBigCard(listOf("M4 11l8-7 8 7", "M6 10v10h12V10"), t("House load", "বাসার লোড"), t("Max demand, main breaker and the bill.", "সর্বোচ্চ চাহিদা, মেইন ব্রেকার ও বিল।"), listOf("kW", t("breaker", "ব্রেকার"), t("bill", "বিল")), { section = "house" }, inset = 0.dp)
                    FluxBigCard(listOf("M9 3h6", "M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"), t("Circuit Lab", "সার্কিট ল্যাব"), t("Mains to a lamp, block by block.", "উৎস থেকে বাতি, ব্লক ধরে ধরে।"), listOf("V", "A", t("good", "ঠিক")), { section = "lab" }, inset = 0.dp)
                    FluxSection(t("Everything electrical", "ইলেকট্রিক্যালের সব কিছু"), inset = 2.dp)
                    ElecToolTiles(onTool, onAll)
                    ReferenceNoteCard()
                }
                "live" -> {
                    FluxBackLine(t("Electrical", "ইলেকট্রিক্যাল"), { section = null }, inset = 0.dp)
                    LiveCircuitCard { live = it }
                    ProSections(live.volts, live.amps, live.watts, live.ohms, safeLive, proEdit, t("Live circuit ", "লাইভ সার্কিট ") + elecFmt(live.watts, 0) + " W", resistorCard = true)
                    ProCopyShare(t("OneMate live circuit: ", "OneMate লাইভ সার্কিট: ") + elecFmt(live.volts, 1) + " V, " + elecFmt(live.amps) + " A, " + elecFmt(live.watts, 0) + " W, " + elecFmt(live.ohms) + " Ω")
                }
                "house" -> {
                    FluxBackLine(t("Electrical", "ইলেকট্রিক্যাল"), { section = null }, inset = 0.dp)
                    HouseLoadCards { house = it }
                    ProCopyShare(t("OneMate house max demand ", "OneMate বাসার সর্বোচ্চ চাহিদা ") + elecFmt(house.watts, 0) + " W, " + elecFmt(house.amps, 1) + " A.")
                }
                else -> {
                    FluxBackLine(t("Electrical", "ইলেকট্রিক্যাল"), { section = null }, inset = 0.dp)
                    var labImport by remember { mutableStateOf<LabImport?>(null) }
                    RefButton(t("Import the load of the live circuit", "লাইভ সার্কিটের লোড ইমপোর্ট করুন"), {
                        labImport = LabImport(mapOf("res" to live.ohms, "lampV" to live.volts, "lampW" to live.watts))
                    }, filled = false)
                    LabPanel(LabOwn("ac", live.volts), proEdit, labImport) { }
                }
            }
            Spacer(Modifier.height(FluxBar.room))
        } else Column(
            Modifier.weight(1f).fillMaxWidth().exportScrollBody(exportPage)
                .pointerInput(Unit) { detectTapGestures { proEdit.key = null; proEdit.text = ""; focusManager.clearFocus() } },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiveCircuitCard { live = it }
            // v0.1.344: the Circuit Lab of the Ohm page; its mains block takes the volts of the live circuit
            ProFold(t("Circuit Lab", "সার্কিট ল্যাব"), t("mains, fuse, transformer, bridge, capacitor and the load: tap a block and type its value", "উৎস, ফিউজ, ট্রান্সফর্মার, ব্রিজ, ক্যাপাসিটর ও লোড: ব্লকে চাপ দিয়ে মান লিখুন")) {
                var labImport by remember { mutableStateOf<LabImport?>(null) }
                RefButton(t("Import the load of the live circuit", "লাইভ সার্কিটের লোড ইমপোর্ট করুন"), {
                    // the load of the live circuit as the resistor and as the lamp of the Lab
                    labImport = LabImport(mapOf("res" to live.ohms, "lampV" to live.volts, "lampW" to live.watts))
                }, filled = false)
                LabPanel(LabOwn("ac", live.volts), proEdit, labImport) { }
            }
            // v0.1.342: the sections of the Ohm page for this live circuit
            ProSections(live.volts, live.amps, live.watts, live.ohms, safeLive, proEdit, t("Live circuit ", "লাইভ সার্কিট ") + elecFmt(live.watts, 0) + " W", resistorCard = true)
            HouseLoadCards { house = it }
            ProCopyShare(
                t("OneMate live circuit: ", "OneMate লাইভ সার্কিট: ") + elecFmt(live.volts, 1) + " V, " + elecFmt(live.amps) + " A, " + elecFmt(live.watts, 0) + " W, " + elecFmt(live.ohms) + " Ω" +
                    t(". House max demand ", "। বাসার সর্বোচ্চ চাহিদা ") + elecFmt(house.watts, 0) + " W, " + elecFmt(house.amps, 1) + " A.",
            )
            // and for the whole house: its max demand
            // v0.1.402: in the light look the sections of the house are not shown again (the same cards are above, for the live
            // circuit); what the house needs from them (main cable, breaker, RCCB, SPD) is in the main board card of House load
            if (!WhiteLook.on) ProSections(house.volts, house.amps, house.watts, house.ohms, safeHouse, proEdit, t("House, max demand ", "বাসা, সর্বোচ্চ চাহিদা ") + elecFmt(house.watts, 0) + " W", cost = false)
            ElecToolTiles(onTool, onAll)
            ReferenceNoteCard()
            // v0.1.403: room for the floating menu bar of the light look
            Spacer(Modifier.height(if (WhiteLook.on) FluxBar.room else 16.dp))
        }
    }
    PageExportLayer(exportPage, "OneMate Electrical")
}

// ---------------------------------------------------------------------------------------------------------------------
// v0.1.400 (sample E152): the light look of the House load. A summary card on top (max demand, a bar of the load of
// each appliance, four tiles), the appliances as a clean list, quick add chips, and a bottom sheet to change one row.
// The demand rule, the supply and the bill settings open behind the gear. The dark look keeps the old cards.
// ---------------------------------------------------------------------------------------------------------------------

private val HouseInk = Color(0xFF142033)
private val HouseGrey = Color(0xFF52627A)
private val HouseTile = Color(0xFFEDF2F9)
private val HouseCard = Color(0xFFFFFFFE)
private val HouseTrack = Color(0xFFEEF0F3)
private val HouseRed = Color(0xFFD93025)
private val HouseRedSoft = Color(0xFFFDECEA)

/** The icon of an appliance: by its type, or by a word of its name for the "other" type. */
private fun houseIcon(item: LoadItem): List<String> {
    val n = item.name.lowercase(Locale.ROOT)
    fun has(vararg w: String) = w.any { it in n }
    return when {
        item.kind == 1 || has("light", "lamp", "লাইট", "বাতি") ->
            listOf("M9 18h6", "M10 21h4", "M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.3 1 2.1h5c0-.8.4-1.6 1-2.1A6 6 0 0 0 12 3z")
        item.kind == 4 || has("air con", "এসি", "heater", "হিটার") ->
            listOf("M12 3v18", "M4.2 7.5l15.6 9", "M4.2 16.5l15.6-9", "M9 4.5l3 2 3-2", "M9 19.5l3-2 3 2")
        has("fan", "ফ্যান") -> listOf("M12 12m-1.6 0a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0", "M12 10.4C11 7 11.5 3.5 14 3.5s2 4-.8 6.9", "M13.4 12.9c3.3 1 5.6 3.7 4.4 5.8s-4.6-.3-5.4-4.2", "M10.6 12.7c-2.4 2.5-5.7 3.6-6.9 1.5s2.5-3.9 6.4-3")
        has("fridge", "ফ্রিজ") -> listOf("M7 3h10a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M6 10h12", "M9 6v2", "M9 13v3")
        has("tv", "টিভি") -> listOf("M3 6h18v11H3z", "M8 21h8", "M12 17v4")
        item.kind == 6 || has("pump", "পাম্প", "motor", "মোটর") ->
            listOf("M12 12m-7 0a7 7 0 1 0 14 0a7 7 0 1 0-14 0", "M12 12m-2 0a2 2 0 1 0 4 0a2 2 0 1 0-4 0", "M12 5v3", "M12 16v3")
        item.kind == 3 || has("iron", "আয়রন", "cook", "রান্না", "oven", "ওভেন") -> listOf("M4 17h16l-2-7a3 3 0 0 0-3-2H8", "M4 17l2-6h4", "M8 20h10")
        item.kind == 5 -> listOf("M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z")
        else -> listOf("M8 3v5", "M16 3v5", "M6 8h12v3a6 6 0 0 1-12 0z", "M12 17v4")
    }
}

/** The summary card: max demand, the bar of each appliance, and four tiles. [onGear] opens the settings. */
@Composable
private fun HouseSummaryCard(
    used: Double, connected: Double, ruleName: String, watts: List<Double>, names: List<String>, colors: List<Color>,
    current: String, breaker: String, units: String, bill: String, gearOn: Boolean, onGear: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(HouseCard).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                BasicText(t("MAX DEMAND", "সর্বোচ্চ চাহিদা"), style = label(10, HouseGrey, FontWeight.SemiBold).copy(letterSpacing = 0.8.sp))
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicText(elecFmt(used / 1000.0), style = label(32, HouseInk, FontWeight.Bold))
                    BasicText(" kW", modifier = Modifier.padding(bottom = 5.dp), style = label(16, HouseGrey, FontWeight.SemiBold))
                }
                BasicText(
                    t("of ", "মোট ") + elecFmt(connected / 1000.0) + t(" kW connected · ", " kW সংযুক্তের · ") + ruleName,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, HouseGrey),
                )
            }
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(if (gearOn) WhiteLook.BlueDeep else WhiteLook.EqSoft).clickable(onClick = onGear),
                contentAlignment = Alignment.Center,
            ) {
                SvgIcon(
                    listOf("M12 9a3 3 0 1 0 0.01 0", "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"),
                    19.dp, if (gearOn) Color.White else WhiteLook.BlueDeep, 1.6f,
                )
            }
        }
        // The load of each appliance as one bar, in the colour of its row
        if (connected > 0.0) {
            Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                watts.forEachIndexed { i, w -> if (w > 0.0) Box(Modifier.weight(w.toFloat()).height(8.dp).background(colors[i % colors.size])) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                watts.forEachIndexed { i, w ->
                    if (w > 0.0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(colors[i % colors.size]))
                        BasicText(names[i].ifBlank { "–" } + " " + elecFmt(w / connected * 100.0, 0) + "%", maxLines = 1, style = label(10, HouseGrey))
                    }
                }
            }
        }
        @Composable
        fun RowScope.Tile(name: String, value: String) = Column(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(HouseTile).padding(horizontal = 11.dp, vertical = 8.dp),
        ) {
            BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(11, HouseGrey))
            BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(16, HouseInk, FontWeight.Bold))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(t("Main current", "মেইন কারেন্ট"), current)
            Tile(t("Main breaker", "মেইন ব্রেকার"), breaker)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(t("Units / month", "ইউনিট / মাস"), units)
            Tile(t("Bill / month", "বিল / মাস"), bill)
        }
    }
}

/** The list of appliances; a tap on a row calls [onOpen]. Quick add chips and the sample list under it. */
@Composable
private fun HouseListCard(
    rows: List<LoadItem>, watts: List<Double>, biggest: Double, colors: List<Color>,
    onOpen: (Int) -> Unit, onAdd: (LoadItem) -> Unit, onSample: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(HouseCard).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Appliances · ", "যন্ত্র · ") + rows.size, modifier = Modifier.weight(1f), style = label(15, HouseInk, FontWeight.Bold))
            BasicText(t("Sample list", "নমুনা তালিকা"), modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSample).padding(6.dp), style = label(12, WhiteLook.BlueDeep, FontWeight.SemiBold))
        }
        rows.forEachIndexed { i, item ->
            val c = colors[i % colors.size]
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpen(i) }.padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    SvgIcon(houseIcon(item), 20.dp, c, 1.7f)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(item.name.ifBlank { t("No name", "নাম নেই") }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(14, HouseInk, FontWeight.SemiBold))
                    BasicText(
                        elecFmt(elecNum(item.count)) + " × " + elecFmt(elecNum(item.watts)) + " W · " + elecFmt(elecNum(item.hours)) + t(" h/day", " ঘ/দিন"),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(11, HouseGrey),
                    )
                    Box(Modifier.fillMaxWidth().padding(top = 3.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(HouseTrack)) {
                        val f = (watts[i] / biggest).toFloat().coerceIn(0f, 1f)
                        if (f > 0f) Box(Modifier.fillMaxWidth(f).height(4.dp).background(c))
                    }
                }
                BasicText(elecFmt(watts[i], 0) + " W", maxLines = 1, style = label(14, HouseInk, FontWeight.Bold))
                SvgIcon(listOf("M9 6l6 6-6 6"), 16.dp, Color(0xFFB0B4BC), 2f)
            }
        }
        BasicText(t("QUICK ADD", "দ্রুত যোগ"), modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp), style = label(10, HouseGrey, FontWeight.SemiBold).copy(letterSpacing = 0.8.sp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                LoadItem(t("Light", "লাইট"), "1", "12", "6", 1),
                LoadItem(t("Fan", "ফ্যান"), "1", "75", "10"),
                LoadItem(t("AC", "এসি"), "1", "1200", "6", 4),
                LoadItem(t("Fridge", "ফ্রিজ"), "1", "150", "10"),
                LoadItem(t("Other", "অন্যান্য"), "1", "", "1"),
            ).forEach { item ->
                Row(
                    Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(WhiteLook.EqSoft).clickable { onAdd(item) }.padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SvgIcon(listOf("M12 5v14", "M5 12h14"), 14.dp, WhiteLook.BlueDeep, 2.2f)
                    BasicText(item.name, maxLines = 1, style = label(13, WhiteLook.BlueDeep, FontWeight.SemiBold))
                }
            }
        }
    }
}

/** A row of the edit sheet: a name, a − button, the value (typed with the phone keyboard), a + button. */
@Composable
private fun HouseStepRow(name: String, unit: String, value: String, onChange: (String) -> Unit, step: (Double, Boolean) -> Double) {
    val current = rememberUpdatedState(value)
    val apply = rememberUpdatedState(onChange)
    val rule = rememberUpdatedState(step)
    val scope = rememberCoroutineScope()
    fun bump(up: Boolean) { apply.value(elecFmt(rule.value(elecNum(current.value), up))) }
    @Composable
    fun Btn(up: Boolean) = Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(WhiteLook.EqSoft).pointerInput(up) {
            detectTapGestures(onPress = {
                bump(up)
                val job = scope.launch { delay(400); while (true) { bump(up); delay(90) } }
                tryAwaitRelease()
                job.cancel()
            })
        },
        contentAlignment = Alignment.Center,
    ) { SvgIcon(if (up) listOf("M12 5v14", "M5 12h14") else listOf("M5 12h14"), 16.dp, WhiteLook.BlueDeep, 2.2f) }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(name, modifier = Modifier.weight(1f), style = label(14, HouseInk, FontWeight.Medium))
        Btn(false)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = HouseInk, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            cursorBrush = SolidColor(WhiteLook.BlueDeep),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(92.dp),
            decorationBox = { inner ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { inner() }
                    if (unit.isNotEmpty()) BasicText(unit, style = label(10, HouseGrey))
                }
            },
        )
        Btn(true)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
}

/** A chip of the edit sheet. */
@Composable
private fun HouseChip(text: String, chosen: Boolean, onClick: () -> Unit) = Box(
    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (chosen) WhiteLook.EqSoft else HouseTile).clickable(onClick = onClick).padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, style = label(12, if (chosen) WhiteLook.BlueDeep else HouseInk, FontWeight.SemiBold)) }

/** The bottom sheet that changes one appliance. */
@Composable
private fun HouseEditSheet(
    item: LoadItem, color: Color, kindOrder: List<Int>, kindNames: List<String>,
    acTons: List<Double>, acPerTon: List<Double>, acClass: Int, acClassNames: List<String>, onAcClass: (Int) -> Unit,
    onChange: (LoadItem) -> Unit, onDelete: () -> Unit, onClose: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(HouseCard)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .imePadding().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFD5D8DD)))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        SvgIcon(houseIcon(item), 21.dp, color, 1.8f)
                    }
                    BasicTextField(
                        value = item.name, onValueChange = { onChange(item.copy(name = it.take(40))) }, singleLine = true,
                        textStyle = TextStyle(color = HouseInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                        cursorBrush = SolidColor(WhiteLook.BlueDeep),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Column {
                                Box { if (item.name.isEmpty()) BasicText(t("Name", "নাম"), style = label(16, HouseGrey)); inner() }
                                BasicText(t("tap the name to rename", "নাম বদলাতে নামে চাপুন"), style = label(11, HouseGrey))
                            }
                        },
                    )
                    BasicText(elecFmt(elecNum(item.count) * elecNum(item.watts), 0) + " W", style = label(16, HouseInk, FontWeight.Bold))
                }
                Spacer(Modifier.height(6.dp))
                HouseStepRow(t("How many", "কয়টি"), "", item.count, { onChange(item.copy(count = it.take(4))) }) { v, up -> if (up) v + 1.0 else (v - 1.0).coerceAtLeast(0.0) }
                HouseStepRow(t("Power", "পাওয়ার"), "W", item.watts, { onChange(item.copy(watts = it.take(6))) }) { v, up ->
                    if (up) v + (if (v >= 500.0) 50.0 else 10.0) else (v - (if (v > 500.0) 50.0 else 10.0)).coerceAtLeast(0.0)
                }
                HouseStepRow(t("Hours a day", "দিনে ঘণ্টা"), "h", item.hours, { onChange(item.copy(hours = it.take(4))) }) { v, up -> if (up) (v + 0.5).coerceAtMost(24.0) else (v - 0.5).coerceAtLeast(0.0) }
                Spacer(Modifier.height(12.dp))
                BasicText(t("TYPE", "ধরন"), style = label(10, HouseGrey, FontWeight.SemiBold).copy(letterSpacing = 0.8.sp))
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kindOrder.forEach { k -> HouseChip(kindNames[k], item.kind == k) { onChange(item.copy(kind = k)) } }
                }
                if (item.kind == 4) {
                    Spacer(Modifier.height(12.dp))
                    BasicText(t("AC SIZE (TON)", "এসির মাপ (টন)"), style = label(10, HouseGrey, FontWeight.SemiBold).copy(letterSpacing = 0.8.sp))
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        acTons.forEach { ton ->
                            val chosen = Math.abs(elecNum(item.watts) - ton * acPerTon[acClass]) < 1.0
                            HouseChip(if (ton == Math.floor(ton)) ton.toInt().toString() else ton.toString(), chosen) {
                                onChange(item.copy(watts = elecFmt(ton * acPerTon[acClass], 0).replace(",", "")))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        acClassNames.forEachIndexed { c, name -> HouseChip(name + " · " + elecFmt(acPerTon[c], 0) + " W", acClass == c) { onAcClass(c) } }
                    }
                    Spacer(Modifier.height(6.dp))
                    BasicText(
                        t("1 ton = 12,000 BTU/h of cooling. The watts per ton are typical estimates; the power on the nameplate of your AC is better.", "১ টন = ১২,০০০ BTU/h ঠান্ডা করার ক্ষমতা। টন প্রতি ওয়াট সাধারণ আন্দাজ; এসির গায়ে লেখা পাওয়ার থাকলে সেটাই ভালো।"),
                        style = label(11, HouseGrey),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(HouseRedSoft).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                        BasicText(t("Delete", "মুছুন"), style = label(15, HouseRed, FontWeight.SemiBold))
                    }
                    Box(Modifier.weight(1f).height(46.dp).whiteSoft(RoundedCornerShape(23.dp)).clip(RoundedCornerShape(23.dp)).background(WhiteLook.EqSoft).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        BasicText(t("Done", "ঠিক আছে"), style = label(15, WhiteLook.BlueDeep, FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}


/**
 * v0.1.402: the main board of the house in the light look: the main cable, the main breaker, the RCCB and the SPD for
 * the max demand. It keeps what the house sections under the page gave, which the light look no longer shows twice.
 */
@Composable
private fun HouseMainBoardCard(volt: Double, amp: Double, mainSize: Double?) {
    if (volt <= 0.0 || amp <= 0.0) return
    val ink = Color(0xFF142033)
    val grey = Color(0xFF52627A)
    val shape = RoundedCornerShape(18.dp)
    val breaker = mainSize ?: Double.NaN
    val wire = com.lantechbd.onemate.engine.SafeChoice.wire(if (breaker.isNaN()) amp else breaker, false, false, 0.0)
    val rcd = if (breaker.isNaN()) Double.NaN else com.lantechbd.onemate.engine.Protect.rcd(breaker)
    val rows = listOf(
        Triple(t("Main cable", "মেইন তার"), if (wire != null && !wire.tooBig) elecFmt(wire.minArea) + " mm²" else "—", t("copper, not below; one size up in a conduit", "তামা, এর নিচে নয়; কন্ডুইটে এক ধাপ মোটা")) to (Color(0xFFE8641B) to listOf("M4 18c4 0 4-12 8-12s4 12 8 12")),
        Triple(t("Main breaker", "মেইন ব্রেকার"), if (breaker.isNaN()) "—" else elecFmt(breaker, 0) + " A · 2P", t("MCB curve C, or MCCB above 100 A", "MCB কার্ভ C, ১০০ A-র উপরে MCCB")) to (Color(0xFF1E8E3E) to listOf("M6 3h12v18H6z", "M9 7h6v5H9z", "M12 15v3")),
        Triple("RCCB", "30 mA" + (if (rcd.isNaN()) "" else " · " + elecFmt(rcd, 0) + " A"), t("100 or 300 mA at the main for fire", "আগুনের জন্য মেইনে 100 বা 300 mA")) to (Color(0xFFD93025) to listOf("M12 3l8 4v5c0 5-3.5 8-8 9-4.5-1-8-4-8-9V7z", "M13 8l-3 5h4l-3 5")),
        Triple("SPD", "Type 2 · 1P+N", t("at the main board, against surges", "মেইন বোর্ডে, সার্জের বিরুদ্ধে")) to (Color(0xFF7B3FB5) to listOf("M13 2L5 14h7l-1 8 8-12h-7z")),
    )
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("MAIN BOARD FOR THIS HOUSE", "এই বাসার মেইন বোর্ড"), modifier = Modifier.weight(1f), style = label(10, grey, FontWeight.SemiBold))
            BasicText(elecFmt(amp, 1) + " A", style = label(11, grey, FontWeight.SemiBold))
        }
        rows.forEachIndexed { i, (text, look) ->
            val (c, icon) = look
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { SvgIcon(icon, 19.dp, c, 1.8f) }
                Column(Modifier.weight(1f)) {
                    BasicText(text.first, style = label(14, ink, FontWeight.SemiBold))
                    BasicText(text.third, style = label(10, grey))
                }
                BasicText(text.second, maxLines = 1, style = label(14, ink, FontWeight.Bold))
            }
        }
        BasicText(t("Careful general values. Have a licensed electrician check them.", "সাবধানি সাধারণ মান। লাইসেন্সধারী ইলেকট্রিশিয়ানকে দিয়ে দেখিয়ে নিন।"), style = label(11, grey))
    }
}
