package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.R
import com.lantechbd.onemate.data.ScanPage
import com.lantechbd.onemate.data.ScanStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L1 to L9): the small drawings of the Scan pages: a paper on a table, written sums, a notice, a receipt, an ID card.
// They are drawn in the units of the samples and made larger with the page. Also the real pictures of scanned pages.
// ---------------------------------------------------------------------------------------------

/** Handwritten digits and signs (Caveat, SIL Open Font License), only for the sums in the pictures. */
internal val SumHand = FontFamily(Font(R.font.caveat_sums, FontWeight.SemiBold))

private fun DrawScope.bar(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color) = drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))

/** Writes in the units of a drawing; [y] is the line the letters stand on. [at] 0 from the left, 1 centred, 2 to the right end. */
private class DrawnWords(val m: TextMeasurer, val perSp: Float) {
    fun DrawScope.put(text: String, x: Float, y: Float, size: Float, ink: Color, font: FontFamily, weight: FontWeight = FontWeight.Normal, at: Int = 0) {
        val r = m.measure(text, TextStyle(color = ink, fontSize = (size / perSp).sp, fontFamily = font, fontWeight = weight), softWrap = false, maxLines = 1)
        drawText(r, topLeft = Offset(x - if (at == 0) 0f else if (at == 1) r.size.width / 2f else r.size.width.toFloat(), y - r.firstBaseline))
    }
}
@Composable
private fun rememberWords(): DrawnWords { val m = rememberTextMeasurer(); val d = LocalDensity.current; return remember(m, d) { DrawnWords(m, d.density * d.fontScale) } }

/** A drawn page with its heading and lines; [kind] 0 has a table, 1 a picture, 2 a signature. */
internal fun DrawScope.sheet(w: Float, h: Float, kind: Int) {
    val grey = Color(0xFFD5DAE2)
    bar(0f, 0f, w, h, 3f, Color.White)
    bar(w * .3f, h * .07f, w * .4f, h * .035f, 2f, Color(0xFF8D97A6))
    var y = h * .17f
    for (n in 0 until 4) { bar(w * .1f, y, w * (if (n < 3) .8f else .5f), h * .018f, 1.5f, grey); y += h * .045f }
    y += h * .02f
    if (kind == 0) {
        for (r in 0 until 4) for (q in 0 until 3) drawRect(if (r == 0) Color(0xFFE3ECFD) else Color(0xFFF3F5F8), Offset(w * (.1f + q * .27f), y + r * h * .06f), Size(w * .26f, h * .052f))
        y += h * .27f
    } else if (kind == 1) {
        bar(w * .1f, y, w * .8f, h * .22f, 3f, Color(0xFFDCEBDF))
        val p = Path().apply {
            var x = w * .16f
            var v = y + h * .19f
            moveTo(x, v)
            listOf(.17f to -.11f, .13f to .07f, .11f to -.05f, .22f to .09f).forEach { (a, b) -> x += w * a; v += h * b; lineTo(x, v) }
            close()
        }
        drawPath(p, Color(0xFF8CC79B))
        y += h * .27f
    }
    for (n in 0 until 20) { if (y > h * .82f) break; bar(w * .1f, y, w * (if (n % 4 < 3) .8f else .45f), h * .018f, 1.5f, grey); y += h * .045f }
    if (kind == 2) drawPath(
        Path().apply { val x = w * .62f; val v = h * .9f; moveTo(x, v); quadraticTo(x + w * .05f, v - h * .05f, x + w * .09f, v); quadraticTo(x + w * .13f, v + h * .05f, x + w * .19f, v - h * .01f) },
        Color(0xFF2F4FA0), style = Stroke(1.4f, cap = StrokeCap.Round),
    )
}

/** A paper on a table with its corners found (L1). */
@Composable
internal fun DeskPicture(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().aspectRatio(304f / 178f).clip(RoundedCornerShape(16.dp))) {
        val k = size.width / 304f
        scale(k, k, Offset.Zero) {
            drawRect(Color(0xFFD9C7AE), Offset.Zero, Size(304f, 178f))
            for (y in listOf(40f, 88f, 136f)) drawLine(Color(0xFFCDB998), Offset(0f, y), Offset(304f, y), 1.5f)
            translate(103f, 15f) { rotate(-4f, Offset(50f, 74f)) { scale(.93f, .93f, Offset.Zero) {
                bar(3f, 4f, 112f, 158f, 3f, Color(0x1F000000))
                sheet(112f, 158f, 0)
                val blue = Color(0xFF2F6FDB)
                drawRect(Color(0x142F6FDB), Offset.Zero, Size(112f, 158f))
                for ((x, y) in listOf(0f to 0f, 112f to 0f, 112f to 158f, 0f to 158f)) { drawCircle(blue, 6.25f, Offset(x, y)); drawCircle(Color.White, 3.75f, Offset(x, y)) }
            } } }
        }
    }
}

