package com.lantechbd.onemate.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Scenes 100 and up: general how-to pictures drawn in code (no video or picture files), shared by many tools.

private fun DrawScope.field(x: Float, y: Float, w: Float, h: Float, c: HowColors) {
    drawRoundRect(c.soft, Offset(x, y), Size(w, h), CornerRadius(7f))
}

private fun DrawScope.pill(x: Float, y: Float, w: Float, h: Float, fill: Color, c: HowColors) {
    drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(h / 2f))
}

private fun DrawScope.finger(x: Float, y: Float, c: HowColors) {
    drawCircle(c.accent.copy(alpha = 0.35f), 13f, Offset(x, y))
    drawCircle(c.accent, 5f, Offset(x, y))
}

/** The number keypad of the tool pages, small: three rows of keys and an amber column; [lit] lights one key. */
private fun DrawScope.keypad(y: Float, lit: Int, c: HowColors) {
    var r = 0
    while (r < 3) {
        var q = 0
        while (q < 4) {
            val on = r * 4 + q == lit
            drawRoundRect(if (on) c.accent else if (q == 3) c.accent.copy(alpha = 0.45f) else c.soft, Offset(50f + q * 56f, y + r * 16f), Size(52f, 13f), CornerRadius(5f))
            q++
        }
        r++
    }
}

private fun typed(s: String, p: Float): String = s.substring(0, (s.length * clamp01(p)).toInt().coerceIn(0, s.length))

