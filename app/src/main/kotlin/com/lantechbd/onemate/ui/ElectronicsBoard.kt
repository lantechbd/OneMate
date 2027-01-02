package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.BoardDyn
import com.lantechbd.onemate.engine.BoardKind
import com.lantechbd.onemate.engine.BoardPart
import com.lantechbd.onemate.engine.BoardProgram
import com.lantechbd.onemate.engine.BoardState
import com.lantechbd.onemate.engine.BoardWire
import com.lantechbd.onemate.engine.CircuitSolver
import com.lantechbd.onemate.engine.TruthCircuit
import com.lantechbd.onemate.engine.PartState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// v0.1.288: the Electronics page, first step (K-5). v0.1.289: Undo, zoom and pan, wires follow a turn.
// v0.1.299: a board five times as wide and as high, moved with two fingers; Share and Download.
// v0.1.294: page words and the sideways move to the next page (K-12).
// v0.1.293: ready examples, smoke over a burning LED and a glowing hot resistor (part of K-8).
// v0.1.292: ground marks and junction dots (rest of K-9).
// v0.1.291: logic gates and a controller board with a step program (K-6).
// v0.1.290: tools panel (K-7), "Why?" for the picked part (K-8), Flip, Pause and a voltage probe (K-9). A board where parts are dragged in, joined with wires and given
// values; the picture (glow, spin, moving dots) is drawn from the solved state of the board at every frame.

// v0.1.299: the board has room in every direction. The window shows 12 x 11 steps of it at 1x; the first circuit
// stands in the middle (BD_OX, BD_OY), so there is room to the left and above as well as to the right and below.
private const val BD_COLS = 60
private const val BD_ROWS = 55
// v0.1.308: the zoom of the board; 0.2 shows the whole board (60 by 55 points) in a window of 12 by 11
private const val BD_ZOOM_MIN = 0.2f
private const val BD_ZOOM_MAX = 10f
private const val BD_VIEW_COLS = 12
private const val BD_VIEW_ROWS = 11
private const val BD_OX = 24
private const val BD_OY = 22
private val BdCopper = Color(0xFF3FB58A)
private val BdRed = Color(0xFFF0553F)
private val BdGreen = Color(0xFF2FBF71)
private val BdBlue = Color(0xFF8FB4F0)

/** The grid of the board inside a box of [w] x [h] pixels: grid point (gx, gy) stands at ([px], [py]). v0.1.289: [zoom] enlarges it, [pan] moves it. */
private class BoardGeo(w: Float, h: Float, zoom: Float = 1f, pan: Offset = Offset.Zero, fitCell: Float = 0f, fitOx: Float = 0f, fitOy: Float = 0f) {
    // v0.1.353: with fitCell above zero the grid is placed exactly (the read-only diagram card), ignoring zoom and pan
    val cell: Float = if (fitCell > 0f) fitCell else max(1f, min(w / BD_VIEW_COLS, h / BD_VIEW_ROWS)) * zoom
    /** How far the enlarged board can be moved under the window (0 when it fits). */
    val roomX: Float = max(0f, cell * BD_COLS - w)
    val roomY: Float = max(0f, cell * BD_ROWS - h)
    val ox: Float = if (fitCell > 0f) fitOx else if (roomX <= 0f) (w - cell * BD_COLS) / 2f else -pan.x.coerceIn(0f, roomX)
    val oy: Float = if (fitCell > 0f) fitOy else if (roomY <= 0f) (h - cell * BD_ROWS) / 2f else -pan.y.coerceIn(0f, roomY)
    fun px(gx: Int): Float = ox + gx * cell
    fun py(gy: Int): Float = oy + gy * cell
    fun gx(x: Float): Int = ((x - ox) / cell).roundToInt().coerceIn(1, BD_COLS - 1)
    fun gy(y: Float): Int = ((y - oy) / cell).roundToInt().coerceIn(1, BD_ROWS - 1)
}

/** How a part looks at this moment, from the solved state. */
private class PartLook(val glow: Float = 0f, val spin: Float = 0f, val closed: Boolean = false, val bad: Boolean = false, val sound: Boolean = false)

private fun bdName(kind: BoardKind): String = when (kind) {
    BoardKind.BATTERY -> t("Battery", "ব্যাটারি")
    BoardKind.RESISTOR -> t("Resistor", "রেজিস্টর")
    BoardKind.LED -> "LED"
    BoardKind.LAMP -> t("Lamp", "বাতি")
    BoardKind.SWITCH -> t("Switch", "সুইচ")
    BoardKind.CAPACITOR -> t("Capacitor", "ক্যাপাসিটর")
    BoardKind.INDUCTOR -> t("Inductor", "ইন্ডাক্টর")
    BoardKind.MOTOR -> t("Fan motor", "ফ্যান মোটর")
    BoardKind.BUZZER -> t("Buzzer", "বাজার")
    BoardKind.POT -> t("Pot", "পট")
    BoardKind.POT3 -> t("Pot (3 pins)", "পট (৩ পিন)")
    BoardKind.LDR -> "LDR"
    BoardKind.THERMISTOR -> t("Thermistor", "থার্মিস্টর")
    BoardKind.CONTROLLER -> t("Controller", "কন্ট্রোলার")
    BoardKind.CLOCK -> t("555 clock", "555 ক্লক")
    BoardKind.DFF -> t("D flip-flop", "D ফ্লিপ-ফ্লপ")
    BoardKind.GROUND -> t("Ground", "গ্রাউন্ড")
    BoardKind.NETTAG -> t("Net tag", "নেট ট্যাগ")
    BoardKind.AC -> t("AC source", "এসি সোর্স")
    BoardKind.TRANSFORMER -> t("Transformer", "ট্রান্সফরমার")
    BoardKind.BRIDGE -> t("Bridge", "ব্রিজ রেক্টিফায়ার")
    BoardKind.FUSE -> t("Fuse", "ফিউজ")
    BoardKind.DIODE -> t("Diode", "ডায়োড")
    BoardKind.ZENER -> t("Zener", "জেনার")
    BoardKind.NPN -> "NPN"
    BoardKind.PNP -> "PNP"
    BoardKind.NMOS -> "N-MOSFET"
    BoardKind.BUTTON -> t("Push button", "পুশ বাটন")
    BoardKind.RELAY -> t("Relay", "রিলে")
    BoardKind.SEG7 -> t("7-segment", "৭-সেগমেন্ট")
    BoardKind.SPEAKER -> t("Speaker", "স্পিকার")
    BoardKind.VOLTMETER -> t("Voltmeter", "ভোল্টমিটার")
    BoardKind.AMMETER -> t("Ammeter", "অ্যামিটার")
    BoardKind.OPAMP -> t("Op-amp", "অপ-অ্যাম্প")
    BoardKind.REG7805 -> "7805"
    BoardKind.IC555 -> t("555 timer", "555 টাইমার")
    BoardKind.COUNTER -> t("Counter", "কাউন্টার")
    else -> kind.name
}

/** The names of the one or two values of a part that can be typed ("" = this kind has no such value). */
private fun bdFields(kind: BoardKind): Pair<String, String> = when (kind) {
    BoardKind.BATTERY -> t("Volts (V)", "ভোল্ট (V)") to ""
    BoardKind.RESISTOR -> t("Ohm (Ω)", "ওহম (Ω)") to t("Rating (W)", "রেটিং (W)")
    BoardKind.LED -> t("Forward V", "ফরওয়ার্ড V") to t("Rated mA", "রেটেড mA")
    BoardKind.LAMP -> t("Rated V", "রেটেড V") to t("Rated W", "রেটেড W")
    BoardKind.SWITCH -> "" to ""
    BoardKind.CAPACITOR -> "µF" to ""
    BoardKind.INDUCTOR -> "mH" to ""
    BoardKind.AC -> t("RMS volts (V)", "RMS ভোল্ট (V)") to t("Hertz (Hz)", "হার্জ (Hz)")
    BoardKind.TRANSFORMER -> t("Primary : secondary", "প্রাইমারি : সেকেন্ডারি") to ""
    BoardKind.BRIDGE -> t("Diode drop (V)", "ডায়োড ড্রপ (V)") to ""
    BoardKind.FUSE -> t("Blows above (A)", "যত A-এর উপরে ফাটে") to ""
    BoardKind.DIODE -> t("Forward V", "ফরওয়ার্ড V") to ""
    BoardKind.ZENER -> t("Zener V", "জেনার V") to t("Forward V", "ফরওয়ার্ড V")
    BoardKind.NMOS -> t("Threshold V", "থ্রেশহোল্ড V") to t("On (Ω)", "অন (Ω)")
    BoardKind.RELAY -> t("Coil V", "কয়েল V") to t("Coil (Ω)", "কয়েল (Ω)")
    BoardKind.MOTOR, BoardKind.BUZZER, BoardKind.SPEAKER -> t("Rated V", "রেটেড V") to t("Rated mA", "রেটেড mA")
    BoardKind.POT, BoardKind.POT3 -> t("Total (Ω)", "মোট (Ω)") to ""
    BoardKind.LDR -> t("Dark (Ω)", "অন্ধকারে (Ω)") to ""
    BoardKind.THERMISTOR -> t("At 25 °C (Ω)", "25 °C-এ (Ω)") to ""
    BoardKind.CLOCK -> t("Hz (0.1 to 30)", "Hz (০.১ থেকে ৩০)") to t("High time (%)", "হাই সময় (%)")
    else -> "" to ""
}

private fun bdFmt(d: Double, digits: Int = 2): String {
    val s = String.format(Locale.US, "%." + digits + "f", d)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

private fun bdAmp(i: Double): String {
    val a = abs(i)
    return when {
        a < 1e-6 -> "0 A"
        a < 1e-3 -> bdFmt(a * 1e6, 0) + " µA"
        a < 1.0 -> bdFmt(a * 1e3, 2) + " mA"
        else -> bdFmt(a, 2) + " A"
    }
}

private fun bdWatt(p: Double): String {
    val a = abs(p)
    return when {
        a < 1e-6 -> "0 W"
        a < 1.0 -> bdFmt(a * 1e3, 1) + " mW"
        else -> bdFmt(a, 2) + " W"
    }
}

private fun bdOhm(r: Double): String = when {
    r >= 1e6 -> bdFmt(r / 1e6) + " MΩ"
    r >= 1e3 -> bdFmt(r / 1e3) + " kΩ"
    else -> bdFmt(r) + " Ω"
}

/** The short text drawn beside a part on the board. */
private fun bdLabel(p: BoardPart, s: PartState?): String = when (p.kind) {
    BoardKind.BATTERY, BoardKind.LED, BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER, BoardKind.SPEAKER, BoardKind.ZENER -> bdFmt(p.first) + " V"
    BoardKind.AC -> bdFmt(p.first) + " V~"
    BoardKind.FUSE -> bdFmt(p.first) + " A"
    BoardKind.VOLTMETER -> if (s == null) "V" else bdFmt(abs(s.volts)) + " V"
    BoardKind.AMMETER -> if (s == null) "A" else bdAmp(s.amps)
    BoardKind.RESISTOR -> bdOhm(p.first)
    BoardKind.POT, BoardKind.POT3, BoardKind.LDR, BoardKind.THERMISTOR -> bdOhm(CircuitSolver.loadOhm(p))
    BoardKind.CAPACITOR -> bdFmt(p.first) + " µF"
    BoardKind.CLOCK -> bdFmt(p.first) + " Hz"
    BoardKind.INDUCTOR -> bdFmt(p.first) + " mH"
    BoardKind.SWITCH -> ""
    else -> if (p.kind.gate == 1) "NOT" else ""
}

/** A typed number (Bangla digits and a comma are accepted), or null when it is not a number above zero. */
private fun bdNum(text: String): Double? {
    val ascii = StringBuilder()
    for (c in text.trim()) {
        when {
            c in '\u09E6'..'\u09EF' -> ascii.append('0' + (c - '\u09E6'))
            c == ',' -> ascii.append('.')
            else -> ascii.append(c)
        }
    }
    val d = ascii.toString().toDoubleOrNull() ?: return null
    return if (d.isNaN() || d.isInfinite() || d <= 0.0) null else d
}

/** The board is kept on the phone between visits. */
private object BoardStore {
    private const val PREFS = "elcn_board"
    private const val KEY = "board"

    /** A first circuit: battery, switch, resistor and LED in one loop. */
    fun sample(): Pair<List<BoardPart>, List<BoardWire>> = listOf(
        BoardPart(1, BoardKind.BATTERY, 2, 3, 1),
        BoardPart(2, BoardKind.SWITCH, 2, 3, 0),
        BoardPart(3, BoardKind.RESISTOR, 5, 3, 0),
        BoardPart(4, BoardKind.LED, 9, 3, 1),
    ) to listOf(BoardWire(4, 3, 5, 3), BoardWire(7, 3, 9, 3), BoardWire(9, 5, 2, 5))

    /** v0.1.293: ready boards to start from; the first is [sample]. */
    fun examples(): List<Triple<String, List<BoardPart>, List<BoardWire>>> = listOf(
        Triple(t("LED and switch", "LED ও সুইচ"), sample().first, sample().second),
        Triple(
            t("Two LEDs side by side", "পাশাপাশি দুই LED"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 2, 3, 1), BoardPart(2, BoardKind.RESISTOR, 4, 3, 0), BoardPart(3, BoardKind.LED, 6, 3, 1),
                BoardPart(4, BoardKind.RESISTOR, 8, 3, 0), BoardPart(5, BoardKind.LED, 10, 3, 1),
            ),
            listOf(BoardWire(2, 3, 4, 3), BoardWire(2, 2, 2, 3), BoardWire(2, 2, 8, 3), BoardWire(6, 5, 2, 5), BoardWire(10, 5, 6, 5)),
        ),
        Triple(
            t("Voltage divider (probe the middle)", "ভোল্টেজ ডিভাইডার (মাঝখানে প্রোব দিন)"),
            listOf(BoardPart(1, BoardKind.BATTERY, 2, 3, 1), BoardPart(2, BoardKind.RESISTOR, 5, 3, 1, 10000.0), BoardPart(3, BoardKind.RESISTOR, 5, 5, 1, 10000.0)),
            listOf(BoardWire(2, 3, 5, 3), BoardWire(5, 7, 2, 5)),
        ),
        Triple(
            t("Capacitor charging (press Play, probe the capacitor)", "ক্যাপাসিটর চার্জ (চালান চাপুন, ক্যাপাসিটরে প্রোব দিন)"),
            listOf(BoardPart(1, BoardKind.BATTERY, 2, 3, 1, 5.0), BoardPart(2, BoardKind.RESISTOR, 5, 3, 0, 1000.0), BoardPart(3, BoardKind.CAPACITOR, 9, 3, 1, 100.0)),
            listOf(BoardWire(2, 3, 5, 3), BoardWire(7, 3, 9, 3), BoardWire(9, 5, 2, 5)),
        ),
        Triple(
            t("Pot with three pins (voltage divider)", "তিন পিনের পট (ভোল্টেজ ডিভাইডার)"),
            listOf(BoardPart(1, BoardKind.BATTERY, 2, 3, 1, 5.0), BoardPart(2, BoardKind.POT3, 6, 3, 0, 10000.0, 30.0)),
            listOf(BoardWire(2, 3, 6, 3), BoardWire(2, 5, 6, 5)),
        ),
        Triple(
            t("AND gate with two switches", "দুই সুইচ দিয়ে AND গেট"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 1, 2, 1), BoardPart(2, BoardKind.SWITCH, 3, 3, 0), BoardPart(3, BoardKind.SWITCH, 3, 5, 0),
                BoardPart(4, BoardKind.AND, 6, 3, 0), BoardPart(5, BoardKind.RESISTOR, 9, 4, 0), BoardPart(6, BoardKind.LED, 11, 4, 1),
            ),
            listOf(BoardWire(1, 2, 3, 3), BoardWire(3, 3, 3, 5), BoardWire(5, 3, 6, 3), BoardWire(5, 5, 6, 5), BoardWire(11, 6, 1, 4)),
        ),
        Triple(
            t("LED that follows the light (LDR)", "আলো অনুযায়ী LED (LDR)"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 2, 3, 1), BoardPart(2, BoardKind.LDR, 4, 3, 0, 100000.0, 80.0),
                BoardPart(3, BoardKind.RESISTOR, 6, 3, 0), BoardPart(4, BoardKind.LED, 8, 3, 1),
            ),
            listOf(BoardWire(2, 3, 4, 3), BoardWire(8, 5, 2, 5)),
        ),
        Triple(
            t("Heat alarm (thermistor and NOT gate)", "তাপের অ্যালার্ম (থার্মিস্টর ও NOT গেট)"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 2, 2, 1), BoardPart(2, BoardKind.RESISTOR, 4, 2, 0, 10000.0),
                BoardPart(3, BoardKind.THERMISTOR, 6, 2, 1, 10000.0, 20.0), BoardPart(4, BoardKind.NOT, 8, 2, 0),
                BoardPart(5, BoardKind.RESISTOR, 10, 2, 1), BoardPart(6, BoardKind.LED, 10, 4, 1),
            ),
            listOf(BoardWire(2, 2, 4, 2), BoardWire(6, 2, 8, 2), BoardWire(6, 4, 2, 4), BoardWire(10, 6, 2, 6), BoardWire(2, 6, 2, 4)),
        ),
        Triple(
            t("Blinking LED (555 clock)", "জ্বলনিভন LED (555 ক্লক)"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 2, 3, 1), BoardPart(2, BoardKind.CLOCK, 4, 3, 1, 2.0, 50.0),
                BoardPart(3, BoardKind.RESISTOR, 6, 3, 0), BoardPart(4, BoardKind.LED, 8, 3, 1),
            ),
            listOf(BoardWire(4, 3, 6, 3), BoardWire(8, 5, 4, 5), BoardWire(4, 5, 2, 5)),
        ),
        Triple(
            t("Divide by 2 (flip-flop)", "২ দিয়ে ভাগ (ফ্লিপ-ফ্লপ)"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 1, 2, 1), BoardPart(2, BoardKind.CLOCK, 4, 7, 2, 1.0, 50.0),
                BoardPart(3, BoardKind.DFF, 6, 3, 0), BoardPart(4, BoardKind.NOT, 9, 2, 2),
                BoardPart(5, BoardKind.RESISTOR, 9, 4, 0), BoardPart(6, BoardKind.LED, 11, 4, 1),
            ),
            listOf(
                BoardWire(4, 7, 6, 5), BoardWire(2, 7, 1, 4), BoardWire(9, 4, 9, 2), BoardWire(7, 2, 6, 3), BoardWire(11, 6, 1, 4),
            ),
        ),
        Triple(
            t("Counter (two flip-flops)", "কাউন্টার (দুটি ফ্লিপ-ফ্লপ)"),
            listOf(
                BoardPart(1, BoardKind.BATTERY, 10, 1, 1), BoardPart(2, BoardKind.CLOCK, 1, 4, 1, 1.0, 50.0),
                BoardPart(3, BoardKind.DFF, 4, 2, 0), BoardPart(4, BoardKind.NOT, 7, 1, 2),
                BoardPart(5, BoardKind.DFF, 4, 7, 0), BoardPart(6, BoardKind.NOT, 7, 6, 2),
                BoardPart(7, BoardKind.RESISTOR, 7, 3, 0), BoardPart(8, BoardKind.LED, 9, 3, 1),
                BoardPart(9, BoardKind.RESISTOR, 7, 8, 0), BoardPart(10, BoardKind.LED, 9, 8, 1),
                BoardPart(11, BoardKind.NETTAG, 7, 3, 0, 1.0), BoardPart(12, BoardKind.NETTAG, 4, 9, 0, 1.0),
            ),
            listOf(
                BoardWire(1, 4, 4, 4), BoardWire(7, 3, 7, 1), BoardWire(5, 1, 4, 2), BoardWire(7, 8, 7, 6), BoardWire(5, 6, 4, 7),
                BoardWire(1, 6, 1, 11), BoardWire(1, 11, 10, 11), BoardWire(10, 11, 10, 3), BoardWire(9, 5, 10, 5), BoardWire(9, 10, 9, 11),
            ),
        ),
        Triple(
            t("Running light (controller board)", "চলন্ত আলো (কন্ট্রোলার বোর্ড)"),
            listOf(BoardPart(1, BoardKind.CONTROLLER, 1, 3, 0, program = BoardProgram.SAMPLE)) +
                (0 until 4).map { k -> BoardPart(2 + k, BoardKind.RESISTOR, 5, 3 + k, 0, 220.0) } +
                (0 until 4).map { k -> BoardPart(6 + k, BoardKind.LED, 7, 3 + k, 0) },
            listOf(BoardWire(9, 3, 9, 6), BoardWire(9, 6, 9, 8), BoardWire(9, 8, 1, 6)),
        ),
    )

    /** v0.1.299: a board drawn for the first window (points 1 to 11), set into the middle of the large board. */
    fun shifted(board: Pair<List<BoardPart>, List<BoardWire>>): Pair<List<BoardPart>, List<BoardWire>> =
        board.first.map { it.copy(x = it.x + BD_OX, y = it.y + BD_OY) } to board.second.map { BoardWire(it.ax + BD_OX, it.ay + BD_OY, it.bx + BD_OX, it.by + BD_OY, it.straight) }

    fun load(context: Context): Pair<List<BoardPart>, List<BoardWire>> {
        val text = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return shifted(sample())
        // Boards kept before v0.1.299 have no "V" line and stand in the first window
        var old = true
        val parts = ArrayList<BoardPart>()
        val wires = ArrayList<BoardWire>()
        for (line in text.split('\n')) {
            val f = line.split('\t')
            try {
                if (f[0] == "V") old = false
                if (f[0] == "P" && (f.size == 8 || f.size == 9)) {
                    val kind = BoardKind.of(f[1]) ?: continue
                    parts.add(BoardPart(parts.size + 1, kind, f[2].toInt(), f[3].toInt(), f[4].toInt().coerceIn(0, 3), f[5].toDouble(), f[6].toDouble(), f[7] == "1" && kind != BoardKind.BUTTON, if (f.size == 9) f[8] else ""))
                } else if (f[0] == "W" && (f.size == 5 || f.size == 6)) {
                    wires.add(BoardWire(f[1].toInt(), f[2].toInt(), f[3].toInt(), f[4].toInt(), f.size == 6 && f[5] == "1"))
                }
            } catch (e: NumberFormatException) {
                // A damaged line is left out
            }
        }
        return if (old) shifted(parts to wires) else parts to wires
    }

    fun save(context: Context, parts: List<BoardPart>, wires: List<BoardWire>) {
        val lines = listOf("V\t2") + parts.map { p -> listOf("P", p.kind.code, p.x, p.y, p.rot, p.first, p.second, if (p.closed) "1" else "0", p.program.replace('\t', ' ').replace('\n', ' ')).joinToString("\t") } +
            wires.map { w -> (listOf("W", w.ax, w.ay, w.bx, w.by) + if (w.straight) listOf("1") else emptyList()).joinToString("\t") }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lines.joinToString("\n")).apply()
    }
}

