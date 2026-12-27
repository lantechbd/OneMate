package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.CircuitLab
import com.lantechbd.onemate.engine.LabInput
import com.lantechbd.onemate.engine.ToolFmt

private fun fm(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

/**
 * v0.1.247: the page's own part inside the Circuit Lab. [key] names its block ("" when the part is not in the chain),
 * [value] replaces the block's value when it is a real number, [absent] tells that the part has no place in the chain.
 * v0.1.248: [box] is the number box of the page that holds this value (-1 when the value is computed, not typed).
 */
internal class LabOwn(val key: String, val value: Double, val absent: Boolean = false, val box: Int = -1)

/**
 * v0.1.248: the typed value of a Circuit Lab block. While [key] is set, the keypad of the page writes into [text];
 * the Lab reads it live. [key] is null when no block is being typed.
 */
/** v0.1.345: values for the blocks of the Lab ("ac", "fuse", "xf", "br", "cap", "ind", "res", "lampV", "lampW") taken from the real circuit. */
internal class LabImport(val values: Map<String, Double>)

internal class LabEdit {
    private var keyState by mutableStateOf<String?>(null)
    // v0.1.354.3: choosing a box notes a touch on a number box (see KeypadGuard)
    var key: String?
        get() = keyState
        set(v) { keyState = v; if (v != null) KeypadGuard.touched() }
    var text by mutableStateOf("")
}

/** A value of the Circuit Lab that can be typed: its names, unit, start value and quick presets. */
private class LabTarget(val key: String, val en: String, val bn: String, val unit: String, val presets: List<Double>)

private val LAB_TARGETS = listOf(
    LabTarget("ac", "Mains", "উৎস", "V", listOf(110.0, 120.0, 220.0, 230.0, 240.0)),
    LabTarget("fuse", "Fuse", "ফিউজ", "A", listOf(0.5, 1.0, 2.0, 5.0)),
    LabTarget("xf", "Transformer secondary", "ট্রান্সফর্মার সেকেন্ডারি", "V", listOf(6.0, 9.0, 12.0, 15.0, 18.0, 24.0)),
    LabTarget("br", "Bridge drop", "ব্রিজের ড্রপ", "V", listOf(0.8, 1.4)),
    LabTarget("cap", "Capacitor", "ক্যাপাসিটর", "µF", listOf(100.0, 470.0, 1000.0, 2200.0, 4700.0, 10000.0)),
    LabTarget("ind", "Inductor", "ইন্ডাক্টর", "mH", listOf(1.0, 4.7, 10.0, 47.0, 100.0)),
    LabTarget("res", "Resistor", "রেজিস্টর", "Ω", listOf(1.0, 4.7, 10.0, 22.0, 47.0, 100.0)),
    LabTarget("relay", "Relay contact", "রিলে কন্টাক্ট", "A", listOf(5.0, 10.0, 16.0)),
    LabTarget("lampV", "Lamp voltage", "বাতির ভোল্ট", "V", listOf(6.0, 12.0, 24.0)),
    LabTarget("lampW", "Lamp power", "বাতির ক্ষমতা", "W", listOf(3.0, 5.0, 10.0, 21.0)),
)

/** Start values of every typed value of the Lab. */
private val LAB_START = mapOf(
    "ac" to 230.0, "fuse" to 1.0, "xf" to 12.0, "br" to 1.4, "cap" to 4700.0,
    "ind" to 10.0, "res" to 10.0, "relay" to 10.0, "lampV" to 12.0, "lampW" to 5.0,
)

private val LAB_L = Color(0xFFFFB21E)
private val LAB_N = Color(0xFF5B9CFF)
private val LAB_DC_P = Color(0xFFFF7A59)
private val LAB_DC_N = Color(0xFF8C97AD)

/** The light blue of the Ohm name box and the More button (v0.1.249); the step heads use it too. */
internal val OhmBlue: Color get() = if (UiSettings.shownDark) Color(0xFF7CC4FF) else Color(0xFF0F4C81)

/** A section number written in the digits of the page language (2 in English, the Bangla digit two in Bangla). */
internal fun sectionNumberShown(number: String): String =
    if (UiSettings.shownBangla) number else number.map { c -> if (c in '\u09E6'..'\u09EF') ('0' + (c - '\u09E6')) else c }.joinToString("")

/** A numbered heading of a section of a component page. */
@Composable
internal fun SectionHead(number: String, title: String, end: (@Composable () -> Unit)? = null) {
    // v0.1.254: the number follows the page language (2 in English, the Bangla digit two in Bangla) and the badge and title use the Ohm light blue
    val shown = sectionNumberShown(number)
    // v0.1.260: the page export lists every heading so sections can be chosen
    val sink = LocalSectionSink.current
    val mark = androidx.compose.runtime.remember(number) { SectionMark(number) }
    mark.title = title
    if (sink != null) androidx.compose.runtime.DisposableEffect(sink, mark) {
        sink.marks.add(mark)
        onDispose { sink.marks.remove(mark) }
    }
    // v0.1.279.8: on the plain Light look every heading is a full-width blue bar with a white title (design F)
    // v0.1.382 (samples E87 to E92): the simple light look has a soft blue number and a dark title, no bar
    if (WhiteLook.on) {
        // v0.1.446 (sample STANDARD-PAGE): the head of a step is a white card like the cards of the Electrical page:
        // the number big and blue on the left, the title beside it
        val headShape = RoundedCornerShape(20.dp)
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { mark.y = it.positionInWindow().y }.padding(top = 12.dp, bottom = 4.dp)
                .whiteSoft(headShape).clip(headShape).background(Color(0xFFFFFFFE)).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            BasicText(shown, modifier = Modifier.width(34.dp), style = TextStyle(color = Color(0xFF2F6FDB), fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            BasicText(title, style = TextStyle(color = Color(0xFF22252B), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            if (end != null) {
                Spacer(Modifier.weight(1f))
                end()
            }
        }
        return
    }
    val bar = GColors.PlainLightTool
    Row(
        Modifier.fillMaxWidth().onGloballyPositioned { mark.y = it.positionInWindow().y }.padding(top = 16.dp, bottom = 4.dp)
            .then(if (bar) Modifier.toolCardShadow(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color(0xFF0F4C81)).padding(horizontal = 12.dp, vertical = 8.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(if (bar) Color.White else OhmBlue), contentAlignment = Alignment.Center) {
            BasicText(shown, style = TextStyle(color = if (bar) Color(0xFF0F4C81) else GColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
        BasicText(title, style = TextStyle(color = if (bar) Color.White else OhmBlue, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        if (end != null) {
            Spacer(Modifier.weight(1f))
            end()
        }
    }
}

/** The small picture of one part inside its block. */
private fun DrawScope.drawLabSymbol(kind: String, glow: Float, amber: Color, metal: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    // v0.1.254: half of the old stroke width (was 0.08)
    val sw = h * 0.04f
    when (kind) {
        "ac" -> {
            drawCircle(amber, h * 0.38f, Offset(cx, cy), style = Stroke(sw))
            val p = Path()
            val s = h * 0.24f
            for (i in 0..20) {
                val x = cx - s + 2f * s * i / 20f
                val y = cy - Math.sin(Math.PI * 2.0 * i / 20.0).toFloat() * h * 0.12f
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, amber, style = Stroke(sw * 0.8f, cap = StrokeCap.Round))
        }
        "fuse" -> {
            drawLine(metal, Offset(cx - w * 0.3f, cy), Offset(cx + w * 0.3f, cy), sw, StrokeCap.Round)
            drawRoundRect(metal, Offset(cx - w * 0.17f, cy - h * 0.16f), Size(w * 0.34f, h * 0.32f), CornerRadius(h * 0.06f), style = Stroke(sw))
        }
        "xf" -> {
            val r = h * 0.1f
            for (k in -1..1) {
                drawCircle(amber, r, Offset(cx - w * 0.17f, cy + k * 2f * r), style = Stroke(sw * 0.8f))
                drawCircle(amber, r, Offset(cx + w * 0.17f, cy + k * 2f * r), style = Stroke(sw * 0.8f))
            }
            drawLine(metal, Offset(cx - w * 0.03f, cy - h * 0.38f), Offset(cx - w * 0.03f, cy + h * 0.38f), sw * 0.7f)
            drawLine(metal, Offset(cx + w * 0.03f, cy - h * 0.38f), Offset(cx + w * 0.03f, cy + h * 0.38f), sw * 0.7f)
        }
        "br" -> {
            val p = Path()
            p.moveTo(cx, cy - h * 0.38f)
            p.lineTo(cx + h * 0.38f, cy)
            p.lineTo(cx, cy + h * 0.38f)
            p.lineTo(cx - h * 0.38f, cy)
            p.close()
            drawPath(p, amber, style = Stroke(sw))
        }
        "cap" -> {
            drawLine(metal, Offset(cx - w * 0.3f, cy), Offset(cx - w * 0.05f, cy), sw, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.05f, cy), Offset(cx + w * 0.3f, cy), sw, StrokeCap.Round)
            drawLine(metal, Offset(cx - w * 0.05f, cy - h * 0.32f), Offset(cx - w * 0.05f, cy + h * 0.32f), sw * 1.6f, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.05f, cy - h * 0.32f), Offset(cx + w * 0.05f, cy + h * 0.32f), sw * 1.6f, StrokeCap.Round)
        }
        "ind" -> {
            val r = h * 0.12f
            val x0 = cx - 2f * r * 2f
            for (i in 0 until 4) {
                drawArc(amber, 180f, 180f, false, Offset(x0 + i * 2f * r, cy - r), Size(2f * r, 2f * r), style = Stroke(sw))
            }
        }
        "res" -> {
            val p = Path()
            val x0 = cx - w * 0.3f
            val x1 = cx + w * 0.3f
            p.moveTo(x0, cy)
            for (i in 0 until 6) {
                val x = x0 + (x1 - x0) * (i + 0.5f) / 6f
                p.lineTo(x, cy + (if (i % 2 == 0) -h * 0.2f else h * 0.2f))
            }
            p.lineTo(x1, cy)
            drawPath(p, amber, style = Stroke(sw, cap = StrokeCap.Round))
        }
        "relay" -> {
            drawRoundRect(metal, Offset(cx - w * 0.28f, cy - h * 0.32f), Size(w * 0.56f, h * 0.64f), CornerRadius(h * 0.08f), style = Stroke(sw * 0.8f))
            val p = Path()
            p.moveTo(cx - w * 0.12f, cy - h * 0.2f)
            p.lineTo(cx - w * 0.04f, cy - h * 0.07f)
            p.lineTo(cx - w * 0.12f, cy + h * 0.05f)
            p.lineTo(cx - w * 0.04f, cy + h * 0.2f)
            drawPath(p, amber, style = Stroke(sw * 0.8f, cap = StrokeCap.Round))
            drawLine(metal, Offset(cx + w * 0.1f, cy + h * 0.2f), Offset(cx + w * 0.1f, cy - h * 0.2f), sw * 0.8f, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.1f, cy - h * 0.2f), Offset(cx + w * 0.2f, cy - h * 0.24f), sw * 0.8f, StrokeCap.Round)
        }
        "lamp" -> {
            val gold = Color(0xFFFFD24A)
            if (glow > 0f) drawCircle(gold.copy(alpha = 0.18f + 0.3f * glow.coerceAtMost(1f)), h * 0.62f, Offset(cx, cy))
            drawCircle(gold.copy(alpha = 0.2f + 0.45f * glow.coerceAtMost(1f)), h * 0.34f, Offset(cx, cy))
            drawCircle(gold, h * 0.34f, Offset(cx, cy), style = Stroke(sw))
            val d = h * 0.19f
            drawLine(gold, Offset(cx - d, cy - d), Offset(cx + d, cy + d), sw * 0.8f, StrokeCap.Round)
            drawLine(gold, Offset(cx - d, cy + d), Offset(cx + d, cy - d), sw * 0.8f, StrokeCap.Round)
        }
    }
}

/** One block of the circuit: its picture, its name and its value. No outline: the chosen block has a lighter ground and a short bar. */
@Composable
private fun LabBlock(kind: String, name: String, value: String, selected: Boolean, glow: Float, onClick: (() -> Unit)?, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val amber = GColors.Amber
    val metal = GColors.TextPrimary
    Column(
        modifier.clip(shape)
            .background(if (selected) amber.copy(alpha = 0.16f) else GColors.SurfaceHigh)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(34.dp)) { drawLabSymbol(kind, glow, amber, metal) }
        BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily))
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        Box(Modifier.padding(top = 3.dp).width(if (selected) 22.dp else 0.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(amber))
    }
}

/**
 * The two wires between two blocks: live (L) above and neutral (N) below. After the bridge they are DC plus and minus.
 * A dot of current runs along each wire, the two in opposite ways. A dot at each end marks the terminal.
 */
@Composable
private fun LabWire(phase: Float, reverse: Boolean, dc: Boolean, modifier: Modifier) {
    val top = if (dc) LAB_DC_P else LAB_L
    val bottom = if (dc) LAB_DC_N else LAB_N
    Canvas(modifier) {
        val y1 = size.height * 0.36f
        val y2 = size.height * 0.64f
        // v0.1.254: wire half as thick (was 2 dp)
        val sw = 1.dp.toPx()
        val term = 2.6.dp.toPx()
        drawLine(top, Offset(0f, y1), Offset(size.width, y1), sw, StrokeCap.Round)
        drawLine(bottom, Offset(0f, y2), Offset(size.width, y2), sw, StrokeCap.Round)
        drawCircle(top, term, Offset(0f, y1))
        drawCircle(top, term, Offset(size.width, y1))
        drawCircle(bottom, term, Offset(0f, y2))
        drawCircle(bottom, term, Offset(size.width, y2))
        val p = if (reverse) 1f - phase else phase
        drawCircle(Color.White, 1.8.dp.toPx(), Offset(size.width * p, y1))
        drawCircle(Color.White, 1.8.dp.toPx(), Offset(size.width * (1f - p), y2))
    }
}

/** The two wires that go down from the end of the first row to the start of the second row. */
@Composable
private fun LabDrop(phase: Float, modifier: Modifier) {
    Canvas(modifier) {
        val gap = 12.dp.toPx()
        val block = (size.width - 4f * gap) / 5f
        val xp = size.width - block * 0.72f
        val xn = size.width - block * 0.28f
        // v0.1.254: wire half as thick (was 2 dp)
        val sw = 1.dp.toPx()
        val term = 2.6.dp.toPx()
        drawLine(LAB_DC_P, Offset(xp, 0f), Offset(xp, size.height), sw, StrokeCap.Round)
        drawLine(LAB_DC_N, Offset(xn, 0f), Offset(xn, size.height), sw, StrokeCap.Round)
        drawCircle(LAB_DC_P, term, Offset(xp, 0f))
        drawCircle(LAB_DC_P, term, Offset(xp, size.height))
        drawCircle(LAB_DC_N, term, Offset(xn, 0f))
        drawCircle(LAB_DC_N, term, Offset(xn, size.height))
        drawCircle(Color.White, 1.8.dp.toPx(), Offset(xp, size.height * phase))
        drawCircle(Color.White, 1.8.dp.toPx(), Offset(xn, size.height * (1f - phase)))
    }
}

/** A small key of the wire colours: L, N, DC plus, DC minus. */
@Composable
private fun LabLegend() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(
            LAB_L to t("L live", "L লাইভ"), LAB_N to t("N neutral", "N নিউট্রাল"),
            LAB_DC_P to t("DC +", "ডিসি +"), LAB_DC_N to t("DC −", "ডিসি −"),
        ).forEach { (c, name) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(c))
                BasicText(name, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontFamily = InterFamily))
            }
        }
    }
}

