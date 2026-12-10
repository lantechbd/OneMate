package com.lantechbd.onemate.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import android.widget.Toast
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.ScanClean
import com.lantechbd.onemate.engine.TiltMath
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.cos
import kotlin.math.sin

private fun tiltPlain(v: Double, digits: Int = 2): String =
    BigDecimal(v).setScale(digits, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().let { if (it == "-0") "0" else it }

private fun tiltNum(text: String): Double? = ScanClean.bengaliDigits(text).trim().replace(',', '.').toDoubleOrNull()

/** The three jobs of the Tilt tool; the first is the default. */
private val TILT_MODES = listOf(
    Triple("Height", "উচ্চতা", 0),
    Triple("Distance", "দূরত্ব", 1),
    Triple("Slope", "ঢাল", 2),
)

/** Aim errors the estimate can assume, in degrees; the first is the default. */
private val TILT_ERRORS = listOf(0.5, 0.25, 1.0)

/**
 * Tilt tool: height, distance or slope from the angle of the phone. A live dial shows the angle, a ring shows when the phone
 * is held steady, and each capture uses the average of the last readings.
 */
@Composable
internal fun TiltMeasure(onUse: (String) -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val full = ArFull.on
    FullScreenBars(full)
    var mode by remember { mutableStateOf(0) }
    var hasSensor by remember { mutableStateOf(true) }
    var angle by remember { mutableStateOf(0f) }
    var steady by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf(0f) }
    val meter = remember { TiltMath.SteadyMeter() }
    val modeNow by androidx.compose.runtime.rememberUpdatedState(mode)
    var topDeg by remember { mutableStateOf<Double?>(null) }
    var bottomDeg by remember { mutableStateOf<Double?>(null) }
    var useEye by remember { mutableStateOf(false) }
    var eyeText by remember { mutableStateOf("") }
    var knownText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(MeasureMath.unitIndex(UiSettings.lengthUnit)) }
    var errIndex by remember { mutableStateOf(0) }
    var helpOpen by remember { mutableStateOf(false) }
    var nameText by remember { mutableStateOf("") }
    var held by remember { mutableStateOf<Double?>(null) }
    val saved = remember { mutableStateListOf<Pair<String, Double>>() }
    // Calibration: the zero errors of the sensor kept on the phone, the raw readings used to find them, and the cards
    var elevZero by remember { mutableStateOf(ArCalib.elevZero(context)) }
    var flatZero by remember { mutableStateOf(ArCalib.flatZero(context)) }
    val zeroElev by androidx.compose.runtime.rememberUpdatedState(elevZero)
    val zeroFlat by androidx.compose.runtime.rememberUpdatedState(flatZero)
    var rawElev by remember { mutableStateOf(0.0) }
    var rawFlat by remember { mutableStateOf(0.0) }
    var calOpen by remember { mutableStateOf(false) }
    var wallFirst by remember { mutableStateOf<Double?>(null) }
    var introOpen by remember { mutableStateOf(!ArCalib.tiltIntroShown(context)) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; ArFull.on = false }
    }
    // Live readings from the accelerometer, lightly smoothed; the angle depends on the mode
    DisposableEffect(Unit) {
        val manager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            var sx = 0.0; var sy = 0.0; var sz = 9.81; var first = true
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val k = if (first) 1.0 else 0.25
                    first = false
                    sx += (event.values[0] - sx) * k; sy += (event.values[1] - sy) * k; sz += (event.values[2] - sz) * k
                    val re = MeasureMath.elevationDegrees(sx, sy, sz)
                    val rf = TiltMath.flatTilt(sx, sy, sz)
                    rawElev = re
                    rawFlat = rf
                    val a = if (modeNow == 2) (rf - zeroFlat).coerceAtLeast(0.0) else com.lantechbd.onemate.engine.CalibMath.corrected(re, zeroElev)
                    meter.add(a)
                    angle = a.toFloat()
                    steady = meter.steady
                    quality = meter.quality.toFloat()
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose { manager.unregisterListener(listener) }
        }
    }
    if (!hasSensor) {
        BasicText(t("This phone has no tilt sensor, so this tool cannot work here.", "এই ফোনে টিল্ট সেন্সর নেই, তাই এই টুল এখানে চলবে না।"), style = label(14, GColors.TextSecondary))
        return
    }

    fun grab(): Double {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        return meter.average
    }
    fun reset() { topDeg = null; bottomDeg = null; held = null }

    val known = tiltNum(knownText)
    val eye = tiltNum(eyeText)
    val unitMm = MeasureMath.UNITS[unit].second
    val unitName = MeasureMath.UNITS[unit].first
    val err = TILT_ERRORS[errIndex]

    // Which step the person is on, for the step strip
    val steps: List<String> = when (mode) {
        0 -> listOf(t("Distance", "দূরত্ব"), t("Top", "মাথা"), if (useEye) t("Eye height", "চোখের উচ্চতা") else t("Bottom", "গোড়া"), t("Result", "ফল"))
        1 -> listOf(t("Height", "উচ্চতা"), t("Top", "মাথা"), t("Bottom", "গোড়া"), t("Result", "ফল"))
        else -> listOf(t("Lay phone", "ফোন রাখুন"), t("Hold", "ধরুন"), t("Result", "ফল"))
    }
    val stepNow: Int = when (mode) {
        0 -> if (known == null) 0 else if (topDeg == null) 1 else if (bottomDeg == null && !(useEye && eye != null)) 2 else 3
        1 -> if (known == null) 0 else if (topDeg == null) 1 else if (bottomDeg == null) 2 else 3
        else -> if (held == null) 0 else 2
    }

    // Result for the current mode, in millimetres for lengths
    var resultMm: Double? = null
    var rangeMm: DoubleArray? = null
    if (known != null) {
        val knownMm = known * unitMm
        val top = topDeg
        val bottom = bottomDeg
        if (mode == 0 && top != null) {
            if (useEye && eye != null) resultMm = TiltMath.heightWithEye(knownMm, top, eye * unitMm)
            else if (bottom != null) {
                resultMm = MeasureMath.heightFromAngles(knownMm, top, bottom)
                rangeMm = TiltMath.heightRange(knownMm, top, bottom, err)
            }
        } else if (mode == 1 && top != null && bottom != null) resultMm = MeasureMath.distanceFromAngles(knownMm, top, bottom)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (!full) TILT_MODES.forEachIndexed { i, m ->
            RefChip(dflt(t(m.first, m.second), i == 0), mode == i) { mode = i; reset(); meter.clear() }
        }
        if (!full) RefChip("?", helpOpen) { helpOpen = !helpOpen }
        if (!full) RefChip("⚙", calOpen) { calOpen = !calOpen }
        RefChip(if (full) t("Exit", "বের হন") else "⛶", false) { ArFull.on = !full }
    }

    // Step strip: the steps in a row, the current one lit
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEachIndexed { i, s ->
            val on = i == stepNow
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) GColors.Amber else GColors.SurfaceHigh).padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText("${i + 1} $s", style = label(11, if (on) GColors.Ink else if (i < stepNow) GColors.TextPrimary else GColors.TextSecondary, FontWeight.SemiBold)) }
        }
    }

    if (helpOpen && !full) TiltHelp(mode)
    if (introOpen && !full) {
        // First time: a short card on setting the sensor zero; "Later" keeps the normal reading
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(t("Set the sensor zero (once)", "সেন্সরের শূন্য ঠিক করুন (একবার)"), style = label(15, GColors.TextPrimary, FontWeight.Bold))
            BasicText(t("Phone sensors can be a little off. This takes half a minute and makes the angles more exact. You can skip it.", "ফোনের সেন্সরে সামান্য ভুল থাকতে পারে। আধা মিনিটে এটা ঠিক হয়, কোণ আরও নিখুঁত হয়। চাইলে বাদ দিতে পারেন।"), style = label(13, GColors.TextSecondary))
            HowToCard(howTiltCal())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(t("Later", "পরে"), { ArCalib.markTiltIntroShown(context); introOpen = false }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Set it now", "এখনই ঠিক করি"), { ArCalib.markTiltIntroShown(context); introOpen = false; calOpen = true }, modifier = Modifier.weight(1f))
            }
        }
    }
    if (calOpen && !full) {
        // The calibration card: the zero against a wall, the zero on a level table, and a reset
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(t("Calibration", "ক্যালিব্রেশন"), style = label(15, GColors.TextPrimary, FontWeight.Bold))
            BasicText(
                t("Height and Distance: zero ", "উচ্চতা ও দূরত্ব: শূন্য ") + tiltPlain(elevZero, 2) + "°   ·   " + t("Slope: zero ", "ঢাল: শূন্য ") + tiltPlain(flatZero, 2) + "°",
                style = label(13, GColors.TextSecondary),
            )
            HowToCard(howTiltCal())
            BasicText(t("1. For Height and Distance: press the back of the phone on a vertical wall.", "১. উচ্চতা ও দূরত্বের জন্য: ফোনের পেছন খাড়া দেয়ালে চেপে ধরুন।"), style = label(13, GColors.TextPrimary))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(if (wallFirst == null) "Capture 1" else "1: ${tiltPlain(wallFirst!!, 2)}°", { wallFirst = rawElev }, modifier = Modifier.weight(1f), filled = wallFirst == null)
                RefButton("Capture 2", {
                    val f = wallFirst
                    if (f == null) Toast.makeText(context, t("Capture 1 first.", "আগে Capture 1 করুন।"), Toast.LENGTH_SHORT).show()
                    else {
                        val z = com.lantechbd.onemate.engine.CalibMath.wallZero(f, rawElev)
                        if (kotlin.math.abs(z) > 5.0) Toast.makeText(context, t("The two readings differ too much. Try again against a flat wall.", "দুই রিডিংয়ে অনেক তফাত। সমতল দেয়ালে আবার চেষ্টা করুন।"), Toast.LENGTH_LONG).show()
                        else { ArCalib.setElevZero(context, z); elevZero = z; wallFirst = null; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    }
                }, modifier = Modifier.weight(1f))
            }
            BasicText(t("2. For Slope: lay the phone on a level table, then tap Set flat zero.", "২. ঢালের জন্য: ফোন সমতল টেবিলে শুইয়ে Set flat zero চাপুন।"), style = label(13, GColors.TextPrimary))
            RefButton("Set flat zero", {
                if (rawFlat > 5.0) Toast.makeText(context, t("The phone is not lying flat.", "ফোন সমতলে শোয়ানো নেই।"), Toast.LENGTH_SHORT).show()
                else { ArCalib.setFlatZero(context, rawFlat); flatZero = rawFlat; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            }, filled = false)
            RefButton(t("Reset zero to 0°", "শূন্য ০° এ ফেরান"), { ArCalib.resetTilt(context); elevZero = 0.0; flatZero = 0.0; wallFirst = null }, filled = false)
        }
    }

    // The live dial: a half circle from -90 (down) to +90 (up), the needle, the number, and a ring that fills when steady
    val ringColor = if (steady) GColors.Receive else GColors.Amber
    val trackColor = GColors.SurfaceHigh
    val tickColor = GColors.TextSecondary
    val needleColor = GColors.TextPrimary
    Box(Modifier.fillMaxWidth().height(if (full) 230.dp else 190.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxWidth().height(if (full) 230.dp else 190.dp)) {
            val cx = size.width / 2f
            val cy = size.height - 10.dp.toPx()
            val r = minOf(cx - 16.dp.toPx(), cy - 8.dp.toPx())
            val box = Size(r * 2, r * 2)
            val tl = Offset(cx - r, cy - r)
            drawArc(trackColor, 180f, 180f, false, tl, box, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
            drawArc(ringColor, 180f, 180f * quality.coerceIn(0f, 1f), false, tl, box, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
            // Ticks every 15 degrees; the level (0) mark is longer
            for (d in -90..90 step 15) {
                val a = Math.toRadians((-d).toDouble())
                val len = if (d == 0) 16.dp.toPx() else 9.dp.toPx()
                val p0 = Offset(cx + (r - 22.dp.toPx()) * cos(a).toFloat(), cy - (r - 22.dp.toPx()) * sin(a).toFloat())
                val p1 = Offset(cx + (r - 22.dp.toPx() - len) * cos(a).toFloat(), cy - (r - 22.dp.toPx() - len) * sin(a).toFloat())
                drawLine(tickColor, p0, p1, strokeWidth = if (d == 0) 3.dp.toPx() else 1.5.dp.toPx())
            }
            // The needle follows the angle only in the height and distance modes; in the slope mode it shows the tilt upward
            val shown = if (mode == 2) angle.coerceIn(0f, 90f) else angle.coerceIn(-90f, 90f)
            val na = Math.toRadians((-shown).toDouble())
            val tip = Offset(cx + (r - 30.dp.toPx()) * cos(na).toFloat(), cy - (r - 30.dp.toPx()) * sin(na).toFloat())
            drawLine(needleColor, Offset(cx, cy), tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(needleColor, 7.dp.toPx(), Offset(cx, cy))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 22.dp)) {
            BasicText("${tiltPlain(angle.toDouble(), 1)}°", style = label(40, GColors.TextPrimary, FontWeight.Bold))
            BasicText(
                if (steady) t("Steady — capture now", "স্থির — এখন ক্যাপচার করুন") else t("Hold still…", "স্থির ধরুন…"),
                style = label(13, if (steady) GColors.Receive else GColors.TextSecondary, FontWeight.Medium),
            )
        }
    }

    when (mode) {
        0, 1 -> {
            if (!full) {
                BasicText(if (mode == 0) t("Distance to the object", "জিনিসটির দূরত্ব") else t("Height of the object", "জিনিসটির উচ্চতা"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                RefField(knownText, { knownText = it.take(12) }, "0", keyboard = KeyboardType.Decimal)
                UnitChips2(unit) { unit = it }
                if (mode == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RefChip(dflt(t("Sight the bottom", "গোড়া তাক করব"), true), !useEye) { useEye = false; bottomDeg = null }
                        RefChip(t("Use my eye height", "চোখের উচ্চতা দেব"), useEye) { useEye = true; bottomDeg = null }
                    }
                    if (useEye) {
                        BasicText(t("Eye height above the bottom of the object", "জিনিসটির গোড়া থেকে আপনার চোখের উচ্চতা"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                        RefField(eyeText, { eyeText = it.take(10) }, "0", keyboard = KeyboardType.Decimal)
                    }
                }
            }
            val bottomLabel = if (mode == 0 && useEye) null else "Bottom"
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(if (topDeg == null) t("Capture top", "মাথা ক্যাপচার") else "Top ${tiltPlain(topDeg!!, 1)}°", { topDeg = grab() }, modifier = Modifier.weight(1f), filled = topDeg == null)
                if (bottomLabel != null) RefButton(if (bottomDeg == null) t("Capture bottom", "গোড়া ক্যাপচার") else "Bottom ${tiltPlain(bottomDeg!!, 1)}°", { bottomDeg = grab() }, modifier = Modifier.weight(1f), filled = bottomDeg == null)
            }
            val rm = resultMm
            if (known != null && topDeg != null && (bottomDeg != null || (mode == 0 && useEye && eye != null)) && rm == null) {
                BasicText(t("The top must be sighted higher than the bottom.", "মাথার কোণ গোড়ার কোণের চেয়ে ওপরে হতে হবে।"), style = label(14, GColors.TextSecondary))
            }
            if (rm != null) {
                TiltResultCard(
                    kind = if (mode == 0) t("Height", "উচ্চতা") else t("Distance", "দূরত্ব"), mm = rm, range = rangeMm, unit = unit,
                    name = nameText, onName = { nameText = it.take(30) },
                    onSave = { saved.add((nameText.ifBlank { (if (mode == 0) t("Height", "উচ্চতা") else t("Distance", "দূরত্ব")) + " " + (saved.size + 1) }) to rm); nameText = "" },
                    onUse = onUse,
                )
            }
        }
        else -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(if (held == null) t("Hold this angle", "এই কোণ ধরুন") else t("Hold again", "আবার ধরুন"), { held = grab() }, modifier = Modifier.weight(1f))
            }
            val h = held
            if (h != null) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("${tiltPlain(h, 1)}°", style = label(34, GColors.AmberText, FontWeight.Bold))
                    BasicText(t("Percent: ", "শতাংশ: ") + (TiltMath.percent(h)?.let { tiltPlain(it, 1) + " %" } ?: "—"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                    BasicText(t("Roof pitch: ", "ছাদের পিচ: ") + (TiltMath.riseIn12(h)?.let { tiltPlain(it, 1) + " : 12" } ?: "—"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                    BasicText(t("Ratio: ", "অনুপাত: ") + (TiltMath.runPerRise(h)?.let { "1 : " + tiltPlain(it, 1) } ?: t("level", "সমতল")), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                }
                RefButton(t("Use degrees in the calculator", "ক্যালকুলেটরে ডিগ্রি নিন"), { onUse(tiltPlain(h, 1)) })
                ReportResult(ResultData(
                    t("Measure", "মাপ"), t("Slope", "ঢাল"), emptyList(),
                    listOf(
                        t("Angle", "কোণ") to "${tiltPlain(h, 1)}°",
                        t("Percent", "শতাংশ") to (TiltMath.percent(h)?.let { tiltPlain(it, 1) + " %" } ?: "—"),
                        t("Roof pitch", "ছাদের পিচ") to (TiltMath.riseIn12(h)?.let { tiltPlain(it, 1) + " : 12" } ?: "—"),
                    ),
                ))
            }
        }
    }

    if (saved.isNotEmpty() && !full) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(t("Saved measures", "সংরক্ষিত মাপ"), style = label(13, GColors.TextSecondary, FontWeight.Bold))
            saved.forEach { (n, mm) -> BasicText("$n: ${tiltPlain(MeasureMath.inUnit(mm, unit))} $unitName", style = label(14, GColors.TextPrimary)) }
            BasicText(t("Total: ", "মোট: ") + tiltPlain(MeasureMath.inUnit(saved.sumOf { it.second }, unit)) + " " + unitName, style = label(15, GColors.AmberText, FontWeight.Bold))
            RefButton(t("Clear the list", "তালিকা মুছুন"), { saved.clear() }, filled = false)
        }
    }

    if (full) RefButton(t("Start again", "আবার শুরু"), { reset(); meter.clear() }, filled = false)
    else {
        RefButton(t("Start again", "আবার শুরু"), { reset(); meter.clear() }, filled = false)
        if (mode == 0) {
            BasicText(t("Aim error to assume", "ধরে নেওয়া তাকের ভুল"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TILT_ERRORS.forEachIndexed { i, e -> RefChip(dflt("±" + tiltPlain(e) + "°", i == 0), errIndex == i) { errIndex = i } }
            }
        }
        BasicText(
            t("Hold the phone upright, not flat. The result is only as exact as your aim; a small tilt of the hand changes it.", "ফোন সোজা ধরুন, শোয়ানো নয়। ফল আপনার তাকের মতোই নিখুঁত; হাত সামান্য কাঁপলেও বদলায়।"),
            style = label(12, GColors.TextSecondary),
        )
    }
}

@Composable
private fun UnitChips2(chosen: Int, onChoose: (Int) -> Unit) = UnitPicker(chosen, onChoose = onChoose)

/** The result with the chosen unit, the other way of writing it, the error range, and the buttons to name, save and use it. */
@Composable
private fun TiltResultCard(kind: String, mm: Double, range: DoubleArray?, unit: Int, name: String, onName: (String) -> Unit, onSave: () -> Unit, onUse: (String) -> Unit) {
    val shown = tiltPlain(MeasureMath.inUnit(mm, unit))
    val unitName = MeasureMath.UNITS[unit].first
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(kind, style = label(13, GColors.TextSecondary, FontWeight.Bold))
        BasicText("$shown $unitName", style = label(32, GColors.AmberText, FontWeight.Bold))
        BasicText(
            if (unit == MeasureMath.unitIndex("ft") || unit == MeasureMath.unitIndex("in")) tiltPlain(mm / 1000.0, 3) + " m" else TiltMath.feetInches(mm),
            style = label(14, GColors.TextSecondary),
        )
        if (range != null) {
            BasicText(
                t("Likely between ", "সম্ভাব্য সীমা ") + tiltPlain(MeasureMath.inUnit(range[0], unit)) + " – " + tiltPlain(MeasureMath.inUnit(range[2], unit)) + " $unitName",
                style = label(13, GColors.TextSecondary),
            )
        }
    }
    RefField(name, onName, t("Name (optional)", "নাম (ঐচ্ছিক)"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        RefButton(t("Save to list", "তালিকায় রাখুন"), onSave, modifier = Modifier.weight(1f), filled = false)
        RefButton(t("Use in the calculator", "ক্যালকুলেটরে নিন"), { onUse(shown) }, modifier = Modifier.weight(1f))
    }
    ReportResult(ResultData(
        t("Measure", "মাপ"), t("Tilt", "টিল্ট"), emptyList(),
        listOf(kind to "$shown $unitName") + (if (range != null) listOf(t("Likely range", "সম্ভাব্য সীমা") to tiltPlain(MeasureMath.inUnit(range[0], unit)) + " – " + tiltPlain(MeasureMath.inUnit(range[2], unit)) + " $unitName") else emptyList()),
    ))
}

/** A short explanation with a small drawing of what the angles mean. */
@Composable
private fun TiltHelp(mode: Int) {
    val line = GColors.TextPrimary
    val top = GColors.Amber
    val sub = GColors.TextSecondary
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val w = size.width
            val h = size.height
            val groundY = h - 12.dp.toPx()
            val personX = w * 0.18f
            val objX = w * 0.78f
            val eyeY = groundY - 42.dp.toPx()
            val topY = 14.dp.toPx()
            if (mode == 2) {
                // A slope with the phone lying on it and the angle at the foot
                drawLine(line, Offset(w * 0.15f, groundY), Offset(w * 0.85f, groundY), strokeWidth = 2.dp.toPx())
                drawLine(top, Offset(w * 0.15f, groundY), Offset(w * 0.85f, groundY - 55.dp.toPx()), strokeWidth = 4.dp.toPx())
                drawArc(sub, -38f, 38f, false, Offset(w * 0.15f - 30.dp.toPx(), groundY - 30.dp.toPx()), Size(60.dp.toPx(), 60.dp.toPx()), style = Stroke(2.dp.toPx()))
            } else {
                drawLine(line, Offset(w * 0.05f, groundY), Offset(w * 0.95f, groundY), strokeWidth = 2.dp.toPx())
                drawLine(line, Offset(objX, groundY), Offset(objX, topY), strokeWidth = 5.dp.toPx())
                drawCircle(line, 6.dp.toPx(), Offset(personX, eyeY))
                drawLine(line, Offset(personX, eyeY), Offset(personX, groundY), strokeWidth = 3.dp.toPx())
                drawLine(top, Offset(personX, eyeY), Offset(objX, topY), strokeWidth = 2.dp.toPx())
                drawLine(top, Offset(personX, eyeY), Offset(objX, groundY), strokeWidth = 2.dp.toPx())
                drawLine(sub, Offset(personX, eyeY), Offset(objX, eyeY), strokeWidth = 1.dp.toPx())
            }
        }
        BasicText(
            when (mode) {
                0 -> t("Stand a known distance from the object. Point the back of the phone at the top, then at the bottom, and capture each when the ring turns green. Or give your eye height and capture only the top.", "জিনিস থেকে জানা দূরত্বে দাঁড়ান। ফোনের পেছন মাথায়, তারপর গোড়ায় তাক করে রিং সবুজ হলে ক্যাপচার করুন। অথবা চোখের উচ্চতা দিয়ে শুধু মাথা ক্যাপচার করুন।")
                1 -> t("Know the height of the object? Capture its top and its bottom, and the distance to it is worked out.", "জিনিসটির উচ্চতা জানলে মাথা ও গোড়া ক্যাপচার করুন, দূরত্ব বের হবে।")
                else -> t("Lay the back of the phone flat on the slope (a roof, a ramp, a road). Wait for the ring to turn green and press Hold. You get degrees, percent, roof pitch and ratio.", "ফোনের পেছন ঢালের ওপর (ছাদ, র‍্যাম্প, রাস্তা) চেপে রাখুন। রিং সবুজ হলে Hold চাপুন। ডিগ্রি, শতাংশ, ছাদের পিচ ও অনুপাত পাবেন।")
            },
            style = label(13, GColors.TextSecondary),
        )
    }
}