/** How far along the wire (first sideways, then up or down) the grid point lies, or -1 when it is not on the wire. */
private fun wireReach(w: BoardWire, x: Int, y: Int): Int = when {
    w.straight -> {
        // A direct line: the point must lie exactly on it
        val cross = (x - w.ax) * (w.by - w.ay) - (y - w.ay) * (w.bx - w.ax)
        if (cross == 0 && x in min(w.ax, w.bx)..max(w.ax, w.bx) && y in min(w.ay, w.by)..max(w.ay, w.by)) abs(x - w.ax) + abs(y - w.ay) else -1
    }
    y == w.ay && x in min(w.ax, w.bx)..max(w.ax, w.bx) -> abs(x - w.ax)
    x == w.bx && y in min(w.ay, w.by)..max(w.ay, w.by) -> abs(w.bx - w.ax) + abs(y - w.ay)
    else -> -1
}

/**
 * The wires cut at every pin and wire end that lies on them, so a wire that ends on another wire, or runs over a pin,
 * is joined there. Two wires that only cross stay apart.
 */
private fun splitWires(parts: List<BoardPart>, wires: List<BoardWire>): List<BoardWire> {
    val points = HashSet<Pair<Int, Int>>()
    for (p in parts) points.addAll(p.pins)
    for (w in wires) { points.add(w.ax to w.ay); points.add(w.bx to w.by) }
    val out = ArrayList<BoardWire>()
    for (w in wires) {
        val stops = points.mapNotNull { pt -> val d = wireReach(w, pt.first, pt.second); if (d >= 0) d to pt else null }.sortedBy { it.first }
        for (i in 0 until stops.size - 1) {
            val a = stops[i].second
            val b = stops[i + 1].second
            if (a != b) out.add(BoardWire(a.first, a.second, b.first, b.second, w.straight))
        }
    }
    return out
}

private fun segDistance(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = dx * dx + dy * dy
    val f = if (len <= 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / len).coerceIn(0f, 1f)
    val qx = a.x + f * dx - p.x
    val qy = a.y + f * dy - p.y
    return sqrt(qx * qx + qy * qy)
}

private fun partAt(parts: List<BoardPart>, g: BoardGeo, at: Offset): BoardPart? = parts.lastOrNull { p ->
    if (p.kind.block) {
        val m = g.cell * 0.3f
        at.x >= g.px(p.x) - m && at.x <= g.px(p.x + p.kind.spanX) + m && at.y >= g.py(p.y) - m && at.y <= g.py(p.y + p.kind.spanY) + m
    } else if (p.kind == BoardKind.GROUND || p.kind == BoardKind.NETTAG) {
        segDistance(at, Offset(g.px(p.x), g.py(p.y)), Offset(g.px(p.x), g.py(p.y))) < g.cell * 0.7f
    } else segDistance(at, Offset(g.px(p.x), g.py(p.y)), Offset(g.px(p.bx), g.py(p.by))) < g.cell * 0.6f
}

private fun wireAt(wires: List<BoardWire>, g: BoardGeo, at: Offset): Int = wires.indexOfLast { w -> wireSegAt(w, g, at) >= 0 }

/** The points a wire passes through: its two ends, and the corner between them when it is an L. */
private fun wirePts(w: BoardWire): List<Pair<Int, Int>> =
    if (w.straight || w.ax == w.bx || w.ay == w.by) listOf(w.ax to w.ay, w.bx to w.by) else listOf(w.ax to w.ay, w.bx to w.ay, w.bx to w.by)

/** Which stretch (0 first, 1 second) of the wire is close to [at], or -1 when none is. */
private fun wireSegAt(w: BoardWire, g: BoardGeo, at: Offset): Int {
    val pts = wirePts(w)
    var best = -1
    var bestD = g.cell * 0.45f
    for (i in 0 until pts.size - 1) {
        val d = segDistance(at, Offset(g.px(pts[i].first), g.py(pts[i].second)), Offset(g.px(pts[i + 1].first), g.py(pts[i + 1].second)))
        if (d < bestD) { bestD = d; best = i }
    }
    return best
}

// v0.1.332: shaping wires. A wire is cut into pieces that each run straight; a piece can be pulled sideways, a corner can be
// pulled to any grid point (the pieces next to it then slant), and a piece can be cut in two to make a new corner.

private fun isStraightLine(w: BoardWire) = w.straight || w.ax == w.bx || w.ay == w.by

/** An L is cut into its two straight pieces; anything else stays as it is. */
private fun normalizedWire(w: BoardWire): List<BoardWire> =
    if (isStraightLine(w)) listOf(w) else listOf(BoardWire(w.ax, w.ay, w.bx, w.ay), BoardWire(w.bx, w.ay, w.bx, w.by))

/** The wire with its flag set from its ends: slanted pieces are direct lines, the rest are plain. */
private fun settled(w: BoardWire) = w.copy(straight = w.ax != w.bx && w.ay != w.by)

private fun touches(w: BoardWire, pt: Pair<Int, Int>) = (w.ax == pt.first && w.ay == pt.second) || (w.bx == pt.first && w.by == pt.second)

/** True when [pt] is a free corner: no part pin on it, and no wire runs through it (wire ends meeting there may all move together). */
private fun freeCorner(parts: List<BoardPart>, wires: List<BoardWire>, pt: Pair<Int, Int>): Boolean {
    if (parts.any { pt in it.pins }) return false
    return wires.none { w -> !touches(w, pt) && wireReach(w, pt.first, pt.second) >= 0 }
}

private fun cut(wires: List<BoardWire>, pts: List<Pair<Int, Int>>): List<BoardWire> =
    wires.flatMap { w -> if (pts.any { touches(w, it) }) normalizedWire(w) else listOf(w) }

/** Pulls the free corner [at] to [dest]; wire ends that stand on it go along. Null when nothing changes. */
private fun dragCorner(parts: List<BoardPart>, base: List<BoardWire>, at: Pair<Int, Int>, dest: Pair<Int, Int>): List<BoardWire>? {
    if (at == dest || !freeCorner(parts, base, at)) return null
    val out = ArrayList<BoardWire>()
    for (w in cut(base, listOf(at))) {
        var n = w
        if (touches(w, at)) {
            if (w.ax == at.first && w.ay == at.second) n = n.copy(ax = dest.first, ay = dest.second)
            if (w.bx == at.first && w.by == at.second) n = n.copy(bx = dest.first, by = dest.second)
            n = settled(n)
        }
        if (n.ax != n.bx || n.ay != n.by) out.add(n)
    }
    return out
}

/**
 * Pulls stretch [seg] of wire [wi] sideways by ([dx], [dy]) grid steps (a straight-up or sideways piece only moves across its own
 * direction). Ends that are free corners take their neighbours along; ends on a pin or on another wire stay and get a short piece
 * to the moved end. Returns the new list and the moved piece, or null when nothing changes.
 */
private fun dragSegment(parts: List<BoardPart>, base: List<BoardWire>, wi: Int, seg: Int, dx: Int, dy: Int): Pair<List<BoardWire>, BoardWire>? {
    val w = base.getOrNull(wi) ?: return null
    val pieces = normalizedWire(w)
    val s = pieces[min(seg, pieces.size - 1)]
    var mdx = if (s.ax == s.bx && !s.straight) dx else if (s.ay == s.by && !s.straight) 0 else dx
    var mdy = if (s.ay == s.by && !s.straight) dy else if (s.ax == s.bx && !s.straight) 0 else dy
    if (s.ax == s.bx && !s.straight) mdy = 0
    if (s.ay == s.by && !s.straight) mdx = 0
    mdx = mdx.coerceIn(1 - min(s.ax, s.bx), BD_COLS - 1 - max(s.ax, s.bx))
    mdy = mdy.coerceIn(1 - min(s.ay, s.by), BD_ROWS - 1 - max(s.ay, s.by))
    if (mdx == 0 && mdy == 0) return null
    val p = s.ax to s.ay
    val q = s.bx to s.by
    val rest = ArrayList<BoardWire>()
    base.forEachIndexed { i, o -> if (i != wi) rest.add(o) }
    val others = cut(rest, listOf(p, q)) + pieces.filter { it != s }
    val out = ArrayList<BoardWire>()
    val moved = settled(BoardWire(s.ax + mdx, s.ay + mdy, s.bx + mdx, s.by + mdy))
    val stubs = ArrayList<BoardWire>()
    for (e in listOf(p, q)) {
        val dest = e.first + mdx to e.second + mdy
        if (!freeCorner(parts, others, e)) stubs.add(settled(BoardWire(e.first, e.second, dest.first, dest.second)))
    }
    for (o in others) {
        var n = o
        for (e in listOf(p, q)) {
            if (!freeCorner(parts, others, e)) continue
            val dest = e.first + mdx to e.second + mdy
            if (n.ax == e.first && n.ay == e.second) n = n.copy(ax = dest.first, ay = dest.second)
            if (n.bx == e.first && n.by == e.second) n = n.copy(bx = dest.first, by = dest.second)
        }
        out.add(if (n != o) settled(n) else n)
    }
    out.addAll(stubs)
    out.add(moved)
    return out.filter { it.ax != it.bx || it.ay != it.by } to moved
}

/** Cuts the longest straight piece of wire [wi] in two at its middle grid point; null when that point is not on the piece. */
private fun addBendMid(base: List<BoardWire>, wi: Int): List<BoardWire>? {
    val w = base.getOrNull(wi) ?: return null
    val pieces = normalizedWire(w)
    val s = pieces.maxByOrNull { abs(it.ax - it.bx) + abs(it.ay - it.by) } ?: return null
    val pt = (s.ax + s.bx) / 2 to (s.ay + s.by) / 2
    if (wireReach(s, pt.first, pt.second) < 0 || touches(s, pt)) return null
    val out = ArrayList<BoardWire>()
    base.forEachIndexed { i, o ->
        if (i != wi) out.add(o)
        else for (pc in pieces) {
            if (pc == s) { out.add(BoardWire(s.ax, s.ay, pt.first, pt.second, s.straight)); out.add(BoardWire(pt.first, pt.second, s.bx, s.by, s.straight)) } else out.add(pc)
        }
    }
    return out
}

/** Cuts the stretch of wire [wi] that is nearest to [at] in two at the grid point nearest to [at]; null when no grid point lies on it. */
private fun addBend(base: List<BoardWire>, g: BoardGeo, wi: Int, at: Offset): List<BoardWire>? {
    val w = base.getOrNull(wi) ?: return null
    val seg = wireSegAt(w, g, at)
    if (seg < 0) return null
    val pieces = normalizedWire(w)
    val s = pieces[min(seg, pieces.size - 1)]
    val gx = g.gx(at.x)
    val gy = g.gy(at.y)
    val pt = if (s.ay == s.by) gx.coerceIn(min(s.ax, s.bx), max(s.ax, s.bx)) to s.ay
    else if (s.ax == s.bx) s.ax to gy.coerceIn(min(s.ay, s.by), max(s.ay, s.by))
    else gx to gy
    if (wireReach(s, pt.first, pt.second) < 0 || touches(s, pt)) return null
    val out = ArrayList<BoardWire>()
    base.forEachIndexed { i, o ->
        if (i != wi) out.add(o)
        else for (pc in pieces) {
            if (pc == s) { out.add(BoardWire(s.ax, s.ay, pt.first, pt.second, s.straight)); out.add(BoardWire(pt.first, pt.second, s.bx, s.by, s.straight)) } else out.add(pc)
        }
    }
    return out
}

/** The look of a part from its solved state; [clock] is the running time in seconds. */
private fun lookOf(p: BoardPart, s: PartState?, clock: Float): PartLook {
    if (s == null) return PartLook(closed = p.closed)
    return when (p.kind) {
        BoardKind.LED -> {
            val rated = p.second / 1000.0
            PartLook(glow = if (s.amps > 1e-4) (s.amps / rated).coerceIn(0.15, 1.0).toFloat() else 0f, spin = clock, bad = s.amps > rated * 1.5)
        }
        BoardKind.LAMP -> PartLook(glow = if (s.watts > p.second * 0.02) (s.watts / p.second).coerceIn(0.0, 1.0).toFloat() else 0f, bad = abs(s.volts) > p.first * 1.25)
        BoardKind.MOTOR -> {
            val ratio = (s.volts / p.first).coerceIn(-2.0, 2.0)
            PartLook(spin = if (abs(ratio) > 0.15) (clock * 540f * ratio.toFloat()) % 360f else 0f, bad = abs(s.volts) > p.first * 1.25)
        }
        BoardKind.BUZZER, BoardKind.SPEAKER -> PartLook(sound = abs(s.volts) >= p.first * 0.6, bad = abs(s.volts) > p.first * 1.25)
        BoardKind.FUSE -> PartLook(bad = s.lit)
        BoardKind.DIODE, BoardKind.ZENER -> PartLook(closed = s.lit)
        BoardKind.BUTTON -> PartLook(closed = p.closed)
        BoardKind.RESISTOR -> PartLook(spin = clock, bad = s.watts > p.second)
        BoardKind.BATTERY -> PartLook(bad = abs(s.amps) > 1.0 && abs(s.volts) < p.first * 0.5)
        BoardKind.SWITCH -> PartLook(closed = p.closed)
        BoardKind.NOT, BoardKind.CLOCK -> PartLook(closed = s.lit)
        else -> PartLook()
    }
}