/** Three written sums on lined paper; with a box around each, or with the corners of a viewfinder (L3, L9). */
@Composable
internal fun SumPicture(boxes: Boolean, modifier: Modifier = Modifier) {
    val w = rememberWords()
    Canvas(modifier.fillMaxWidth().aspectRatio(304f / 150f).clip(RoundedCornerShape(16.dp))) {
        val k = size.width / 304f
        scale(k, k, Offset.Zero) {
            drawRect(Color(0xFFFBFAF4), Offset.Zero, Size(304f, 150f))
            var y = 22f
            while (y < 150f) { drawLine(Color(0xFFD6E3F3), Offset(0f, y), Offset(304f, y), 1f); y += 21f }
            drawLine(Color(0xFFF3C9C9), Offset(36f, 0f), Offset(36f, 150f), 1.2f)
            val blue = Color(0xFF2F6FDB)
            listOf(Triple("25 × 4 + 150 ÷ 3 =", 34f, 218f), Triple("1250 − 375 = 885", 76f, 206f), Triple("18 × 12 = 216", 118f, 170f)).forEach { (s, v, wide) ->
                if (boxes) { drawRoundRect(Color(0x332F6FDB), Offset(50f, v - 27f), Size(wide, 36f), CornerRadius(8f)) }
                with(w) { put(s, 60f, v, 29f, Color(0xFF2B3A67), SumHand, FontWeight.SemiBold) }
            }
            if (!boxes) finder(12f, 10f, 292f, 140f, 20f, 7f)
        }
    }
}

/** Four blue corners in the units of a drawing. */
internal fun DrawScope.finder(x0: Float, y0: Float, x1: Float, y1: Float, long: Float, round: Float) {
    listOf(floatArrayOf(x0, y0, 1f, 1f), floatArrayOf(x1, y0, -1f, 1f), floatArrayOf(x0, y1, 1f, -1f), floatArrayOf(x1, y1, -1f, -1f)).forEach { (x, y, sx, sy) ->
        drawPath(Path().apply { moveTo(x, y + sy * long); lineTo(x, y + sy * round); quadraticTo(x, y, x + sx * round, y); lineTo(x + sx * long, y) }, Color(0xFF2F6FDB), style = Stroke(3f, cap = StrokeCap.Round))
    }
}

/** A printed notice (L5). */
@Composable
internal fun NoticePicture(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFECE7DA)).padding(1.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFFDFCF8))) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 11.dp)) {
            Tx("নোটিশ", 14.0, 600, Color(0xFF33363C), Modifier.fillMaxWidth(), line = 22.0, align = TextAlign.Center)
            Gap(3.0)
            Tx(NOTICE.substringAfter('\n'), 11.5, color = Color(0xFF33363C), line = 18.5)
        }
    }
}
internal const val NOTICE = "নোটিশ\nসকল অভিভাবককে জানানো যাচ্ছে যে, আগামী রবিবার সকাল দশটায় বিদ্যালয়ের মিলনায়তনে বার্ষিক পুরস্কার বিতরণ অনুষ্ঠিত হবে। ভর্তি ফি ২,৫০০ টাকা ১০ জানুয়ারির মধ্যে জমা দিতে হবে। যোগাযোগ: ০১৭০০-০০০০০০"

/** The receipt of a shop with its total marked (L6), 112 x 172. */
@Composable
internal fun ReceiptPicture(modifier: Modifier = Modifier) {
    val w = rememberWords()
    val mono = FontFamily.Monospace
    Canvas(modifier) {
        val k = minOf(size.width / 112f, size.height / 172f)
        translate((size.width - 112f * k) / 2f, (size.height - 172f * k) / 2f) { scale(k, k, Offset.Zero) {
            val p = Path().apply { moveTo(0f, 0f); lineTo(112f, 0f); lineTo(112f, 166f); var x = 112f; var up = false; while (x > 0.5f) { x -= 7f; lineTo(x, if (up) 166f else 172f); up = !up }; close() }
            translate(0f, 2f) { drawPath(p, Color(0x16000000)) }
            drawPath(p, Color.White)
            val ink = Color(0xFF3A3E46)
            val dash = PathEffect.dashPathEffect(floatArrayOf(2f, 2f))
            with(w) {
                put("DAILY BAZAR", 56f, 17f, 9.5f, ink, mono, FontWeight.SemiBold, 1)
                put("31/12/2026 18:42", 56f, 29f, 7.5f, ink, mono, at = 1)
                drawLine(Color(0xFF9AA0A8), Offset(8f, 37f), Offset(104f, 37f), 1f, pathEffect = dash)
                listOf("Rice 5 kg" to 370, "Lentil 1 kg" to 140, "Oil 2 L" to 380, "Eggs 12 pcs" to 145).forEachIndexed { i, (n, v) -> put(n, 8f, 52f + i * 16, 7.5f, ink, mono); put("$v.00", 104f, 52f + i * 16, 7.5f, ink, mono, at = 2) }
                drawLine(Color(0xFF9AA0A8), Offset(8f, 110f), Offset(104f, 110f), 1f, pathEffect = dash)
                drawRoundRect(Color(0x3D2F6FDB), Offset(4f, 115f), Size(104f, 17f), CornerRadius(4f))
                put("TOTAL", 9f, 127f, 9f, ink, mono, FontWeight.SemiBold)
                put("1035.00", 103f, 127f, 9f, ink, mono, FontWeight.SemiBold, 2)
                put("Thank you", 56f, 149f, 7.5f, ink, mono, at = 1)
            }
        } }
    }
}

