package com.lantechbd.onemate.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lantechbd.onemate.data.TorchControl
import com.lantechbd.onemate.engine.Morse

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-J1 to J5): the Torch page with SOS, flashing and Morse code, and the light of the screen.
// ---------------------------------------------------------------------------------------------

private val POWER = listOf("M12 3v9", "M6.5 7a8 8 0 1 0 11 0")

@Composable
internal fun TorchScreen(start: String = "", onBack: () -> Unit) {
    val context = LocalContext.current
    remember { TorchControl.ensure(context); if (start == "sos" || ToolPick.take() == "sos") TorchControl.choose(context, TorchControl.SOS); true }
    PagePart(if (TorchControl.mode == TorchControl.SOS) "sos" else "")
    ReportResult(null)
    // Blinking ends when the page is left; the steady light goes on
    DisposableEffect(Unit) { onDispose { TorchControl.left(context) } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) TorchControl.left(context) }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    val bn = calBn
    val on = TorchControl.on
    val mode = TorchControl.mode
    val has = remember { TorchControl.has(context) }
    var screen by remember { mutableStateOf(false) }
    // From the Emergency page the SOS signal begins at once
    LaunchedEffect(Unit) { if (start == "sos" && has && !TorchControl.on) TorchControl.start(context) }
    rememberNow(if (on) 500L else 5000L)
    KPage(t("Torch", "টর্চ"), onBack, help = toolHelp("torch")) {
        Gap(6.0)
        KSegment(listOf(t("Torch", "টর্চ"), t("Screen light", "স্ক্রিনের আলো")), 0, gap = 8.0) { if (it == 1) screen = true }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TorchPicture(on, Modifier.size(width = 332.dp, height = 292.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (has) TorchControl.toggle(context) else islamToast(context, t("This phone has no torch. Use the light of the screen.", "এই ফোনে টর্চ নেই। স্ক্রিনের আলো ব্যবহার করুন।")) })
        }
        Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Tx(
                if (!has) t("No torch in this phone", "এই ফোনে টর্চ নেই") else if (!on) t("Off", "বন্ধ আছে") else when (mode) {
                    TorchControl.SOS -> t("SOS signal is on", "SOS সংকেত চলছে"); TorchControl.FLASH -> t("Flashing", "ঝলক চলছে"); TorchControl.MORSE -> t("Morse code is on", "মোর্স সংকেত চলছে"); else -> t("On", "জ্বলছে")
                }, 20.0, 600, line = 27.0, lines = 1,
            )
            val left = ((TorchControl.endAt - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L).toInt()
            Tx(
                if (!on) (if (has) t("Tap the torch to switch it on", "জ্বালাতে টর্চে চাপুন") else t("The screen can give light", "স্ক্রিন দিয়ে আলো জ্বালানো যাবে")) else if (mode == TorchControl.SOS) t("Three short, three long, three short", "তিন ছোট, তিন লম্বা, তিন ছোট আলো")
                else if (TorchControl.endAt == 0L) t("Tap the torch to switch it off", "নেভাতে টর্চে চাপুন")
                else if (bn) (if (left >= 60) dg(left / 60, true) + " মিনিট " else "") + dg(left % 60, true) + " সেকেন্ড পরে নিজে বন্ধ হবে" else "Turns off by itself in " + (if (left >= 60) "${left / 60} min " else "") + "${left % 60} s",
                13.0, color = Kc.muted, line = 19.0, lines = 1,
            )
        }
        if (mode == TorchControl.STEADY && on && TorchControl.steps > 1) KCard(v = 13.0) { AmberSlider(t("Brightness", "উজ্জ্বলতা"), dg(Math.round(TorchControl.level * 100f), bn) + "%", TorchControl.level) { TorchControl.bright(context, it) } }
        if (mode == TorchControl.SOS) KCard(v = 16.0) { CodeRow(Morse.signs("SOS"), "SOS", if (on) TorchControl.step else -1) }
        if (mode == TorchControl.FLASH) KCard(v = 13.0) {
            AmberSlider(t("Speed", "গতি"), if (bn) "সেকেন্ডে ${dg(TorchControl.speed, true)} বার" else "${TorchControl.speed} a second", (TorchControl.speed - 1) / 2f) { TorchControl.pace(context, 1 + Math.round(it * 2f)) }
            Tx(t("Not more than 3 a second: fast flashes can harm some people.", "সেকেন্ডে ৩ বারের বেশি নয়, দ্রুত ঝলক কারও কারও ক্ষতি করতে পারে।"), 12.0, color = Kc.muted, line = 17.0, modifier = Modifier.padding(top = 8.dp))
        }
        if (mode == TorchControl.MORSE) MorseCard(on)
        KCard(v = 13.0) {
            Tx(t("Mode", "ধরন"), 14.5, 600, modifier = Modifier.padding(bottom = 10.dp))
            Modes(listOf(t("Steady", "স্থির"), "SOS", t("Flash", "ঝলক"), t("Morse", "মোর্স")), mode) { TorchControl.choose(context, it) }
        }
        if (mode == TorchControl.SOS || mode == TorchControl.MORSE) KCard(v = 10.0) {
            Row(Modifier.fillMaxWidth().clickable { TorchControl.loud(context, !TorchControl.sound) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(ClockIc.sound, 21.dp, Kc.blue, 1.9f)
                Tx(t("Play the sound too", "সাথে শব্দও বাজবে"), 14.5, 500, modifier = Modifier.weight(1f), lines = 1)
                SettingSwitch(TorchControl.sound)
            }
        }
        if (mode != TorchControl.SOS) KCard(v = 13.0) {
            val times = listOf(0, 5, 10, 30)
            Tx(t("Turn off after", "নিজে বন্ধ হবে"), 14.5, 600, modifier = Modifier.padding(bottom = 10.dp))
            Modes(times.map { if (it == 0) t("Never", "না") else if (bn) dg(it, true) + " মি" else "$it min" }, times.indexOf(TorchControl.minutes)) { TorchControl.after(context, times[it]) }
        }
    }
    if (screen) ScreenLight { screen = false }
}