/** The symbol of a part, drawn from pin A at (0, 0) to pin B at ([len], 0). */
private fun DrawScope.drawSymbol(kind: BoardKind, len: Float, ink: Color, look: PartLook, thin: Float) {
    val line = if (look.bad) BdRed else ink
    val mid = len / 2f
    fun lead(from: Float, to: Float) = drawLine(line, Offset(from, 0f), Offset(to, 0f), thin, StrokeCap.Round)
    when (kind) {
        BoardKind.RESISTOR -> {
            lead(0f, len * 0.26f); lead(len * 0.74f, len)
            drawRoundRect(Color(0xFFB78A1E).copy(alpha = 0.35f), Offset(len * 0.26f, -len * 0.1f), Size(len * 0.48f, len * 0.2f), CornerRadius(thin))
            // Above its rating the body glows, in a slow beat ([PartLook.spin] carries the running time here)
            if (look.bad) drawRoundRect(BdRed.copy(alpha = 0.35f + 0.25f * sin(look.spin * 6f)), Offset(len * 0.26f, -len * 0.1f), Size(len * 0.48f, len * 0.2f), CornerRadius(thin))
            drawRoundRect(line, Offset(len * 0.26f, -len * 0.1f), Size(len * 0.48f, len * 0.2f), CornerRadius(thin), style = Stroke(thin))
        }
        BoardKind.BATTERY -> {
            lead(0f, len * 0.44f); lead(len * 0.56f, len)
            drawLine(line, Offset(len * 0.44f, -len * 0.2f), Offset(len * 0.44f, len * 0.2f), thin, StrokeCap.Round)
            drawLine(line, Offset(len * 0.56f, -len * 0.1f), Offset(len * 0.56f, len * 0.1f), thin * 2.2f, StrokeCap.Round)
            // The plus mark beside pin A
            drawLine(BdRed, Offset(len * 0.2f, -len * 0.16f), Offset(len * 0.32f, -len * 0.16f), thin, StrokeCap.Round)
            drawLine(BdRed, Offset(len * 0.26f, -len * 0.22f), Offset(len * 0.26f, -len * 0.1f), thin, StrokeCap.Round)
        }
        BoardKind.LED -> {
            if (look.glow > 0f) {
                drawCircle(BdRed.copy(alpha = 0.10f + 0.18f * look.glow), len * (0.26f + 0.2f * look.glow), Offset(mid, 0f))
                drawCircle(BdRed.copy(alpha = 0.18f + 0.30f * look.glow), len * (0.18f + 0.08f * look.glow), Offset(mid, 0f))
            }
            lead(0f, len * 0.37f); lead(len * 0.63f, len)
            val tri = Path().apply {
                moveTo(len * 0.37f, -len * 0.13f); lineTo(len * 0.37f, len * 0.13f); lineTo(len * 0.63f, 0f); close()
            }
            drawPath(tri, if (look.glow > 0f) BdRed.copy(alpha = 0.45f + 0.55f * look.glow) else ink.copy(alpha = 0.12f))
            drawPath(tri, line, style = Stroke(thin))
            drawLine(line, Offset(len * 0.63f, -len * 0.13f), Offset(len * 0.63f, len * 0.13f), thin, StrokeCap.Round)
            if (look.bad) {
                drawLine(BdRed, Offset(len * 0.36f, -len * 0.2f), Offset(len * 0.64f, len * 0.2f), thin * 1.3f, StrokeCap.Round)
                drawLine(BdRed, Offset(len * 0.36f, len * 0.2f), Offset(len * 0.64f, -len * 0.2f), thin * 1.3f, StrokeCap.Round)
                // Smoke: three puffs that rise and fade, one after the other
                for (i in 0 until 3) {
                    val f = (look.spin * 0.8f + i / 3f) % 1f
                    drawCircle(Color(0xFF9A9A9A).copy(alpha = (1f - f) * 0.5f), len * (0.04f + 0.05f * f), Offset(mid + (i - 1) * len * 0.06f, -len * (0.2f + 0.35f * f)))
                }
            }
        }
        BoardKind.LAMP -> {
            val r = len * 0.17f
            if (look.glow > 0f) {
                drawCircle(Color(0xFFFFC94A).copy(alpha = 0.10f + 0.20f * look.glow), r * (1.5f + 1.2f * look.glow), Offset(mid, 0f))
                drawCircle(Color(0xFFFFC94A).copy(alpha = 0.25f + 0.60f * look.glow), r, Offset(mid, 0f))
            }
            lead(0f, mid - r); lead(mid + r, len)
            drawCircle(line, r, Offset(mid, 0f), style = Stroke(thin))
            val k = r * 0.7f
            drawLine(line, Offset(mid - k, -k), Offset(mid + k, k), thin, StrokeCap.Round)
            drawLine(line, Offset(mid - k, k), Offset(mid + k, -k), thin, StrokeCap.Round)
        }
        BoardKind.SWITCH -> {
            lead(0f, len * 0.3f); lead(len * 0.7f, len)
            val tone = if (look.closed) BdGreen else line
            drawLine(tone, Offset(len * 0.3f, 0f), if (look.closed) Offset(len * 0.7f, 0f) else Offset(len * 0.66f, -len * 0.2f), thin * 1.3f, StrokeCap.Round)
            drawCircle(tone, thin * 1.6f, Offset(len * 0.3f, 0f))
            drawCircle(tone, thin * 1.6f, Offset(len * 0.7f, 0f))
        }
        BoardKind.CAPACITOR -> {
            lead(0f, len * 0.45f); lead(len * 0.55f, len)
            drawLine(line, Offset(len * 0.45f, -len * 0.18f), Offset(len * 0.45f, len * 0.18f), thin * 1.4f, StrokeCap.Round)
            drawLine(line, Offset(len * 0.55f, -len * 0.18f), Offset(len * 0.55f, len * 0.18f), thin * 1.4f, StrokeCap.Round)
        }
        BoardKind.INDUCTOR -> {
            lead(0f, len * 0.26f); lead(len * 0.74f, len)
            for (i in 0 until 3) {
                drawArc(line, 180f, 180f, false, Offset(len * (0.26f + 0.16f * i), -len * 0.08f), Size(len * 0.16f, len * 0.16f), style = Stroke(thin, cap = StrokeCap.Round))
            }
        }
        BoardKind.MOTOR -> {
            val r = len * 0.2f
            lead(0f, mid - r); lead(mid + r, len)
            drawCircle(BdBlue.copy(alpha = 0.18f), r, Offset(mid, 0f))
            drawCircle(line, r, Offset(mid, 0f), style = Stroke(thin))
            for (i in 0 until 3) {
                val a = Math.toRadians((look.spin + i * 120f).toDouble())
                drawLine(BdBlue, Offset(mid, 0f), Offset(mid + (cos(a) * r * 0.8).toFloat(), (sin(a) * r * 0.8).toFloat()), thin * 2f, StrokeCap.Round)
            }
            drawCircle(line, thin * 1.2f, Offset(mid, 0f))
        }
        BoardKind.BUZZER -> {
            val r = len * 0.16f
            lead(0f, mid - r); lead(mid + r, len)
            drawCircle(ink.copy(alpha = 0.25f), r, Offset(mid, 0f))
            drawCircle(line, r, Offset(mid, 0f), style = Stroke(thin))
            drawCircle(line, thin * 1.4f, Offset(mid, 0f))
            if (look.sound) for (i in 0 until 2) {
                val rr = r * (1.5f + 0.5f * i)
                drawArc(Color(0xFFFFC94A), -125f, 70f, false, Offset(mid - rr, -rr), Size(rr * 2, rr * 2), style = Stroke(thin, cap = StrokeCap.Round))
            }
        }
        BoardKind.AC -> {
            val r = len * 0.2f
            lead(0f, mid - r); lead(mid + r, len)
            drawCircle(BdBlue.copy(alpha = 0.16f), r, Offset(mid, 0f))
            drawCircle(line, r, Offset(mid, 0f), style = Stroke(thin))
            val wave = Path().apply {
                moveTo(mid - r * 0.7f, 0f); quadraticBezierTo(mid - r * 0.35f, -r * 1.1f, mid, 0f); quadraticBezierTo(mid + r * 0.35f, r * 1.1f, mid + r * 0.7f, 0f)
            }
            drawPath(wave, BdBlue, style = Stroke(thin, cap = StrokeCap.Round))
        }
        BoardKind.FUSE -> {
            lead(0f, len * 0.25f); lead(len * 0.75f, len)
            drawRoundRect(Color(0xFFB78A1E).copy(alpha = 0.25f), Offset(len * 0.25f, -len * 0.09f), Size(len * 0.5f, len * 0.18f), CornerRadius(thin))
            drawRoundRect(line, Offset(len * 0.25f, -len * 0.09f), Size(len * 0.5f, len * 0.18f), CornerRadius(thin), style = Stroke(thin))
            if (look.bad) {
                drawLine(BdRed, Offset(len * 0.34f, -len * 0.14f), Offset(len * 0.66f, len * 0.14f), thin * 1.3f, StrokeCap.Round)
                drawLine(BdRed, Offset(len * 0.34f, len * 0.14f), Offset(len * 0.66f, -len * 0.14f), thin * 1.3f, StrokeCap.Round)
            } else drawLine(line, Offset(len * 0.25f, 0f), Offset(len * 0.75f, 0f), thin * 0.8f, StrokeCap.Round)
        }
        BoardKind.DIODE, BoardKind.ZENER -> {
            val tone = if (look.closed) BdGreen else line
            lead(0f, len * 0.37f); lead(len * 0.63f, len)
            val tri = Path().apply { moveTo(len * 0.37f, -len * 0.13f); lineTo(len * 0.37f, len * 0.13f); lineTo(len * 0.63f, 0f); close() }
            drawPath(tri, if (look.closed) BdGreen.copy(alpha = 0.35f) else ink.copy(alpha = 0.12f))
            drawPath(tri, tone, style = Stroke(thin))
            drawLine(tone, Offset(len * 0.63f, -len * 0.13f), Offset(len * 0.63f, len * 0.13f), thin, StrokeCap.Round)
            if (kind == BoardKind.ZENER) {
                drawLine(tone, Offset(len * 0.63f, -len * 0.13f), Offset(len * 0.58f, -len * 0.19f), thin, StrokeCap.Round)
                drawLine(tone, Offset(len * 0.63f, len * 0.13f), Offset(len * 0.68f, len * 0.19f), thin, StrokeCap.Round)
            }
        }
        BoardKind.BUTTON -> {
            lead(0f, len * 0.3f); lead(len * 0.7f, len)
            val tone = if (look.closed) BdGreen else line
            val barY = if (look.closed) 0f else -len * 0.1f
            drawLine(tone, Offset(len * 0.3f, barY), Offset(len * 0.7f, barY), thin * 1.3f, StrokeCap.Round)
            drawLine(tone, Offset(len * 0.5f, barY), Offset(len * 0.5f, -len * 0.3f), thin, StrokeCap.Round)
            drawLine(tone, Offset(len * 0.38f, -len * 0.3f), Offset(len * 0.62f, -len * 0.3f), thin * 1.5f, StrokeCap.Round)
            drawCircle(tone, thin * 1.6f, Offset(len * 0.3f, 0f))
            drawCircle(tone, thin * 1.6f, Offset(len * 0.7f, 0f))
        }
        BoardKind.SPEAKER -> {
            lead(0f, mid - len * 0.1f); lead(mid + len * 0.15f, len)
            drawRoundRect(ink.copy(alpha = 0.25f), Offset(mid - len * 0.1f, -len * 0.07f), Size(len * 0.1f, len * 0.14f), CornerRadius(thin * 0.5f))
            drawRoundRect(line, Offset(mid - len * 0.1f, -len * 0.07f), Size(len * 0.1f, len * 0.14f), CornerRadius(thin * 0.5f), style = Stroke(thin))
            val cone = Path().apply { moveTo(mid, -len * 0.07f); lineTo(mid + len * 0.15f, -len * 0.17f); lineTo(mid + len * 0.15f, len * 0.17f); lineTo(mid, len * 0.07f); close() }
            drawPath(cone, ink.copy(alpha = 0.25f))
            drawPath(cone, line, style = Stroke(thin))
            if (look.sound) for (i in 0 until 2) {
                val rr = len * (0.2f + 0.07f * i)
                drawArc(Color(0xFFFFC94A), -45f, 90f, false, Offset(mid + len * 0.12f - rr, -rr), Size(rr * 2, rr * 2), style = Stroke(thin, cap = StrokeCap.Round))
            }
        }
        BoardKind.VOLTMETER, BoardKind.AMMETER -> {
            val r = len * 0.2f
            lead(0f, mid - r); lead(mid + r, len)
            drawCircle(BdBlue.copy(alpha = 0.16f), r, Offset(mid, 0f))
            drawCircle(line, r, Offset(mid, 0f), style = Stroke(thin))
            val k = r * 0.5f
            if (kind == BoardKind.VOLTMETER) {
                val v = Path().apply { moveTo(mid - k, -k); lineTo(mid, k); lineTo(mid + k, -k) }
                drawPath(v, line, style = Stroke(thin * 1.2f, cap = StrokeCap.Round))
            } else {
                val a = Path().apply { moveTo(mid - k, k); lineTo(mid, -k); lineTo(mid + k, k) }
                drawPath(a, line, style = Stroke(thin * 1.2f, cap = StrokeCap.Round))
                drawLine(line, Offset(mid - k * 0.5f, k * 0.3f), Offset(mid + k * 0.5f, k * 0.3f), thin * 1.2f, StrokeCap.Round)
            }
        }
        BoardKind.POT, BoardKind.LDR, BoardKind.THERMISTOR -> {
            // A resistor body with a mark of what it feels: an arrow across (pot), two arrows in (light), a bent line (heat)
            lead(0f, len * 0.26f); lead(len * 0.74f, len)
            val top = Offset(len * 0.26f, -len * 0.1f)
            val box = Size(len * 0.48f, len * 0.2f)
            drawRoundRect(Color(0xFFB78A1E).copy(alpha = 0.35f), top, box, CornerRadius(thin))
            drawRoundRect(line, top, box, CornerRadius(thin), style = Stroke(thin))
            val mark = if (kind == BoardKind.THERMISTOR) BdBlue else Color(0xFFF5A623)
            when (kind) {
                BoardKind.POT -> {
                    drawLine(mark, Offset(len * 0.34f, len * 0.26f), Offset(len * 0.66f, -len * 0.26f), thin * 1.2f, StrokeCap.Round)
                    drawLine(mark, Offset(len * 0.66f, -len * 0.26f), Offset(len * 0.58f, -len * 0.2f), thin * 1.2f, StrokeCap.Round)
                    drawLine(mark, Offset(len * 0.66f, -len * 0.26f), Offset(len * 0.69f, -len * 0.14f), thin * 1.2f, StrokeCap.Round)
                }
                BoardKind.LDR -> for (k in 0 until 2) {
                    val dx = k * len * 0.12f
                    drawLine(mark, Offset(len * 0.2f + dx, -len * 0.42f), Offset(len * 0.34f + dx, -len * 0.18f), thin * 1.1f, StrokeCap.Round)
                    drawLine(mark, Offset(len * 0.34f + dx, -len * 0.18f), Offset(len * 0.27f + dx, -len * 0.2f), thin * 1.1f, StrokeCap.Round)
                    drawLine(mark, Offset(len * 0.34f + dx, -len * 0.18f), Offset(len * 0.33f + dx, -len * 0.26f), thin * 1.1f, StrokeCap.Round)
                }
                else -> {
                    drawLine(mark, Offset(len * 0.2f, len * 0.24f), Offset(len * 0.32f, len * 0.24f), thin * 1.2f, StrokeCap.Round)
                    drawLine(mark, Offset(len * 0.32f, len * 0.24f), Offset(len * 0.68f, -len * 0.24f), thin * 1.2f, StrokeCap.Round)
                }
            }
        }
        BoardKind.NETTAG -> {
            // v0.1.307: a small diamond on its one pin; tags with the same number are one point
            val r = len * 0.14f
            val d = Path().apply { moveTo(0f, -r); lineTo(r, 0f); lineTo(0f, r); lineTo(-r, 0f); close() }
            drawPath(d, line, style = Stroke(thin * 1.1f))
        }
        BoardKind.GROUND -> {
            // One pin at (0, 0); the three bars stand a little away from it
            lead(0f, len * 0.2f)
            drawLine(line, Offset(len * 0.2f, -len * 0.16f), Offset(len * 0.2f, len * 0.16f), thin * 1.2f, StrokeCap.Round)
            drawLine(line, Offset(len * 0.27f, -len * 0.1f), Offset(len * 0.27f, len * 0.1f), thin * 1.2f, StrokeCap.Round)
            drawLine(line, Offset(len * 0.34f, -len * 0.04f), Offset(len * 0.34f, len * 0.04f), thin * 1.2f, StrokeCap.Round)
        }
        BoardKind.CLOCK -> {
            // v0.1.314: a circle with a square wave; the wave turns green while the output is high
            lead(0f, len * 0.24f); lead(len * 0.76f, len)
            drawCircle(BdBlue.copy(alpha = 0.16f), len * 0.26f, Offset(mid, 0f))
            drawCircle(line, len * 0.26f, Offset(mid, 0f), style = Stroke(thin))
            val w = len * 0.26f
            val wave = Path().apply {
                moveTo(mid - w * 0.7f, w * 0.35f); lineTo(mid - w * 0.7f, -w * 0.35f); lineTo(mid, -w * 0.35f)
                lineTo(mid, w * 0.35f); lineTo(mid + w * 0.7f, w * 0.35f); lineTo(mid + w * 0.7f, -w * 0.35f)
            }
            drawPath(wave, if (look.closed) BdGreen else line, style = Stroke(thin, cap = StrokeCap.Round))
        }
        BoardKind.NOT -> {
            // Input at pin A, output at pin B; green when the output is high
            val tone = if (look.closed) BdGreen else line
            lead(0f, len * 0.3f)
            drawLine(tone, Offset(len * 0.72f, 0f), Offset(len, 0f), thin, StrokeCap.Round)
            val tri = Path().apply { moveTo(len * 0.3f, -len * 0.16f); lineTo(len * 0.3f, len * 0.16f); lineTo(len * 0.62f, 0f); close() }
            drawPath(tri, BdBlue.copy(alpha = 0.16f))
            drawPath(tri, line, style = Stroke(thin))
            drawCircle(tone, len * 0.05f, Offset(len * 0.67f, 0f), style = Stroke(thin))
        }
        else -> {
            // Blocks (gates with two inputs, controller board): a small box for the row of parts; on the board they are drawn by drawBlock
            lead(0f, len * 0.2f); lead(len * 0.8f, len)
            drawRoundRect(BdBlue.copy(alpha = 0.16f), Offset(len * 0.2f, -len * 0.2f), Size(len * 0.6f, len * 0.4f), CornerRadius(thin))
            drawRoundRect(line, Offset(len * 0.2f, -len * 0.2f), Size(len * 0.6f, len * 0.4f), CornerRadius(thin), style = Stroke(thin))
        }
    }
}

/** A gate with two inputs or the controller board, drawn on the board with its pins; [high] are the output pins of a controller board. */
private fun DrawScope.drawBlock(p: BoardPart, g: BoardGeo, ink: Color, picked: Boolean, state: BoardState, high: BooleanArray?, measurer: TextMeasurer, style: TextStyle, thin: Float) {
    val c = g.cell
    val left = g.px(p.x) + c * 0.55f
    val right = g.px(p.x + p.kind.spanX) - c * 0.55f
    val top = g.py(p.y) - c * 0.45f
    val bottom = g.py(p.y + p.kind.spanY) + c * 0.45f
    val board = p.kind == BoardKind.CONTROLLER
    if (picked) drawRoundRect(Color(0xFFFFC94A).copy(alpha = 0.25f), Offset(left - c * 0.2f, top - c * 0.2f), Size(right - left + c * 0.4f, bottom - top + c * 0.4f), CornerRadius(c * 0.3f))
    val litNow = state.parts[p.id]?.lit == true
    val tint = if (litNow && p.kind.gate == 0 && !board && p.kind != BoardKind.SEG7) BdGreen.copy(alpha = 0.22f) else BdBlue.copy(alpha = 0.16f)
    drawRoundRect(tint, Offset(left, top), Size(right - left, bottom - top), CornerRadius(c * 0.2f))
    drawRoundRect(ink, Offset(left, top), Size(right - left, bottom - top), CornerRadius(c * 0.2f), style = Stroke(thin))
    val lit = state.parts[p.id]?.lit == true
    val pins = p.pins
    pins.forEachIndexed { k, pin ->
        val at = Offset(g.px(pin.first), g.py(pin.second))
        val onLeft = pin.first == p.x
        val up = if (board) k == 0 || (k >= 2 && high != null && k - 2 < high.size && high[k - 2]) else when (p.kind) {
            BoardKind.COUNTER -> k >= 2 && high != null && k - 2 < high.size && high[k - 2]
            BoardKind.IC555, BoardKind.OPAMP, BoardKind.REG7805 -> k == 2 && lit
            BoardKind.POT3 -> false
            else -> p.kind.gate > 0 && k == pins.size - 1 && lit
        }
        val tone = if (up) BdGreen else ink
        drawLine(tone, at, Offset(if (onLeft) left else right, at.y), thin, StrokeCap.Round)
        drawCircle(tone, 2.4.dp.toPx(), at)
        val names = pinNames(p.kind)
        if (board || names != null) {
            val laid = measurer.measure(if (!board) (names?.getOrNull(k) ?: "") else if (k == 0) "5V" else if (k == 1) "GND" else "D" + (k - 1), style)
            drawText(laid, topLeft = Offset(if (onLeft) left + c * 0.12f else right - c * 0.12f - laid.size.width, at.y - laid.size.height / 2f))
        }
    }
    if (!board && p.kind == BoardKind.SEG7) {
        // A 7-segment digit from the four inputs (1, 2, 4, 8), shown as a hexadecimal digit; dark when the board has no zero point
        val bits = state.inBits[p.id]
        val mask = if (bits == null) 0 else SEG_MASKS[bits and 15]
        val x0 = left + (right - left) * 0.5f
        val x1 = right - c * 0.25f
        val y0 = top + c * 0.4f
        val y2 = bottom - c * 0.4f
        val ym = (y0 + y2) / 2f
        val seg = listOf(
            Offset(x0, y0) to Offset(x1, y0), Offset(x1, y0) to Offset(x1, ym), Offset(x1, ym) to Offset(x1, y2), Offset(x0, y2) to Offset(x1, y2),
            Offset(x0, ym) to Offset(x0, y2), Offset(x0, y0) to Offset(x0, ym), Offset(x0, ym) to Offset(x1, ym),
        )
        seg.forEachIndexed { k, line -> drawLine(if ((mask shr k) and 1 == 1) BdRed else ink.copy(alpha = 0.12f), line.first, line.second, thin * 1.8f, StrokeCap.Round) }
    } else if (!board) {
        val laid = measurer.measure(blockTitle(p.kind), style)
        drawText(laid, topLeft = Offset((left + right) / 2f - laid.size.width / 2f, (top + bottom) / 2f - laid.size.height / 2f))
    }
}

/** v0.1.327: the segments a, b, c, d, e, f, g (bits 0 to 6) of the hexadecimal digits 0 to F. */
private val SEG_MASKS = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F, 0x77, 0x7C, 0x39, 0x5E, 0x79, 0x71)

/** The names written at the pins of a block (null = none). */
private fun pinNames(kind: BoardKind): List<String>? = when (kind) {
    BoardKind.DFF -> listOf("D", "CK", "Q")
    BoardKind.BRIDGE -> listOf("~", "~", "+", "−")
    BoardKind.TRANSFORMER -> listOf("P", "P", "S", "S")
    BoardKind.RELAY -> listOf("C", "C", "COM", "NO")
    BoardKind.NPN, BoardKind.PNP -> listOf("B", "C", "E")
    BoardKind.NMOS -> listOf("G", "D", "S")
    BoardKind.OPAMP -> listOf("+", "−", "OUT")
    BoardKind.REG7805 -> listOf("IN", "GND", "OUT")
    BoardKind.POT3 -> listOf("1", "2", "W")
    BoardKind.SEG7 -> listOf("1", "2", "4", "8")
    BoardKind.IC555 -> listOf("GND", "TRG", "OUT", "RST", "CTL", "THR", "DIS", "VCC")
    BoardKind.COUNTER -> listOf("CK", "R", "Q0", "Q1", "Q2", "Q3")
    else -> null
}

private fun blockTitle(kind: BoardKind): String = when (kind) {
    BoardKind.DFF -> "FF"
    BoardKind.BRIDGE -> "BR"
    BoardKind.TRANSFORMER -> "TRF"
    BoardKind.RELAY -> "RLY"
    BoardKind.NMOS -> "MOS"
    BoardKind.OPAMP -> "OP"
    BoardKind.REG7805 -> "7805"
    BoardKind.POT3 -> "POT"
    BoardKind.IC555 -> "555"
    BoardKind.COUNTER -> "CNT"
    else -> kind.name
}

private fun groupName(g: Int): String = when (g) {
    0 -> t("Parts", "পার্টস")
    1 -> t("Logic", "লজিক")
    2 -> t("Power and AC", "পাওয়ার ও AC")
    3 -> t("Semiconductors", "সেমিকন্ডাক্টর")
    4 -> t("Switch and output", "সুইচ ও আউটপুট")
    else -> t("ICs", "আইসি")
}

private fun groupShort(g: Int): String = when (g) {
    0 -> t("Parts", "পার্টস")
    1 -> t("Logic", "লজিক")
    2 -> t("Power", "পাওয়ার")
    3 -> t("Semi", "সেমি")
    4 -> t("Switch", "সুইচ")
    else -> t("ICs", "আইসি")
}

private fun paletteKinds(group: Int): List<BoardKind> = BoardKind.entries.filter { it != BoardKind.NETTAG && it.group == group }

/** The steps of a controller board: a row for every step with its four pins and its time, and the same program as code. */
@Composable
private fun McuEditor(program: String, onChange: (String) -> Unit) {
    val steps = BoardProgram.parse(program)
    var showCode by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    BasicText(t("Program: the steps follow each other and start again. Tap a box to set a pin high (1) or low (0).", "প্রোগ্রাম: ধাপগুলো পরপর চলে, শেষে আবার শুরু হয়। ঘরে ট্যাপ করে পিন হাই (1) বা লো (0) করুন।"), style = label(11, GColors.TextSecondary))
    steps.forEachIndexed { i, step ->
        androidx.compose.runtime.key(i, steps.size) {
            var msText by remember { mutableStateOf(step.ms.toString()) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText((i + 1).toString(), modifier = Modifier.width(16.dp), style = label(11, GColors.TextSecondary, FontWeight.Bold))
                for (k in 0 until 4) {
                    Box(
                        Modifier.size(width = 38.dp, height = 30.dp).clip(RoundedCornerShape(8.dp)).background(if (step.high[k]) BdGreen else GColors.SurfaceHigh).clickable {
                            onChange(BoardProgram.text(steps.mapIndexed { j, old -> if (j == i) BoardProgram.Step(BooleanArray(4) { n -> if (n == k) !old.high[n] else old.high[n] }, old.ms) else old }))
                        },
                        contentAlignment = Alignment.Center,
                    ) { BasicText("D" + (k + 1) + (if (step.high[k]) " 1" else " 0"), maxLines = 1, style = label(10, if (step.high[k]) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
                }
                BdField("ms", msText, { typed ->
                    msText = typed.filter { it.isDigit() }.take(6)
                    val ms = msText.toIntOrNull()
                    if (ms != null && ms >= 10) onChange(BoardProgram.text(steps.mapIndexed { j, old -> if (j == i) BoardProgram.Step(old.high, ms) else old }))
                }, Modifier.weight(1f))
                if (steps.size > 1) BdSmallButton("×") { onChange(BoardProgram.text(steps.filterIndexed { j, _ -> j != i })) }
            }
        }
    }
    val code = BoardProgram.code(steps)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (steps.size < 16) BdSmallButton(t("+ Step", "+ ধাপ")) { onChange(BoardProgram.text(steps + BoardProgram.Step(BooleanArray(4), 300))) }
        BdSmallButton(if (showCode) t("Hide code", "কোড লুকান") else t("Code", "কোড")) { showCode = !showCode }
        if (showCode) BdSmallButton(t("Copy", "কপি")) { clipboard.setText(AnnotatedString(code)) }
    }
    if (showCode) BasicText(code, style = TextStyle(color = GColors.TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace))
}

/** One part of the row of parts: a tap puts it on the board, a drag carries it to a place on the board. */
@Composable
private fun RowScope.PaletteChip(kind: BoardKind, onTap: () -> Unit, onCarry: (Offset?) -> Unit, onDrop: (Offset) -> Unit) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val carry = rememberUpdatedState(onCarry)
    val drop = rememberUpdatedState(onDrop)
    val ink = GColors.TextPrimary
    Column(
        // v0.1.418: white tiles with a light shadow on the white card of the light look
        Modifier.weight(1f).height(44.dp).then(if (WhiteLook.on) Modifier.whiteLift(RoundedCornerShape(10.dp)) else Modifier).clip(RoundedCornerShape(10.dp)).background(GColors.Surface)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clickable(onClick = onTap)
            .pointerInput(kind) {
                var at = Offset.Zero
                detectDragGestures(
                    onDragStart = { start -> at = origin + start; carry.value(at) },
                    onDragEnd = { drop.value(at) },
                    onDragCancel = { carry.value(null) },
                    onDrag = { change, amount -> change.consume(); at += amount; carry.value(at) },
                )
            }
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val pad = 5.dp.toPx()
            withTransform({ translate(pad, size.height / 2f) }) { drawSymbol(kind, size.width - 2 * pad, ink, PartLook(), 1.5.dp.toPx()) }
        }
        BasicText(bdName(kind), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.SemiBold))
    }
}

@Composable
private fun BdField(caption: String, value: String, onChange: (String) -> Unit, modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    BasicText(caption, maxLines = 1, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    // v0.1.333: the digits come from the tools' keypad
    val pad = rememberNumberPad()
    NumberPadHost(pad, true, value, onChange, allowDot = true)
    val sample = rememberSample(value)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true, readOnly = true,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.numberPadFocus(pad, true).fillMaxWidth().height(32.dp).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(8.dp)) else Modifier.clip(RoundedCornerShape(8.dp)).background(GColors.SurfaceHigh)).padding(horizontal = 8.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(sample, modifier = Modifier.faint(true), maxLines = 1, style = label(13, GColors.TextPrimary))
                inner()
            }
        },
    )
}