/**
 * The box under the circuit where the value of the tapped block is typed with the page's keypad. [current] is the value
 * in use; while nothing is typed it is shown dim. The chips set a typical value at once.
 */
@Composable
private fun LabEditor(target: LabTarget, current: Double, edit: LabEdit, onPreset: (Double) -> Unit, onLampSwitch: ((String) -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(
                t(target.en, target.bn) + t(" value", " এর মান"),
                style = TextStyle(color = GColors.AmberText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
            )
            BasicText(
                "✕", modifier = Modifier.clickable { edit.key = null; edit.text = "" }.padding(horizontal = 8.dp, vertical = 2.dp),
                style = TextStyle(color = GColors.AmberText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
            )
        }
        if (onLampSwitch != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("lampV" to t("Volts", "ভোল্ট"), "lampW" to t("Watts", "ওয়াট")).forEach { (k, name) ->
                    val on = target.key == k
                    BasicText(
                        name,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) AccentFill else GColors.SurfaceHigh)
                            .clickable { onLampSwitch(k) }.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val typing = edit.text.isNotEmpty()
                BasicText(
                    if (typing) edit.text else fm(current), maxLines = 1, softWrap = false,
                    style = TextStyle(color = if (typing) GColors.TextPrimary else GColors.TextSecondary, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
                )
                Box(Modifier.padding(start = 2.dp).width(2.dp).height(28.dp).background(GColors.Amber))
            }
            BasicText(
                target.unit,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.Background).padding(horizontal = 12.dp, vertical = 10.dp),
                style = TextStyle(color = GColors.AmberText, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            target.presets.forEach { p ->
                val on = Math.abs(p - current) < 1e-9
                BasicText(
                    fm(p),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) AccentFill else GColors.SurfaceHigh)
                        .clickable { edit.text = ""; onPreset(p) }.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
            }
        }
        BasicText(
            t("Type any value with the keypad. The chips are quick presets. The result changes as you type.", "কিপ্যাডে যেকোনো মান লিখুন। চিপগুলো দ্রুত ধরা মান। লেখার সাথে সাথে ফল বদলায়।"),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily),
        )
    }
}

