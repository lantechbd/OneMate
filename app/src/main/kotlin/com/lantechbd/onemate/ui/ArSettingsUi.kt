package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.ArMath
import com.lantechbd.onemate.engine.MeasureMath
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * A small picture of the camera measuring screen that follows the options at once: dark or light buttons,
 * where Done sits, how high the ring is, how big the pin is, and the total at the top.
 */
@Composable
internal fun ArPreview(modifier: Modifier = Modifier) {
    val light = ArPrefs.light
    val ringPct = ArPrefs.ringPct
    val pinR = ArPrefs.pinRadiusDp() * 0.55f
    val ringR = ArPrefs.ringRadiusDp() * 0.55f
    val doneTop = ArPrefs.doneTop
    val total = ArPrefs.showTotal
    Canvas(modifier.width(215.dp).height(352.dp).clip(RoundedCornerShape(20.dp))) {
        val w = size.width
        val h = size.height
        val d = density
        drawRect(Color(0xFF6A6258))
        val glass = if (light) Color(0xEBF0F0F0) else Color(0xB31E1E1E)
        val ink = if (light) android.graphics.Color.parseColor("#1A1A1A") else android.graphics.Color.WHITE
        val amber = Color(0xFFFFB300)
        val p1 = Offset(w * 0.22f, h * 0.58f)
        val p2 = Offset(w * 0.74f, h * 0.575f)
        val ring = Offset(w * 0.5f, h * ringPct / 100f)
        drawLine(Color.White, p1, p2, strokeWidth = 3f * d)
        drawLine(Color.White, p2, ring, strokeWidth = 2f * d)
        listOf(p1, p2).forEach { p -> drawPinMark(ArPrefs.pinStyle, p, pinR * d, Color.White) }
        drawCircle(Color.White, ringR * d, ring, style = Stroke(width = 2f * d))
        drawCircle(Color.White, 2f * d, ring)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER
        }
        val nc = drawContext.canvas.nativeCanvas
        fun chip(text: String, cx: Float, cy: Float, bg: Color, color: Int, size: Float) {
            paint.textSize = size * d
            val tw = paint.measureText(text)
            val padX = 9f * d
            val hh = (size + 10f) * d
            drawRoundRect(bg, Offset(cx - tw / 2 - padX, cy - hh / 2), Size(tw + padX * 2, hh), CornerRadius(hh / 2, hh / 2))
            paint.color = color
            nc.drawText(text, cx, cy + paint.textSize * 0.35f, paint)
        }
        chip("20.3 cm", (p1.x + p2.x) / 2, p1.y - 22f * d, Color.White, android.graphics.Color.BLACK, 10f)
        if (total) chip("Total 20.3 cm", w / 2, 22f * d, glass, ink, 9f)
        chip(t("Add a point", "পয়েন্ট বসান"), w / 2, h * 0.76f, glass, ink, 10f)
        // Bottom controls follow the chosen look
        val st = ArPrefs.style
        val by = h * 0.88f
        val doneInk = android.graphics.Color.parseColor("#2A1D00")
        fun plus(cx: Float, cy: Float, r: Float) {
            drawCircle(glass, r, Offset(cx, cy))
            paint.color = ink; paint.textSize = 24f * d
            nc.drawText("+", cx, cy + 8f * d, paint)
        }
        when (st) {
            2, 6 -> {
                drawRoundRect(glass, Offset(w * 0.05f, h * 0.79f), Size(w * 0.9f, h * 0.19f), CornerRadius(18f * d, 18f * d))
                paint.color = ink; paint.textSize = 15f * d; paint.textAlign = android.graphics.Paint.Align.LEFT
                nc.drawText("20.3 cm", w * 0.09f, h * 0.835f, paint)
                paint.textAlign = android.graphics.Paint.Align.CENTER
                drawCircle(Color(0x33808080), w * 0.05f, Offset(w * 0.15f, h * 0.93f))
                plus(w * 0.5f, h * 0.93f, w * 0.06f)
                if (!doneTop) chip("✓ " + t("Done", "শেষ"), w * 0.8f, h * 0.93f, amber, doneInk, 10f)
            }
            3 -> {
                drawRoundRect(glass, Offset(w * 0.1f, h * 0.82f), Size(w * 0.8f, h * 0.13f), CornerRadius(30f * d, 30f * d))
                drawCircle(Color(0x33808080), w * 0.045f, Offset(w * 0.2f, h * 0.885f))
                plus(w * 0.5f, h * 0.885f, w * 0.055f)
                if (!doneTop) chip("✓", w * 0.78f, h * 0.885f, amber, doneInk, 10f)
            }
            4 -> {
                drawCircle(glass, w * 0.07f, Offset(w * 0.88f, h * 0.62f))
                plus(w * 0.88f, h * 0.74f, w * 0.085f)
                if (!doneTop) chip("✓", w * 0.88f, h * 0.86f, amber, doneInk, 10f)
            }
            else -> {
                drawCircle(glass, w * 0.065f, Offset(w * 0.13f, by))
                plus(w * 0.5f, by, w * 0.1f)
                if (!doneTop) chip("✓ " + t("Done", "শেষ"), w * 0.82f, by, amber, doneInk, 10f)
            }
        }
        if (st == 5) chip("20.3 cm", w / 2, 50f * d, glass, ink, 14f)
        if (doneTop) chip("✓ " + t("Done", "শেষ"), w * 0.78f, h * 0.13f, amber, doneInk, 10f)
    }
}