@Composable
private fun Modes(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == at
            Box(Modifier.weight(1f).height(40.dp).then(if (on) Modifier.clip(RoundedCornerShape(11.dp)).background(Kc.blueBg) else Modifier.kBox(11)).clickable { onPick(i) }, contentAlignment = Alignment.Center) { Tx(n, 13.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, lines = 1) }
        }
    }
}

/** A name, an orange value, and an orange line with a large white mark. */
@Composable
private fun AmberSlider(name: String, value: String, part: Float, onPart: (Float) -> Unit) {
    val act by rememberUpdatedState(onPart)
    Row(Modifier.fillMaxWidth()) { Tx(name, 14.5, 600, modifier = Modifier.weight(1f), lines = 1); Tx(value, 14.5, 600, Kc.amber, lines = 1) }
    Box(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 2.dp)) { BoxWithConstraints(
        Modifier.fillMaxWidth().height(26.dp).pointerInput(Unit) { detectTapGestures { act((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); act((change.position.x / size.width).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        val wide = maxWidth.value
        val p = part.coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (WhiteLook.on) Color(0xFFE6ECF8) else Kc.track))
        Box(Modifier.width((wide * p).dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFF2A93B)))
        Box(Modifier.offset(x = (wide * p - 13f).coerceIn(0f, wide - 26f).dp).size(26.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White))
    } }
}

/** The dots and dashes of a message; the ones that were sent are orange, and each letter stands under its signs. */
@Composable
private fun CodeRow(signs: List<Morse.Sign>, text: String, step: Int) {
    val rest = if (WhiteLook.on) Color(0xFFE6ECF8) else Kc.track
    // SOS stands as in a picture book; a longer text has smaller signs and goes on in the next row
    val small = text.length > 3
    val dot = if (small) 8 else 11
    val dash = if (small) 21 else 30
    val space = if (small) 4 else 6
    val apart = if (small) 16 else 26
    val letters = signs.withIndex().filter { it.value.kind == '.' || it.value.kind == '-' }.groupBy { it.value.letter }.toList()
    val rows = ArrayList<MutableList<Pair<Int, List<IndexedValue<Morse.Sign>>>>>()
    var wide = 1000
    letters.forEach { l ->
        val w = l.second.sumOf { (if (it.value.kind == '.') dot else dash) + space } - space + apart
        if (wide + w > 300) { rows.add(mutableListOf()); wide = 0 }
        rows.last().add(l)
        wide += w
    }
    rows.forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth().padding(top = if (r == 0) 0.dp else 12.dp), horizontalArrangement = Arrangement.Center) {
            row.forEachIndexed { n, (at, marks) ->
                Column(Modifier.padding(start = if (n == 0) 0.dp else apart.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.height(11.dp), horizontalArrangement = Arrangement.spacedBy(space.dp), verticalAlignment = Alignment.CenterVertically) { marks.forEach { (i, s) -> Box(Modifier.size(width = (if (s.kind == '.') dot else dash).dp, height = dot.dp).clip(RoundedCornerShape(6.dp)).background(if (step >= i) Color(0xFFF2A93B) else rest)) } }
                    Tx(text[at].toString(), 13.0, 600, Kc.muted, Modifier.padding(top = if (small) 6.dp else 9.dp))
                }
            }
        }
    }
}