/** v0.1.306: a slider for what a sensor feels; a tap or a drag sets the value, rounded to a whole number. */
@Composable
private fun BdSlider(caption: String, shown: String, value: Double, min: Double, max: Double, onChange: (Double) -> Unit) {
    var width by remember { mutableStateOf(1f) }
    val update = rememberUpdatedState(onChange)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            BasicText(caption, modifier = Modifier.weight(1f), maxLines = 1, style = label(9, GColors.TextSecondary, FontWeight.Bold))
            BasicText(shown, maxLines = 1, style = label(11, GColors.Amber, FontWeight.Bold))
        }
        val frac = ((value - min) / (max - min)).coerceIn(0.0, 1.0).toFloat()
        Canvas(
            Modifier.fillMaxWidth().height(30.dp).onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(min, max) {
                    detectTapGestures { at -> update.value(Math.round(min + (max - min) * (at.x / width).coerceIn(0f, 1f)).toDouble()) }
                }
                .pointerInput(min, max) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        update.value(Math.round(min + (max - min) * (change.position.x / width).coerceIn(0f, 1f)).toDouble())
                    }
                },
        ) {
            val pad = 12.dp.toPx()
            val y = size.height / 2f
            val x = pad + (size.width - 2 * pad) * frac
            drawLine(Color(0xFF34343A), Offset(pad, y), Offset(size.width - pad, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFFF5A623), Offset(pad, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
            drawCircle(Color(0xFFF5A623), 10.dp.toPx(), Offset(x, y))
        }
    }
}

/**
 * v0.1.306: the scope. The four pins D1 to D4 of the first controller board are drawn over one round of its program, with
 * a marker at the step that runs now; under them the voltage of the probe point over the last seconds. Steady DC: the
 * probe line is flat unless a step of the program changes the circuit.
 */