/** The name of a choice with a "default" tag when it is the first, default one. */
internal fun dflt(name: String, isDefault: Boolean): String = if (isDefault) name + " · " + t("default", "ডিফল্ট") else name

/** One chip per pin look (the default first); the picture above them changes at once. */
@Composable
internal fun ArPinStyleChips() {
    val context = LocalContext.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ArPrefs.PIN_STYLES.forEachIndexed { i, nameBn ->
            RefChip(dflt(t(nameBn.first, nameBn.second), i == 0), ArPrefs.pinStyle == i) { ArPrefs.pinStyle = i; ArPrefs.save(context) }
        }
    }
}

/** Magnifier strength chips (the default first). */
@Composable
internal fun ArLoupeChips() {
    val context = LocalContext.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ArPrefs.LOUPE_MAGS.forEachIndexed { i, m ->
            RefChip(dflt("${m.toInt()}×", i == 0), ArPrefs.loupeMag == i) { ArPrefs.loupeMag = i; ArPrefs.save(context) }
        }
    }
}

/** One chip per look; the picture above them changes at once. */
@Composable
internal fun ArStyleChips() {
    val context = LocalContext.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ArPrefs.STYLES.forEachIndexed { i, nameBn ->
            RefChip(dflt(t(nameBn.first, nameBn.second), i == 0), ArPrefs.style == i) { ArPrefs.style = i; ArPrefs.save(context) }
        }
    }
}

/** A caption, a 0..100 % bar and the value, for the sizes and heights in the camera settings sheet. */
@Composable
private fun ArBarRow(title: String, percent: Int, shown: String, onChange: (Int) -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText("$title: $shown", style = label(13, Color(0xFFBDBDBD), FontWeight.SemiBold))
        DragBar(percent / 100f, { onChange((it * 100f).toInt().coerceIn(0, 100)) }, onSave)
    }
}

/** The names of all length units, the common ones first and then A to Z. */
internal fun arUnitOrder(): List<String> =
    ArMath.orderUnits(MeasureMath.UNITS.map { it.first }, listOf("mm", "cm", "m", "in", "ft", "হাত", "গজ"))

/**
 * Every option of the camera measuring screen with the live picture above them; used inside the camera screen so that
 * nothing needs the Settings page. [onResetDone] is called after "Default all".
 */