@Composable
private fun MorseCard(on: Boolean) {
    val context = LocalContext.current
    val words = TorchControl.text
    val sent = Morse.clean(words.ifEmpty { "HELP" })
    KCard(v = 14.0) {
        KField(t("Text in English letters", "ইংরেজি অক্ষরে লিখুন"), words, "HELP", Modifier.fillMaxWidth()) { TorchControl.write(context, it.take(40)) }
        Gap(14.0)
        if (sent.isEmpty()) Tx(t("Write it with A to Z and digits.", "A থেকে Z আর সংখ্যা দিয়ে লিখুন।"), 12.5, color = Kc.muted)
        else Box(Modifier.faint(words.isEmpty() && !on)) { Column(Modifier.fillMaxWidth()) { CodeRow(Morse.signs(sent), sent, if (on) TorchControl.step else -1) } }
    }
}

/** The drawn torch; its light goes up from the head when it is on. */
@Composable
private fun TorchPicture(on: Boolean, modifier: Modifier) {
    val page = WhiteLook.on
    Canvas(modifier) {
        val u = size.width / 332f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        if (on) {
            val beam = Path().apply { moveTo(118f * u, 158f * u); lineTo(22f * u, 0f); lineTo(310f * u, 0f); lineTo(214f * u, 158f * u); close() }
            drawPath(beam, Brush.verticalGradient(0f to Color(0x00FFF0C9), 0.45f to Color(0x61FFE39A), 1f to Color(0xD9FFD76A), startY = 0f, endY = 158f * u))
            scale(1f, 44f / 86f, o(166f, 156f)) { drawCircle(Brush.radialGradient(listOf(Color(0xE6FFE08A), Color(0x00FFE08A)), o(166f, 156f), 86f * u), 86f * u, o(166f, 156f)) }
        }
        val head = Path().apply {
            moveTo(118f * u, 156f * u); lineTo(214f * u, 156f * u); lineTo(214f * u, 172f * u); cubicTo(214f * u, 176f * u, 213f * u, 179f * u, 211f * u, 182f * u); lineTo(196f * u, 204f * u); lineTo(136f * u, 204f * u)
            lineTo(121f * u, 182f * u); cubicTo(119f * u, 179f * u, 118f * u, 176f * u, 118f * u, 172f * u); close()
        }
        drawPath(head, Brush.horizontalGradient(0f to Color(0xFF7AA9F5), 0.45f to Color(0xFF4D8DF7), 1f to Color(0xFF2F6FDB), startX = 118f * u, endX = 214f * u))
        drawOval(if (on) Color(0xFFFFF3CC) else if (page) Color(0xFFDCE5F4) else Color(0xFF7F8CA3), o(118f, 146.5f), Size(96f * u, 19f * u))
        drawOval(Color(0xFF2F6FDB), o(118f, 146.5f), Size(96f * u, 19f * u), style = Stroke(3.5f * u))
        val body = Path().apply {
            moveTo(136f * u, 204f * u); lineTo(196f * u, 204f * u); lineTo(196f * u, 270f * u)
            arcTo(Rect(168f * u, 256f * u, 196f * u, 284f * u), 0f, 90f, false); lineTo(150f * u, 284f * u); arcTo(Rect(136f * u, 256f * u, 164f * u, 284f * u), 90f, 90f, false); close()
        }
        drawPath(body, Brush.horizontalGradient(0f to Color(0xFF5E97F2), 0.45f to Color(0xFF3F80EA), 1f to Color(0xFF2A63C6), startX = 136f * u, endX = 196f * u))
        for (y in listOf(262f, 269f)) drawLine(Color(0x592457B0), o(141f, y), o(191f, y), 2.4f * u, StrokeCap.Round)
        drawCircle(Color.White, 21f * u, o(166f, 232f))
        drawCircle(if (on) Color(0xFFF6B73C) else Color.White, 21f * u, o(166f, 232f), style = Stroke(3.5f * u))
        val ink = if (on) Color(0xFFE08600) else Color(0xFF2F6FDB)
        drawLine(ink, o(166f, 224f), o(166f, 232f), 2.4f * u, StrokeCap.Round)
        drawArc(ink, -45.6f, 271.2f, false, o(159f, 225.4f), Size(14f * u, 14f * u), style = Stroke(2.4f * u, cap = StrokeCap.Round))
    }
}