private fun DrawScope.idCard(back: Boolean) {
    val grey = Color(0xFFB9C2CF)
    bar(0f, 1.2f, 128f, 81f, 6f, Color(0x24000000)); bar(0f, 0f, 128f, 81f, 6f, Color(0xFFEDF2F9))
    if (!back) {
        bar(0f, 0f, 128f, 15f, 6f, Color(0xFFDCE6F5)); bar(9f, 5.5f, 52f, 4.5f, 2f, Color(0xFF9FB3D1))
        bar(9f, 23f, 30f, 37f, 3f, Color(0xFFDDE3EB)); drawCircle(Color(0xFFAEB8C6), 7f, Offset(24f, 36f + 7f - 7f))
        drawPath(Path().apply { moveTo(12f, 60f); cubicTo(12f, 51f, 17f, 47f, 24f, 47f); cubicTo(31f, 47f, 36f, 51f, 36f, 60f); close() }, Color(0xFFAEB8C6))
        listOf(62f, 48f, 68f, 40f).forEachIndexed { k, w -> bar(47f, 25f + k * 9, w, 4f, 2f, grey) }
        bar(9f, 67f, 70f, 5f, 2f, Color(0xFF8D97A6))
    } else {
        listOf(104f, 92f, 60f).forEachIndexed { k, w -> bar(9f, 10f + k * 8, w, 4f, 2f, grey) }
        for (k in 0 until 32) drawRect(Color(0xFF6B7686), Offset(9f + k * 3.4f, 44f), Size(1.2f + (k * 7 % 3) * .6f, 26f))
    }
}

/** Both sides of an ID card on one page, with the purpose written over them (L7), 196 x 277. */
@Composable
internal fun CardPicture(words: String, modifier: Modifier = Modifier) {
    val w = rememberWords()
    Canvas(modifier.shadow(5.dp, RoundedCornerShape(3.dp), clip = false)) {
        val k = size.width / 196f
        scale(k, k, Offset.Zero) {
            bar(0f, 0f, 196f, 277f, 3f, Color.White)
            translate(34f, 36f) { idCard(false) }
            translate(34f, 140f) { idCard(true) }
            if (words.isNotEmpty()) clipRect(0f, 0f, 196f, 277f) {
                for ((x, y) in listOf(-14f to 92f, 44f to 128f, -6f to 178f, 50f to 214f, 0f to 262f)) translate(x, y) { rotate(-28f, Offset.Zero) { with(w) { put(words, 0f, 0f, 10.5f, Color(0x6B2F6FDB), InterFamily, FontWeight.SemiBold) } } }
            }
        }
    }
}

// ---- real pictures ----

/** The picture of a kept page, or null while it is read from the phone. */
@Composable
internal fun rememberPage(page: ScanPage?, colour: Int, long: Int): Bitmap? {
    val context = LocalContext.current
    var b by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(page?.file, page?.turn, colour, long) { b = if (page == null) null else withContext(Dispatchers.IO) { ScanStore.page(context, page, colour, long) } }
    return b
}

/** A page in small on a grey tile; a drawn page stands there until the picture is read. */
@Composable
internal fun PageThumb(page: ScanPage?, colour: Int, kind: Int, width: Dp, height: Dp, round: Int = 9, padX: Dp = 7.dp, padY: Dp = 6.dp) {
    val b = rememberPage(page, colour, 320)
    Box(Modifier.size(width = width, height = height).clip(RoundedCornerShape(round.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field), contentAlignment = Alignment.Center) { PageFace(b, kind, Modifier.fillMaxSize().padding(horizontal = padX, vertical = padY)) }
}

/** The picture of a page with a soft shadow, or the drawn one. */
@Composable
internal fun PageFace(b: Bitmap?, kind: Int, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (b != null) Image(b.asImageBitmap(), null, Modifier.shadow(2.dp, RoundedCornerShape(2.dp)), contentScale = ContentScale.Fit)
        else Canvas(Modifier.fillMaxSize()) {
            val k = minOf(size.width / 60f, size.height / 84f)
            translate((size.width - 60f * k) / 2f, (size.height - 84f * k) / 2f) {
                drawRoundRect(Color(0x26000000), Offset(0f, 1.2f * density), Size(60f * k, 84f * k), CornerRadius(3f * k))
                scale(k, k, Offset.Zero) { sheet(60f, 84f, kind) }
            }
        }
    }
}