@Composable
internal fun ArSettingsPanel(onResetDone: () -> Unit = {}) {
    val context = LocalContext.current
    ArPrefs.load(context)
    val dim = label(13, Color(0xFFBDBDBD), FontWeight.SemiBold)
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArPreview()
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(t("Look", "চেহারা"), style = dim)
            ArStyleChips()
            BasicText(t("Done button", "শেষ বাটন"), style = dim)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RefChip(dflt(t("Bottom", "নিচে"), true), !ArPrefs.doneTop) { ArPrefs.doneTop = false; ArPrefs.save(context) }
                RefChip(t("Top", "উপরে"), ArPrefs.doneTop) { ArPrefs.doneTop = true; ArPrefs.save(context) }
            }
            BasicText(t("Pin look", "পিনের ধরন"), style = dim)
            ArPinStyleChips()
            ArBarRow(t("Ring height", "রিং-এর উচ্চতা"), (ArPrefs.ringPct - 20) * 100 / 60, "${ArPrefs.ringPct}%", { ArPrefs.ringPct = 20 + it * 60 / 100 }) { ArPrefs.save(context) }
            RefButton(t("Centre the ring", "রিং কেন্দ্রে ফেরান"), { ArPrefs.recentre++ }, filled = false)
            ArBarRow(t("Ring size", "রিং-এর সাইজ"), ArPrefs.ringSize, "${ArPrefs.ringSize}%", { ArPrefs.ringSize = it }) { ArPrefs.save(context) }
            ArBarRow(t("Pin size", "পিনের সাইজ"), ArPrefs.pinPct, "${ArPrefs.pinPct}%", { ArPrefs.pinPct = it }) { ArPrefs.save(context) }
            BasicText(t("Unit", "ইউনিট"), style = dim)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                arUnitOrder().forEach { name ->
                    RefChip(name, ArPrefs.unitName == name) { ArPrefs.unitName = name; ArPrefs.save(context) }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RefChip(t("Total at the top", "উপরে মোট"), ArPrefs.showTotal) { ArPrefs.showTotal = !ArPrefs.showTotal; ArPrefs.save(context) }
                RefChip(t("Photo at every pin", "প্রতি পিনে ছবি"), ArPrefs.photos) { ArPrefs.photos = !ArPrefs.photos; ArPrefs.save(context) }
                RefChip(t("Pinch zoom", "পিঞ্চ জুম"), ArPrefs.pinchZoom) { ArPrefs.pinchZoom = !ArPrefs.pinchZoom; ArPrefs.save(context) }
                RefChip(t("Zoom slider", "জুম স্লাইডার"), ArPrefs.zoomSlider) { ArPrefs.zoomSlider = !ArPrefs.zoomSlider; ArPrefs.save(context) }
                RefChip(t("Phone tilt", "ফোনের কাত"), ArPrefs.showTilt) { ArPrefs.showTilt = !ArPrefs.showTilt; ArPrefs.save(context) }
                RefChip(t("Auto overview photo", "অটো পুরো-ছবি"), ArPrefs.autoShot) { ArPrefs.autoShot = !ArPrefs.autoShot; ArPrefs.save(context) }
                RefChip(t("Magnifier", "ম্যাগনিফায়ার"), ArPrefs.loupe) { ArPrefs.loupe = !ArPrefs.loupe; ArPrefs.save(context) }
                RefChip(t("Crop before save", "সেভের আগে ক্রপ"), ArPrefs.cropAsk) { ArPrefs.cropAsk = !ArPrefs.cropAsk; ArPrefs.save(context) }
            }
            if (ArPrefs.loupe) {
                BasicText(t("Magnifier strength", "ম্যাগনিফায়ারের মাত্রা"), style = dim)
                ArLoupeChips()
            }
            RefButton(
                if (confirm) t("Tap again to set all back to default", "আবার চাপুন: সব ডিফল্টে ফিরবে") else t("Default all", "সব ডিফল্ট"),
                { if (confirm) { ArPrefs.reset(context); confirm = false; onResetDone() } else confirm = true }, filled = confirm,
            )
        }
    }
}

