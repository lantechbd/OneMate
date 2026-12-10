package com.lantechbd.onemate.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** One step of a how-to: a short title, one line of words, and the number of the scene drawn for it. */
internal class HowStep(val title: String, val text: String, val scene: Int)

/** Colours the scenes draw with, taken from the app theme so they follow light and dark. */
internal class HowColors(val ink: Color, val sub: Color, val accent: Color, val ok: Color, val soft: Color, val ruler: Color)

private const val W = 320f
private const val H = 150f

internal fun clamp01(v: Float) = if (v < 0f) 0f else if (v > 1f) 1f else v
internal fun seg(p: Float, a: Float, b: Float) = clamp01((p - a) / (b - a))
internal fun ease(v: Float) = v * v * (3f - 2f * v)
internal fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

internal fun DrawScope.say(s: String, x: Float, y: Float, color: Color, size: Float = 11f, bold: Boolean = false) {
    drawIntoCanvas { c ->
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb(); textSize = size; isFakeBoldText = bold; textAlign = android.graphics.Paint.Align.CENTER
        }
        c.nativeCanvas.drawText(s, x, y, paint)
    }
}

internal fun DrawScope.phone(x: Float, y: Float, w: Float, h: Float, c: HowColors) {
    drawRoundRect(c.ink, Offset(x, y), Size(w, h), CornerRadius(6f), style = Stroke(2f))
    drawLine(c.ink, Offset(x + w * 0.38f, y + 5f), Offset(x + w * 0.62f, y + 5f), strokeWidth = 2f)
}

private fun DrawScope.rulerBar(x: Float, y: Float, w: Float, c: HowColors) {
    drawRect(c.ruler, Offset(x, y), Size(w, 22f))
    var i = 0
    while (i <= 14) {
        val tx = x + w * i / 14f
        drawLine(c.sub, Offset(tx, y), Offset(tx, y + if (i % 2 == 0) 12f else 7f), strokeWidth = 1f)
        i++
    }
}

private fun DrawScope.pinMark(x: Float, y: Float, color: Color) {
    drawCircle(color, 7f, Offset(x, y), style = Stroke(2f))
    drawCircle(color, 2f, Offset(x, y))
}

private fun DrawScope.ringMark(x: Float, y: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.35f), 10.5f, Offset(x, y), style = Stroke(4f))
    drawCircle(color, 10f, Offset(x, y), style = Stroke(2.2f))
    drawCircle(color, 2f, Offset(x, y))
}

private fun DrawScope.screen(c: HowColors) {
    drawRoundRect(c.soft, Offset(70f, 8f), Size(180f, 134f), CornerRadius(10f))
    drawRoundRect(c.ink, Offset(70f, 8f), Size(180f, 134f), CornerRadius(10f), style = Stroke(2f))
}

private fun DrawScope.roundButton(x: Float, y: Float, press: Float, c: HowColors) {
    drawCircle(c.ink, 11f, Offset(x, y), style = Stroke(2.2f))
    drawCircle(c.accent, 7f * (1f - 0.25f * press), Offset(x, y))
}