@Composable
private fun BoardScope(program: String?, programMs: Long, trace: List<Float>, peak: Float, probeOn: Boolean) {
    val steps = if (program == null) emptyList() else BoardProgram.parse(program)
    val whole = steps.sumOf { it.ms.toLong() }
    val colours = listOf(Color(0xFFF5A623), BdGreen, BdBlue, BdRed)
    val measurer = rememberTextMeasurer()
    val tag = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily, fontWeight = FontWeight.Bold)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0B1511)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(t("Scope", "স্কোপ"), style = label(11, GColors.Amber, FontWeight.Bold))
        if (steps.isEmpty() || whole <= 0L) {
            BasicText(t("Put a controller board on the board: its pins D1 to D4 are drawn here, step by step.", "বোর্ডে একটা কন্ট্রোলার বসান: তার D1 থেকে D4 পিন এখানে ধাপে ধাপে আঁকা হবে।"), style = label(11, GColors.TextSecondary))
        } else {
            Canvas(Modifier.fillMaxWidth().height(112.dp)) {
                val left = 24.dp.toPx()
                val right = size.width - 4.dp.toPx()
                val lane = size.height / 4f
                // The steps: a faint line between them
                var at = 0L
                for (step in steps) {
                    val x = left + (right - left) * at / whole
                    drawLine(Color(0xFF1E3A2D), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                    at += step.ms
                }
                for (k in 0 until 4) {
                    val base = lane * (k + 1) - 6.dp.toPx()
                    val rise = lane - 14.dp.toPx()
                    val path = Path()
                    var t0 = 0L
                    steps.forEachIndexed { i, step ->
                        val y = base - if (step.high[k]) rise else 0f
                        val x0 = left + (right - left) * t0 / whole
                        val x1 = left + (right - left) * (t0 + step.ms) / whole
                        if (i == 0) path.moveTo(x0, y) else path.lineTo(x0, y)
                        path.lineTo(x1, y)
                        t0 += step.ms
                    }
                    drawPath(path, colours[k], style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                    val laid = measurer.measure("D" + (k + 1), tag)
                    drawText(laid, topLeft = Offset(2.dp.toPx(), base - laid.size.height / 2f - 4.dp.toPx()))
                }
                val mx = left + (right - left) * (programMs % whole) / whole
                drawLine(Color.White, Offset(mx, 0f), Offset(mx, size.height), 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            BasicText(t("One round = ${whole} ms, ${steps.size} steps", "এক চক্র = ${whole} ms, ${steps.size} ধাপ"), style = label(10, GColors.TextSecondary))
        }
        if (probeOn) {
            BasicText(t("PROBE · last seconds", "প্রোব · শেষ কয়েক সেকেন্ড"), style = label(9, GColors.TextSecondary, FontWeight.Bold))
            Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                if (trace.size >= 2 && peak > 0f) {
                    val path = Path()
                    trace.forEachIndexed { i, v ->
                        val x = size.width * i / (trace.size - 1)
                        val y = size.height - 4.dp.toPx() - (size.height - 8.dp.toPx()) * (v / peak).coerceIn(0f, 1f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, Color(0xFFF5A623), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        } else {
            BasicText(t("Choose Probe and tap a point to draw its voltage here too.", "প্রোব বেছে কোনো বিন্দুতে ট্যাপ করলে তার ভোল্টেজও এখানে আঁকা হবে।"), style = label(10, GColors.TextSecondary))
        }
    }
}

@Composable
private fun TruthPanel(n: Int, outs: BooleanArray, expression: String, canMake: Boolean, gates: Int, onN: (Int) -> Unit, onToggle: (Int) -> Unit, onMake: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(t("Truth table to circuit", "ট্রুথ টেবিল থেকে সার্কিট"), style = label(13, GColors.Amber, FontWeight.Bold))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BdSmallButton(t("2 inputs", "২ ইনপুট"), lit = n == 2) { onN(2) }
            BdSmallButton(t("3 inputs", "৩ ইনপুট"), lit = n == 3) { onN(3) }
        }
        val names = "ABC"
        Row(Modifier.fillMaxWidth()) {
            for (k in 0 until n) BasicText(names[k].toString(), Modifier.width(34.dp), style = label(12, GColors.TextSecondary, FontWeight.Bold))
            BasicText(t("Output F (tap)", "আউটপুট F (ট্যাপ)"), style = label(12, GColors.TextSecondary, FontWeight.Bold))
        }
        for (row in outs.indices) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                for (k in 0 until n) BasicText(if ((row shr (n - 1 - k)) and 1 == 1) "1" else "0", Modifier.width(34.dp), style = label(13, GColors.TextPrimary))
                BdSmallButton(if (outs[row]) "1" else "0", lit = outs[row]) { onToggle(row) }
            }
        }
        BasicText(expression, style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
        if (canMake) {
            BasicText(t("$gates gates. The board is replaced (Undo brings it back).", "$gates টি গেট। বোর্ড বদলে যাবে (আগের ধাপ দিয়ে ফেরানো যায়)।"), style = label(11, GColors.TextSecondary))
            BdSmallButton(t("Make circuit", "সার্কিট বানান"), lit = true) { onMake() }
        } else {
            BasicText(t("The output is always the same, so there is nothing to build: tap some rows to 1 and some to 0.", "আউটপুট সবসময় একই, তাই বানানোর কিছু নেই: কিছু সারি ১ ও কিছু ০ করুন।"), style = label(11, GColors.TextSecondary))
        }
    }
}

/** One word of the menu bar. With [popup] it shows a drop-down list right under the word while [open] is on. */
@Composable
private fun BdMenuWord(text: String, lit: Boolean, open: Boolean = false, onClick: () -> Unit, onDismiss: () -> Unit = {}, popup: (@Composable () -> Unit)? = null) {
    Box(
        Modifier.height(32.dp).clip(RoundedCornerShape(10.dp)).background(if (lit || open) AccentFill else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, maxLines = 1, style = label(13, if (lit || open) AccentInk else GColors.TextPrimary, FontWeight.Bold))
        if (open && popup != null) AppPopup(
            alignment = Alignment.BottomStart, onDismissRequest = onDismiss, properties = androidx.compose.ui.window.PopupProperties(focusable = true),
        ) {
            Column(Modifier.width(176.dp).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { popup() }
        }
    }
}

/** One row of a menu bar drop-down; grey and dead when [enabled] is off. */
@Composable
private fun BdMenuItem(text: String, lit: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(9.dp)).background(if (lit) GColors.Surface else Color.Transparent).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) { BasicText(text, maxLines = 1, style = label(13, if (!enabled) GColors.TextSecondary else if (lit) GColors.Amber else GColors.TextPrimary, FontWeight.Bold)) }
}

@Composable
private fun BdSmallButton(text: String, modifier: Modifier = Modifier, lit: Boolean = false, onClick: () -> Unit) = Box(
    modifier.height(32.dp).then(if (WhiteLook.on && !lit) Modifier.whiteLift(RoundedCornerShape(16.dp)) else Modifier).clip(RoundedCornerShape(16.dp))
        .background(if (lit) AccentFill else if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh).clickable(onClick = onClick).padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, style = label(12, if (lit) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }

/** Why the picked part shows these numbers: the rule behind them, with the numbers of this board. */
private fun bdWhy(p: BoardPart, s: PartState): List<String> {
    val v = bdFmt(abs(s.volts)) + " V"
    val i = bdAmp(s.amps)
    return when (p.kind) {
        BoardKind.RESISTOR -> listOf(
            t("Ohm's law: V = I × R = $i × ${bdOhm(p.first)} = $v.", "ওহমের সূত্র: V = I × R = $i × ${bdOhm(p.first)} = $v।"),
            t("Power: P = V × I = ${bdWatt(s.watts)} (its rating is ${bdFmt(p.second)} W).", "পাওয়ার: P = V × I = ${bdWatt(s.watts)} (এর রেটিং ${bdFmt(p.second)} W)।"),
        )
        BoardKind.LED -> if (s.amps > 1e-6) listOf(
            t("A lit LED keeps about its forward voltage (${bdFmt(p.first)} V). The rest of the supply falls over the resistor in series, and that resistor sets the current: I = (supply − ${bdFmt(p.first)} V) ÷ R.", "জ্বলন্ত LED নিজের ফরওয়ার্ড ভোল্টেজ (প্রায় ${bdFmt(p.first)} V) ধরে রাখে। সাপ্লাইয়ের বাকিটা সিরিজের রেজিস্টরে পড়ে, আর ওই রেজিস্টরই কারেন্ট ঠিক করে: I = (সাপ্লাই − ${bdFmt(p.first)} V) ÷ R।"),
            t("Now: $i of its rated ${bdFmt(p.second)} mA.", "এখন: রেটেড ${bdFmt(p.second)} mA-এর মধ্যে $i।"),
        ) else listOf(t("An LED passes current one way only, and only above about its forward voltage (${bdFmt(p.first)} V). Here it has $v, so it stays dark.", "LED শুধু এক দিকে কারেন্ট দেয়, তাও নিজের ফরওয়ার্ড ভোল্টেজ (প্রায় ${bdFmt(p.first)} V) পার হলে। এখানে পাচ্ছে $v, তাই নিভে আছে।"))
        BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER -> {
            val ohm = bdOhm(CircuitSolver.loadOhm(p))
            listOf(
                t("Taken as a resistance from its rated values: R = $ohm.", "রেটেড মান থেকে একে রেজিস্ট্যান্স ধরা হয়েছে: R = $ohm।"),
                t("I = V ÷ R = $v ÷ $ohm = $i; P = V × I = ${bdWatt(s.watts)}.", "I = V ÷ R = $v ÷ $ohm = $i; P = V × I = ${bdWatt(s.watts)}।"),
            )
        }
        BoardKind.POT -> listOf(
            t("A pot with two pins is a variable resistor: R = total × position = ${bdOhm(p.first)} × ${bdFmt(p.second, 0)} % = ${bdOhm(CircuitSolver.loadOhm(p))}.", "দুই পিনের পট হলো পরিবর্তনশীল রেজিস্টর: R = মোট × অবস্থান = ${bdOhm(p.first)} × ${bdFmt(p.second, 0)} % = ${bdOhm(CircuitSolver.loadOhm(p))}।"),
            t("I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i; P = ${bdWatt(s.watts)}.", "I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i; P = ${bdWatt(s.watts)}।"),
        )
        BoardKind.POT3 -> listOf(
            t("A pot with three pins is a voltage divider: the wiper (W) takes a part of the voltage between pin 1 and pin 2. Wiper at ${bdFmt(p.second, 0)} %: pin 1 to W = ${bdOhm(CircuitSolver.loadOhm(p))}, W to pin 2 = ${bdOhm(p.first - CircuitSolver.loadOhm(p))}.", "তিন পিনের পট হলো ভোল্টেজ ডিভাইডার: ওয়াইপার (W) পিন ১ ও পিন ২-এর মাঝের ভোল্টেজের একটা অংশ নেয়। ওয়াইপার ${bdFmt(p.second, 0)} %-এ: পিন ১ থেকে W = ${bdOhm(CircuitSolver.loadOhm(p))}, W থেকে পিন ২ = ${bdOhm(p.first - CircuitSolver.loadOhm(p))}।"),
            t("Vout = V × (R2 ÷ (R1 + R2)); W against pin 2 now: $v. Put the pins 1 and 2 over a battery and read W with the probe.", "Vout = V × (R2 ÷ (R1 + R2)); পিন ২-এর তুলনায় W-এ এখন: $v। পিন ১ ও ২ ব্যাটারির উপর রেখে প্রোব দিয়ে W পড়ুন।"),
        )
        BoardKind.LDR -> listOf(
            t("A light sensor: more light, less resistance. In this model R = dark × 10^(−3 × light) = ${bdOhm(p.first)} × 10^(−3 × ${bdFmt(p.second / 100.0, 2)}) = ${bdOhm(CircuitSolver.loadOhm(p))}. A real LDR differs: check its data sheet.", "আলোর সেন্সর: আলো বাড়লে রেজিস্ট্যান্স কমে। এই মডেলে R = অন্ধকারের মান × 10^(−3 × আলো) = ${bdOhm(p.first)} × 10^(−3 × ${bdFmt(p.second / 100.0, 2)}) = ${bdOhm(CircuitSolver.loadOhm(p))}। আসল LDR আলাদা: ডেটাশিট দেখুন।"),
            t("I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i.", "I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i।"),
        )
        BoardKind.THERMISTOR -> listOf(
            t("An NTC thermistor: hotter, less resistance. R = R25 × e^(B × (1/T − 1/298.15)) with B = 3950 and T in kelvin: at ${bdFmt(p.second, 0)} °C it is ${bdOhm(CircuitSolver.loadOhm(p))} (${bdOhm(p.first)} at 25 °C).", "NTC থার্মিস্টর: গরম হলে রেজিস্ট্যান্স কমে। R = R25 × e^(B × (1/T − 1/298.15)), B = 3950, T কেলভিনে: ${bdFmt(p.second, 0)} °C-এ ${bdOhm(CircuitSolver.loadOhm(p))} (25 °C-এ ${bdOhm(p.first)})।"),
            t("I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i.", "I = V ÷ R = $v ÷ ${bdOhm(CircuitSolver.loadOhm(p))} = $i।"),
        )
        BoardKind.BATTERY -> listOf(
            t("It gives $i. Its ${bdFmt(p.second)} Ω inside takes ${bdFmt(abs(s.amps) * p.second, 3)} V, so $v is left at its pins.", "এটা দিচ্ছে $i। ভেতরের ${bdFmt(p.second)} Ω নেয় ${bdFmt(abs(s.amps) * p.second, 3)} V, তাই পিনে থাকে $v।"),
        )
        BoardKind.SWITCH -> listOf(
            if (p.closed) t("A closed switch is like a wire: no voltage stands over it, and the current of the loop ($i) runs through.", "বন্ধ সুইচ তারের মতো: এর উপর ভোল্টেজ থাকে না, লুপের কারেন্ট ($i) এর ভেতর দিয়ে যায়।")
            else t("An open switch passes nothing, so the whole voltage of the loop ($v) stands over it.", "খোলা সুইচ কিছুই যেতে দেয় না, তাই লুপের পুরো ভোল্টেজ ($v) এর উপর থাকে।"),
        )
        BoardKind.CAPACITOR -> listOf(
            t("Press Play: the capacitor charges and discharges in time (V = Vs × (1 − e^(−t ÷ RC))). Now it holds $v; when fully charged it passes no current.", "চালান চাপলে ক্যাপাসিটর সময় ধরে চার্জ/ডিসচার্জ হয় (V = Vs × (1 − e^(−t ÷ RC)))। এখন জমা আছে $v; পুরো চার্জ হলে কারেন্ট দেয় না।"),
            t("Charge Q = C × V = ${bdFmt(p.first * abs(s.volts))} µC; energy E = ½ C V² = ${bdFmt(0.5 * p.first * s.volts * s.volts / 1000.0, 3)} mJ.", "চার্জ Q = C × V = ${bdFmt(p.first * abs(s.volts))} µC; শক্তি E = ½ C V² = ${bdFmt(0.5 * p.first * s.volts * s.volts / 1000.0, 3)} mJ।"),
        )
        BoardKind.NETTAG -> listOf(
            t("Net tag number ${bdFmt(p.first, 0)}: every tag with this number is one point, as if a wire joined them. The truth table circuit uses tags instead of long wires.", "নেট ট্যাগ নম্বর ${bdFmt(p.first, 0)}: এই নম্বরের সব ট্যাগ একটাই বিন্দু, যেন তার দিয়ে জোড়া। ট্রুথ টেবিলের সার্কিটে লম্বা তারের বদলে ট্যাগ ব্যবহার হয়েছে।"),
        )
        BoardKind.GROUND -> listOf(
            t("All ground marks of the board are one point, as if a wire joined them. The gates and the probe take that point as their zero.", "বোর্ডের সব গ্রাউন্ড চিহ্ন একই বিন্দু, যেন একটা তার দিয়ে জোড়া। গেট ও প্রোব ওই বিন্দুকে শূন্য ধরে।"),
        )
        BoardKind.CONTROLLER -> listOf(
            t("The board has its own 5 V. Every D pin gives 5 V (high) or 0 V (low) through about 25 Ω. Keep a pin under 20 mA; 40 mA is the most it can give.", "বোর্ডের নিজের 5 V আছে। প্রতিটি D পিন প্রায় 25 Ω-এর ভেতর দিয়ে 5 V (হাই) বা 0 V (লো) দেয়। এক পিনে 20 mA-এর নিচে রাখুন; সর্বোচ্চ 40 mA দিতে পারে।"),
            t("All pins together give $i now.", "সব পিন মিলে এখন দিচ্ছে $i।"),
        )
        BoardKind.NOT, BoardKind.AND, BoardKind.OR, BoardKind.NAND, BoardKind.NOR, BoardKind.XOR -> listOf(
            t("The output is " + (if (s.lit) "1" else "0") + " ($v). A gate reads an input as 1 when it stands above half of the supply. The supply is the first battery of the board, or the 5 V of the controller board.", "আউটপুট " + (if (s.lit) "1" else "0") + " ($v)। ইনপুট সাপ্লাইয়ের অর্ধেকের উপরে থাকলে গেট তাকে 1 ধরে। সাপ্লাই হলো বোর্ডের প্রথম ব্যাটারি, অথবা কন্ট্রোলার বোর্ডের 5 V।"),
            t("An input that is joined to nothing is read as 0.", "যে ইনপুট কিছুর সাথে জোড়া নেই তাকে 0 ধরা হয়।"),
        )
        BoardKind.CLOCK -> listOf(
            t("A square wave: ${bdFmt(p.first)} Hz, high for ${bdFmt(p.second, 0)} % of each period (the period is ${bdFmt(1000.0 / p.first.coerceIn(0.1, 30.0), 0)} ms). Its high level is the supply of the board, through 50 Ω. Pin A is the output, pin B the ground.", "বর্গতরঙ্গ: ${bdFmt(p.first)} Hz, প্রতি পর্যায়ের ${bdFmt(p.second, 0)} % সময় হাই (পর্যায়কাল ${bdFmt(1000.0 / p.first.coerceIn(0.1, 30.0), 0)} ms)। হাই লেভেল বোর্ডের সাপ্লাই, ৫০ Ω-এর মধ্য দিয়ে। পিন A আউটপুট, পিন B গ্রাউন্ড।"),
            t("A real 555 chip in astable mode makes this wave: f = 1.44 ÷ ((R1 + 2 × R2) × C). The 555 tool of the app finds R and C for a frequency.", "আসল 555 চিপ অ্যাস্টেবল মোডে এই তরঙ্গ বানায়: f = 1.44 ÷ ((R1 + 2 × R2) × C)। অ্যাপের 555 টুল কোনো ফ্রিকোয়েন্সির R ও C বের করে দেয়।"),
        )
        BoardKind.DFF -> listOf(
            t("A D flip-flop remembers one bit. When its clock input (CK) goes from 0 to 1, it copies D to Q and keeps it until the next such rising edge. Q is " + (if (s.lit) "1" else "0") + " now.", "D ফ্লিপ-ফ্লপ একটা বিট মনে রাখে। ক্লক ইনপুট (CK) 0 থেকে 1 হলে সে D-কে Q-তে কপি করে আর পরের এমন ধাপ পর্যন্ত ধরে রাখে। এখন Q হল " + (if (s.lit) "1" else "0") + "।"),
            t("Join a NOT gate from Q back to D and Q flips at every clock edge: the clock is divided by 2. Take the next flip-flop's CK from Q and the two count.", "Q থেকে একটা NOT গেট দিয়ে D-তে ফিরিয়ে দিন, তাহলে প্রতি ক্লকে Q উল্টে যায়: ক্লক ২ ভাগ হয়। পরের ফ্লিপ-ফ্লপের CK Q থেকে নিলে দুটো মিলে গোনে।"),
        )
        BoardKind.INDUCTOR -> listOf(
            t("Press Play: the current of an inductor grows in time (I = Vs ÷ R × (1 − e^(−t × R ÷ L))). Now $i runs through; once it has grown, the inductor is like a wire.", "চালান চাপলে ইন্ডাক্টরের কারেন্ট সময় ধরে বাড়ে (I = Vs ÷ R × (1 − e^(−t × R ÷ L)))। এখন $i যাচ্ছে; বেড়ে শেষ হলে ইন্ডাক্টর তারের মতো।"),
            t("Stored energy E = ½ L I² = ${bdFmt(0.5 * p.first * s.amps * s.amps, 4)} mJ.", "জমা শক্তি E = ½ L I² = ${bdFmt(0.5 * p.first * s.amps * s.amps, 4)} mJ।"),
        )
        else -> bdWhyMore(p, s, v, i)
    }
}

/** v0.1.327: why the picked new part shows these numbers. */
private fun bdWhyMore(p: BoardPart, s: PartState, v: String, i: String): List<String> = when (p.kind) {
    BoardKind.AC -> listOf(
        t("An AC source of ${bdFmt(p.first)} V RMS. The board takes the RMS value as a steady voltage; there is no waveform here.", "${bdFmt(p.first)} V RMS-এর এসি সোর্স। বোর্ড RMS মানকে স্থির ভোল্টেজ ধরে; এখানে ওয়েভফর্ম নেই।"),
    )
    BoardKind.TRANSFORMER -> listOf(
        t("Turns ratio ${bdFmt(p.first, 2)} : 1. The secondary gives the primary volts ÷ ${bdFmt(p.first, 2)}, and the current goes the other way (power in = power out).", "টার্ন রেশিও ${bdFmt(p.first, 2)} : 1। সেকেন্ডারিতে প্রাইমারির ভোল্ট ÷ ${bdFmt(p.first, 2)} পাওয়া যায়, কারেন্ট উল্টো হারে বদলায় (ইনপুট পাওয়ার = আউটপুট পাওয়ার)।"),
        t("Primary now: $v and $i. The two sides share one zero point in this model.", "প্রাইমারিতে এখন: $v ও $i। এই মডেলে দুই পাশের জিরো পয়েন্ট এক।"),
    )
    BoardKind.BRIDGE -> listOf(
        t("Four diodes turn either direction of the input into one direction at + and −. Two of them conduct each time, so about ${bdFmt(2 * p.first, 1)} V is lost.", "চারটি ডায়োড ইনপুটের যেকোনো দিককে + ও −-এ এক দিকে করে। প্রতিবার দুটি চলে, তাই প্রায় ${bdFmt(2 * p.first, 1)} V হারায়।"),
        t("DC side now: $v, $i.", "DC পাশে এখন: $v, $i।"),
    )
    BoardKind.FUSE -> listOf(
        if (s.lit) t("It blew above ${bdFmt(p.first)} A and now passes nothing. It becomes whole again when the cause is gone.", "${bdFmt(p.first)} A-এর উপরে উড়ে গেছে, এখন কিছুই যায় না। কারণ সরালে আবার ঠিক হয়ে যায়।")
        else t("A fuse is a thin wire: it passes $i now and blows above ${bdFmt(p.first)} A.", "ফিউজ একটা সরু তার: এখন $i যাচ্ছে, ${bdFmt(p.first)} A-এর উপরে উড়ে যাবে।"),
    )
    BoardKind.DIODE -> listOf(
        if (s.lit) t("Forward: it conducts and keeps about ${bdFmt(p.first)} V; the rest of the supply falls over the load.", "ফরওয়ার্ড: চলছে ও প্রায় ${bdFmt(p.first)} V ধরে রাখছে; বাকি ভোল্টেজ লোডে পড়ছে।")
        else t("Off: a diode passes current from its triangle side to its bar side only, and only above about ${bdFmt(p.first)} V.", "বন্ধ: ডায়োড শুধু ত্রিভুজের দিক থেকে দাগের দিকে কারেন্ট দেয়, তাও প্রায় ${bdFmt(p.first)} V-এর উপরে।"),
    )
    BoardKind.ZENER -> listOf(
        t("Forward it acts like a diode (${bdFmt(p.second)} V). Reversed, it holds about ${bdFmt(p.first)} V once the voltage reaches that.", "ফরওয়ার্ডে ডায়োডের মতো (${bdFmt(p.second)} V)। উল্টো দিকে ভোল্টেজ ${bdFmt(p.first)} V-এ পৌঁছালে সেখানেই ধরে রাখে।"),
        t("Now: $v, $i. Keep a resistor in series to limit the current.", "এখন: $v, $i। কারেন্ট সীমা রাখতে সিরিজে রেজিস্টর দিন।"),
    )
    BoardKind.NPN, BoardKind.PNP, BoardKind.NMOS -> listOf(
        if (p.kind == BoardKind.NMOS) t("A MOSFET switches on when the gate is more than ${bdFmt(p.first)} V above the source; the gate takes no current.", "গেট সোর্সের চেয়ে ${bdFmt(p.first)} V-এর বেশি উপরে গেলে MOSFET চালু হয়; গেট কারেন্ট নেয় না।")
        else t("The switch turns on when the base is about ${bdFmt(p.first)} V " + (if (p.kind == BoardKind.NPN) "above" else "below") + " the emitter, and a small base current is needed (use a resistor).", "বেস ইমিটারের প্রায় ${bdFmt(p.first)} V " + (if (p.kind == BoardKind.NPN) "উপরে" else "নিচে") + " গেলে সুইচ চালু হয়, ছোট বেস কারেন্ট লাগে (রেজিস্টর দিন)।"),
        t("This is a simple on/off model, not a data sheet. " + (if (s.lit) "On" else "Off") + ": $v, $i.", "এটা সহজ অন/অফ মডেল, ডেটাশিট নয়। " + (if (s.lit) "চালু" else "বন্ধ") + ": $v, $i।"),
    )
    BoardKind.BUTTON -> listOf(t("A push button is closed only while you hold your finger on it.", "পুশ বাটন শুধু আঙুল ধরে রাখলে বন্ধ থাকে।"))
    BoardKind.RELAY -> listOf(
        t("A coil of ${bdOhm(p.second)} pulls the contact closed when it gets about ${bdFmt(p.first * 0.6)} V or more. The contact (COM to NO) is a separate circuit.", "${bdOhm(p.second)}-এর কয়েল প্রায় ${bdFmt(p.first * 0.6)} V বা বেশি পেলে কন্ট্যাক্ট বন্ধ করে। কন্ট্যাক্ট (COM থেকে NO) আলাদা সার্কিট।"),
        t("Coil now: $v, $i; contact " + (if (s.lit) "closed." else "open."), "কয়েলে এখন: $v, $i; কন্ট্যাক্ট " + (if (s.lit) "বন্ধ।" else "খোলা।")),
    )
    BoardKind.SEG7 -> listOf(t("The four inputs (1, 2, 4, 8) make a number, shown as a hexadecimal digit. Inputs are read as 1 above half of the supply.", "চার ইনপুট (১, ২, ৪, ৮) মিলে সংখ্যা হয়, হেক্সাডেসিমাল অঙ্কে দেখায়। সাপ্লাইয়ের অর্ধেকের উপরে হলে ইনপুট 1।"))
    BoardKind.SPEAKER -> listOf(
        t("Taken as a resistance from its rated values, like the buzzer. It plays a lower tone when it gets about ${bdFmt(p.first * 0.6)} V or more.", "রেটেড মান থেকে বাজারের মতো রেজিস্ট্যান্স ধরা হয়। প্রায় ${bdFmt(p.first * 0.6)} V বা বেশি পেলে নিচু সুরে বাজে।"),
        t("Now: $v, $i.", "এখন: $v, $i।"),
    )
    BoardKind.VOLTMETER -> listOf(t("A voltmeter has a huge resistance (10 MΩ): put it across the part you want to read.", "ভোল্টমিটারের রেজিস্ট্যান্স অনেক বেশি (10 MΩ): যে পার্টের মান দেখবেন তার দুই প্রান্তে বসান।"))
    BoardKind.AMMETER -> listOf(t("An ammeter has almost no resistance: put it in series, in the line the current runs through.", "অ্যামিটারের রেজিস্ট্যান্স প্রায় নেই: সিরিজে, কারেন্ট যে লাইন দিয়ে যায় সেখানে বসান।"))
    BoardKind.OPAMP -> listOf(
        t("The output is the difference of the + and − inputs times a very large gain, held between 0 V and the supply. + above − gives the supply; with feedback to − it follows +.", "আউটপুট = (+ ও − ইনপুটের পার্থক্য) × খুব বড় গেইন, 0 V ও সাপ্লাইয়ের মধ্যে আটকানো। + বেশি হলে সাপ্লাই; − এ ফিডব্যাক দিলে + অনুসরণ করে।"),
        t("Output now: $v.", "আউটপুট এখন: $v।"),
    )
    BoardKind.REG7805 -> listOf(
        t("It holds 5 V at OUT while IN is at least 7 V above GND; below that, OUT follows IN minus 2 V. The input gives the same current as the output.", "IN, GND-এর চেয়ে অন্তত 7 V উপরে থাকলে OUT-এ 5 V ধরে রাখে; এর নিচে OUT = IN − 2 V। ইনপুট আউটপুটের সমান কারেন্ট দেয়।"),
        t("Output now: $v, $i.", "আউটপুট এখন: $v, $i।"),
    )
    BoardKind.IC555 -> listOf(
        t("Pins as on the chip. Trigger (2) below 1/3 of the supply sets the output high; threshold (6) above 2/3 sets it low; reset (4) low forces it low; discharge (7) pulls to ground while the output is low.", "পিন আসল চিপের মতো। ট্রিগার (2) সাপ্লাইয়ের 1/3-এর নিচে গেলে আউটপুট হাই; থ্রেশহোল্ড (6) 2/3-এর উপরে গেলে লো; রিসেট (4) লো হলে জোর করে লো; আউটপুট লো থাকলে ডিসচার্জ (7) গ্রাউন্ডে টানে।"),
        t("This board has no capacitor timing, so a free-running blinker is not possible here; use the 555 clock part for that.", "এই বোর্ডে ক্যাপাসিটরের সময় হিসাব নেই, তাই নিজে নিজে ব্লিঙ্ক করা এখানে হয় না; তার জন্য 555 ক্লক পার্ট ব্যবহার করুন।"),
    )
    BoardKind.COUNTER -> listOf(
        t("A 4-bit counter: every rising edge of CK adds 1 (0 to 15, then 0 again). Reset high sets it to 0. Join the clock part to CK.", "৪-বিট কাউন্টার: CK-এর প্রতিটি রাইজিং এজে ১ বাড়ে (০ থেকে ১৫, তারপর আবার ০)। রিসেট হাই হলে ০। ক্লক পার্ট CK-তে জুড়ুন।"),
    )
    else -> emptyList()
}

/** The calculators of the app that go with the board, by their catalog code. */
private val BD_TOOL_CODES = listOf("EL1", "EL2", "EL3", "EL9", "EL8", "EL7", "EL5", "EL6", "EL16", "EL14", "EL31", "EL30", "EL33", "EL12", "EL48")

/** The tools panel: tiles that open the electronics calculators the app already has; names, icons and links come from the catalog. */
@Composable
private fun BoardToolsPanel(onClose: () -> Unit, onTool: (String) -> Unit, onAll: () -> Unit) {
    val context = LocalContext.current
    val items = remember {
        val catalog = CatalogStore.get(context)
        BD_TOOL_CODES.mapNotNull { catalog.items[it] }.filter { it.target.isNotEmpty() }
    }
    Column(
        Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Electronics tools", "ইলেকট্রনিক্স টুল"), modifier = Modifier.weight(1f), style = label(16, GColors.TextPrimary, FontWeight.Bold))
            BdSmallButton(t("Back to the board", "বোর্ডে ফিরুন"), lit = true, onClick = onClose)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(3).forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { item ->
                        Column(
                            Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable { onTool(item.target) }.padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SvgIcon(CatalogIcons.of(item.icon), 20.dp, GColors.Amber, 1.8f)
                            BasicText(t(item.en, item.bn), maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(11, GColors.TextPrimary, FontWeight.SemiBold))
                        }
                    }
                    repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            RefButton(t("All electronics calculators", "সব ইলেকট্রনিক্স ক্যালকুলেটর"), onAll, filled = false)
        }
    }
}

/** What the board has to say about itself: faults first, then notes. The Boolean marks a fault. */
private fun boardTips(parts: List<BoardPart>, state: BoardState): List<Pair<String, Boolean>> {
    val out = ArrayList<Pair<String, Boolean>>()
    if (parts.isEmpty()) return listOf(t("The board is empty: tap or drag a part from the row above.", "বোর্ড খালি: উপরের সারি থেকে পার্ট ট্যাপ বা ড্র্যাগ করুন।") to false)
    val batteries = parts.filter { it.kind == BoardKind.BATTERY }
    if (batteries.isEmpty() && parts.none { it.kind == BoardKind.CONTROLLER || it.kind == BoardKind.AC }) out.add(t("No battery on the board: nothing can flow.", "বোর্ডে ব্যাটারি নেই: কিছুই প্রবাহিত হবে না।") to false)
    for (p in parts) {
        val s = state.parts[p.id] ?: continue
        when (p.kind) {
            BoardKind.BATTERY -> if (abs(s.amps) > 1.0 && abs(s.volts) < p.first * 0.5) {
                out.add(t("Short circuit: the battery is joined plus to minus with nothing in between.", "শর্ট সার্কিট: ব্যাটারির প্লাস ও মাইনাস মাঝে কিছু ছাড়াই জোড়া লেগেছে।") to true)
            }
            BoardKind.LED -> {
                val rated = p.second / 1000.0
                if (s.amps > rated * 1.5) {
                    out.add(t("LED: ${bdAmp(s.amps)}, above its ${bdFmt(p.second)} mA. It would burn; use a larger resistor.", "LED: ${bdAmp(s.amps)}, এর সীমা ${bdFmt(p.second)} mA-এর বেশি। পুড়ে যাবে; বড় রেজিস্টর দিন।") to true)
                    // v0.1.343: the resistor that keeps this LED at its rated current from the first battery of the board
                    val supply = batteries.firstOrNull()?.first ?: 0.0
                    if (supply > p.first && rated > 0.0) {
                        val need = (supply - p.first) / rated
                        out.add(t("A resistor of ${bdOhm(need)} or more in series keeps this LED at ${bdFmt(p.second)} mA: R = (${bdFmt(supply)} V − ${bdFmt(p.first)} V) ÷ ${bdFmt(p.second)} mA.", "সিরিজে ${bdOhm(need)} বা তার বেশি রেজিস্টর দিলে এই LED ${bdFmt(p.second)} mA-এ থাকবে: R = (${bdFmt(supply)} V − ${bdFmt(p.first)} V) ÷ ${bdFmt(p.second)} mA।") to false)
                    }
                } else if (s.volts < -0.5 && s.amps < 1e-6) {
                    out.add(t("LED is the wrong way round: turn it (the arrow must point from plus to minus).", "LED উল্টো বসেছে: ঘুরিয়ে দিন (তীর প্লাস থেকে মাইনাসের দিকে থাকবে)।") to true)
                }
            }
            BoardKind.RESISTOR -> if (s.watts > p.second) {
                out.add(t("Resistor ${bdOhm(p.first)}: ${bdWatt(s.watts)}, above its ${bdFmt(p.second)} W rating. It runs hot.", "রেজিস্টর ${bdOhm(p.first)}: ${bdWatt(s.watts)}, রেটিং ${bdFmt(p.second)} W-এর বেশি। গরম হবে।") to true)
            }
            BoardKind.FUSE -> if (s.lit) {
                out.add(t("Fuse blown: it carried more than ${bdFmt(p.first)} A, so the loop is open now. Remove the cause (a short circuit or a load that is too large).", "ফিউজ উড়ে গেছে: ${bdFmt(p.first)} A-এর বেশি কারেন্ট গিয়েছিল, তাই লুপ খোলা। কারণ সরান (শর্ট সার্কিট বা খুব বড় লোড)।") to true)
            }
            BoardKind.NPN, BoardKind.PNP, BoardKind.NMOS -> if (abs(s.amps) > 1.0) {
                out.add(t("${bdName(p.kind)}: ${bdAmp(s.amps)} is far too much for a small transistor. Put a resistor in the base (or gate) line and check the load.", "${bdName(p.kind)}: ${bdAmp(s.amps)} ছোট ট্রানজিস্টরের জন্য অনেক বেশি। বেস (বা গেট) লাইনে রেজিস্টর দিন ও লোড দেখুন।") to true)
            }
            BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER, BoardKind.SPEAKER -> if (abs(s.volts) > p.first * 1.25) {
                out.add(t("${bdName(p.kind)}: ${bdFmt(abs(s.volts))} V, above its rated ${bdFmt(p.first)} V.", "${bdName(p.kind)}: ${bdFmt(abs(s.volts))} V, রেটেড ${bdFmt(p.first)} V-এর বেশি।") to true)
            }
            BoardKind.CONTROLLER -> state.pinAmps[p.id]?.forEachIndexed { k, a ->
                if (abs(a) > 0.04) out.add(t("Controller pin D${k + 1}: ${bdAmp(a)}, above the 40 mA a pin can give. Use a larger resistor.", "কন্ট্রোলারের পিন D${k + 1}: ${bdAmp(a)}, এক পিনের সীমা 40 mA-এর বেশি। বড় রেজিস্টর দিন।") to true)
            }
            else -> Unit
        }
    }
    if (batteries.isNotEmpty() && batteries.all { abs(state.parts[it.id]?.amps ?: 0.0) < 1e-6 }) {
        out.add(t("No current flows: check that the loop is closed (wires, switch, LED direction).", "কারেন্ট বইছে না: লুপ বন্ধ আছে কি না দেখুন (ওয়্যার, সুইচ, LED-এর দিক)।") to false)
    }
    if (parts.any { it.kind.usesRef } && batteries.isEmpty() && parts.none { it.kind == BoardKind.CONTROLLER }) {
        out.add(t("The gates have no supply: put a battery or the controller board on the board.", "গেটের সাপ্লাই নেই: বোর্ডে ব্যাটারি বা কন্ট্রোলার বোর্ড বসান।") to true)
    }
    if (state.unstable) out.add(t("The gates do not come to rest (an output feeds its own input); the picture shows one moment of it.", "গেটগুলো স্থির হচ্ছে না (কোনো আউটপুট নিজের ইনপুটে ফিরে যাচ্ছে); ছবিতে তার এক মুহূর্ত দেখানো হচ্ছে।") to false)
    if (parts.any { it.kind == BoardKind.AC || it.kind == BoardKind.TRANSFORMER || it.kind == BoardKind.BRIDGE }) {
        out.add(t("AC parts work with RMS volts as steady values: there is no waveform, no ripple and no frequency effect.", "AC পার্ট RMS ভোল্টকে স্থির মান ধরে চলে: কোনো ওয়েভফর্ম, রিপল বা ফ্রিকোয়েন্সির প্রভাব নেই।") to false)
    }
    if (parts.any { it.kind == BoardKind.CAPACITOR || it.kind == BoardKind.INDUCTOR }) {
        out.add(t("Capacitors and inductors follow time: press Play and watch them. The ms button empties them; the × button changes the speed (×0.01 is slow motion).", "স্থির DC দেখানো হচ্ছে: চার্জ হওয়ার পর ক্যাপাসিটর কারেন্ট দেয় না, ইন্ডাক্টর তারের মতো কাজ করে।") to false)
    }
    return out
}

/**
 * The Electronics page: a board to build circuits on. [onTool] opens a calculator by its catalog link, [onAll] the
 * list of the electronics calculators.
 */
@Composable
internal fun ElectronicsBoardScreen(onBack: () -> Unit, onTool: (String) -> Unit, onAll: () -> Unit, onPage: (String) -> Unit) {
    // This page has no result picture; an older one from another tool is cleared
    ReportResult(null)
    val context = LocalContext.current
    val parts = remember { mutableStateListOf<BoardPart>() }
    val wires = remember { mutableStateListOf<BoardWire>() }
    // v0.1.289: the boards before each change, for Undo (the newest is last)
    val undo = remember { ArrayList<Pair<List<BoardPart>, List<BoardWire>>>() }
    var undoCount by remember { mutableStateOf(0) }
    var kept by remember { mutableStateOf<Pair<List<BoardPart>, List<BoardWire>>?>(null) }
    LaunchedEffect(Unit) {
        if (parts.isEmpty() && wires.isEmpty()) {
            val saved = BoardStore.load(context)
            parts.addAll(saved.first); wires.addAll(saved.second)
        }
        kept = parts.toList() to wires.toList()
    }
    /** Keeps the board on the phone; the board as it was before goes to the Undo list. */
    fun save() {
        val now = parts.toList() to wires.toList()
        val before = kept
        if (before != null && before != now) {
            undo.add(before)
            if (undo.size > 60) undo.removeAt(0)
            undoCount = undo.size
        }
        kept = now
        BoardStore.save(context, now.first, now.second)
    }

    var tool by remember { mutableStateOf(0) } // 0 move, 1 wire, 2 cut, 3 move the enlarged board, 4 probe
    // v0.1.331: which word of the menu bar shows its drop-down (-1 none, 0 Move)
    var menuOpen by remember { mutableStateOf(-1) }
    // v0.1.332: the wire that was tapped last shows its handles (corner dots and a bar on each piece)
    var pickedWire by remember { mutableStateOf<BoardWire?>(null) }
    var probe by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var running by remember { mutableStateOf(true) }
    var why by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var examplesOpen by remember { mutableStateOf(false) }
    // v0.1.306: the scope, the running time of the program in ms, and the last voltages of the probe point
    var scopeOn by remember { mutableStateOf(false) }
    // v0.1.354: the digital multimeter: on or off, and the two probe points (red, black)
    var meterOn by remember { mutableStateOf(false) }
    var meterRed by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var meterBlack by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // v0.1.307: the truth table panel (2 or 3 inputs; the output of every row is tapped on or off)
    var truthOpen by remember { mutableStateOf(false) }
    var pcbOpen by remember { mutableStateOf(false) }
    // v0.1.309: the board can be pulled down by the thin handle under it (boardH = its height in px, null = as before) and
    // shown in full screen (only the board and the tool row; the OneMate row is hidden too)
    var boardH by remember { mutableStateOf<Float?>(null) }
    var boardBase by remember { mutableStateOf(0f) }
    var handleTop by remember { mutableStateOf(0f) }
    var fullBoard by remember { mutableStateOf(false) }
    val pageScroll = rememberScrollState()
    val proEdit = remember { LabEdit() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val density = LocalDensity.current
    val screenPx = LocalConfiguration.current.screenHeightDp * density.density
    androidx.compose.runtime.LaunchedEffect(fullBoard) { BoardFull.on = fullBoard }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { BoardFull.on = false } }
    BackHandler(enabled = fullBoard) { fullBoard = false }
    var truthN by remember { mutableStateOf(2) }
    val truthOut = remember { mutableStateListOf(false, false, false, true, false, false, false, true) }
    var programMs by remember { mutableStateOf(0L) }
    val probeTrace = remember { mutableStateListOf<Float>() }
    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var panReady by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var preview by remember { mutableStateOf<BoardWire?>(null) }
    var carryKind by remember { mutableStateOf<BoardKind?>(null) }
    var carryAt by remember { mutableStateOf(Offset.Zero) }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    var boardOrigin by remember { mutableStateOf(Offset.Zero) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    // The board is solved again whenever a part or a wire changes
    val partList = parts.toList()
    val wireList = wires.toList()
    val pieces = remember(partList, wireList) { splitWires(partList, wireList) }
    // v0.1.291: the output pins of the controller boards at this moment, as text ("id=1000|id=0100"); it changes only
    // when a step of a program changes, so the board is solved again only then
    // v0.1.314: the same text also carries the clocks (one value) and what every flip-flop kept (Q, one value)
    var timedKey by remember { mutableStateOf("") }
    val ffQ = remember { androidx.compose.runtime.mutableStateMapOf<Int, Boolean>() }
    val ffPrev = remember { HashMap<Int, Boolean>() }
    // v0.1.327: what a 555 (its latch, 0 or 1) and a counter (its value, 0 to 15) kept
    val icMem = remember { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
    val icPrev = remember { HashMap<Int, Boolean>() }
    val pinKey = listOf(timedKey, partList.filter { it.kind == BoardKind.DFF }.joinToString("|") { it.id.toString() + "=" + (if (ffQ[it.id] == true) "1" else "0") },
        partList.filter { it.kind == BoardKind.IC555 || it.kind == BoardKind.COUNTER }.joinToString("|") { p ->
            val v = icMem[p.id] ?: 0
            p.id.toString() + "=" + (if (p.kind == BoardKind.IC555) (if (v == 1) "1" else "0") else (0 until 4).joinToString("") { k -> if ((v shr k) and 1 == 1) "1" else "0" })
        })
        .filter { it.isNotEmpty() }.joinToString("|")
    val pinHigh = remember(pinKey) {
        val map = HashMap<Int, BooleanArray>()
        for (entry in pinKey.split('|')) {
            val f = entry.split('=')
            val id = f[0].toIntOrNull()
            if (f.size == 2 && id != null) map[id] = BooleanArray(f[1].length) { f[1][it] == '1' }
        }
        map
    }
    val steadyState = remember(partList, pieces, pinKey) { CircuitSolver.solve(partList, pieces, pinHigh) }
    // v0.1.339: with a capacitor or an inductor on the board the circuit is solved step by step in time (backward Euler);
    // [dynV] keeps the volts of every capacitor and [dynI] the amperes of every inductor between the steps
    val reactive = remember(partList) { partList.any { it.kind == BoardKind.CAPACITOR || it.kind == BoardKind.INDUCTOR } }
    var simRate by remember { mutableStateOf(1.0) }
    var simTime by remember { mutableStateOf(0.0) }
    var dynState by remember { mutableStateOf<BoardState?>(null) }
    val dynV = remember { HashMap<Int, Double>() }
    val dynI = remember { HashMap<Int, Double>() }
    val pinNow = rememberUpdatedState(pinHigh)
    LaunchedEffect(running, partList, pieces, simRate, reactive) {
        if (!reactive) { dynState = null; dynV.clear(); dynI.clear(); simTime = 0.0; return@LaunchedEffect }
        val ids = partList.map { it.id }.toSet()
        dynV.keys.retainAll(ids); dynI.keys.retainAll(ids)
        fun step(dt: Double) {
            val solved = CircuitSolver.solve(partList, pieces, pinNow.value, BoardDyn(dt, dynV, dynI))
            for (p in partList) {
                val ps = solved.parts[p.id] ?: continue
                if (p.kind == BoardKind.CAPACITOR) dynV[p.id] = ps.volts else if (p.kind == BoardKind.INDUCTOR) dynI[p.id] = ps.amps
            }
            dynState = solved
        }
        // a tiny first step keeps the charge as it is and shows the picture of this moment
        step(1e-6)
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val total = ((now - last) / 1_000_000_000.0).coerceIn(0.0, 0.05) * simRate
            last = now
            if (total > 0.0) {
                step(total / 2.0); step(total / 2.0)
                simTime += total
            }
        }
    }
    val state = if (reactive && dynState != null) dynState!! else steadyState
    val tips = remember(partList, state) { boardTips(partList, state) }
    // v0.1.292: the points where three or more ends meet get a junction dot
    val joints = remember(partList, pieces) {
        val meet = HashMap<Pair<Int, Int>, Int>()
        for (w in pieces) { meet[w.ax to w.ay] = (meet[w.ax to w.ay] ?: 0) + 1; meet[w.bx to w.by] = (meet[w.bx to w.by] ?: 0) + 1 }
        for (p in partList) for (pin in p.pins) meet[pin] = (meet[pin] ?: 0) + 1
        meet.filter { it.value >= 3 }.keys.toList()
    }

    LaunchedEffect(running, partList) {
        val timed = partList.filter { it.kind == BoardKind.CONTROLLER || it.kind == BoardKind.CLOCK }
        if (timed.isEmpty()) { timedKey = ""; return@LaunchedEffect }
        if (!running) return@LaunchedEffect
        val programs = timed.filter { it.kind == BoardKind.CONTROLLER }.associate { it.id to BoardProgram.parse(it.program) }
        val begin = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val ms = (now - begin) / 1_000_000
            programMs = ms
            val key = timed.joinToString("|") { p ->
                if (p.kind == BoardKind.CLOCK) {
                    // High for the first part of every period
                    val period = 1000.0 / p.first.coerceIn(0.1, 30.0)
                    val up = (ms.toDouble() % period) < period * p.second.coerceIn(5.0, 95.0) / 100.0
                    p.id.toString() + "=" + (if (up) "1" else "0")
                } else p.id.toString() + "=" + BoardProgram.at(programs[p.id] ?: emptyList(), ms).joinToString("") { up -> if (up) "1" else "0" }
            }
            if (key != timedKey) timedKey = key
        }
    }
    var group by remember { mutableStateOf(0) }
    var groupMenu by remember { mutableStateOf(false) }
    // v0.1.306: while the scope is open, the voltage of the probe point is noted ten times a second (the last 60 notes)
    val liveState = rememberUpdatedState(state)
    val liveProbe = rememberUpdatedState(probe)
    val liveParts = rememberUpdatedState(partList)
    LaunchedEffect(scopeOn, running) {
        probeTrace.clear()
        if (!scopeOn || !running) return@LaunchedEffect
        while (true) {
            val point = liveProbe.value
            val list = liveParts.value
            val zeroPin = list.firstOrNull { it.kind == BoardKind.GROUND }?.pins?.get(0) ?: list.firstOrNull { it.kind == BoardKind.BATTERY }?.pins?.get(1) ?: list.firstOrNull { it.kind == BoardKind.CONTROLLER }?.pins?.get(1)
            val volts = if (point == null || zeroPin == null) null else liveState.value.voltsAt(point.first, point.second, zeroPin.first, zeroPin.second)
            if (volts != null) { probeTrace.add(volts.toFloat()); if (probeTrace.size > 60) probeTrace.removeAt(0) } else probeTrace.clear()
            kotlinx.coroutines.delay(100)
        }
    }

    // v0.1.314: a flip-flop takes D into Q at a rising edge of CK; what it kept is in ffQ, the last CK it saw in ffPrev
    LaunchedEffect(state) {
        val flips = liveParts.value.filter { it.kind == BoardKind.DFF }
        if (flips.isEmpty()) { if (ffQ.isNotEmpty()) ffQ.clear(); ffPrev.clear(); return@LaunchedEffect }
        val changes = HashMap<Int, Boolean>()
        for (p in flips) {
            val read = state.ffInputs[p.id] ?: continue
            val before = ffPrev[p.id]
            if (before != null && read.second && !before) changes[p.id] = read.first
            ffPrev[p.id] = read.second
        }
        for ((id, q) in changes) if ((ffQ[id] == true) != q) ffQ[id] = q
    }

    // v0.1.327: a 555 sets or clears its latch from what its pins read; a counter counts a rising edge of its clock (reset pin high = 0)
    LaunchedEffect(state) {
        for (p in liveParts.value) {
            val bits = state.inBits[p.id] ?: continue
            if (p.kind == BoardKind.IC555) {
                val q = (icMem[p.id] ?: 0) == 1
                val next = CircuitSolver.ic555Next(q, bits)
                if (next != q) icMem[p.id] = if (next) 1 else 0
            } else if (p.kind == BoardKind.COUNTER) {
                val clock = bits and 1 != 0
                val before = icPrev[p.id]
                var v = icMem[p.id] ?: 0
                if (bits and 2 != 0) v = 0 else if (before != null && clock && !before) v = (v + 1) and 15
                icPrev[p.id] = clock
                if (v != (icMem[p.id] ?: 0)) icMem[p.id] = v
            }
        }
    }

    // v0.1.327: the beep of buzzers and speakers; the whole board can be muted, and the sound stops when the page or the app is left
    var muted by remember { mutableStateOf(BoardSound.isMuted(context)) }
    var resumeTick by remember { mutableStateOf(0) }
    DisposableEffect(context) {
        val owner = context as? androidx.activity.ComponentActivity
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) BoardSound.set(false, false)
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) resumeTick++
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer); BoardSound.set(false, false) }
    }
    val soundNow = remember(state, partList, running, muted) {
        var m = 0
        if (!muted && running) for (p in partList) {
            if (p.closed || (p.kind != BoardKind.BUZZER && p.kind != BoardKind.SPEAKER)) continue
            val st = state.parts[p.id] ?: continue
            if (abs(st.volts) >= p.first * 0.6) m = m or (if (p.kind == BoardKind.BUZZER) 1 else 2)
        }
        m
    }
    LaunchedEffect(soundNow, resumeTick) { BoardSound.set(soundNow and 1 != 0, soundNow and 2 != 0) }

    // The running time that moves the dots and turns the fan
    var clock by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (running) clock = (clock + ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)) % 3600f
            last = now
        }
    }

    fun nextId(): Int = (parts.maxOfOrNull { it.id } ?: 0) + 1
    fun addPart(kind: BoardKind, x: Int, y: Int) {
        val part = BoardPart(
            nextId(), kind, x.coerceIn(1, BD_COLS - 1 - kind.spanX), y.coerceIn(1, BD_ROWS - 1 - kind.spanY),
            program = if (kind == BoardKind.CONTROLLER) BoardProgram.SAMPLE else "",
        )
        parts.add(part); selected = part.id; tool = 0; save()
    }
    /** The first place of the board where a new part touches nothing. */
    fun addAtFreePlace(kind: BoardKind) {
        val taken = HashSet<Pair<Int, Int>>()
        for (p in parts) {
            val pins = p.pins
            for (ix in pins.minOf { it.first }..pins.maxOf { it.first }) for (iy in pins.minOf { it.second }..pins.maxOf { it.second }) taken.add(ix to iy)
        }
        for (w in wires) { taken.add(w.ax to w.ay); taken.add(w.bx to w.by) }
        // v0.1.299: the first free place inside the window that is shown now
        val view = BoardGeo(boardSize.width.toFloat().coerceAtLeast(1f), boardSize.height.toFloat().coerceAtLeast(1f), zoom, pan)
        val x0 = (((0f - view.ox) / view.cell).toInt() + 1).coerceIn(1, BD_COLS - 1 - kind.spanX)
        val y0 = (((0f - view.oy) / view.cell).toInt() + 1).coerceIn(1, BD_ROWS - 1 - kind.spanY)
        for (y in y0..BD_ROWS - 1 - kind.spanY) for (x in x0..minOf(x0 + BD_VIEW_COLS - 2, BD_COLS - 1 - kind.spanX)) {
            var free = true
            for (ix in x..x + kind.spanX) for (iy in y..y + kind.spanY) if ((ix to iy) in taken) free = false
            if (free) { addPart(kind, x, y); return }
        }
        addPart(kind, x0, y0)
    }
    fun change(id: Int, edit: (BoardPart) -> BoardPart) {
        val i = parts.indexOfFirst { it.id == id }
        if (i >= 0) { parts[i] = edit(parts[i]); save() }
    }
    /** v0.1.306: a slider of a sensor moves the value without a step of Undo for every tick. */
    fun tweak(id: Int, edit: (BoardPart) -> BoardPart) {
        val i = parts.indexOfFirst { it.id == id }
        if (i >= 0) {
            parts[i] = edit(parts[i])
            kept = parts.toList() to wires.toList()
            BoardStore.save(context, parts.toList(), wires.toList())
        }
    }

    val help = t(
        "Tap a part in the row to put it on the board, or drag it to a place. Move: drag a part; a tap picks it (a tap on a switch also turns it). Wire: drag from one point to another. A wire that ends on a pin, or on another wire, is joined there; wires that only cross are not. Cut: tap a wire or a part to take it away. Pins that stand on the same point are joined. Type the values of the picked part below. The Logic box turns the row of parts to the gates (NOT, AND, OR, NAND, NOR, XOR) and the controller board; a gate works from the first battery, or from the 5 V of the controller board, and reads an input as 1 above half of that supply. The controller board runs its steps again and again; pick it to set the steps and to see the same program as code. A ground mark (in the Logic row) has one pin; all ground marks are one point, and the probe and the gates read against it. A thick dot shows where three or more ends are joined. Probe: tap a point to read its voltage. Flip changes the two pins of a part. Tap the line of readings to see why. Pause stops the moving picture. Tools opens the electronics calculators. Examples puts a ready board on the screen. Undo takes back the last change. The board is much larger than the window: move it with two fingers (or the Pan tool) to the right, to the left, up or down for more room; the × button enlarges it (1.5×, 2×). The board is solved for steady DC: the dots show the current, the LED and the lamp glow, the fan turns. The values are an estimate with simple models of the parts. Pot, LDR and thermistor are resistors that follow a slider (position, light, temperature): the whole circuit follows at once. Scope shows the pins D1 to D4 of a controller board over one round of its program, and the voltage of the probe point. Truth table: pick 2 or 3 inputs, tap the output of each row to 1 or 0, and Make circuit builds the smallest AND/OR/NOT circuit for it, with a switch for every input and an LED for the output (it replaces the board; Undo brings it back). Parts of that circuit are joined by net tags: tags with the same number are one point.",
        "সারির কোনো পার্টে ট্যাপ করলে সেটা বোর্ডে বসে, অথবা টেনে পছন্দের জায়গায় ছাড়ুন। Move: পার্ট টেনে সরান; ট্যাপ করলে সেটা বাছাই হয় (সুইচে ট্যাপ করলে চালু-বন্ধও হয়)। Wire: এক বিন্দু থেকে আরেক বিন্দুতে টানুন। ওয়্যারের মাথা কোনো পিনে বা অন্য ওয়্যারের উপর শেষ হলে সেখানে জোড়া লাগে; শুধু একটার উপর দিয়ে আরেকটা গেলে জোড়া লাগে না। Cut: ওয়্যার বা পার্টে ট্যাপ করলে সেটা সরে যায়। একই বিন্দুতে থাকা পিন জোড়া থাকে। নিচে বাছাই করা পার্টের মান লিখুন। \"লজিক\" ঘরে চাপলে পার্টের সারিতে গেট (NOT, AND, OR, NAND, NOR, XOR) ও কন্ট্রোলার বোর্ড আসে; গেট চলে প্রথম ব্যাটারি থেকে, না থাকলে কন্ট্রোলার বোর্ডের 5 V থেকে, আর ওই সাপ্লাইয়ের অর্ধেকের উপরের ইনপুটকে 1 ধরে। কন্ট্রোলার বোর্ড নিজের ধাপগুলো বারবার চালায়; বোর্ডটা বেছে ধাপ ঠিক করুন ও একই প্রোগ্রাম কোড হিসেবে দেখুন। গ্রাউন্ড চিহ্নের (লজিক সারিতে) একটাই পিন; সব গ্রাউন্ড চিহ্ন একই বিন্দু, প্রোব ও গেট এর তুলনায় মাপে। তিন বা বেশি মাথা যেখানে জোড়া, সেখানে মোটা বিন্দু দেখায়। প্রোব: কোনো বিন্দুতে ট্যাপ করলে তার ভোল্টেজ দেখায়। \"উল্টান\" পার্টের দুই পিন অদলবদল করে। মানের লাইনে ট্যাপ করলে \"কেন\" দেখায়। \"থামান\" চলমান ছবি থামায়। \"টুল\" ইলেকট্রনিক্স ক্যালকুলেটর খোলে। \"উদাহরণ\" তৈরি বোর্ড বসিয়ে দেয়। \"আগের ধাপ\" শেষ পরিবর্তন ফিরিয়ে নেয়; বোর্ড জানালার চেয়ে অনেক বড়: দুই আঙুলে (বা \"বোর্ড সরান\" টুলে) ডানে, বামে, উপরে বা নিচে সরালে নতুন জায়গা পাওয়া যায়; × বাটন বোর্ড বড় করে দেখায় (1.5×, 2×)। বোর্ড স্থির DC ধরে হিসাব হয়: বিন্দুগুলো কারেন্ট দেখায়, LED ও বাতি জ্বলে, ফ্যান ঘোরে। মানগুলো পার্টের সহজ মডেল ধরে আনুমানিক। পট, LDR ও থার্মিস্টর স্লাইডার (অবস্থান, আলো, তাপমাত্রা) অনুযায়ী বদলানো রেজিস্টর: পুরো সার্কিট সাথে সাথে বদলায়। স্কোপ কন্ট্রোলার বোর্ডের D1 থেকে D4 পিন প্রোগ্রামের এক চক্র ধরে এবং প্রোব বিন্দুর ভোল্টেজ আঁকে।",
    )
    val ink = GColors.TextPrimary
    val dim = GColors.TextSecondary
    val amber = GColors.Amber
    val boardFill = GColors.Surface
    val measurer = rememberTextMeasurer()
    val tagStyle = TextStyle(color = dim, fontSize = 9.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold)
    val probeStyle = TextStyle(color = amber, fontSize = 11.sp, fontFamily = InterFamily, fontWeight = FontWeight.Bold)

    val exportPage = rememberChromePage()
    // v0.1.418: the numbered sections of the page, for the section choice of the export
    val sectionSink = remember { SectionSink() }
    PageExportLayer(exportPage, "OneMate Electronics", if (WhiteLook.on && !fullBoard) sectionSink else null)
    Box(Modifier.fillMaxSize().onGloballyPositioned { pageOrigin = it.positionInRoot() }) {
        Column(
            modifier = Modifier.fillMaxSize().background(GColors.Background).exportPageRect(exportPage)
                // v0.1.317.1: no sideways page turn on this page the page
                .pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // v0.1.309: the page words stand right under the OneMate row, as on the Basic page; no back arrow
            if (!fullBoard) {
                ToolHeader(t("Electronics", "ইলেকট্রনিক্স"), onBack, help, onExport = { exportPage.exportOpen = true }, showBack = false, onPages = { PageChooser.show() }, oneBox = true, warnLit = tips.any { it.second })
            }

            // v0.1.310.1: the page words and the title stay in place; everything below them (parts, board, readings) scrolls up
            Column(
                Modifier.weight(1f).fillMaxWidth().then(if (!fullBoard) Modifier.verticalScroll(pageScroll) else Modifier)
                    // v0.1.354.1: a tap on an empty place of the page closes the number keypad
                    .pointerInput(Unit) { detectTapGestures { proEdit.key = null; proEdit.text = ""; focusManager.clearFocus() } },
                verticalArrangement = Arrangement.spacedBy(if (WhiteLook.on && !fullBoard) 10.dp else 8.dp),
            ) {
            // v0.1.418 (sample X2): the sections of the page are numbered in the light look, as on the Electrical page
            CompositionLocalProvider(LocalSectionSink provides sectionSink) {
            sectionSink.firstTitle = t("Board", "বোর্ড")
            // v0.1.418: the parts, the tools, the board and the picked part are section 1 (a white card, open at the start)
            val boardBody: @Composable ColumnScope.() -> Unit = {
            // The parts, in two rows; the last box turns the row to the logic parts and back
            val shown = paletteKinds(group)
            val firstLines = shown.chunked(5)
            // A full last line gets one more line for the group tile
            val lines = if (firstLines.lastOrNull()?.size == 5) firstLines + listOf(emptyList<BoardKind>()) else firstLines
            if (!fullBoard) lines.forEachIndexed { lineIndex, line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    line.forEach { kind ->
                        PaletteChip(
                            kind,
                            onTap = { addAtFreePlace(kind) },
                            onCarry = { at -> if (at == null) carryKind = null else { carryKind = kind; carryAt = at } },
                            onDrop = { at ->
                                carryKind = null
                                val local = at - boardOrigin
                                if (boardSize.width > 0 && local.x >= 0f && local.y >= 0f && local.x <= boardSize.width && local.y <= boardSize.height) {
                                    val g = BoardGeo(boardSize.width.toFloat(), boardSize.height.toFloat(), zoom, pan)
                                    addPart(kind, g.gx(local.x) - 1, g.gy(local.y))
                                }
                            },
                        )
                    }
                    if (lineIndex == lines.size - 1 && line.size < 5) {
                        // v0.1.325: Examples sits just left of Logic when there is room for both
                        if (examplesFitInGrid(group)) {
                            repeat(5 - line.size - 2) { Spacer(Modifier.weight(1f)) }
                            Column(
                                Modifier.weight(1f).height(44.dp).then(if (WhiteLook.on && !examplesOpen) Modifier.whiteLift(RoundedCornerShape(10.dp)) else Modifier).clip(RoundedCornerShape(10.dp))
                                    .background(if (examplesOpen) accentTint(0.22f) else if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh).clickable { examplesOpen = !examplesOpen },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                SvgIcon(listOf("M5 8h14", "M5 12h14", "M5 16h14"), 14.dp, GColors.Amber, 2.4f)
                                BasicText(t("Examples", "উদাহরণ"), maxLines = 1, style = label(9, GColors.Amber, FontWeight.Bold))
                            }
                        }
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).background(AccentFill).clickable { groupMenu = !groupMenu },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(groupShort(group) + " ▾", maxLines = 1, style = label(11, AccentInk, FontWeight.Bold)) }
                        if (!examplesFitInGrid(group)) repeat(5 - line.size - 1) { Spacer(Modifier.weight(1f)) }
                    } else {
                        repeat(5 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // v0.1.331: turn and flip live here, so the panel buttons and the Move menu run the same code
            fun turnPart(part: BoardPart) {
            // Turned about pin A; a turn that would leave the board is skipped
            var next: BoardPart = part
            for (k in 1..3) {
                val tryIt = part.copy(rot = (part.rot + k) % 4)
                if (tryIt.bx in 1 until BD_COLS && tryIt.by in 1 until BD_ROWS) { next = tryIt; break }
            }
            if (next != part) {
                // v0.1.289: the wire ends on pin B go along to its new place (a ground mark has no pin B)
                if (part.kind != BoardKind.GROUND && part.kind != BoardKind.NETTAG) for (i in wires.indices) {
                    val w = wires[i]
                    val ax = if (w.ax == part.bx && w.ay == part.by) next.bx else w.ax
                    val ay = if (w.ax == part.bx && w.ay == part.by) next.by else w.ay
                    val bx = if (w.bx == part.bx && w.by == part.by) next.bx else w.bx
                    val by = if (w.bx == part.bx && w.by == part.by) next.by else w.by
                    wires[i] = BoardWire(ax, ay, bx, by, w.straight)
                }
                for (i in wires.indices.reversed()) if (wires[i].ax == wires[i].bx && wires[i].ay == wires[i].by) wires.removeAt(i)
                val turned = next
                change(part.id) { turned }
            }
            }
            fun flipPart(part: BoardPart) { change(part.id) { it.copy(x = it.bx, y = it.by, rot = (it.rot + 2) % 4) } }
            if (!fullBoard && groupMenu) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (g in 0..5) BdSmallButton(groupName(g), lit = g == group) { group = g; groupMenu = false }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // v0.1.331: the six tool words are a menu bar: Move opens a list; Probe, Pan and Scope switch on and off
                Row(Modifier.then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(14.dp)).background(GColors.Surface)).padding(horizontal = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    val picked = partList.firstOrNull { it.id == selected }
                    BdMenuWord(t("Move", "সরান") + " ▾", lit = tool == 0, open = menuOpen == 0, onClick = { menuOpen = if (menuOpen == 0) -1 else 0 }, onDismiss = { menuOpen = -1 }) {
                        BdMenuItem(t("Move part", "পার্ট সরান"), lit = tool == 0) { tool = 0; menuOpen = -1 }
                        BdMenuItem(t("Turn", "ঘোরান"), enabled = picked != null && !picked.kind.block) { picked?.let { turnPart(it) }; menuOpen = -1 }
                        BdMenuItem(t("Flip", "উল্টান"), enabled = picked != null && picked.kind != BoardKind.SWITCH && picked.kind != BoardKind.GROUND && picked.kind != BoardKind.NETTAG && !picked.kind.block) { picked?.let { flipPart(it) }; menuOpen = -1 }
                        BdMenuItem(t("Remove", "বাদ দিন"), enabled = picked != null) { parts.removeAll { it.id == selected }; selected = null; save(); menuOpen = -1 }
                    }
                    val pw = pickedWire?.takeIf { it in wireList }
                    BdMenuWord(t("Wire", "ওয়্যার") + " ▾", lit = tool == 1, open = menuOpen == 1, onClick = { menuOpen = if (menuOpen == 1) -1 else 1 }, onDismiss = { menuOpen = -1 }) {
                        BdMenuItem(t("Draw wire", "তার আঁকুন"), lit = tool == 1) { tool = 1; selected = null; menuOpen = -1 }
                        // Wires are pulled with the Move tool: drag a piece sideways, drag a corner dot
                        BdMenuItem(t("Move wire", "তার সরান"), lit = tool == 0) { tool = 0; menuOpen = -1 }
                        BdMenuItem(t("Add bend", "বাঁক যোগ করুন"), enabled = pw != null) {
                            pw?.let { w -> addBendMid(wires.toList(), wires.indexOf(w))?.let { wires.clear(); wires.addAll(it); save() } }
                            menuOpen = -1
                        }
                        BdMenuItem(t("Straighten", "সোজা করুন"), enabled = pw != null && pw.straight) {
                            pw?.let { w -> val i = wires.indexOf(w); if (i >= 0) { val plain = w.copy(straight = false); wires[i] = plain; pickedWire = plain; save() } }
                            menuOpen = -1
                        }
                        BdMenuItem(t("Delete wire", "তার মুছুন"), enabled = pw != null) { pw?.let { w -> wires.remove(w); pickedWire = null; save() }; menuOpen = -1 }
                    }
                    BdMenuWord(t("Cut", "কাটুন"), lit = tool == 2, onClick = { tool = 2; selected = null; menuOpen = -1 })
                    BdMenuWord(t("Probe", "প্রোব"), lit = tool == 4, onClick = { tool = if (tool == 4) 0 else 4; selected = null; menuOpen = -1 })
                    BdMenuWord(t("Pan", "বোর্ড সরান"), lit = tool == 3, onClick = { tool = if (tool == 3) 0 else 3; selected = null; menuOpen = -1 })
                    BdMenuWord(t("Scope", "স্কোপ"), lit = scopeOn, onClick = { scopeOn = !scopeOn; menuOpen = -1 })
                    BdMenuWord(t("Meter", "মিটার"), lit = meterOn, onClick = { meterOn = !meterOn; if (meterOn) { tool = 4; selected = null } else { tool = 0; meterRed = null; meterBlack = null }; menuOpen = -1 })
                }
                if (partList.any { it.kind == BoardKind.BUZZER || it.kind == BoardKind.SPEAKER }) BdSmallButton(if (muted) t("Sound OFF", "সাউন্ড বন্ধ") else t("Sound ON", "সাউন্ড চালু"), lit = !muted) { muted = !muted; BoardSound.setMuted(context, muted) }
                Spacer(Modifier.width(4.dp))
                BdSmallButton(if (running) t("Pause", "থামান") else t("Play", "চালান"), lit = !running) { running = !running }
                if (reactive) {
                    // v0.1.339: the speed of the time of capacitors and inductors, the time shown, and a button that empties them
                    BdSmallButton("×" + bdFmt(simRate, 2)) {
                        simRate = when { simRate >= 100.0 -> 0.01; simRate >= 10.0 -> 100.0; simRate >= 1.0 -> 10.0; simRate >= 0.1 -> 1.0; else -> 0.1 }
                    }
                    BdSmallButton(bdFmt(simTime * 1000.0, 1) + " ms") {
                        dynV.clear(); dynI.clear(); simTime = 0.0
                        dynState = CircuitSolver.solve(partList, pieces, pinNow.value, BoardDyn(1e-6, dynV, dynI))
                    }
                }
                BdSmallButton(t("Undo", "আগের ধাপ") + if (undoCount > 0) " $undoCount" else "") {
                    if (undo.isNotEmpty()) {
                        val back = undo.removeAt(undo.size - 1)
                        undoCount = undo.size
                        parts.clear(); wires.clear(); parts.addAll(back.first); wires.addAll(back.second)
                        kept = back; selected = null
                        BoardStore.save(context, back.first, back.second)
                    }
                }
                BdSmallButton(bdFmt(zoom.toDouble(), 1) + "×") {
                    // 1x, 1.5x, 2x in turn; back at 1x the board stands in the middle again
                    val before = zoom
                    zoom = if (zoom < 1.25f) 1.5f else if (zoom < 1.75f) 2f else 1f
                    // v0.1.299: the same place of the board stays at the top left
                    pan = Offset(pan.x * zoom / before, pan.y * zoom / before)
                }
            }

            // The board
            val boardBoxMod = if (!fullBoard) Modifier.fillMaxWidth().height(with(density) { (boardH ?: (screenPx * 0.34f)).toDp() }) else Modifier.weight(1f).fillMaxWidth()
            // v0.1.418: the board stands out from the white card with a light shadow (light look)
            Box(boardBoxMod.then(if (WhiteLook.on && !fullBoard) Modifier.whiteLift(RoundedCornerShape(14.dp)) else Modifier).unzoomedInZoom()) {
            Canvas(
                Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(boardFill)
                    // v0.1.307.1: two fingers on the board belong to the board, not to the app-wide page zoom
                    .ownsPinch(always = true)
                    .onGloballyPositioned {
                        boardOrigin = it.positionInRoot(); boardSize = it.size
                        // The window starts over the middle of the board, where the first circuit stands
                        if (!panReady && it.size.width > 0) {
                            val first = BoardGeo(it.size.width.toFloat(), it.size.height.toFloat(), zoom, Offset.Zero)
                            pan = Offset(first.cell * BD_OX, first.cell * BD_OY)
                            panReady = true
                        }
                    }
                    .pointerInput(tool) {
                        // v0.1.323: a quick tap and then a second touch that is dragged moves the board (like the Pan tool, for any tool)
                        var lastUpAt = -10000L
                        var lastUpPos = Offset.Zero
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val doubleDown = down.uptimeMillis - lastUpAt < 300L && (down.position - lastUpPos).getDistance() < 70f
                            var endAt = down.uptimeMillis
                            val startPan = pan
                            val g = BoardGeo(size.width.toFloat(), size.height.toFloat(), zoom, startPan)
                            val slop = viewConfiguration.touchSlop
                            var moved = false
                            val hit = if (tool == 1 || tool == 3 || tool == 4) null else partAt(parts, g, down.position)
                            // v0.1.327: a push button is closed while the finger stays on it
                            val heldButton = if (tool == 0 && hit != null && hit.kind == BoardKind.BUTTON) hit.id else -1
                            if (heldButton >= 0) change(heldButton) { it.copy(closed = true) }
                            // The wire ends that stand on a pin of the part go along with that pin: (wire, end A?, number of the pin)
                            val tied = ArrayList<Triple<Int, Boolean, Int>>()
                            val hitPins = hit?.pins ?: emptyList()
                            if (tool == 0 && hit != null) wires.forEachIndexed { i, w ->
                                hitPins.forEachIndexed { k, pin ->
                                    if (w.ax == pin.first && w.ay == pin.second) tied.add(Triple(i, true, k))
                                    if (w.bx == pin.first && w.by == pin.second) tied.add(Triple(i, false, k))
                                }
                            }
                            // v0.1.332: a finger put down on a wire (not on a part) pulls a free corner of it, or the piece under the finger
                            var editCorner: Pair<Int, Int>? = null
                            var editWire = -1
                            var editSeg = -1
                            var edited = false
                            var editedPiece: BoardWire? = null
                            val editBase = wires.toList()
                            if (tool == 0 && hit == null) {
                                var nearest = g.cell * 0.7f
                                for (w in editBase) for (pt in listOf(w.ax to w.ay, w.bx to w.by)) {
                                    val d = (Offset(g.px(pt.first), g.py(pt.second)) - down.position).getDistance()
                                    if (d < nearest && freeCorner(parts, editBase, pt)) { nearest = d; editCorner = pt }
                                }
                                if (editCorner == null) {
                                    editWire = wireAt(editBase, g, down.position)
                                    if (editWire >= 0) editSeg = wireSegAt(editBase[editWire], g, down.position)
                                }
                            }
                            // v0.1.354.4: a finger on an empty place of the board with the Move tool has nothing to move, so it is left to the page (one finger scrolls the page up and down)
                            val freeDrag = tool == 0 && hit == null && editCorner == null && editWire < 0 && !doubleDown
                            if (!freeDrag) down.consume()
                            val fromX = g.gx(down.position.x)
                            val fromY = g.gy(down.position.y)
                            var last = down.position
                            // v0.1.299: two fingers move the board under the window, whatever tool is chosen
                            var two = false
                            var twoAt: Offset? = null
                            var twoSpread: Float? = null
                            while (true) {
                                val event = awaitPointerEvent()
                                val fingers = event.changes.filter { it.pressed }
                                if (fingers.size >= 2) {
                                    val centre = Offset(fingers.map { it.position.x }.average().toFloat(), fingers.map { it.position.y }.average().toFloat())
                                    val was = twoAt
                                    val spread = sqrt((fingers[0].position.x - fingers[1].position.x).let { it * it } + (fingers[0].position.y - fingers[1].position.y).let { it * it })
                                    if (was != null) {
                                        // v0.1.307.1: two fingers also zoom the board (1x to 3x); the point between the fingers stays in place
                                        val gl = BoardGeo(size.width.toFloat(), size.height.toFloat(), zoom, Offset.Zero)
                                        var nx = pan.x.coerceIn(0f, gl.roomX) - (centre.x - was.x)
                                        var ny = pan.y.coerceIn(0f, gl.roomY) - (centre.y - was.y)
                                        val prev = twoSpread
                                        if (prev != null && prev > 1f && spread > 1f) {
                                            val before = zoom
                                            // v0.1.308: from 0.2x (the whole board in the window) to 10x
                                            val g1 = BoardGeo(size.width.toFloat(), size.height.toFloat(), before, Offset(nx, ny))
                                            val boardX = (centre.x - g1.ox) / g1.cell
                                            val boardY = (centre.y - g1.oy) / g1.cell
                                            zoom = (zoom * spread / prev).coerceIn(BD_ZOOM_MIN, BD_ZOOM_MAX)
                                            val g3 = BoardGeo(size.width.toFloat(), size.height.toFloat(), zoom, Offset.Zero)
                                            nx = boardX * g3.cell - centre.x
                                            ny = boardY * g3.cell - centre.y
                                        }
                                        val g2 = BoardGeo(size.width.toFloat(), size.height.toFloat(), zoom, Offset.Zero)
                                        pan = Offset(nx.coerceIn(0f, g2.roomX), ny.coerceIn(0f, g2.roomY))
                                    }
                                    twoSpread = spread
                                    twoAt = centre
                                    two = true
                                    preview = null
                                    event.changes.forEach { it.consume() }
                                    continue
                                }
                                if (two) break
                                val c = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                endAt = c.uptimeMillis
                                last = c.position
                                val dx = last.x - down.position.x
                                val dy = last.y - down.position.y
                                if (!moved && sqrt(dx * dx + dy * dy) > slop) moved = true
                                if (moved && tool == 0 && hit != null && !doubleDown) {
                                    val stepX = (dx / g.cell).roundToInt().coerceIn(1 - hitPins.minOf { it.first }, BD_COLS - 1 - hitPins.maxOf { it.first })
                                    val stepY = (dy / g.cell).roundToInt().coerceIn(1 - hitPins.minOf { it.second }, BD_ROWS - 1 - hitPins.maxOf { it.second })
                                    val i = parts.indexOfFirst { it.id == hit.id }
                                    if (i >= 0 && (parts[i].x != hit.x + stepX || parts[i].y != hit.y + stepY)) {
                                        val now = hit.copy(x = hit.x + stepX, y = hit.y + stepY, closed = parts[i].closed)
                                        parts[i] = now
                                        val nowPins = now.pins
                                        for ((wi, endA, k) in tied) if (wi < wires.size && k < nowPins.size) {
                                            val px = nowPins[k].first
                                            val py = nowPins[k].second
                                            wires[wi] = if (endA) wires[wi].copy(ax = px, ay = py) else wires[wi].copy(bx = px, by = py)
                                        }
                                    }
                                }
                                if (moved && tool == 0 && hit == null && !doubleDown && (editCorner != null || editWire >= 0)) {
                                    val sx = (dx / g.cell).roundToInt()
                                    val sy = (dy / g.cell).roundToInt()
                                    val corner = editCorner
                                    var newList: List<BoardWire>? = null
                                    var newPiece: BoardWire? = null
                                    if (corner != null) {
                                        newList = dragCorner(parts, editBase, corner, (corner.first + sx).coerceIn(1, BD_COLS - 1) to (corner.second + sy).coerceIn(1, BD_ROWS - 1))
                                    } else {
                                        val r = dragSegment(parts, editBase, editWire, editSeg, sx, sy)
                                        if (r != null) { newList = r.first; newPiece = r.second }
                                    }
                                    if (newList != null) {
                                        wires.clear(); wires.addAll(newList); edited = true; editedPiece = newPiece
                                    } else if (edited) {
                                        // Brought back to where it began
                                        wires.clear(); wires.addAll(editBase); edited = false; editedPiece = null
                                    }
                                }
                                if (moved && (tool == 3 || doubleDown)) pan = Offset((startPan.x.coerceIn(0f, g.roomX) - dx).coerceIn(0f, g.roomX), (startPan.y.coerceIn(0f, g.roomY) - dy).coerceIn(0f, g.roomY))
                                if (moved && tool == 1 && !doubleDown) preview = BoardWire(fromX, fromY, g.gx(last.x), g.gy(last.y))
                                if (!freeDrag) c.consume()
                            }
                            if (heldButton >= 0) change(heldButton) { it.copy(closed = false) }
                            lastUpAt = if (!moved && !two && endAt - down.uptimeMillis < 250L) endAt else -10000L
                            lastUpPos = down.position
                            if (doubleDown && moved && !two) return@awaitEachGesture
                            if (two) {
                                // The move was for the board: nothing is picked, drawn or cut
                                preview = null
                                if (moved && hit != null) save()
                                return@awaitEachGesture
                            }
                            // v0.1.332: a second quick tap on a wire cuts the piece in two at the nearest grid point: a new corner to pull
                            if (tool == 0 && doubleDown && !moved && hit == null) {
                                val wi = wireAt(wires, g, down.position)
                                if (wi >= 0) addBend(wires.toList(), g, wi, down.position)?.let { wires.clear(); wires.addAll(it); save() }
                            }
                            when (tool) {
                                0 -> if (!moved) {
                                    selected = hit?.id
                                    pickedWire = if (hit == null) wires.getOrNull(wireAt(wires, g, down.position)) else null
                                    if (hit != null && hit.kind == BoardKind.SWITCH) change(hit.id) { it.copy(closed = !it.closed) }
                                } else if (hit == null && edited) {
                                    pickedWire = editedPiece
                                    save()
                                } else if (hit != null) {
                                    selected = hit.id
                                    // A wire pulled down to nothing is taken away
                                    for (i in wires.indices.reversed()) if (wires[i].ax == wires[i].bx && wires[i].ay == wires[i].by) wires.removeAt(i)
                                    save()
                                }
                                1 -> {
                                    val made = preview
                                    preview = null
                                    if (moved && made != null && (made.ax != made.bx || made.ay != made.by) && made !in wires) { wires.add(made); save() }
                                }
                                3 -> Unit
                                4 -> if (!moved) {
                                    val point = fromX to fromY
                                    // With the meter on, the first tap puts the red probe, the second the black one, a third starts again
                                    if (meterOn) {
                                        if (meterRed == null || meterBlack != null) { meterRed = point; meterBlack = null } else meterBlack = point
                                    } else probe = if (probe == point) null else point
                                }
                                else -> if (!moved) {
                                    val wi = wireAt(wires, g, down.position)
                                    if (wi >= 0) { wires.removeAt(wi); save() } else if (hit != null) {
                                        parts.removeAll { it.id == hit.id }
                                        if (selected == hit.id) selected = null
                                        save()
                                    }
                                }
                            }
                        }
                    },
            ) {
                val g = BoardGeo(size.width, size.height, zoom, pan)
                // v0.1.308: the lines get thinner when the board is seen from far and thicker when it is near
                val thin = 1.6.dp.toPx() * zoom.coerceIn(0.45f, 2.2f)
                val time = clock
                // Only the points inside the window are drawn
                val gx0 = ((0f - g.ox) / g.cell).toInt().coerceIn(1, BD_COLS - 1)
                val gx1 = ((size.width - g.ox) / g.cell).toInt().coerceIn(1, BD_COLS - 1)
                val gy0 = ((0f - g.oy) / g.cell).toInt().coerceIn(1, BD_ROWS - 1)
                val gy1 = ((size.height - g.oy) / g.cell).toInt().coerceIn(1, BD_ROWS - 1)
                for (gy in gy0..gy1) for (gx in gx0..gx1) drawCircle(dim.copy(alpha = 0.28f), 1.dp.toPx(), Offset(g.px(gx), g.py(gy)))

                fun wireLine(w: BoardWire, color: Color, width: Float) {
                    val pts = wirePts(w)
                    for (k in 0 until pts.size - 1) drawLine(color, Offset(g.px(pts[k].first), g.py(pts[k].second)), Offset(g.px(pts[k + 1].first), g.py(pts[k + 1].second)), width, StrokeCap.Round)
                }
                for (w in wireList) {
                    wireLine(w, BdCopper, 2.6.dp.toPx())
                    drawCircle(BdCopper, 3.dp.toPx(), Offset(g.px(w.ax), g.py(w.ay)))
                    drawCircle(BdCopper, 3.dp.toPx(), Offset(g.px(w.bx), g.py(w.by)))
                }
                // The dots that run along every piece of wire with its current
                pieces.forEachIndexed { i, w ->
                    val amps = state.wireAmps.getOrElse(i) { 0.0 }
                    if (abs(amps) > 1e-6) {
                        val path = wirePts(w).map { Offset(g.px(it.first), g.py(it.second)) }
                        val lens = FloatArray(path.size - 1) { k -> (path[k + 1] - path[k]).getDistance() }
                        val whole = lens.sum()
                        val gap = g.cell * 0.8f
                        val speed = g.cell * sqrt(abs(amps) / 0.02).coerceIn(0.2, 3.0).toFloat()
                        var s = (time * speed) % gap
                        while (s < whole) {
                            val d = if (amps > 0) s else whole - s
                            var left = d
                            var k = 0
                            while (k < lens.size - 1 && left > lens[k]) { left -= lens[k]; k++ }
                            val f = if (lens[k] <= 0f) 0f else (left / lens[k]).coerceIn(0f, 1f)
                            val at = path[k] + (path[k + 1] - path[k]) * f
                            drawCircle(Color(0xFFFFE08A), 2.2.dp.toPx(), at)
                            s += gap
                        }
                    }
                }
                for (joint in joints) drawCircle(BdCopper, 4.2.dp.toPx(), Offset(g.px(joint.first), g.py(joint.second)))
                // v0.1.332: the handles of the wire that was tapped: a dot on every corner and end, a bar in the middle of every piece
                pickedWire?.takeIf { it in wireList && tool == 0 }?.let { pw ->
                    val pts = wirePts(pw)
                    for (k in 0 until pts.size - 1) {
                        val a = Offset(g.px(pts[k].first), g.py(pts[k].second))
                        val b = Offset(g.px(pts[k + 1].first), g.py(pts[k + 1].second))
                        drawLine(amber.copy(alpha = 0.35f), a, b, 7.dp.toPx(), StrokeCap.Round)
                        val mid = (a + b) / 2f
                        drawRoundRect(amber, Offset(mid.x - 9.dp.toPx(), mid.y - 3.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 6.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    }
                    for (pt in pts) drawCircle(amber, 6.dp.toPx(), Offset(g.px(pt.first), g.py(pt.second)))
                }
                preview?.let { wireLine(it, amber, 2.6.dp.toPx()) }

                for (p in partList) {
                    if (p.kind.block) {
                        drawBlock(p, g, ink, p.id == selected, state, pinHigh[p.id], measurer, tagStyle, thin)
                        continue
                    }
                    val a = Offset(g.px(p.x), g.py(p.y))
                    // A ground mark has one pin only
                    val b = if (p.kind == BoardKind.GROUND || p.kind == BoardKind.NETTAG) a else Offset(g.px(p.bx), g.py(p.by))
                    if (p.id == selected) drawLine(amber.copy(alpha = 0.28f), a, b, g.cell * 0.9f, StrokeCap.Round)
                    withTransform({ translate(a.x, a.y); rotate(p.rot * 90f, Offset.Zero) }) {
                        drawSymbol(p.kind, g.cell * 2f, ink, lookOf(p, state.parts[p.id], time), thin)
                    }
                    drawCircle(ink, 2.4.dp.toPx(), a)
                    drawCircle(ink, 2.4.dp.toPx(), b)
                    val text = bdLabel(p, state.parts[p.id])
                    if (text.isNotEmpty()) {
                        val laid = measurer.measure(text, tagStyle)
                        val cx = (a.x + b.x) / 2f
                        val cy = (a.y + b.y) / 2f
                        val at = if (p.rot % 2 == 0) Offset(cx - laid.size.width / 2f, cy + g.cell * 0.45f) else Offset(cx + g.cell * 0.5f, cy - laid.size.height / 2f)
                        drawText(laid, topLeft = at)
                    }
                }
                // The probe: the voltage of its point against the minus of the first battery
                probe?.let { point ->
                    val at = Offset(g.px(point.first), g.py(point.second))
                    drawCircle(amber, 6.dp.toPx(), at, style = Stroke(2.dp.toPx()))
                    drawCircle(amber, 2.dp.toPx(), at)
                    // Against a ground mark, else the minus of the first battery, else the ground pin of the controller board
                    val zeroPin = partList.firstOrNull { it.kind == BoardKind.GROUND }?.pins?.get(0) ?: partList.firstOrNull { it.kind == BoardKind.BATTERY }?.pins?.get(1) ?: partList.firstOrNull { it.kind == BoardKind.CONTROLLER }?.pins?.get(1)
                    val volts = if (zeroPin == null) null else state.voltsAt(point.first, point.second, zeroPin.first, zeroPin.second)
                    val laid = measurer.measure(if (volts == null) "–" else bdFmt(volts) + " V", probeStyle)
                    drawRoundRect(boardFill, Offset(at.x + 8.dp.toPx(), at.y - laid.size.height - 6.dp.toPx()), Size(laid.size.width + 8.dp.toPx(), laid.size.height + 4.dp.toPx()), CornerRadius(4.dp.toPx()))
                    drawText(laid, topLeft = Offset(at.x + 12.dp.toPx(), at.y - laid.size.height - 4.dp.toPx()))
                }
                // v0.1.354: the probes of the meter
                if (meterOn) {
                    meterRed?.let { pt ->
                        val at = Offset(g.px(pt.first), g.py(pt.second))
                        drawCircle(BdRed, 7.dp.toPx(), at)
                        val laid = measurer.measure("+", probeStyle)
                        drawText(laid, topLeft = Offset(at.x - laid.size.width / 2f, at.y - laid.size.height - 8.dp.toPx()))
                    }
                    meterBlack?.let { pt ->
                        val at = Offset(g.px(pt.first), g.py(pt.second))
                        drawCircle(Color(0xFF111111), 7.dp.toPx(), at)
                        drawCircle(Color.White, 2.dp.toPx(), at)
                        val laid = measurer.measure("COM", probeStyle)
                        drawText(laid, topLeft = Offset(at.x - laid.size.width / 2f, at.y - laid.size.height - 8.dp.toPx()))
                    }
                }
            }

            // v0.1.309: the full screen icon at the top right of the board (the cross while the board is in full screen)
            Box(Modifier.align(Alignment.TopEnd).size(40.dp).clickable { fullBoard = !fullBoard; if (fullBoard) boardH = null }, contentAlignment = Alignment.Center) {
                SvgIcon(
                    if (fullBoard) listOf("M6 6l12 12", "M18 6L6 18") else listOf("M15 4h5v5", "M20 4l-6 6", "M9 20H4v-5", "M4 20l6-6"),
                    20.dp, amber, 2.2f,
                )
            }
            }
            // v0.1.309: the thin handle under the board; pulling it down makes the board longer (the page then scrolls),
            // pulling it down to the end opens the full screen, pulling it up gives the old size back
            if (!fullBoard && BOARD_PULL_HANDLE) Box(
                Modifier.fillMaxWidth().height(16.dp).onGloballyPositioned { handleTop = it.positionInRoot().y }.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (boardH == null) boardBase = screenPx * 0.34f
                        var lastY = handleTop + down.position.y
                        while (true) {
                            val event = awaitPointerEvent()
                            val c = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) break
                            val y = handleTop + c.position.y
                            val next = (boardH ?: boardBase) + (y - lastY)
                            lastY = y
                            boardH = if (next <= boardBase) null else next.coerceAtMost(screenPx * 1.6f)
                            c.consume()
                        }
                        if ((boardH ?: 0f) > screenPx * 0.8f) { fullBoard = true; boardH = null }
                    }
                },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.width(44.dp).height(3.5.dp).clip(RoundedCornerShape(2.dp)).background(if (boardH != null) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.6f))) }

            // The picked part, or what to do next
            // v0.1.316.1: no fixed height and no inner scroll; the whole page scrolls, to the very end
            if (!fullBoard) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (meterOn) DmmPanel(
                    partList, pieces, meterRed, meterBlack, state,
                    { ps, ws -> if (reactive) CircuitSolver.solve(ps, ws, pinNow.value, BoardDyn(1e-6, dynV, dynI)) else CircuitSolver.solve(ps, ws, pinNow.value) },
                    { meterRed = null; meterBlack = null },
                )
                if (scopeOn) {
                    val peak = max(1f, max(probeTrace.maxOrNull() ?: 0f, state.logicVolts.toFloat()))
                    BoardScope(partList.firstOrNull { it.kind == BoardKind.CONTROLLER }?.program, programMs, probeTrace.toList(), peak, probe != null)
                }
                val part = partList.firstOrNull { it.id == selected }
                if (part != null) {
                    val s = state.parts[part.id]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(bdName(part.kind), modifier = Modifier.weight(1f), maxLines = 1, style = label(14, GColors.TextPrimary, FontWeight.Bold))
                        if (part.kind == BoardKind.BUZZER || part.kind == BoardKind.SPEAKER) BdSmallButton(if (part.closed) t("Sound OFF", "সাউন্ড বন্ধ") else t("Sound ON", "সাউন্ড চালু"), lit = !part.closed) { change(part.id) { it.copy(closed = !it.closed) } }
                        if (part.kind == BoardKind.SWITCH) BdSmallButton(if (part.closed) t("Open it", "খুলুন") else t("Close it", "বন্ধ করুন")) { change(part.id) { it.copy(closed = !it.closed) } }
                        if (!part.kind.block) BdSmallButton(t("Turn", "ঘোরান")) { turnPart(part) }
                        // Flip: the two pins change places (the way to turn an LED or a battery round)
                        if (part.kind != BoardKind.SWITCH && part.kind != BoardKind.GROUND && part.kind != BoardKind.NETTAG && !part.kind.block) BdSmallButton(t("Flip", "উল্টান")) { flipPart(part) }
                        BdSmallButton(t("Remove", "বাদ দিন")) { parts.removeAll { it.id == part.id }; selected = null; save() }
                    }
                    if (part.kind == BoardKind.CONTROLLER) McuEditor(part.program) { text -> change(part.id) { it.copy(program = text) } }
                    val names = bdFields(part.kind)
                    if (names.first.isNotEmpty()) {
                        var firstText by remember(part.id) { mutableStateOf(bdFmt(part.first, 4)) }
                        var secondText by remember(part.id) { mutableStateOf(bdFmt(part.second, 4)) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BdField(names.first, firstText, { typed ->
                                firstText = typed.take(9)
                                bdNum(firstText)?.let { v -> change(part.id) { it.copy(first = v) } }
                            }, Modifier.weight(1f))
                            if (names.second.isNotEmpty()) BdField(names.second, secondText, { typed ->
                                secondText = typed.take(9)
                                bdNum(secondText)?.let { v -> change(part.id) { it.copy(second = v) } }
                            }, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                        }
                    }
                    // v0.1.306: what a sensor feels is set with a slider; the resistance and the whole circuit follow at once
                    if (part.kind == BoardKind.POT || part.kind == BoardKind.POT3 || part.kind == BoardKind.LDR || part.kind == BoardKind.THERMISTOR) {
                        val caption = when (part.kind) { BoardKind.POT, BoardKind.POT3 -> t("POSITION", "অবস্থান"); BoardKind.LDR -> t("LIGHT", "আলো"); else -> t("TEMPERATURE", "তাপমাত্রা") }
                        val unit = if (part.kind == BoardKind.THERMISTOR) " °C" else " %"
                        val low = if (part.kind == BoardKind.THERMISTOR) -20.0 else 0.0
                        val high = if (part.kind == BoardKind.THERMISTOR) 120.0 else 100.0
                        BdSlider(caption, bdFmt(part.second, 0) + unit + "  ·  " + bdOhm(CircuitSolver.loadOhm(part)), part.second, low, high) { v -> tweak(part.id) { it.copy(second = v) } }
                    }
                    if (s != null) BasicText(
                        modifier = Modifier.clickable { why = !why },
                        text = t("Across it", "এর দুই প্রান্তে") + ": " + bdFmt(abs(s.volts)) + " V   ·   " + t("Through it", "এর ভেতর দিয়ে") + ": " + bdAmp(s.amps) + "   ·   " + bdWatt(s.watts) + "   ·   " + (if (why) t("hide why", "কেন লুকান") else t("why?", "কেন?")),
                        style = label(12, GColors.AmberText, FontWeight.SemiBold),
                    )
                    if (s != null && why) bdWhy(part, s).forEach { line -> BasicText(line, style = label(11, GColors.TextPrimary)) }
                } else {
                    BasicText(
                        when (tool) {
                            1 -> t("Wire: drag from one point to another.", "ওয়্যার: এক বিন্দু থেকে আরেক বিন্দুতে টানুন।")
                            2 -> t("Cut: tap a wire or a part to take it away.", "কাটুন: ওয়্যার বা পার্টে ট্যাপ করলে সেটা সরে যাবে।")
                            3 -> t("Pan: drag to move the enlarged board.", "বোর্ড সরান: বড় করা বোর্ড টেনে সরান।")
                            4 -> t("Probe: tap a point to read its voltage against the minus of the battery; tap it again to take the probe away.", "প্রোব: কোনো বিন্দুতে ট্যাপ করলে ব্যাটারির মাইনাসের তুলনায় তার ভোল্টেজ দেখায়; আবার ট্যাপ করলে প্রোব সরে যায়।")
                            else -> t("Tap a part to pick it and type its values; drag it to move it.", "পার্টে ট্যাপ করে বাছুন ও মান লিখুন; টেনে সরান।")
                        },
                        style = label(12, GColors.TextSecondary),
                    )
                }
                tips.take(4).forEach { tip -> BasicText(tip.first, style = label(11, if (tip.second) BdRed else GColors.TextSecondary, if (tip.second) FontWeight.SemiBold else FontWeight.Normal)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (fullBoard || !examplesFitInGrid(group)) BdSmallButton(t("Examples", "উদাহরণ"), lit = examplesOpen) { examplesOpen = !examplesOpen }
                    BdSmallButton(t("Clear", "মুছুন")) { parts.clear(); wires.clear(); selected = null; save() }
                    BdSmallButton(t("Truth table", "ট্রুথ টেবিল"), lit = truthOpen) { truthOpen = !truthOpen }
                    BdSmallButton("PCB") { pcbOpen = true }
                    BdSmallButton(t("Tools", "টুল"), lit = true) { toolsOpen = true }
                }
                if (partList.any { it.kind == BoardKind.DFF || it.kind == BoardKind.IC555 || it.kind == BoardKind.COUNTER }) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BdSmallButton(t("Reset flip-flops, 555, counters (0)", "ফ্লিপ-ফ্লপ, 555, কাউন্টার রিসেট (0)")) { ffQ.clear(); ffPrev.clear(); icMem.clear(); icPrev.clear() }
                }
                if (truthOpen) {
                    val rowsNow = 1 shl truthN
                    val outs = BooleanArray(rowsNow) { truthOut[it] }
                    val made = TruthCircuit.build(truthN, outs, BD_OX, BD_OY)
                    TruthPanel(
                        n = truthN, outs = outs, expression = TruthCircuit.expression(truthN, outs), canMake = made != null,
                        gates = made?.gates ?: 0,
                        onN = { truthN = it },
                        onToggle = { row -> truthOut[row] = !truthOut[row] },
                        onMake = {
                            made?.let { m ->
                                parts.clear(); wires.clear(); parts.addAll(m.parts)
                                pan = Offset(BoardGeo(boardSize.width.toFloat().coerceAtLeast(1f), boardSize.height.toFloat().coerceAtLeast(1f), zoom, Offset.Zero).cell * BD_OX, BoardGeo(boardSize.width.toFloat().coerceAtLeast(1f), boardSize.height.toFloat().coerceAtLeast(1f), zoom, Offset.Zero).cell * BD_OY)
                                selected = null; probe = null; truthOpen = false; save()
                            }
                        },
                    )
                }
                // v0.1.293: a tap on an example puts it on the board (Undo brings the old board back)
                if (examplesOpen) {
                    val list = BoardStore.examples()
                    val pickExample: (Int) -> Unit = { k ->
                        val example = list[k]
                        val board = BoardStore.shifted(example.second to example.third)
                        parts.clear(); wires.clear(); parts.addAll(board.first); wires.addAll(board.second)
                        // Back to the middle of the board, where the example stands
                        pan = Offset(BoardGeo(boardSize.width.toFloat().coerceAtLeast(1f), boardSize.height.toFloat().coerceAtLeast(1f), zoom, Offset.Zero).cell * BD_OX, BoardGeo(boardSize.width.toFloat().coerceAtLeast(1f), boardSize.height.toFloat().coerceAtLeast(1f), zoom, Offset.Zero).cell * BD_OY)
                        selected = null; probe = null; examplesOpen = false; save()
                    }
                    // v0.1.323: the examples in four groups, one row each
                    val groups = listOf(
                        t("BASICS", "মৌলিক") to listOf(0, 1, 2), t("SENSORS", "সেন্সর") to listOf(4, 5),
                        t("LOGIC", "লজিক") to listOf(3, 7, 8), t("TIMING AND CONTROL", "সময় ও কন্ট্রোল") to listOf(6, 9),
                    )
                    val used = groups.flatMap { it.second }.toSet()
                    val rest = list.indices.filter { it !in used }
                    (groups + (if (rest.isEmpty()) emptyList() else listOf(t("MORE", "আরও") to rest))).forEach { group ->
                        val ids = group.second.filter { it in list.indices }
                        if (ids.isNotEmpty()) {
                            BasicText(group.first, modifier = Modifier.padding(start = 4.dp, top = 6.dp), style = label(11, GColors.Amber, FontWeight.ExtraBold))
                            ids.forEach { k ->
                                Box(
                                    Modifier.fillMaxWidth().height(50.dp).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(16.dp)) else Modifier.clip(RoundedCornerShape(16.dp)).background(GColors.SurfaceHigh)).clickable { pickExample(k) }.padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) { BasicText(list[k].first, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(14, GColors.TextPrimary, FontWeight.Bold)) }
                            }
                        }
                    }
                }
            }
            }
            if (WhiteLook.on && !fullBoard) ProFold(t("Board", "বোর্ড"), t("parts, wires and the live circuit", "পার্ট, তার ও লাইভ সার্কিট"), startOpen = true, num = sectionDigits(1)) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { boardBody() }
            } else boardBody()
            // v0.1.342: sections of the Ohm page: the picked resistor, and wire, cost, protection and UPS for the power of the board
            if (!fullBoard) BoardProCards(partList, wireList, state, selected, proEdit)
            }
            // Room under the last line, so the end of the page can be pulled fully into view
            if (!fullBoard) Spacer(Modifier.height(96.dp))
            }
        }

        if (pcbOpen) PcbPanel(parts = partList, pieces = pieces, onClose = { pcbOpen = false })
        if (toolsOpen) BoardToolsPanel(onClose = { toolsOpen = false }, onTool = onTool, onAll = onAll)

        // The part that is being carried from the row to the board
        carryKind?.let { kind ->
            Canvas(
                Modifier.offset { IntOffset((carryAt.x - pageOrigin.x - 30.dp.toPx()).roundToInt(), (carryAt.y - pageOrigin.y - 38.dp.toPx()).roundToInt()) }.size(60.dp, 28.dp),
            ) {
                withTransform({ translate(0f, size.height / 2f) }) { drawSymbol(kind, size.width, amber, PartLook(), 1.8.dp.toPx()) }
            }
        }
    }
}