/** The Measure group of the Settings page: the same options, with the live picture as the first row. */
@Composable
internal fun measureGroup(): SetGroup {
    val context = LocalContext.current
    ArPrefs.load(context)
    val icon = SettingsIcons.Measure
    return SetGroup(
        "measure", Words("Measure", "মাপ"), t("Camera measuring screen", "ক্যামেরা মাপের স্ক্রিন"), icon, Color(0xFF4DD0A8),
        reset = { ArPrefs.reset(context) },
        sections = listOf(
            SetSection(
                null,
                listOf(
                    SetRow.Block("arPreview", Words("Live preview", "লাইভ প্রিভিউ"), "") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ArPreview() }
                    },
                    SetRow.Block("arStyle", Words("Look", "চেহারা"), t(ArPrefs.STYLES[ArPrefs.style].first, ArPrefs.STYLES[ArPrefs.style].second), note = t("Pick a look; the picture above changes at once. Clear is the default.", "একটা চেহারা বাছুন; ওপরের ছবি সঙ্গে সঙ্গে বদলায়। ক্লিন ডিফল্ট।")) { ArStyleChips() },
                    SetRow.Options(
                        "arDone", Words("Done button", "শেষ বাটন"), listOf(dflt(t("Bottom", "নিচে"), true), t("Top", "উপরে")), if (ArPrefs.doneTop) 1 else 0,
                        note = t("Bottom is easier to reach with the thumb.", "নিচে থাকলে বুড়ো আঙুলে ছোঁয়া সহজ।"),
                    ) { ArPrefs.doneTop = it == 1; ArPrefs.save(context) },
                    SetRow.Block("arPinStyle", Words("Pin look", "পিনের ধরন"), t(ArPrefs.PIN_STYLES[ArPrefs.pinStyle].first, ArPrefs.PIN_STYLES[ArPrefs.pinStyle].second), note = t("The tip or the centre of every look is the exact spot that is measured.", "প্রতিটি ধরনের ডগা বা কেন্দ্রই মাপের আসল বিন্দু।")) {
                        ArPinStyleChips()
                    },
                    SetRow.Action("arRecentre", Words("Centre the ring", "রিং কেন্দ্রে ফেরান")) {
                        ArPrefs.recentre++
                        Toast.makeText(context, t("The ring is back in the middle.", "রিং মাঝখানে ফিরেছে।"), Toast.LENGTH_SHORT).show()
                    },
                    SetRow.Bar(
                        "arRing", Words("Ring height", "রিং-এর উচ্চতা"), (ArPrefs.ringPct - 20) * 100f / 60f,
                        { ArPrefs.ringPct = (20 + it * 0.6f).toInt().coerceIn(20, 80) }, { ArPrefs.save(context) },
                        note = t("How far from the top the aim ring starts (${ArPrefs.ringPct}%; 50% is the centre of the camera view). You can still drag it on the camera screen.", "রিং ওপর থেকে কতটা নিচে শুরু হবে (${ArPrefs.ringPct}%; ৫০% মানে ক্যামেরার মাঝখান)। ক্যামেরা স্ক্রিনে ধরে সরানোও যায়।"),
                    ),
                    SetRow.Bar(
                        "arRingSize", Words("Ring size", "রিং-এর সাইজ"), ArPrefs.ringSize.toFloat(),
                        { ArPrefs.ringSize = it.toInt().coerceIn(0, 100) }, { ArPrefs.save(context) },
                        note = t("0% smallest, 100% biggest (${ArPrefs.ringSize}%).", "০% সবচেয়ে ছোট, ১০০% সবচেয়ে বড় (${ArPrefs.ringSize}%)।"),
                    ),
                    SetRow.Bar(
                        "arPin", Words("Pin size", "পিনের সাইজ"), ArPrefs.pinPct.toFloat(),
                        { ArPrefs.pinPct = it.toInt().coerceIn(0, 100) }, { ArPrefs.save(context) },
                        note = t("0% smallest, 100% biggest (${ArPrefs.pinPct}%).", "০% সবচেয়ে ছোট, ১০০% সবচেয়ে বড় (${ArPrefs.pinPct}%)।"),
                    ),
                    SetRow.Block("arUnit", Words("Unit", "ইউনিট"), ArPrefs.unitName.ifEmpty { t("Last used", "শেষ ব্যবহার") }) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            arUnitOrder().forEach { name -> RefChip(name, ArPrefs.unitName == name) { ArPrefs.unitName = name; ArPrefs.save(context) } }
                        }
                    },
                    SetRow.Toggle("arTotal", Words("Total at the top", "উপরে মোট দৈর্ঘ্য"), ArPrefs.showTotal) { ArPrefs.showTotal = it; ArPrefs.save(context) },
                    SetRow.Toggle(
                        "arPhotos", Words("Photo at every pin", "প্রতি পিনে ছবি"), ArPrefs.photos,
                        note = t("Used for the result picture when no overview photo is taken. Stays on the phone.", "ওভারভিউ ছবি না তুললে ফলাফলের ছবির জন্য। ফোনেই থাকে।"),
                    ) { ArPrefs.photos = it; ArPrefs.save(context) },
                    SetRow.Toggle("arPinch", Words("Pinch zoom", "পিঞ্চ জুম"), ArPrefs.pinchZoom, note = t("Two fingers on the camera view.", "ক্যামেরা ভিউতে দুই আঙুলে।")) { ArPrefs.pinchZoom = it; ArPrefs.save(context) },
                    SetRow.Toggle("arZslider", Words("Zoom slider", "জুম স্লাইডার"), ArPrefs.zoomSlider, note = t("A slim slider that appears when you zoom.", "জুম করলে ভেসে ওঠা সরু স্লাইডার।")) { ArPrefs.zoomSlider = it; ArPrefs.save(context) },
                    SetRow.Toggle("arTilt", Words("Phone tilt", "ফোনের কাত"), ArPrefs.showTilt, note = t("Shows how the phone is tilted, and the angle at every pin in the result.", "ফোন কতটা কাত তা দেখায়, ফলাফলে প্রতি পিনের কোণও।")) { ArPrefs.showTilt = it; ArPrefs.save(context) },
                    SetRow.Toggle("arLoupe", Words("Magnifier", "ম্যাগনিফায়ার"), ArPrefs.loupe, note = t("A round magnifier above your finger while you drag a pin.", "পিন টানার সময় আঙুলের ওপরে গোল ম্যাগনিফায়ার।")) { ArPrefs.loupe = it; ArPrefs.save(context) },
                    SetRow.Block("arLoupeMag", Words("Magnifier strength", "ম্যাগনিফায়ারের মাত্রা"), "${ArPrefs.LOUPE_MAGS[ArPrefs.loupeMag].toInt()}×") { ArLoupeChips() },
                    SetRow.Toggle("arCrop", Words("Crop before save", "সেভের আগে ক্রপ"), ArPrefs.cropAsk, note = t("A crop frame opens before a picture is saved, so the empty edges can be cut.", "ছবি সেভের আগে ক্রপ-ফ্রেম খোলে, যাতে ফালতু কিনারা কেটে ফেলা যায়।")) { ArPrefs.cropAsk = it; ArPrefs.save(context) },
                    SetRow.Toggle("arAuto", Words("Auto overview photo", "অটো পুরো-ছবি"), ArPrefs.autoShot, note = t("After Done the whole-line picture is taken at once when every pin is in view.", "Done চাপলে সব পিন দেখা গেলে পুরো লাইনের ছবি নিজে থেকেই হয়।")) { ArPrefs.autoShot = it; ArPrefs.save(context) },
                    SetRow.Action("arCalib", Words("Reset calibration to ×1", "ক্যালিব্রেশন ×১ এ ফেরান")) {
                        ArCalib.resetCamera(context)
                        ArCalib.resetTilt(context)
                        Toast.makeText(context, t("Calibration reset.", "ক্যালিব্রেশন রিসেট হয়েছে।"), Toast.LENGTH_SHORT).show()
                    },
                ),
            ),
        ),
    )
}