// ---- the light of the screen (J4) ----

private class Glow(val en: String, val bn: String, val fill: Color, val ink: Color, val useEn: String, val useBn: String)
private val GLOWS = listOf(
    Glow("White", "সাদা", Color(0xFFFFFFFF), Color(0xFF4A4F57), "Bright light, like a lamp", "উজ্জ্বল আলো, বাতির মতো"),
    Glow("Warm", "উষ্ণ", Color(0xFFFFE2B0), Color(0xFF6B4A17), "Soft light, for reading or a child's room", "নরম আলো, পড়া বা শিশুর ঘরের জন্য"),
    Glow("Orange", "কমলা", Color(0xFFFFB27A), Color(0xFF6B3A12), "Easy on the eyes at night", "রাতে চোখের জন্য আরামের"),
    Glow("Red", "লাল", Color(0xFFFF6B5E), Color(0xFF5A1510), "The eyes stay used to the dark", "চোখ অন্ধকারে মানিয়ে থাকে"),
    Glow("Blue", "নীল", Color(0xFFBFD8FF), Color(0xFF1F3A66), "Cool light, for pictures", "ঠান্ডা আলো, ছবি তোলার জন্য"),
)

@Composable
internal fun ScreenLight(onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val p = remember { context.getSharedPreferences("onemate_torch", android.content.Context.MODE_PRIVATE) }
    var at by remember { mutableStateOf(p.getInt("glow", 1).coerceIn(0, GLOWS.size - 1)) }
    var level by remember { mutableStateOf(p.getFloat("glowLevel", 0.6f)) }
    val g = GLOWS[at]
    KFull(onClose, g.fill, bright = level) {
        val round: @Composable (Modifier, List<String>, Float) -> Unit = { m, icon, w -> Box(m.size(34.dp).shadow(3.dp, CircleShape, clip = false).clip(CircleShape).background(Color.White).clickable(onClick = onClose), contentAlignment = Alignment.Center) { SvgIcon(icon, 18.dp, Color(0xFF22252B), w) } }
        round(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 24.dp), Ki.left, 2.4f)
        round(Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 24.dp), POWER, 2.2f)
        Column(Modifier.fillMaxWidth().padding(top = 200.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Tx(t("Screen light", "স্ক্রিনের আলো"), 22.0, 600, g.ink)
            Tx(if (bn) g.useBn else g.useEn, 14.0, color = g.ink.copy(alpha = 0.8f), modifier = Modifier.padding(top = 4.dp), align = TextAlign.Center)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 22.dp)) { Column(Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(18.dp), clip = false).clip(RoundedCornerShape(18.dp)).background(Kc.card).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }.padding(horizontal = 9.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                GLOWS.forEachIndexed { i, x ->
                    val on = i == at
                    Column(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { at = i; p.edit().putInt("glow", i).apply() }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(52.dp).then(if (on) Modifier.clip(CircleShape).background(Kc.blue).padding(2.5.dp).clip(CircleShape).background(Color.White).padding(2.5.dp) else Modifier.padding(5.dp)), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(42.dp).then(if (on) Modifier else Modifier.shadow(2.dp, CircleShape, clip = false)).clip(CircleShape).background(x.fill))
                        }
                        Tx(if (bn) x.bn else x.en, 12.0, if (on) 600 else 500, if (on) Kc.blue else Kc.soft, Modifier.padding(top = 3.dp), lines = 1)
                    }
                }
            }
            Column(Modifier.padding(horizontal = 5.dp)) { AmberSlider(t("Brightness", "উজ্জ্বলতা"), dg(Math.round(level * 100f), bn) + "%", level) { level = it.coerceIn(0.05f, 1f); p.edit().putFloat("glowLevel", level).apply() } }
        } }
    }
}