/** v0.1.325: true when the last line of the parts grid has room for the Examples tile and the Logic tile together. */
private fun examplesFitInGrid(group: Int): Boolean {
    val last = paletteKinds(group).size % 5
    return last in 1..3
}

/** v0.1.326: the thin handle under the board that makes the board longer is switched off (the owner does not need it now); set to true to bring it back. */
private const val BOARD_PULL_HANDLE = false


/** v0.1.353: the letter before the number of a part in a circuit diagram (R1, C1, D1 ...). */
private fun bdPrefix(kind: BoardKind): String = when (kind) {
    BoardKind.RESISTOR, BoardKind.POT, BoardKind.POT3, BoardKind.LDR, BoardKind.THERMISTOR -> "R"
    BoardKind.CAPACITOR -> "C"
    BoardKind.INDUCTOR -> "L"
    BoardKind.LED, BoardKind.DIODE, BoardKind.ZENER -> "D"
    BoardKind.BATTERY -> "BT"
    BoardKind.AC -> "AC"
    BoardKind.SWITCH, BoardKind.BUTTON -> "S"
    BoardKind.NPN, BoardKind.PNP, BoardKind.NMOS -> "Q"
    BoardKind.FUSE -> "F"
    BoardKind.TRANSFORMER -> "T"
    BoardKind.BRIDGE -> "BR"
    BoardKind.LAMP -> "LP"
    BoardKind.MOTOR -> "M"
    BoardKind.BUZZER, BoardKind.SPEAKER -> "BZ"
    BoardKind.RELAY -> "K"
    BoardKind.VOLTMETER, BoardKind.AMMETER -> "P"
    BoardKind.GROUND, BoardKind.NETTAG, BoardKind.CLOCK -> ""
    else -> "U"
}