/**
 * v0.1.247: the standard chain of every component page. The page's own part sits in it with the page's own value.
 * v0.1.248: the blocks are joined by two wires (live and neutral, plus and minus after the bridge), have no outline,
 * and a tap on a block opens a box where its value is typed with the page's keypad. A tap on the page's own part moves
 * the typing to the matching number box of the page ([onOwnTap] gets that box). Below the chain: output, load of each part and warnings.
 */
@Composable
internal fun LabPanel(own: LabOwn, edit: LabEdit, imported: LabImport? = null, onOwnTap: (Int) -> Unit) {
    val vals = remember { mutableStateMapOf<String, Double>().apply { putAll(LAB_START) } }
    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) phase = (phase + (now - last) / 1_000_000_000f * 0.5f) % 1f
                last = now
            }
        }
    }
    // v0.1.345: values taken from a board or a page replace the values of the blocks (each press of an import button is a new object)
    LaunchedEffect(imported) {
        imported?.values?.forEach { (k, v) -> if (v > 0.0 && !v.isInfinite() && !v.isNaN()) vals[k] = v }
    }
    // What is typed goes into the value at once, when it is a real number above zero
    LaunchedEffect(edit.text, edit.key) {
        val k = edit.key
        val d = edit.text.toDoubleOrNull()
        if (k != null && d != null && d > 0.0 && !d.isInfinite()) vals[k] = d
    }
    val ownReal = own.key.isNotEmpty() && !own.value.isNaN() && !own.value.isInfinite() && own.value > 0.0
    fun value(k: String): Double = if (ownReal && own.key == k) own.value else (vals[k] ?: LAB_START[k] ?: 1.0)
    fun shown(k: String): String = when (k) {
        "ac" -> fm(value("ac")) + " V"
        "xf" -> fm(value("ac")) + ":" + fm(value("xf"))
        "br" -> {
            val d = value("br")
            if (Math.abs(d - 1.4) < 1e-9) t("Silicon", "সিলিকন") else if (Math.abs(d - 0.8) < 1e-9) t("Schottky", "শটকি") else fm(d) + " V"
        }
        "fuse", "relay" -> fm(value(k)) + " A"
        "cap" -> fm(value("cap")) + " µF"
        "ind" -> fm(value("ind")) + " mH"
        "res" -> fm(value("res")) + " Ω"
        else -> fm(value("lampV")) + " V " + fm(value("lampW")) + " W"
    }
    val lampV = value("lampV")
    val lampW = value("lampW")
    val out = CircuitLab.solve(
        LabInput(value("ac"), value("xf"), 50.0, value("br"), 1.0, value("cap"), 25.0, value("ind"), 1.0, value("res"), 5.0, value("relay"), value("fuse"), lampV, lampW),
    )
    val lampGlow = if (out == null) 0f else (out.lampWatts / lampW).toFloat().coerceIn(0.1f, 1.2f)
    val names = mapOf(
        "ac" to t("Mains", "উৎস"), "fuse" to t("Fuse", "ফিউজ"), "xf" to t("Transformer", "ট্রান্সফর্মার"),
        "br" to t("Bridge", "ব্রিজ"), "cap" to t("Capacitor", "ক্যাপাসিটর"), "ind" to t("Inductor", "ইন্ডাক্টর"),
        "res" to t("Resistor", "রেজিস্টর"), "relay" to t("Relay", "রিলে"), "lamp" to t("Lamp", "বাতি"),
    )
    val block: @Composable (String, Modifier) -> Unit = { key, m ->
        val ownBlock = ownReal && own.key == key
        val editKey = edit.key
        val typing = editKey != null && (editKey == key || (key == "lamp" && editKey.startsWith("lamp")))
        val tap: (() -> Unit)? = if (ownBlock) {
            if (own.box >= 0) ({ onOwnTap(own.box) }) else null
        } else ({
            edit.text = ""
            edit.key = if (key == "lamp") "lampV" else key
        })
        // v0.1.400: the light look has bigger blocks (sample E153-B)
        if (WhiteLook.on) LabBlockLight(key, names[key] ?: key, shown(key), key == own.key || typing, if (key == "lamp") lampGlow else 0f, tap, m)
        else LabBlock(key, names[key] ?: key, shown(key), key == own.key || typing, if (key == "lamp") lampGlow else 0f, tap, m)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val note = if (own.absent) t(
            "This part is not in the standard circuit, so it does not change the output. Tap a block to type its value.",
            "এই যন্ত্র স্ট্যান্ডার্ড সার্কিটে নেই, তাই আউটপুট বদলায় না। যেকোনো ব্লকে চাপলে তার মান লিখতে পারবেন।",
        ) else if (ownReal) t(
            "The value of this page sits in the circuit. Tap another block to type its value.",
            "এই পেজের মান সার্কিটে বসেছে। অন্য ব্লকে চাপলে তার মান লিখতে পারবেন।",
        ) else t("Tap a block to type its value.", "ব্লকে চাপলে তার মান লিখতে পারবেন।")
        // v0.1.400 (sample E153-B): in the light look the result card stands on top and the circuit is 3 x 3 big blocks
        if (WhiteLook.on) {
            if (out != null) {
                val over = out.lampVolts > lampV * 1.05
                val dim = out.lampVolts < lampV * 0.8
                val lampOk = out.lampWatts <= lampW * 1.05
                LabResultLight(
                    fm(out.lampVolts), if (over) t("above the lamp", "বাতির সীমার উপরে") else if (dim) t("dim", "ম্লান") else t("good", "ঠিক"),
                    if (over) LabBad else if (dim) LabWarn else LabOk,
                    fm(out.amps) + " A", fm(out.lampWatts) + " W", fm(out.lampWatts / lampW * 100.0) + "%", if (!lampOk) LabBad else if (out.lampWatts > lampW * 0.8) LabWarn else LabOk,
                    fm(out.rippleVolts) + " V",
                )
            }
            BasicText(note, style = TextStyle(color = LabGrey, fontSize = 12.sp, fontFamily = InterFamily))
            LabCircuitLight(phase, block)
        }
        if (!WhiteLook.on) BasicText(note, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        if (!WhiteLook.on) LabLegend()
        if (!WhiteLook.on) Column(Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                listOf("ac", "fuse", "xf", "br", "cap").forEachIndexed { n, key ->
                    // The wire before the capacitor comes after the bridge, so it is DC
                    if (n > 0) LabWire(phase, false, n >= 4, Modifier.width(12.dp).fillMaxHeight())
                    block(key, Modifier.weight(1f))
                }
            }
            LabDrop(phase, Modifier.fillMaxWidth().height(18.dp))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(GColors.Receive.copy(alpha = 0.16f)).padding(horizontal = 2.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    BasicText(t("Output", "আউটপুট"), maxLines = 1, style = TextStyle(color = GColors.Receive, fontSize = 9.sp, fontFamily = InterFamily))
                    BasicText(if (out == null) "—" else fm(out.lampVolts) + " V", maxLines = 1, modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
                listOf("lamp", "relay", "res", "ind").forEach { key ->
                    LabWire(phase, true, true, Modifier.width(12.dp).fillMaxHeight())
                    block(key, Modifier.weight(1f))
                }
            }
        }
        // The box where the tapped block is typed (the page's keypad writes into it)
        val editing = edit.key
        val target = LAB_TARGETS.firstOrNull { it.key == editing }
        if (target != null) {
            LabEditor(
                target, value(target.key), edit,
                onPreset = { p -> vals[target.key] = p },
                onLampSwitch = if (target.key.startsWith("lamp")) ({ k -> edit.text = ""; edit.key = k }) else null,
            )
        }
        if (out == null) {
            BasicText(
                t("These numbers cannot make a working circuit (check the secondary voltage and the values).", "এই মানে সার্কিট চলে না (সেকেন্ডারি ভোল্টেজ ও মানগুলো দেখুন)।"),
                style = TextStyle(color = GColors.Give, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
        } else {
            val over = out.lampVolts > lampV * 1.05
            val dim = out.lampVolts < lampV * 0.8
            if (!WhiteLook.on) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(t("OUTPUT", "আউটপুট"), fm(out.lampVolts) + " V", if (over) t("above the lamp", "বাতির সীমার উপরে") else if (dim) t("dim", "ম্লান") else t("good", "ঠিক"), !over, Modifier.weight(1f))
                StatBox(t("CURRENT", "কারেন্ট"), fm(out.amps) + " A", "", true, Modifier.weight(1f))
                StatBox(t("LAMP", "বাতি"), fm(out.lampWatts) + " W", fm(out.lampWatts / lampW * 100.0) + "%", out.lampWatts <= lampW * 1.05, Modifier.weight(1f))
            }
            val loadNames = listOf(
                t("Fuse", "ফিউজ"), t("Transformer", "ট্রান্সফর্মার"), t("Bridge", "ব্রিজ"), t("Capacitor", "ক্যাপাসিটর"),
                t("Inductor", "ইন্ডাক্টর"), t("Resistor", "রেজিস্টর"), t("Relay contact", "রিলে কন্টাক্ট"), t("Lamp", "বাতি"),
            )
            if (WhiteLook.on) LabLoadsLight(loadNames, out.loads)
            else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                BasicText(t("LOAD OF EACH PART (of its rating)", "প্রতিটি অংশের লোড (রেটিংয়ের)"), style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                out.loads.forEachIndexed { n, load ->
                    val color = if (load > 1.0) GColors.Give else if (load > 0.8) GColors.Amber else GColors.Receive
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(loadNames[n], maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(92.dp), style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontFamily = InterFamily))
                        Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(GColors.Background)) {
                            Box(Modifier.fillMaxWidth(load.toFloat().coerceIn(0.02f, 1f)).height(7.dp).background(color))
                        }
                        BasicText(Math.round(load * 100.0).toString() + "%", maxLines = 1, modifier = Modifier.width(48.dp), style = TextStyle(color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = TextAlign.End))
                    }
                }
            }
            out.loads.forEachIndexed { n, load ->
                if (load > 1.0 && n < loadNames.size) {
                    WarnLine(loadNames[n] + " " + Math.round(load * 100.0) + "%", t("a bigger rating or a smaller load", "বড় রেটিং বা কম লোড"))
                }
            }
            BasicText(
                t("Ripple at the lamp is about ", "বাতিতে রিপল প্রায় ") + fm(out.rippleVolts) + " V. " +
                    t("Ripple, bridge drop and transformer current are rough textbook figures.", "রিপল, ব্রিজের ড্রপ ও ট্রান্সফর্মারের কারেন্ট প্রচলিত সূত্রের প্রায় মান।"),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily),
            )
        }
    }
}