internal fun DrawScope.sceneMore(id: Int, p: Float, c: HowColors) {
    when (id) {
        // Type in a box, the answer appears under it
        100 -> {
            field(50f, 8f, 220f, 30f, c)
            say(typed("12 × 4 + 6", seg(p, 0.1f, 0.6f)), 160f, 29f, c.ink, 16f, true)
            if (p > 0.62f) {
                val k = ease(seg(p, 0.62f, 0.85f))
                say("= 54", 160f, 70f + (1f - k) * 10f, c.accent.copy(alpha = k), 24f, true)
            }
            // The keypad lights a key while digits are typed
            keypad(90f, if (p in 0.1f..0.6f) ((p * 40f).toInt() % 11) else -1, c)
            if (p < 0.6f) drawLine(c.accent, Offset(160f + 38f, 14f), Offset(160f + 38f, 34f), strokeWidth = 2f)
        }
        // Press a button: a ripple opens from the tap
        101 -> {
            val press = if (p > 0.35f && p < 0.6f) 1f else 0f
            pill(100f, 55f, 120f, 40f, if (press > 0f) c.accent else c.soft, c)
            say(t("Tap", "চাপুন"), 160f, 81f, if (press > 0f) Color.Black else c.ink, 16f, true)
            finger(mix(220f, 160f, ease(seg(p, 0f, 0.35f))), mix(125f, 80f, ease(seg(p, 0f, 0.35f))), c)
            if (p > 0.35f) drawCircle(c.accent.copy(alpha = 1f - seg(p, 0.35f, 1f)), 14f + 50f * seg(p, 0.35f, 1f), Offset(160f, 75f), style = Stroke(2f))
            if (p > 0.6f) say("✓", 160f, 130f, c.ok, 24f, true)
        }
        // Pick one from a list: the marker moves down and one row is chosen
        102 -> {
            var i = 0
            val sel = if (p < 0.3f) 0 else if (p < 0.6f) 1 else 2
            while (i < 4) {
                val y = 14f + i * 32f
                val on = i == sel && p > 0.3f
                drawRoundRect(if (on) c.accent.copy(alpha = 0.3f) else c.soft, Offset(70f, y), Size(180f, 26f), CornerRadius(6f))
                drawLine(c.sub, Offset(84f, y + 13f), Offset(84f + 50f + i * 14f, y + 13f), strokeWidth = 3f)
                i++
            }
            if (p > 0.75f) say("✓", 232f, 14f + 2 * 32f + 20f, c.ok, 18f, true)
        }
        // Convert: a value in the left box becomes another in the right box
        103 -> {
            field(24f, 8f, 100f, 34f, c)
            field(196f, 8f, 100f, 34f, c)
            val k = ease(seg(p, 0.1f, 0.7f))
            say(typed("100", seg(p, 0f, 0.3f)), 74f, 31f, c.ink, 18f, true)
            drawLine(c.accent, Offset(134f, 25f), Offset(186f, 25f), strokeWidth = 3f)
            drawLine(c.accent, Offset(176f, 17f), Offset(186f, 25f), strokeWidth = 3f)
            drawLine(c.accent, Offset(176f, 33f), Offset(186f, 25f), strokeWidth = 3f)
            if (p > 0.3f) say(((62.14f * k * 100f).toInt() / 100f).toString(), 246f, 31f, c.accent, 18f, true)
            say("km", 74f, 58f, c.sub, 12f)
            say("mi", 246f, 58f, c.sub, 12f)
            keypad(76f, if (p < 0.3f) ((p * 30f).toInt() % 3) else -1, c)
        }
        // Graph: axes and a curve drawn from left to right
        104 -> {
            drawLine(c.sub, Offset(40f, 75f), Offset(290f, 75f), strokeWidth = 1.5f)
            drawLine(c.sub, Offset(165f, 10f), Offset(165f, 140f), strokeWidth = 1.5f)
            val n = 60
            val upto = (n * seg(p, 0f, 0.8f)).toInt()
            var i = 0
            while (i < upto) {
                val x0 = -3f + 6f * i / n
                val x1 = -3f + 6f * (i + 1) / n
                drawLine(c.accent, Offset(165f + x0 * 38f, 75f - (x0 * x0 - 2f) * 11f), Offset(165f + x1 * 38f, 75f - (x1 * x1 - 2f) * 11f), strokeWidth = 3f)
                i++
            }
            if (p > 0.85f) { drawCircle(c.ok, 5f, Offset(165f + 1.414f * 38f, 75f)); say("y = x² − 2", 235f, 24f, c.ink, 13f, true) }
        }
        // Table: cells fill one by one
        105 -> {
            var r = 0
            var n = 0
            val shown = (12 * seg(p, 0f, 0.8f)).toInt()
            while (r < 4) {
                var q = 0
                while (q < 3) {
                    val x = 50f + q * 76f
                    val y = 14f + r * 32f
                    drawRect(c.soft, Offset(x, y), Size(72f, 28f))
                    if (n < shown) say((((r * 3 + q + 1) * 7) % 40).toString(), x + 36f, y + 20f, c.ink, 14f, true)
                    n++; q++
                }
                r++
            }
        }
        // Scan: a frame with a line sweeping over a page
        106 -> {
            drawRoundRect(c.soft, Offset(90f, 10f), Size(140f, 130f), CornerRadius(8f))
            var i = 0
            while (i < 6) { drawLine(c.sub, Offset(106f, 30f + i * 16f), Offset(106f + 90f - (i % 3) * 22f, 30f + i * 16f), strokeWidth = 3f); i++ }
            val y = 14f + 122f * abs(sin(p * PI.toFloat()))
            drawLine(c.accent, Offset(86f, y), Offset(234f, y), strokeWidth = 3f)
            val a = c.ink
            drawLine(a, Offset(80f, 10f), Offset(80f, 30f), strokeWidth = 3f); drawLine(a, Offset(80f, 10f), Offset(100f, 10f), strokeWidth = 3f)
            drawLine(a, Offset(240f, 10f), Offset(240f, 30f), strokeWidth = 3f); drawLine(a, Offset(240f, 10f), Offset(220f, 10f), strokeWidth = 3f)
            drawLine(a, Offset(80f, 140f), Offset(80f, 120f), strokeWidth = 3f); drawLine(a, Offset(80f, 140f), Offset(100f, 140f), strokeWidth = 3f)
            drawLine(a, Offset(240f, 140f), Offset(240f, 120f), strokeWidth = 3f); drawLine(a, Offset(240f, 140f), Offset(220f, 140f), strokeWidth = 3f)
            if (p > 0.8f) say("✓", 160f, 78f, c.ok, 34f, true)
        }
        // QR: a block pattern that appears square by square
        107 -> {
            val show = (49 * seg(p, 0f, 0.7f)).toInt()
            var i = 0
            while (i < 49) {
                val r = i / 7
                val q = i % 7
                val corner = (r < 3 && q < 3) || (r < 3 && q > 3) || (r > 3 && q < 3)
                val on = corner || (r * 5 + q * 3) % 4 < 2
                if (i < show && on) drawRect(c.ink, Offset(100f + q * 17f, 16f + r * 17f), Size(15f, 15f))
                i++
            }
            if (p > 0.75f) say(t("Ready to share", "শেয়ারের জন্য তৈরি"), 160f, 146f, c.ok, 12f, true)
        }
        // Save: a star fills and a new row slides into a list
        108 -> {
            val k = ease(seg(p, 0.2f, 0.5f))
            drawCircle(if (k > 0.5f) c.accent else c.soft, 22f, Offset(160f, 40f))
            drawCircle(c.ink, 22f, Offset(160f, 40f), style = Stroke(2f))
            say("★", 160f, 50f, if (k > 0.5f) Color.Black else c.sub, 28f, true)
            var i = 0
            while (i < 2) { drawRoundRect(c.soft, Offset(70f, 84f + i * 28f), Size(180f, 22f), CornerRadius(6f)); i++ }
            if (p > 0.55f) {
                val m = ease(seg(p, 0.55f, 0.9f))
                drawRoundRect(c.accent.copy(alpha = 0.35f * m), Offset(70f, 80f), Size(180f, 22f), CornerRadius(6f))
                say(t("Saved", "সেভ হয়েছে"), 160f, 96f, c.ok.copy(alpha = m), 13f, true)
            }
        }
        // Code: lines appear, then a run triangle and the output
        109 -> {
            drawRoundRect(c.soft, Offset(40f, 10f), Size(240f, 90f), CornerRadius(8f))
            val lines = (4 * seg(p, 0f, 0.5f)).toInt()
            var i = 0
            while (i < lines) { drawLine(c.ink, Offset(54f, 30f + i * 18f), Offset(54f + 60f + (i * 37 % 90), 30f + i * 18f), strokeWidth = 4f); i++ }
            val run = p in 0.5f..0.7f
            drawCircle(if (run) c.accent else c.ok, 14f, Offset(160f, 122f))
            say("▶", 162f, 128f, Color.Black, 16f, true)
            if (p > 0.7f) say("> 42", 230f, 128f, c.accent, 16f, true)
        }
        // Matrix: two brackets with numbers and a result
        110 -> {
            drawLine(c.ink, Offset(60f, 25f), Offset(60f, 125f), strokeWidth = 3f)
            drawLine(c.ink, Offset(60f, 25f), Offset(70f, 25f), strokeWidth = 3f)
            drawLine(c.ink, Offset(60f, 125f), Offset(70f, 125f), strokeWidth = 3f)
            drawLine(c.ink, Offset(150f, 25f), Offset(150f, 125f), strokeWidth = 3f)
            drawLine(c.ink, Offset(150f, 25f), Offset(140f, 25f), strokeWidth = 3f)
            drawLine(c.ink, Offset(150f, 125f), Offset(140f, 125f), strokeWidth = 3f)
            val v = intArrayOf(1, 2, 3, 4)
            var i = 0
            while (i < 4) { if (p > 0.1f * (i + 1)) say(v[i].toString(), 85f + (i % 2) * 40f, 62f + (i / 2) * 40f, c.ink, 20f, true); i++ }
            say("=", 185f, 80f, c.sub, 24f, true)
            if (p > 0.6f) say("det = −2", 245f, 80f, c.accent, 20f, true)
        }
        // Periodic table: a grid of tiles, one tile is picked and shown big
        111 -> {
            var r = 0
            while (r < 5) {
                var q = 0
                while (q < 9) { drawRect(c.soft, Offset(20f + q * 18f, 16f + r * 18f), Size(15f, 15f)); q++ }
                r++
            }
            val hit = p > 0.4f
            if (hit) drawRect(c.accent, Offset(20f + 3 * 18f, 16f + 2 * 18f), Size(15f, 15f), style = Stroke(2.5f))
            if (hit) {
                val k = ease(seg(p, 0.4f, 0.7f))
                drawRoundRect(c.soft, Offset(200f, 30f), Size(90f * k, 90f * k), CornerRadius(8f))
                drawRoundRect(c.accent, Offset(200f, 30f), Size(90f * k, 90f * k), CornerRadius(8f), style = Stroke(2f))
                if (k > 0.9f) { say("Fe", 245f, 82f, c.ink, 30f, true); say("26", 245f, 48f, c.sub, 12f) }
            }
        }
        // Molecule: atoms and bonds grow
        112 -> {
            val k = ease(seg(p, 0f, 0.6f))
            drawLine(c.ink, Offset(160f, 75f), Offset(160f + 60f * k, 75f - 30f * k), strokeWidth = 4f)
            drawLine(c.ink, Offset(160f, 75f), Offset(160f - 60f * k, 75f - 30f * k), strokeWidth = 4f)
            drawCircle(c.accent, 20f, Offset(160f, 75f))
            drawCircle(c.sub, 13f * k, Offset(160f + 60f * k, 75f - 30f * k))
            drawCircle(c.sub, 13f * k, Offset(160f - 60f * k, 75f - 30f * k))
            say("O", 160f, 82f, Color.Black, 18f, true)
            if (p > 0.7f) say("H₂O  18.015 g/mol", 160f, 130f, c.ok, 14f, true)
        }
        // Currency: coins swap places with a rate
        113 -> {
            val k = ease(seg(p, 0.1f, 0.7f))
            val x1 = mix(90f, 230f, k)
            val x2 = mix(230f, 90f, k)
            drawCircle(c.accent, 26f, Offset(x1, 62f)); say("\$", x1, 72f, Color.Black, 26f, true)
            drawCircle(c.ok, 26f, Offset(x2, 98f)); say("৳", x2, 108f, Color.Black, 26f, true)
            if (p > 0.7f) say("1 \$ = 122 ৳", 160f, 140f, c.ink, 14f, true)
        }
        // Bars grow
        114 -> {
            val h = floatArrayOf(40f, 80f, 60f, 100f, 70f)
            var i = 0
            while (i < 5) {
                val g = ease(seg(p, 0.1f * i, 0.1f * i + 0.5f))
                drawRect(if (i == 3) c.accent else c.sub, Offset(60f + i * 41f, 130f - h[i] * g), Size(30f, h[i] * g))
                i++
            }
            drawLine(c.ink, Offset(50f, 130f), Offset(275f, 130f), strokeWidth = 2f)
            if (p > 0.8f) say(t("mean 70", "গড় ৭০"), 160f, 18f, c.ink, 14f, true)
        }
        // Khata ledger: given and received rows, then the balance
        115 -> {
            drawRoundRect(c.soft, Offset(40f, 8f), Size(240f, 134f), CornerRadius(10f))
            say(t("Rahim", "রহিম"), 90f, 28f, c.ink, 13f, true)
            val rows = (3 * seg(p, 0f, 0.6f)).toInt()
            val amt = intArrayOf(500, -200, 300)
            var i = 0
            while (i < rows) {
                val y = 50f + i * 22f
                drawLine(c.sub, Offset(54f, y + 6f), Offset(54f + 70f, y + 6f), strokeWidth = 3f)
                say((if (amt[i] > 0) "+" else "−") + abs(amt[i]).toString(), 245f, y + 10f, if (amt[i] > 0) c.accent else c.ok, 14f, true)
                i++
            }
            drawLine(c.ink, Offset(54f, 120f), Offset(266f, 120f), strokeWidth = 1.5f)
            if (p > 0.65f) say(t("Due 600", "বাকি ৬০০"), 160f, 136f, c.accent, 15f, true)
        }
        // Share: an arrow leaves the phone towards a bubble
        116 -> {
            phone(70f, 25f, 50f, 90f, c)
            val k = ease(seg(p, 0.1f, 0.7f))
            drawLine(c.accent, Offset(130f, 70f), Offset(130f + 80f * k, 70f), strokeWidth = 3f)
            if (k > 0.8f) { drawLine(c.accent, Offset(200f, 62f), Offset(210f, 70f), strokeWidth = 3f); drawLine(c.accent, Offset(200f, 78f), Offset(210f, 70f), strokeWidth = 3f) }
            if (p > 0.6f) { drawRoundRect(c.soft, Offset(218f, 46f), Size(70f, 48f), CornerRadius(12f)); say("✓", 253f, 80f, c.ok, 24f, true) }
        }
        // Notebook: lines are written one by one
        117 -> {
            drawRoundRect(c.soft, Offset(60f, 8f), Size(200f, 134f), CornerRadius(8f))
            val n = (5 * seg(p, 0f, 0.8f)).toInt()
            var i = 0
            while (i < n) { drawLine(c.ink, Offset(76f, 32f + i * 22f), Offset(76f + 168f - (i * 41 % 70), 32f + i * 22f), strokeWidth = 3f); i++ }
        }
        // Formula card: a fraction with one part lit up
        118 -> {
            say("F = m × a", 160f, 62f, c.ink, 28f, true)
            val k = seg(p, 0.2f, 0.5f)
            if (k > 0f) drawRoundRect(c.accent.copy(alpha = 0.6f * k), Offset(188f, 36f), Size(52f, 36f), CornerRadius(6f), style = Stroke(2.5f))
            if (p > 0.55f) say(t("m = 5, a = 3", "m = ৫, a = ৩"), 160f, 104f, c.sub, 14f)
            if (p > 0.75f) say("F = 15", 160f, 134f, c.accent, 22f, true)
        }
        // Flashcard: the card turns over to show the answer
        119 -> {
            val w = 150f * abs(1f - 2f * ease(seg(p, 0.3f, 0.7f)))
            drawRoundRect(c.soft, Offset(160f - w / 2f, 20f), Size(w, 110f), CornerRadius(10f))
            drawRoundRect(c.accent, Offset(160f - w / 2f, 20f), Size(w, 110f), CornerRadius(10f), style = Stroke(2f))
            if (w > 100f) say(if (p < 0.5f) "7 × 8 = ?" else "56", 160f, 85f, c.ink, 24f, true)
        }
        // Pulse: a heartbeat line scrolling, with taps
        120 -> {
            var i = 0
            val shift = p * 60f
            while (i < 5) {
                val x = 20f - shift % 60f + i * 60f
                drawLine(c.accent, Offset(x, 75f), Offset(x + 20f, 75f), strokeWidth = 3f)
                drawLine(c.accent, Offset(x + 20f, 75f), Offset(x + 28f, 30f), strokeWidth = 3f)
                drawLine(c.accent, Offset(x + 28f, 30f), Offset(x + 36f, 110f), strokeWidth = 3f)
                drawLine(c.accent, Offset(x + 36f, 110f), Offset(x + 44f, 75f), strokeWidth = 3f)
                drawLine(c.accent, Offset(x + 44f, 75f), Offset(x + 60f, 75f), strokeWidth = 3f)
                i++
            }
            if (p > 0.5f) say("72 bpm", 160f, 140f, c.ink, 15f, true)
        }
        // PIN: dots fill one by one, then unlock
        121 -> {
            var i = 0
            val n = (4 * seg(p, 0f, 0.6f)).toInt()
            while (i < 4) {
                drawCircle(if (i < n) c.accent else c.soft, 12f, Offset(110f + i * 34f, 60f))
                drawCircle(c.ink, 12f, Offset(110f + i * 34f, 60f), style = Stroke(1.6f))
                i++
            }
            if (p > 0.7f) say("✓ " + t("Unlocked", "খুলেছে"), 160f, 115f, c.ok, 18f, true)
        }
        // Dashed guide used by several steps
        122 -> {
            drawLine(c.sub, Offset(40f, 75f), Offset(280f, 75f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            finger(mix(40f, 280f, ease(p)), 75f, c)
        }
    }
}