/**
 * v0.1.353: the circuit diagram of the board: the same parts and wires as the board, cut to the space they use, fitted to
 * the card, with a number on every part (R1, C1 ...) and its value. It only shows; nothing here can be moved.
 */
@Composable
internal fun BoardDiagramCard(parts: List<BoardPart>, wires: List<BoardWire>, state: BoardState) {
    if (parts.isEmpty()) {
        BasicText(t("Put parts on the board and the circuit diagram appears here.", "বোর্ডে পার্ট বসান, সার্কিট ডায়াগ্রাম এখানে দেখা যাবে।"), style = label(12, GColors.TextSecondary))
        return
    }
    val ink = GColors.TextPrimary
    val dim = GColors.TextSecondary
    val measurer = rememberTextMeasurer()
    val tagStyle = TextStyle(color = dim, fontSize = 10.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold)
    val pieces = remember(parts, wires) { splitWires(parts, wires) }
    val joints = remember(parts, pieces) {
        val meet = HashMap<Pair<Int, Int>, Int>()
        for (w in pieces) { meet[w.ax to w.ay] = (meet[w.ax to w.ay] ?: 0) + 1; meet[w.bx to w.by] = (meet[w.bx to w.by] ?: 0) + 1 }
        for (p in parts) for (pin in p.pins) meet[pin] = (meet[pin] ?: 0) + 1
        meet.filter { it.value >= 3 }.keys.toList()
    }
    // The numbers of the parts, counted per letter in the order of the ids
    val names = remember(parts) {
        val count = HashMap<String, Int>()
        parts.sortedBy { it.id }.associate { p ->
            val pre = bdPrefix(p.kind)
            if (pre.isEmpty()) p.id to "" else { val n = (count[pre] ?: 0) + 1; count[pre] = n; p.id to pre + n }
        }
    }
    val xs = ArrayList<Int>(); val ys = ArrayList<Int>()
    for (p in parts) for (pin in p.pins) { xs.add(pin.first); ys.add(pin.second) }
    for (w in wires) { xs.add(w.ax); xs.add(w.bx); ys.add(w.ay); ys.add(w.by) }
    val minX = xs.min(); val maxX = xs.max(); val minY = ys.min(); val maxY = ys.max()
    val cols = (maxX - minX).coerceAtLeast(1)
    val rows = (maxY - minY).coerceAtLeast(1)
    val ratio = ((cols + 3f) / (rows + 3f)).coerceIn(0.9f, 2.6f)
    val thin = 1.6.dp.value
    Canvas(Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh)) {
        val cell = min(size.width / (cols + 3f), size.height / (rows + 3f)).coerceAtMost(46.dp.toPx())
        val ox = (size.width - cols * cell) / 2f - minX * cell
        val oy = (size.height - rows * cell) / 2f - minY * cell
        val g = BoardGeo(size.width, size.height, 1f, Offset.Zero, cell, ox, oy)
        val line = thin.dp.toPx()
        for (w in pieces) {
            val pts = wirePts(w)
            for (k in 0 until pts.size - 1) drawLine(ink, Offset(g.px(pts[k].first), g.py(pts[k].second)), Offset(g.px(pts[k + 1].first), g.py(pts[k + 1].second)), line, StrokeCap.Round)
        }
        for (joint in joints) drawCircle(ink, 3.6.dp.toPx(), Offset(g.px(joint.first), g.py(joint.second)))
        for (p in parts) {
            val name = names[p.id] ?: ""
            if (p.kind.block) {
                drawBlock(p, g, ink, false, state, null, measurer, tagStyle, line)
                if (name.isNotEmpty()) {
                    val laid = measurer.measure(name, tagStyle)
                    drawText(laid, topLeft = Offset(g.px(p.x) + cell * 0.6f, g.py(p.y) - cell * 0.45f - laid.size.height))
                }
                continue
            }
            val a = Offset(g.px(p.x), g.py(p.y))
            val b = if (p.kind == BoardKind.GROUND || p.kind == BoardKind.NETTAG) a else Offset(g.px(p.bx), g.py(p.by))
            withTransform({ translate(a.x, a.y); rotate(p.rot * 90f, Offset.Zero) }) {
                drawSymbol(p.kind, cell * 2f, ink, lookOf(p, state.parts[p.id], 0f), line)
            }
            drawCircle(ink, 2.4.dp.toPx(), a)
            drawCircle(ink, 2.4.dp.toPx(), b)
            val text = (name + " " + bdLabel(p, state.parts[p.id])).trim()
            if (text.isNotEmpty()) {
                val laid = measurer.measure(text, tagStyle)
                val cx = (a.x + b.x) / 2f
                val cy = (a.y + b.y) / 2f
                val at = if (p.rot % 2 == 0) Offset(cx - laid.size.width / 2f, cy + cell * 0.45f) else Offset(cx + cell * 0.5f, cy - laid.size.height / 2f)
                drawText(laid, topLeft = at)
            }
        }
    }
}