/** Which block of the Circuit Lab is the part of this page, and the value it brings from the page's own boxes. */
internal fun labOwnFor(panel: String, v: List<Double>, resOhms: Double): LabOwn {
    fun at(i: Int): Double = if (i < v.size) v[i] else Double.NaN
    return when (panel) {
        "cap" -> LabOwn("cap", at(2), box = 2)
        "ind" -> LabOwn("ind", at(2), box = 2)
        "xf" -> LabOwn("xf", at(1), box = 1)
        "resistor" -> LabOwn("res", resOhms)
        "ledr" -> {
            val volts = at(0) - at(1)
            val amps = at(2) / 1000.0
            LabOwn("res", if (volts > 0.0 && amps > 0.0) volts / amps else Double.NaN)
        }
        "comp:diode" -> LabOwn("br", 2.0 * at(2), box = 2)
        "comp:prot" -> LabOwn("fuse", Double.NaN)
        "comp:relay" -> LabOwn("relay", Double.NaN)
        else -> LabOwn("", Double.NaN, true)
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// v0.1.400 (sample E153-B): the light look of the Circuit Lab. The result card on top, the circuit as 3 x 3 big blocks
// with thicker wires, and the load of each part in its own card. The dark look keeps the old panel.
// ---------------------------------------------------------------------------------------------------------------------

private val LabInk = Color(0xFF22252B)
private val LabGrey = Color(0xFF6B7079)
private val LabTile = Color(0xFFF3F5F8)
private val LabCard = Color(0xFFFFFFFE)
private val LabTrack = Color(0xFFEEF0F3)
private val LabOk = Color(0xFF1E8E3E)
private val LabWarn = Color(0xFFC77700)
private val LabBad = Color(0xFFD93025)
private val LabLampInk = Color(0xFFE8A100)
// Wire colours of the light look: L red, N blue, DC + orange, DC − dark grey
private val LabLightL = Color(0xFFD93025)
private val LabLightN = Color(0xFF1A73E8)
private val LabLightP = Color(0xFFE8641B)
private val LabLightM = Color(0xFF3A3F47)

/** The result card: the output at the lamp, its state, and the current, lamp and ripple tiles. */
@Composable
private fun LabResultLight(volts: String, state: String, stateColor: Color, current: String, lamp: String, lampPct: String, lampColor: Color, ripple: String) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(LabCard).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(t("OUTPUT AT THE LAMP", "বাতিতে আউটপুট"), style = TextStyle(color = LabGrey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicText(volts, style = TextStyle(color = LabInk, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                    BasicText(" V DC", modifier = Modifier.padding(bottom = 5.dp), style = TextStyle(color = LabGrey, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
            if (state.isNotEmpty()) Row(
                Modifier.clip(RoundedCornerShape(14.dp)).background(stateColor.copy(alpha = 0.12f)).padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(stateColor))
                BasicText(state, maxLines = 1, style = TextStyle(color = stateColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple(t("Current", "কারেন্ট"), current, ""), Triple(t("Lamp", "বাতি"), lamp, lampPct), Triple(t("Ripple", "রিপল"), ripple, "")).forEach { (name, value, extra) ->
                // v0.1.412 (sample E175): white tiles with a soft shadow, no grey
                Column(Modifier.weight(1f).whiteLift(RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(LabCard).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    BasicText(name, maxLines = 1, style = TextStyle(color = LabGrey, fontSize = 11.sp, fontFamily = InterFamily))
                    Row(verticalAlignment = Alignment.Bottom) {
                        BasicText(value, maxLines = 1, style = TextStyle(color = LabInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                        if (extra.isNotEmpty()) BasicText(" " + extra, maxLines = 1, modifier = Modifier.padding(bottom = 1.dp), style = TextStyle(color = lampColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                }
            }
        }
    }
}

/** One big block of the light circuit. */
@Composable
private fun LabBlockLight(kind: String, name: String, value: String, selected: Boolean, glow: Float, onClick: (() -> Unit)?, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val ink = if (kind == "lamp") LabLampInk else WhiteLook.BlueDeep
    Column(
        // v0.1.412 (samples E174, E175): no line round the chosen block; it is soft blue, every block has the soft shadow
        modifier.height(88.dp).whiteLift(shape).clip(shape)
            .background(if (selected) WhiteLook.EqSoft else LabCard)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(width = 40.dp, height = 28.dp)) { drawLabSymbol(kind, glow, ink, ink) }
        BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp), style = TextStyle(color = LabGrey, fontSize = 11.sp, fontFamily = InterFamily))
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = LabInk, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/**
 * The two wires between two light blocks, with a dot of current that runs along the upper one and an arrow that shows the
 * way the current goes; [leftward] for the middle row, which runs from right to left.
 */
@Composable
private fun LabWireLight(phase: Float, dc: Boolean, modifier: Modifier, leftward: Boolean = false) {
    val top = if (dc) LabLightP else LabLightL
    val bottom = if (dc) LabLightM else LabLightN
    Canvas(modifier) {
        val y1 = size.height * 0.44f
        val y2 = size.height * 0.56f
        val sw = 2.dp.toPx()
        drawLine(top, Offset(0f, y1), Offset(size.width, y1), sw)
        drawLine(bottom, Offset(0f, y2), Offset(size.width, y2), sw)
        // v0.1.414 (sample E187): the arrow of the way the current goes
        val cx = size.width / 2f
        val ah = 4.5.dp.toPx()
        val aw = 7.dp.toPx()
        val tri = Path().apply {
            if (leftward) { moveTo(cx - aw / 2f, y1); lineTo(cx + aw / 2f, y1 - ah); lineTo(cx + aw / 2f, y1 + ah) }
            else { moveTo(cx + aw / 2f, y1); lineTo(cx - aw / 2f, y1 - ah); lineTo(cx - aw / 2f, y1 + ah) }
            close()
        }
        drawPath(tri, top)
        // v0.1.414.1: no running dot; the arrow alone shows the way, as in sample E187
    }
}

/** The two wires that go down from one row of blocks to the next, at the right end or ([left]) at the left end, with an arrow down. */
@Composable
private fun LabDropLight(dc: Boolean, modifier: Modifier, left: Boolean = false) {
    Canvas(modifier) {
        val block = (size.width - 2f * 20.dp.toPx()) / 3f
        val mid = if (left) block * 0.5f else size.width - block * 0.5f
        val xa = mid - 5.dp.toPx()
        val xb = mid + 5.dp.toPx()
        val sw = 2.dp.toPx()
        val a = if (dc) LabLightP else LabLightL
        drawLine(a, Offset(xa, 0f), Offset(xa, size.height), sw)
        drawLine(if (dc) LabLightM else LabLightN, Offset(xb, 0f), Offset(xb, size.height), sw)
        val ah = 4.5.dp.toPx()
        val cy = size.height / 2f
        val tri = Path().apply { moveTo(xa, cy + ah); lineTo(xa - ah, cy - ah); lineTo(xa + ah, cy - ah); close() }
        drawPath(tri, a)
    }
}

/** The light circuit: three rows of three blocks, and the key of the wire colours. */
@Composable
private fun LabCircuitLight(phase: Float, block: @Composable (String, Modifier) -> Unit) {
    // v0.1.414 (sample E187): the blocks follow the path like a snake: the first row left to right, down at the right, the
    // middle row right to left (shown as inductor, capacitor, bridge), down at the left, the last row left to right
    val rows = listOf(listOf("ac", "fuse", "xf"), listOf("ind", "cap", "br"), listOf("res", "relay", "lamp"))
    val order = listOf("ac", "fuse", "xf", "br", "cap", "ind", "res", "relay", "lamp")
    // v0.1.412 (sample E175): no big grey box round the blocks; they sit on the white card with their own shadows
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                row.forEachIndexed { n, key ->
                    // Before the bridge the wires are mains (L and N); from the bridge on they are DC
                    if (n > 0) LabWireLight(phase, r > 0, Modifier.width(20.dp).height(88.dp), leftward = r == 1)
                    // the step number of the block in blue at its top left, no round fill
                    Box(Modifier.weight(1f)) {
                        block(key, Modifier.fillMaxWidth())
                        BasicText(
                            (order.indexOf(key) + 1).toString(), modifier = Modifier.padding(start = 9.dp, top = 6.dp),
                            style = TextStyle(color = WhiteLook.BlueDeep, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
                        )
                    }
                }
            }
            if (r < 2) LabDropLight(r > 0, Modifier.fillMaxWidth().height(22.dp), left = r == 1)
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            listOf(LabLightL to "L", LabLightN to "N", LabLightP to "DC +", LabLightM to "DC −").forEach { (c, name) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(c))
                    BasicText(name, style = TextStyle(color = LabGrey, fontSize = 10.sp, fontFamily = InterFamily))
                }
            }
        }
        // v0.1.414 (sample E187): the whole path in one line
        BasicText(
            t("Mains → Fuse → Transformer → Bridge → Capacitor → Inductor → Resistor → Relay → Lamp", "মেইনস → ফিউজ → ট্রান্সফর্মার → ব্রিজ → ক্যাপাসিটর → ইন্ডাক্টর → রেজিস্টর → রিলে → বাতি"),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            style = TextStyle(color = LabGrey, fontSize = 11.sp, textAlign = TextAlign.Center, fontFamily = InterFamily),
        )
    }
}

/** The load of each part, in its own card. */
@Composable
private fun LabLoadsLight(names: List<String>, loads: List<Double>) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(LabCard).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(t("LOAD OF EACH PART", "প্রতিটি অংশের লোড"), style = TextStyle(color = LabGrey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
        loads.forEachIndexed { n, load ->
            val color = if (load > 1.0) LabBad else if (load > 0.8) LabWarn else LabOk
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(names.getOrElse(n) { "" }, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(96.dp), style = TextStyle(color = LabInk, fontSize = 12.sp, fontFamily = InterFamily))
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(LabTrack)) {
                    Box(Modifier.fillMaxWidth(load.toFloat().coerceIn(0.02f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
                }
                BasicText(Math.round(load * 100.0).toString() + "%", maxLines = 1, modifier = Modifier.width(44.dp), style = TextStyle(color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = TextAlign.End))
            }
        }
    }
}