private fun DrawScope.scene(id: Int, p: Float, c: HowColors) {
    when (id) {
        // Calibration with a ruler: lay it flat, hold the phone 40 cm or more away
        0 -> {
            rulerBar(60f, 118f, 200f, c)
            val bob = 3f * sin(p * 2f * PI.toFloat())
            phone(135f, 10f + bob, 50f, 70f, c)
            drawLine(c.sub, Offset(160f, 84f + bob), Offset(160f, 114f), strokeWidth = 1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            say("40 cm+", 205f, 100f, c.accent, 12f, true)
            if (p > 0.6f) ringMark(160f, 129f, c.ok)
        }
        1 -> {
            screen(c)
            rulerBar(85f, 70f, 150f, c)
            val rx = mix(160f, 85f, ease(seg(p, 0f, 0.6f)))
            if (p < 0.6f) ringMark(rx, 81f, c.sub) else { pinMark(85f, 81f, c.accent); say("0", 85f, 66f, c.accent, 11f, true) }
        }
        2 -> {
            screen(c)
            rulerBar(85f, 70f, 150f, c)
            val rx = mix(85f, 235f, ease(seg(p, 0f, 0.7f)))
            drawLine(c.accent, Offset(85f, 81f), Offset(rx, 81f), strokeWidth = 2.2f)
            pinMark(85f, 81f, c.accent)
            if (p < 0.7f) ringMark(rx, 81f, c.sub) else { pinMark(235f, 81f, c.accent); say("10 in", 160f, 58f, c.accent, 14f, true) }
        }
        3 -> {
            drawRoundRect(c.soft, Offset(60f, 12f), Size(200f, 126f), CornerRadius(10f))
            drawRoundRect(c.ink, Offset(60f, 12f), Size(200f, 126f), CornerRadius(10f), style = Stroke(2f))
            say(t("The app shows 10 in", "অ্যাপ দেখাচ্ছে ১০ ইঞ্চি"), 160f, 38f, c.sub, 12f)
            drawRoundRect(c.ink, Offset(110f, 50f), Size(100f, 28f), CornerRadius(6f), style = Stroke(1.5f))
            if (p > 0.25f) say(t("Ruler: 8 in", "স্কেলে: ৮ ইঞ্চি"), 160f, 69f, c.ink, 13f, true)
            if (p > 0.6f) say(t("Saved  ×0.80", "সেভ হলো  ×০.৮০"), 160f, 112f, c.ok, 14f, true)
        }
        // Camera measure: aim, press the round button, move, press again
        4 -> {
            screen(c)
            drawLine(c.sub, Offset(100f, 110f), Offset(160f, 75f), strokeWidth = 2f)
            drawLine(c.sub, Offset(160f, 75f), Offset(225f, 110f), strokeWidth = 2f)
            drawLine(c.sub, Offset(160f, 75f), Offset(160f, 35f), strokeWidth = 2f)
            val wob = 9f * sin(p * 14f) * (1f - seg(p, 0.1f, 0.65f))
            ringMark(160f + wob, 75f + wob * 0.5f, if (p > 0.65f) c.ok else c.sub)
        }
        5 -> {
            screen(c)
            drawLine(c.sub, Offset(100f, 110f), Offset(160f, 75f), strokeWidth = 2f)
            drawLine(c.sub, Offset(160f, 75f), Offset(225f, 110f), strokeWidth = 2f)
            ringMark(160f, 75f, c.ok)
            val press = if (p in 0.3f..0.55f) 1f else 0f
            roundButton(160f, 124f, press, c)
            if (p > 0.45f) { pinMark(160f, 75f, c.accent); say(t("pin", "পিন"), 160f, 58f, c.accent, 11f, true) }
        }
        6 -> {
            screen(c)
            val rx = mix(160f, 215f, ease(seg(p, 0f, 0.6f)))
            drawLine(c.accent, Offset(110f, 80f), Offset(rx, 80f), strokeWidth = 2.2f)
            pinMark(110f, 80f, c.accent)
            if (p < 0.6f) ringMark(rx, 80f, c.sub) else { pinMark(215f, 80f, c.accent); say("30 cm", 162f, 62f, c.accent, 14f, true) }
            roundButton(160f, 124f, if (p in 0.62f..0.75f) 1f else 0f, c)
        }
        // Walk with GPS: wait for a good signal, walk, stop and save
        7 -> {
            val bars = listOf(14f, 26f, 38f)
            for (i in 0..2) {
                val on = p > 0.15f + i * 0.2f
                drawRect(if (on) c.ok else c.soft, Offset(130f + i * 22f, 100f - bars[i]), Size(14f, bars[i]))
            }
            val a = p * 2f * PI.toFloat()
            drawCircle(c.accent, 4f, Offset(160f + 55f * cos(a), 62f + 22f * sin(a)))
            if (p > 0.8f) say(t("Good", "ভালো"), 160f, 125f, c.ok, 15f, true)
        }
        8 -> {
            val pts = listOf(Offset(30f, 112f), Offset(95f, 70f), Offset(160f, 98f), Offset(225f, 45f), Offset(292f, 62f))
            val lens = pts.zipWithNext { a, b -> (b - a).getDistance() }
            val total = lens.sum()
            var want = ease(seg(p, 0f, 0.9f)) * total
            var cur = pts[0]
            for (i in 0 until pts.size - 1) {
                val use = minOf(want, lens[i])
                val k = if (lens[i] > 0f) use / lens[i] else 0f
                val to = Offset(mix(pts[i].x, pts[i + 1].x, k), mix(pts[i].y, pts[i + 1].y, k))
                drawLine(c.accent, pts[i], to, strokeWidth = 3f)
                cur = to
                want -= use
                if (want <= 0f) break
            }
            drawCircle(c.ink, 5f, cur)
            say("%d m".format((ease(seg(p, 0f, 0.9f)) * 120f).toInt()), 160f, 24f, c.ink, 16f, true)
        }
        9 -> {
            val pulse = 1f + 0.06f * sin(p * 14f)
            scale(pulse, Offset(160f, 55f)) {
                drawRoundRect(c.accent, Offset(110f, 38f), Size(100f, 34f), CornerRadius(8f))
            }
            say("Stop", 160f, 61f, Color.White, 14f, true)
            if (p > 0.5f) {
                val k = ease(seg(p, 0.5f, 0.8f))
                drawRoundRect(c.soft, Offset(90f, mix(160f, 92f, k)), Size(140f, 40f), CornerRadius(8f))
                say(t("Saved", "সেভ হলো"), 160f, mix(180f, 117f, k), c.ok, 14f, true)
            }
        }
        // Photo measure: a known object beside the target, then four taps
        10 -> {
            drawLine(c.sub, Offset(20f, 125f), Offset(300f, 125f), strokeWidth = 2f)
            drawRoundRect(c.accent, Offset(40f, 85f), Size(70f, 40f), CornerRadius(4f), style = Stroke(2f))
            say("85.6 mm", 75f, 105f, c.accent, 11f, true)
            drawRoundRect(c.ink, Offset(150f, 62f), Size(120f, 63f), CornerRadius(4f), style = Stroke(2f))
            val a = ease(seg(p, 0f, 0.5f))
            drawCircle(c.ink, 9f, Offset(160f, mix(-10f, 18f, a)), style = Stroke(2f))
            drawLine(c.sub, Offset(160f, 30f), Offset(160f, 56f), strokeWidth = 1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            say(t("straight on, same plane", "সোজাসুজি, একই সমতলে"), 215f, 42f, c.sub, 11f)
        }
        11 -> {
            drawRoundRect(c.soft, Offset(30f, 10f), Size(260f, 130f), CornerRadius(8f))
            drawRoundRect(c.accent, Offset(50f, 70f), Size(70f, 40f), CornerRadius(4f), style = Stroke(2f))
            drawRoundRect(c.ink, Offset(160f, 50f), Size(110f, 60f), CornerRadius(4f), style = Stroke(2f))
            if (p > 0.15f) pinMark(50f, 90f, c.accent)
            if (p > 0.5f) {
                drawLine(c.accent, Offset(50f, 90f), Offset(120f, 90f), strokeWidth = 2f)
                pinMark(120f, 90f, c.accent)
                say("85.6 mm", 85f, 66f, c.accent, 12f, true)
            }
        }
        12 -> {
            drawRoundRect(c.soft, Offset(30f, 10f), Size(260f, 130f), CornerRadius(8f))
            drawRoundRect(c.accent, Offset(50f, 70f), Size(70f, 40f), CornerRadius(4f), style = Stroke(2f))
            drawRoundRect(c.ink, Offset(160f, 50f), Size(110f, 60f), CornerRadius(4f), style = Stroke(2f))
            drawLine(c.accent, Offset(50f, 90f), Offset(120f, 90f), strokeWidth = 2f)
            pinMark(50f, 90f, c.accent); pinMark(120f, 90f, c.accent)
            val blue = Color(0xFF4FC3F7)
            if (p > 0.15f) pinMark(160f, 80f, blue)
            if (p > 0.5f) {
                drawLine(blue, Offset(160f, 80f), Offset(270f, 80f), strokeWidth = 2f)
                pinMark(270f, 80f, blue)
            }
            if (p > 0.75f) say("134 mm", 215f, 38f, blue, 14f, true)
        }
        // Tilt: aim at the top, aim at the bottom, get the height
        13, 14, 15 -> {
            val gy = 125f
            drawLine(c.sub, Offset(20f, gy), Offset(300f, gy), strokeWidth = 2f)
            drawLine(c.ink, Offset(250f, gy), Offset(250f, 28f), strokeWidth = 5f)
            val eye = Offset(50f, 85f)
            drawCircle(c.ink, 6f, eye)
            drawLine(c.ink, Offset(50f, 91f), Offset(50f, gy), strokeWidth = 3f)
            drawLine(c.sub, eye, Offset(250f, 85f), strokeWidth = 1f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
            val topT = Offset(250f, 28f)
            val botT = Offset(250f, gy)
            if (id == 13 || id == 15) {
                val k = ease(seg(p, 0f, 0.6f))
                drawLine(c.accent, eye, Offset(mix(50f, topT.x, k), mix(85f, topT.y, k)), strokeWidth = 2.2f)
                if (p > 0.6f || id == 15) say("+38°", 105f, 70f, c.accent, 13f, true)
            }
            if (id == 14 || id == 15) {
                val k = if (id == 15) 1f else ease(seg(p, 0f, 0.6f))
                drawLine(c.ok, eye, Offset(mix(50f, botT.x, k), mix(85f, botT.y, k)), strokeWidth = 2.2f)
                if (p > 0.6f || id == 15) say("−10°", 105f, 106f, c.ok, 13f, true)
            }
            if (id == 15) {
                drawLine(c.ink, Offset(272f, 28f), Offset(272f, gy), strokeWidth = 1.5f)
                say("H = 12.4 m", 255f, 20f, c.ink, 14f, true)
            }
            say("d", 150f, 140f, c.sub, 11f)
        }
        16 -> {
            drawLine(c.sub, Offset(30f, 120f), Offset(285f, 120f), strokeWidth = 1.5f)
            drawLine(c.ink, Offset(30f, 120f), Offset(285f, 60f), strokeWidth = 3f)
            val ang = Math.toDegrees(atan2(60.0, 255.0)).toFloat()
            val k = ease(seg(p, 0f, 0.4f))
            rotate(-ang * k, Offset(150f, 92f)) { drawRoundRect(c.accent, Offset(122f, 72f), Size(56f, 28f), CornerRadius(4f), style = Stroke(2.5f)) }
            if (p > 0.4f) say("13°", 80f, 112f, c.accent, 13f, true)
            if (p > 0.6f) say("23 %   ·   " + t("pitch 2.8 : 12", "পিচ ২.৮ : ১২"), 190f, 140f, c.ink, 12f, true)
        }
        // Tilt zero: against a vertical wall, then turned round
        17, 18 -> {
            val wallX = if (id == 17) 240f else 80f
            drawLine(c.ink, Offset(wallX, 8f), Offset(wallX, 142f), strokeWidth = 5f)
            val px = if (id == 17) 196f else 88f
            phone(px, 30f, 40f, 90f, c)
            val grow = ease(seg(p, 0f, 0.5f))
            say(if (id == 17) "+0.8°" else "−0.4°", if (id == 17) 150f else 170f, 80f, c.accent, 14f * (0.6f + 0.4f * grow), true)
            say(if (id == 17) t("back on the wall", "পেছন দেয়ালে") else t("screen on the wall", "স্ক্রিন দেয়ালে"), 160f, 145f, c.sub, 11f)
            if (id == 18 && p > 0.55f) say(t("zero = 0.6°", "শূন্য = ০.৬°"), 215f, 60f, c.ok, 14f, true)
        }
        else -> sceneMore(id, p, c)
    }
}

/**
 * A how-to drawn in code, with no video or picture file: the steps play one after the other, each for about three seconds,
 * a tap moves to the next, and the words follow the language of the app.
 */
@Composable
internal fun HowToCard(steps: List<HowStep>, modifier: Modifier = Modifier) {
    if (steps.isEmpty()) return
    var step by remember { mutableStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(step, steps.size) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(3200, easing = LinearEasing))
        delay(350)
        step = (step + 1) % steps.size
    }
    val colors = HowColors(GColors.TextPrimary, GColors.TextSecondary, GColors.AmberText, GColors.Receive, GColors.SurfaceHigh, Color(0x40FFB300))
    val now = steps[step.coerceIn(0, steps.lastIndex)]
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable { step = (step + 1) % steps.size }.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val k = size.width / W
            val dy = (size.height - H * k) / 2f
            translate(0f, dy) {
                scale(k, Offset.Zero) { scene(now.scene, progress.value, colors) }
            }
        }
        BasicText("${step + 1}. ${now.title}", style = label(15, GColors.TextPrimary, FontWeight.Bold))
        BasicText(now.text, style = label(13, GColors.TextSecondary))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            steps.indices.forEach { i -> Box(Modifier.size(8.dp).clip(CircleShape).background(if (i == step) GColors.Amber else GColors.SurfaceHigh)) }
        }
    }
}

/** A named how-to of a page: the title shown in the list of videos, and its steps. */
internal class HowEntry(val title: String, val steps: List<HowStep>)

/** The list of the how-to videos of a page; touching a title plays it. [onClose] leaves the list. */
@Composable
internal fun HowListDialog(entries: List<HowEntry>, onClose: () -> Unit) {
    var picked by remember { mutableStateOf(if (entries.size == 1) 0 else -1) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Background).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (picked < 0) {
                BasicText(t("How to use", "কীভাবে ব্যবহার করবেন"), style = label(18, GColors.TextPrimary, FontWeight.Bold))
                entries.forEachIndexed { i, e ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).clickable { picked = i }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M10 8.5l5.5 3.5-5.5 3.5z"), 22.dp, GColors.AmberText, 1.8f)
                        BasicText(e.title, modifier = Modifier.weight(1f), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                    }
                }
                RefButton(t("Close", "বন্ধ"), onClose, filled = false)
            } else {
                val e = entries[picked.coerceIn(0, entries.lastIndex)]
                BasicText(e.title, style = label(17, GColors.TextPrimary, FontWeight.Bold))
                HowToCard(e.steps)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (entries.size > 1) RefButton(t("All videos", "সব ভিডিও"), { picked = -1 }, modifier = Modifier.weight(1f), filled = false)
                    RefButton(t("Close", "বন্ধ"), onClose, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// The step lists of the Measure tabs (words follow the app language when these are called)
internal fun howCalCamera(): List<HowStep> = listOf(
    HowStep(t("Lay a ruler flat", "স্কেল সমতলে রাখুন"), t("Hold the phone 40 cm or more above it. A green ring means good.", "ফোন ৪০ সেমি বা বেশি ওপরে ধরুন। রিং সবুজ হলে ঠিক আছে।"), 0),
    HowStep(t("Pin the start", "স্টার্ট পিন দিন"), t("Bring the ring to a mark on the ruler (the 0 mark) and press the round button.", "রিং স্কেলের একটা দাগে (০ দাগ) এনে গোল বাটন চাপুন।"), 1),
    HowStep(t("Pin the end", "এন্ড পিন দিন"), t("Pin a mark at least 20 cm away. A longer span gives a better result.", "কমপক্ষে ২০ সেমি দূরের দাগে পিন দিন। লম্বা হলে ফল ভালো।"), 2),
    HowStep(t("Type the real value", "আসল মান লিখুন"), t("If the ruler says something else, type it. The phone keeps the ratio from then on.", "স্কেলে অন্য মান থাকলে লিখুন। ফোন সেই অনুপাত মনে রাখবে।"), 3),
)

internal fun howCamera(): List<HowStep> = listOf(
    HowStep(t("Aim", "তাক করুন"), t("Point the camera at a flat, well-lit surface and wait for the ring to turn green.", "সমতল, আলোকিত তলে ক্যামেরা ধরে রিং সবুজ হওয়ার অপেক্ষা করুন।"), 4),
    HowStep(t("Pin the start", "স্টার্ট পিন"), t("Press the round button to drop the first pin.", "গোল বাটন চেপে প্রথম পিন বসান।"), 5),
    HowStep(t("Move and pin again", "সরে গিয়ে আবার পিন"), t("Walk to the other end and press again. The length shows at once.", "অন্য প্রান্তে গিয়ে আবার চাপুন। মাপ সঙ্গে সঙ্গে দেখাবে।"), 6),
)

internal fun howWalk(): List<HowStep> = listOf(
    HowStep(t("Wait for a good signal", "ভালো সিগন্যালের অপেক্ষা"), t("Go outdoors and wait until the signal says Good.", "খোলা জায়গায় গিয়ে সিগন্যাল Good হওয়া পর্যন্ত অপেক্ষা করুন।"), 7),
    HowStep(t("Start and walk", "Start চেপে হাঁটুন"), t("Walk along the line at a steady pace. The distance adds up as you go.", "সমান গতিতে রেখা ধরে হাঁটুন। দূরত্ব নিজে নিজে যোগ হবে।"), 8),
    HowStep(t("Stop and save", "Stop করে সেভ"), t("Press Stop at the end, then Save to keep this walk.", "শেষে Stop চেপে Save করুন, হাঁটাটা জমা থাকবে।"), 9),
)

internal fun howPhoto(): List<HowStep> = listOf(
    HowStep(t("Put a known object beside it", "পাশে জানা মাপের জিনিস রাখুন"), t("A bank card or a sheet of A4, in the same flat plane. Shoot straight on.", "ব্যাংক কার্ড বা A4 কাগজ, একই সমতলে। সোজাসুজি ছবি তুলুন।"), 10),
    HowStep(t("Tap the two ends of the known object", "জানা জিনিসের দুই প্রান্তে ট্যাপ"), t("Zoom in for the exact edge. Drag a pin to correct it.", "ঠিক কিনারার জন্য জুম করুন। পিন টেনে ঠিক করুন।"), 11),
    HowStep(t("Tap the two ends of the thing", "যা মাপবেন তার দুই প্রান্তে ট্যাপ"), t("The length appears at once, in the unit you choose.", "আপনার বাছা ইউনিটে মাপ সঙ্গে সঙ্গে আসবে।"), 12),
)

internal fun howTilt(): List<HowStep> = listOf(
    HowStep(t("Aim at the top", "মাথায় তাক করুন"), t("Stand a known distance away, hold still until the ring turns green, then capture.", "জানা দূরত্বে দাঁড়ান, রিং সবুজ হলে ক্যাপচার করুন।"), 13),
    HowStep(t("Aim at the bottom", "গোড়ায় তাক করুন"), t("Capture the bottom too. Or give your eye height and skip this step.", "গোড়াও ক্যাপচার করুন। অথবা চোখের উচ্চতা দিয়ে এই ধাপ বাদ দিন।"), 14),
    HowStep(t("Read the height", "উচ্চতা দেখুন"), t("The height comes with a likely range.", "উচ্চতার সঙ্গে সম্ভাব্য সীমাও আসে।"), 15),
    HowStep(t("Slope: lay the phone on it", "ঢাল: ফোন শুইয়ে রাখুন"), t("Use the Slope mode for a roof, a ramp or a road: degrees, percent and pitch.", "ছাদ, র‍্যাম্প বা রাস্তার জন্য Slope মোড: ডিগ্রি, শতাংশ ও পিচ।"), 16),
)

/** The videos of the Measure page; the ones of the open tab come first. */
internal fun howEntriesMeasure(tab: Int): List<HowEntry> {
    val cam = listOf(
        HowEntry(t("Camera: how to measure", "ক্যামেরা: কীভাবে মাপবেন"), howCamera()),
        HowEntry(t("Camera: calibrate with a ruler", "ক্যামেরা: স্কেল দিয়ে ক্যালিব্রেট"), howCalCamera()),
    )
    val walk = listOf(HowEntry(t("Walk (GPS): how to measure", "হাঁটা (জিপিএস): কীভাবে মাপবেন"), howWalk()))
    val photo = listOf(HowEntry(t("Photo: how to measure", "ছবি দিয়ে: কীভাবে মাপবেন"), howPhoto()))
    val tilt = listOf(
        HowEntry(t("Tilt: height, distance and slope", "টিল্ট: উচ্চতা, দূরত্ব ও ঢাল"), howTilt()),
        HowEntry(t("Tilt: set the zero", "টিল্ট: শূন্য ঠিক করা"), howTiltCal()),
    )
    val groups = listOf(cam, walk, photo, tilt)
    val first = groups[tab.coerceIn(0, 3)]
    return first + groups.filterIndexed { i, _ -> i != tab.coerceIn(0, 3) }.flatten()
}

internal fun howTiltCal(): List<HowStep> = listOf(
    HowStep(t("Back against a vertical wall", "পেছন দেয়ালে চেপে ধরুন"), t("Press the back of the phone flat on a wall or a door frame. When steady, tap Capture 1.", "ফোনের পেছন দেয়াল বা দরজার ফ্রেমে চেপে ধরুন। স্থির হলে Capture 1 চাপুন।"), 17),
    HowStep(t("Turn it round", "উল্টে ধরুন"), t("Now press the screen side on the wall and tap Capture 2. The phone works out its zero error.", "এবার স্ক্রিনের দিক দেয়ালে চেপে Capture 2 চাপুন। ফোন নিজেই শূন্য-ভুল বের করবে।"), 18),
)
