package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

// v0.1.299: the CNC page, first version (design round 1): a job of machine, material and bit set by drag and drop,
// feeds and speeds with Auto, warnings with ways out to tap, a live picture of the cut, and a laser table.
// ALL NUMBERS IN THE LISTS BELOW ARE DEMO VALUES (rules of thumb), put in so the page can be tried; the owner will
// replace them by the data of machine and tool makers.

/** A material; the chip load range is for a 6 mm bit and is scaled with the diameter. [depth] = depth per pass as a share of the diameter. */
private class CncMaterial(val en: String, val bn: String, val chipLow: Double, val chipHigh: Double, val depth: Double)
private class CncBit(val name: String, val dia: Double, val flutes: Int)
private class CncMachine(val name: String, val maxRpm: Double, val maxFeed: Double)
/** Demo values for a CO2 laser of about 80 W: power in %, speed in mm/s. */
private class CncLaser(val en: String, val bn: String, val power: Int, val speed: Int, val passes: Int, val kerf: Double)

private val CNC_MATERIALS = listOf(
    CncMaterial("MDF", "MDF", 0.10, 0.15, 1.0), CncMaterial("Softwood", "নরম কাঠ", 0.10, 0.18, 1.0),
    CncMaterial("Hardwood", "শক্ত কাঠ", 0.08, 0.13, 0.75), CncMaterial("Plywood", "প্লাইউড", 0.10, 0.15, 1.0),
    CncMaterial("Acrylic", "অ্যাক্রিলিক", 0.08, 0.13, 0.5), CncMaterial("PVC foam", "PVC ফোম", 0.12, 0.20, 1.0),
    CncMaterial("ACP", "ACP", 0.04, 0.08, 0.5), CncMaterial("Aluminium", "অ্যালুমিনিয়াম", 0.02, 0.05, 0.25),
)
private val CNC_BITS = listOf(
    CncBit("3 mm · 1 flute", 3.0, 1), CncBit("3.175 mm · 2 flute", 3.175, 2), CncBit("6 mm · 1 flute", 6.0, 1),
    CncBit("6 mm · 2 flute", 6.0, 2), CncBit("8 mm · 2 flute", 8.0, 2), CncBit("12 mm · 2 flute", 12.0, 2),
)
private val CNC_MACHINES = listOf(CncMachine("Router 1325", 24000.0, 15000.0), CncMachine("Router 6090", 24000.0, 6000.0), CncMachine("Desktop 3018", 10000.0, 1500.0))
private val CNC_LASER = listOf(
    CncLaser("Acrylic 3 mm", "অ্যাক্রিলিক 3 mm", 65, 18, 1, 0.2), CncLaser("Plywood 3 mm", "প্লাইউড 3 mm", 70, 15, 1, 0.2),
    CncLaser("MDF 3 mm", "MDF 3 mm", 75, 12, 1, 0.25), CncLaser("Leather 2 mm", "চামড়া 2 mm", 30, 25, 1, 0.15),
    CncLaser("Card 300 g", "কার্ড 300 g", 15, 60, 1, 0.1), CncLaser("Engrave wood", "কাঠে খোদাই", 20, 300, 1, 0.0),
)

/**
 * v0.1.304: a small tool of the "Everything CNC" tiles. [inputs] are (English, Bengali, start value); [calc] gets the typed
 * numbers (null where the text is not a number) and returns (English, Bengali, shown value) lines, or an empty list.
 */
private class CncTool(val en: String, val bn: String, val hintEn: String, val hintBn: String, val inputs: List<Triple<String, String, String>>, val calc: (List<Double?>) -> List<Triple<String, String, String>>)

private fun cncOut(en: String, bn: String, v: Double, digits: Int = 2) = Triple(en, bn, cncFmt(v, digits))

private val CNC_TOOLS = listOf(
    CncTool("Feed and speed", "ফিড ও স্পিড", "feed = rpm x flutes x chip load", "ফিড = rpm x ফ্লুট x চিপ লোড",
        listOf(Triple("RPM", "rpm", "18000"), Triple("FLUTES", "ফ্লুট", "2"), Triple("CHIP LOAD mm", "চিপ লোড mm", "0.1")),
    ) { v ->
        val r = v[0]; val f = v[1]; val c = v[2]
        if (r == null || f == null || c == null) emptyList()
        else listOf(cncOut("FEED mm/min", "ফিড mm/min", r * f * c, 0), cncOut("FEED in/min", "ফিড in/min", r * f * c / 25.4, 1))
    },
    CncTool("Sheet use", "শিটের ব্যবহার", "parts on a sheet, in rows", "শিটে কয়টা পার্ট বসে",
        listOf(Triple("SHEET W mm", "শিট প্রস্থ mm", "2440"), Triple("SHEET H mm", "শিট উচ্চতা mm", "1220"), Triple("GAP mm", "ফাঁক mm", "10"),
            Triple("PART W mm", "পার্ট প্রস্থ mm", "400"), Triple("PART H mm", "পার্ট উচ্চতা mm", "300")),
    ) { v ->
        val sw = v[0]; val sh = v[1]; val g = v[2] ?: 0.0; val pw = v[3]; val ph = v[4]
        if (sw == null || sh == null || pw == null || ph == null) emptyList()
        else {
            fun fit(w: Double, h: Double): Int = (Math.floor((sw + g) / (w + g)) * Math.floor((sh + g) / (h + g))).toInt()
            val a = fit(pw, ph); val b = fit(ph, pw)
            val n = maxOf(a, b)
            listOf(cncOut("PARTS", "পার্ট", n.toDouble(), 0), cncOut("USE %", "ব্যবহার %", n * pw * ph / (sw * sh) * 100.0, 1), Triple("TURNED", "ঘোরানো", if (b > a) "yes" else "no"))
        }
    },
    CncTool("Cut time", "কাটের সময়", "length x passes ÷ feed", "দৈর্ঘ্য x পাস ÷ ফিড",
        listOf(Triple("LENGTH m", "দৈর্ঘ্য m", "7.32"), Triple("PASSES", "পাস", "2"), Triple("FEED mm/min", "ফিড mm/min", "2000")),
    ) { v ->
        val l = v[0]; val p = v[1]; val f = v[2]
        if (l == null || p == null || f == null) emptyList()
        else listOf(cncOut("MINUTES", "মিনিট", l * 1000.0 * p / f, 1), cncOut("HOURS", "ঘণ্টা", l * 1000.0 * p / f / 60.0, 2))
    },
    CncTool("Bit cost", "বিটের খরচ", "price per metre of cut", "প্রতি মিটার কাটের খরচ",
        listOf(Triple("BIT PRICE", "বিটের দাম", "1500"), Triple("LIFE m", "আয়ু m", "300"), Triple("JOB LENGTH m", "কাজের দৈর্ঘ্য m", "7.32")),
    ) { v ->
        val p = v[0]; val life = v[1]; val j = v[2]
        if (p == null || life == null || j == null) emptyList()
        else listOf(cncOut("PER METRE", "প্রতি মিটার", p / life, 2), cncOut("THIS JOB", "এই কাজে", p / life * j, 2))
    },
    CncTool("Unit convert", "ইউনিট বদল", "mm, inch and speed", "মিমি, ইঞ্চি ও গতি",
        listOf(Triple("MM", "mm", "25.4"), Triple("MM/MIN", "mm/min", "2000"), Triple("INCH", "ইঞ্চি", "1")),
    ) { v ->
        val mm = v[0]; val f = v[1]; val inch = v[2]
        if (mm == null || f == null || inch == null) emptyList()
        else listOf(cncOut("INCH", "ইঞ্চি", mm / 25.4, 4), cncOut("IN/MIN", "in/min", f / 25.4, 2), cncOut("MM", "mm", inch * 25.4, 3))
    },
    CncTool("Taper and angle", "ঢাল ও কোণ", "V-bit: width at the top from depth", "V-বিট: গভীরতা থেকে উপরের প্রস্থ",
        listOf(Triple("V ANGLE °", "V কোণ °", "90"), Triple("DEPTH mm", "গভীরতা mm", "2"), Triple("WIDTH mm", "প্রস্থ mm", "3")),
    ) { v ->
        val a = v[0]; val d = v[1]; val w = v[2]
        if (a == null || a <= 0.0 || a >= 180.0) emptyList()
        else {
            val k = Math.tan(Math.toRadians(a / 2.0))
            val out = ArrayList<Triple<String, String, String>>()
            if (d != null) out.add(cncOut("TOP WIDTH mm", "উপরের প্রস্থ mm", 2.0 * d * k, 3))
            if (w != null) out.add(cncOut("DEPTH mm", "গভীরতা mm", w / (2.0 * k), 3))
            out
        }
    },
    CncTool("Hole pitch", "গর্তের দূরত্ব", "holes on a circle", "বৃত্তে সমান দূরত্বে গর্ত",
        listOf(Triple("CIRCLE DIA mm", "বৃত্তের ব্যাস mm", "100"), Triple("HOLES", "গর্ত", "6")),
    ) { v ->
        val d = v[0]; val n = v[1]
        if (d == null || n == null || n < 2.0) emptyList()
        else listOf(cncOut("STEP °", "ধাপ °", 360.0 / n, 2), cncOut("CHORD mm", "জ্যা mm", d * Math.sin(Math.PI / n), 3), cncOut("ARC mm", "চাপ mm", Math.PI * d / n, 3))
    },
    CncTool("Arc and radius", "চাপ ও ব্যাসার্ধ", "radius of a circle through three points", "তিন বিন্দুর মধ্য দিয়ে বৃত্তের ব্যাসার্ধ",
        listOf(Triple("X1", "X1", "0"), Triple("Y1", "Y1", "0"), Triple("X2", "X2", "50"), Triple("Y2", "Y2", "20"), Triple("X3", "X3", "100"), Triple("Y3", "Y3", "0")),
    ) { v ->
        if (v.any { it == null }) emptyList()
        else {
            val x1 = v[0]!!; val y1 = v[1]!!; val x2 = v[2]!!; val y2 = v[3]!!; val x3 = v[4]!!; val y3 = v[5]!!
            val d = 2.0 * (x1 * (y2 - y3) + x2 * (y3 - y1) + x3 * (y1 - y2))
            if (Math.abs(d) < 1e-9) listOf(Triple("RADIUS", "ব্যাসার্ধ", "straight line"))
            else {
                val ux = ((x1 * x1 + y1 * y1) * (y2 - y3) + (x2 * x2 + y2 * y2) * (y3 - y1) + (x3 * x3 + y3 * y3) * (y1 - y2)) / d
                val uy = ((x1 * x1 + y1 * y1) * (x3 - x2) + (x2 * x2 + y2 * y2) * (x1 - x3) + (x3 * x3 + y3 * y3) * (x2 - x1)) / d
                listOf(cncOut("RADIUS mm", "ব্যাসার্ধ mm", Math.hypot(x1 - ux, y1 - uy), 3), cncOut("CENTRE X", "কেন্দ্র X", ux, 3), cncOut("CENTRE Y", "কেন্দ্র Y", uy, 3))
            }
        }
    },
)

/** v0.1.316: small settings kept on the phone: Router or Laser, the animation switch, the open laser row and the typed laser values of every row. */
private object CncKeep {
    private fun prefs(c: Context) = c.getSharedPreferences("onemate_cnc", Context.MODE_PRIVATE)
    fun laser(c: Context) = try { prefs(c).getBoolean("laserOn", false) } catch (e: Exception) { false }
    fun animate(c: Context) = try { prefs(c).getBoolean("anim", true) } catch (e: Exception) { true }
    fun laserAt(c: Context) = try { prefs(c).getInt("laserAt", 0).coerceIn(0, CNC_LASER.size - 1) } catch (e: Exception) { 0 }
    fun values(c: Context, row: Int): List<String>? = try { prefs(c).getString("lv$row", null)?.split('|')?.takeIf { it.size == 4 } } catch (e: Exception) { null }
    fun putFlag(c: Context, key: String, v: Boolean) { try { prefs(c).edit().putBoolean(key, v).apply() } catch (e: Exception) { } }
    fun putAt(c: Context, row: Int) { try { prefs(c).edit().putInt("laserAt", row).apply() } catch (e: Exception) { } }
    fun putValues(c: Context, row: Int, v: List<String>) { try { prefs(c).edit().putString("lv$row", v.joinToString("|") { it.replace('|', ' ') }).apply() } catch (e: Exception) { } }
    fun clearValues(c: Context, row: Int) { try { prefs(c).edit().remove("lv$row").apply() } catch (e: Exception) { } }
    // v0.1.320: the machine type (0 Router, 1 Laser, 2 and up the owner's own types), the folded rows and the own types
    fun typeAt(c: Context) = try { prefs(c).getInt("typeAt", if (prefs(c).getBoolean("laserOn", false)) 1 else 0) } catch (e: Exception) { 0 }
    fun putTypeAt(c: Context, at: Int) { try { prefs(c).edit().putInt("typeAt", at).apply() } catch (e: Exception) { } }
    fun flag(c: Context, key: String, def: Boolean) = try { prefs(c).getBoolean(key, def) } catch (e: Exception) { def }
    fun types(c: Context): List<String> = try { (prefs(c).getString("types", "") ?: "").split('\n').filter { it.isNotBlank() } } catch (e: Exception) { emptyList() }
    fun putTypes(c: Context, v: List<String>) { try { prefs(c).edit().putString("types", v.joinToString("\n")).apply() } catch (e: Exception) { } }
    fun ownRows(c: Context, name: String): List<String> = try {
        prefs(c).getString("ct_$name", null)?.split('|')?.takeIf { it.size == 8 } ?: List(8) { i -> if (i % 2 == 0) "Value ${i / 2 + 1}" else "" }
    } catch (e: Exception) { List(8) { i -> if (i % 2 == 0) "Value ${i / 2 + 1}" else "" } }
    fun putOwnRows(c: Context, name: String, v: List<String>) { try { prefs(c).edit().putString("ct_$name", v.joinToString("|") { it.replace('|', ' ') }).apply() } catch (e: Exception) { } }
    fun removeOwn(c: Context, name: String) { try { prefs(c).edit().remove("ct_$name").apply() } catch (e: Exception) { } }
}

/** v0.1.302.1: the owner's own machines, materials and bits, kept on the phone (the ready-made ones are not stored). */
private object CncStore {
    private fun prefs(c: Context) = c.getSharedPreferences("onemate_cnc", Context.MODE_PRIVATE)
    private fun rows(c: Context, key: String): List<List<String>> =
        try { (prefs(c).getString(key, "") ?: "").split('\n').filter { it.isNotBlank() }.map { it.split('\t') } } catch (e: Exception) { emptyList() }
    private fun clean(text: String) = text.replace('\t', ' ').replace('\n', ' ')
    fun machines(c: Context): List<CncMachine> = rows(c, "m").mapNotNull { f ->
        val a = f.getOrNull(1)?.toDoubleOrNull(); val b = f.getOrNull(2)?.toDoubleOrNull()
        if (a != null && b != null && a > 0.0 && b > 0.0) CncMachine(f[0], a, b) else null
    }
    fun materials(c: Context): List<CncMaterial> = rows(c, "t").mapNotNull { f ->
        val a = f.getOrNull(1)?.toDoubleOrNull(); val b = f.getOrNull(2)?.toDoubleOrNull(); val d = f.getOrNull(3)?.toDoubleOrNull()
        if (a != null && b != null && d != null && a > 0.0 && b > 0.0 && d > 0.0) CncMaterial(f[0], f[0], a, b, d) else null
    }
    fun bits(c: Context): List<CncBit> = rows(c, "b").mapNotNull { f ->
        val a = f.getOrNull(1)?.toDoubleOrNull(); val n = f.getOrNull(2)?.toIntOrNull()
        if (a != null && n != null && a > 0.0 && n > 0) CncBit(f[0], a, n) else null
    }
    /** v0.1.322: the owner's own rows as plain text lines (M = machine, T = material, B = bit), for sending to a friend. */
    fun exportText(c: Context): String {
        val sb = StringBuilder("ONEMATE-CNC-LISTS-1\n")
        rows(c, "m").forEach { sb.append("M|").append(it.joinToString("|")).append('\n') }
        rows(c, "t").forEach { sb.append("T|").append(it.joinToString("|")).append('\n') }
        rows(c, "b").forEach { sb.append("B|").append(it.joinToString("|")).append('\n') }
        return sb.toString()
    }

    /** v0.1.322: adds the valid rows of a pasted text to the owner's own rows; returns how many rows were added. */
    fun importText(c: Context, text: String): Int {
        val need = mapOf("M" to 3, "T" to 4, "B" to 3)
        val found = mapOf("M" to ArrayList<String>(), "T" to ArrayList<String>(), "B" to ArrayList<String>())
        text.lines().forEach { raw ->
            val f = raw.trim().split('|')
            val kind = f[0]
            val n = need[kind]
            if (n != null && f.size == n + 1 && f[1].isNotBlank() && f.drop(2).all { it.trim().toDoubleOrNull() != null }) {
                found[kind]!!.add(clean(f[1]) + "\t" + f.drop(2).joinToString("\t") { it.trim() })
            }
        }
        var count = 0
        try {
            val edit = prefs(c).edit()
            for ((kind, key) in listOf("M" to "m", "T" to "t", "B" to "b")) {
                val fresh = found[kind]!!
                if (fresh.isEmpty()) continue
                val old = (prefs(c).getString(key, "") ?: "").trimEnd('\n')
                // v0.1.324: a row that is already there is skipped, so the same list can be read again
                val have = old.split('\n').toSet()
                val add = fresh.filter { it !in have }.distinct()
                if (add.isEmpty()) continue
                edit.putString(key, (if (old.isEmpty()) "" else old + "\n") + add.joinToString("\n"))
                count += add.size
            }
            edit.apply()
        } catch (e: Exception) { /* nothing is added when the phone refuses the save */ }
        return count
    }

    fun save(c: Context, machines: List<CncMachine>, materials: List<CncMaterial>, bits: List<CncBit>) {
        try {
            prefs(c).edit()
                .putString("m", machines.drop(CNC_MACHINES.size).joinToString("\n") { clean(it.name) + "\t" + it.maxRpm + "\t" + it.maxFeed })
                .putString("t", materials.drop(CNC_MATERIALS.size).joinToString("\n") { clean(it.en) + "\t" + it.chipLow + "\t" + it.chipHigh + "\t" + it.depth })
                .putString("b", bits.drop(CNC_BITS.size).joinToString("\n") { clean(it.name) + "\t" + it.dia + "\t" + it.flutes })
                .apply()
        } catch (e: Exception) { /* a failed save only means the entries are lost when the page closes */ }
    }
}

private val CncGreen = Color(0xFF2FBF71)
private val CncRed = Color(0xFFF0553F)
private val CncBlue = Color(0xFF8FB4F0)

internal fun cncFmt(d: Double, digits: Int = 2): String {
    val s = String.format(Locale.US, "%." + digits + "f", d)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

internal fun cncNum(text: String): Double? {
    val d = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    return if (d.isNaN() || d.isInfinite() || d <= 0.0) null else d
}

/** A number typed in a small tool: any finite number, zero included. */
internal fun cncAny(text: String): Double? {
    val d = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    return if (d.isNaN() || d.isInfinite()) null else d
}

/** The five cutting values of a job. */
private class CncValues(val rpm: Double, val feed: Double, val plunge: Double, val depth: Double, val step: Double)

/** What Auto sets: the middle of the chip load range at 18 000 rpm, inside the limits of the machine. */
private fun cncAuto(machine: CncMachine, material: CncMaterial, bit: CncBit): CncValues {
    val chip = (material.chipLow + material.chipHigh) / 2.0 * bit.dia / 6.0
    var rpm = minOf(18000.0, machine.maxRpm)
    var feed = rpm * bit.flutes * chip
    if (feed > machine.maxFeed) {
        // The machine cannot move that fast: the spindle is slowed so the chip load stays right
        feed = machine.maxFeed
        rpm = (feed / (bit.flutes * chip)).coerceIn(6000.0, machine.maxRpm)
    }
    return CncValues(Math.round(rpm / 100.0) * 100.0, Math.round(feed / 10.0) * 10.0, Math.round(feed / 3.0 / 10.0) * 10.0, bit.dia * material.depth, 40.0)
}

@Composable
internal fun CncCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    // v0.1.418 (sample C1): in the light look a white card with a soft shadow, as the sections of the Electrical page
    modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 14.dp, vertical = 16.dp)
        else Modifier.clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(14.dp)),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
)

@Composable
internal fun CncPill(text: String, modifier: Modifier = Modifier, lit: Boolean = false, tone: Color = GColors.Amber, onClick: () -> Unit) = Box(
    // v0.1.418: light look: white with a light shadow, the chosen one soft blue (a red or green tone keeps its colour)
    modifier.height(34.dp).then(if (WhiteLook.on && !lit) Modifier.whiteLift(RoundedCornerShape(17.dp)) else Modifier).clip(RoundedCornerShape(17.dp))
        .background(if (WhiteLook.on) (if (!lit) Color(0xFFFFFFFE) else if (tone == GColors.Amber) WhiteLook.EqSoft else tone) else if (lit) tone else GColors.SurfaceHigh)
        .clickable(onClick = onClick).padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, if (WhiteLook.on && lit && tone == GColors.Amber) WhiteLook.BlueDeep else if (WhiteLook.on && lit) Color.White else if (lit) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }

/** A box with a name over a value that can be typed. */
@Composable
internal fun RowScope.CncValue(name: String, value: String, color: Color, onChange: (String) -> Unit) = Column(
    Modifier.weight(1f).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh)).padding(horizontal = 10.dp, vertical = 7.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    // v0.1.333: the digits come from the tools' keypad
    val pad = rememberNumberPad()
    NumberPadHost(pad, true, value, { onChange(it.take(8)) }, allowDot = true)
    val sample = rememberSample(value)
    BasicTextField(
        value = value, onValueChange = { onChange(it.take(8)) }, singleLine = true, readOnly = true,
        textStyle = TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.numberPadFocus(pad, true).fillMaxWidth().height(24.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                // v0.1.454: an emptied box keeps its first number there, faint
                if (value.isEmpty()) BasicText(sample, modifier = Modifier.faint(true), maxLines = 1, style = label(15, color, FontWeight.Bold))
                inner()
            }
        },
    )
}

/** v0.1.301.1: a wide box with a name over a text that can be typed (the name of a machine, a material or a bit). */
@Composable
internal fun CncNameBox(name: String, value: String, onChange: (String) -> Unit) = Column(
    Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh)).padding(horizontal = 10.dp, vertical = 7.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    BasicText(name, maxLines = 1, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    BasicTextField(
        value = value, onValueChange = { onChange(it.take(28)) }, singleLine = true,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber), modifier = Modifier.fillMaxWidth().height(24.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(t("Type here", "এখানে লিখুন"), modifier = Modifier.faint(true), maxLines = 1, style = label(15, GColors.TextPrimary, FontWeight.Bold))
                inner()
            }
        },
    )
}

/** A box with a name over a value that follows from the others. */
@Composable
internal fun RowScope.CncShown(name: String, value: String, color: Color) = Column(
    Modifier.weight(1f).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh)).padding(horizontal = 10.dp, vertical = 7.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    Box(Modifier.height(24.dp), contentAlignment = Alignment.CenterStart) { BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(15, color, FontWeight.Bold)) }
}

/** A chip of the shelf: a tap sets it in the job, and so does a drag onto the row of job cards. */
@Composable
private fun RowScope.CncShelfChip(text: String, chosen: Boolean, onPick: () -> Unit, onCarry: (Offset?) -> Unit, onDrop: (Offset) -> Unit) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val carry = rememberUpdatedState(onCarry)
    val drop = rememberUpdatedState(onDrop)
    Box(
        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clickable(onClick = onPick)
            .pointerInput(text) {
                var at = Offset.Zero
                detectDragGestures(
                    onDragStart = { start -> at = origin + start; carry.value(at) },
                    onDragEnd = { drop.value(at) },
                    onDragCancel = { carry.value(null) },
                    onDrag = { change, amount -> change.consume(); at += amount; carry.value(at) },
                )
            }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(11, if (chosen) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
}

/** v0.1.320: where a dropdown list opens: under its box, kept inside the window (above the box when there is no room below). */
private class CncMenuPos(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = anchorBounds.left.coerceIn(8, (windowSize.width - popupContentSize.width - 8).coerceAtLeast(8))
        val below = anchorBounds.bottom + gapPx
        val y = if (below + popupContentSize.height <= windowSize.height - 8) below else (anchorBounds.top - gapPx - popupContentSize.height).coerceAtLeast(8)
        return IntOffset(x, y)
    }
}

/** v0.1.320: a dropdown box: a name over the chosen value; a tap opens [menu] under it. Fills only, no frames. */
@Composable
internal fun CncDrop(
    name: String, value: String, open: Boolean, onOpen: (Boolean) -> Unit, modifier: Modifier = Modifier,
    base: Color = GColors.Surface, menuWidth: Int = 240, menu: @Composable ColumnScope.() -> Unit,
) {
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    val tone = if (open) GColors.Amber else GColors.TextSecondary
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().height(70.dp).then(if (WhiteLook.on && !open) Modifier.whiteLift(RoundedCornerShape(16.dp)) else Modifier).clip(RoundedCornerShape(16.dp))
                .background(if (open) accentTint(0.16f) else if (WhiteLook.on) Color(0xFFFFFFFE) else base)
                .clickable { onOpen(!open) }.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(name, maxLines = 1, style = label(9, if (open) accentTintInk(GColors.Amber) else GColors.TextSecondary, FontWeight.Bold))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(value, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
                SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 16.dp, tone, 2.4f)
            }
        }
        if (open) AppPopup(popupPositionProvider = remember(gap) { CncMenuPos(gap) }, onDismissRequest = { onOpen(false) }, properties = PopupProperties(focusable = true)) {
            Column(Modifier.width(menuWidth.dp).then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(18.dp)) else Modifier.clip(RoundedCornerShape(18.dp)).background(GColors.SurfaceHigh)).padding(8.dp), content = menu)
        }
    }
}

/** The rows of a dropdown list; the chosen one has a soft amber fill. */
@Composable
internal fun CncMenuList(items: List<String>, chosen: Int, onPick: (Int) -> Unit) {
    Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
        items.forEachIndexed { i, text ->
            Box(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (i == chosen) accentTint(0.18f) else Color.Transparent)
                    .clickable { onPick(i) }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) { BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(14, if (i == chosen) accentTintInk(GColors.Amber) else GColors.TextPrimary, if (i == chosen) FontWeight.SemiBold else FontWeight.Medium)) }
        }
    }
}

/** The foot of a dropdown list: one or two amber words (for example Edit and + New). */
@Composable
private fun CncMenuFoot(left: String?, right: String, onLeft: () -> Unit, onRight: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (left != null) BasicText(left, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onLeft).padding(horizontal = 14.dp, vertical = 12.dp), style = label(14, GColors.Amber, FontWeight.Bold))
        Spacer(Modifier.weight(1f))
        BasicText(right, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onRight).padding(horizontal = 14.dp, vertical = 12.dp), style = label(14, GColors.Amber, FontWeight.Bold))
    }
}

/** v0.1.320: a row that folds: the title and a short summary while it is closed, the content when it is open. */
@Composable
internal fun CncFold(title: String, summary: String, open: Boolean, onToggle: () -> Unit, num: String = "", content: @Composable ColumnScope.() -> Unit) {
    if (WhiteLook.on && num.isNotEmpty()) { CncSection(num, title, summary, open, onToggle, content); return }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface)) {
        Row(Modifier.fillMaxWidth().height(58.dp).clickable(onClick = onToggle).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(title, maxLines = 1, style = label(15, GColors.TextPrimary, FontWeight.Bold))
            if (open) Spacer(Modifier.weight(1f))
            else BasicText(summary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(11, GColors.TextSecondary).copy(textAlign = TextAlign.End))
            SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 18.dp, GColors.TextSecondary, 2.4f)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/**
 * v0.1.418 (sample C1): a numbered section of the light look: a white card with a soft shadow, the number in blue on the
 * left, the title and a grey note, a blue chevron in a soft blue circle; listed for the export. With no [num] (dark look)
 * the content stands as it is, with no card.
 */
@Composable
private fun CncSection(num: String, title: String, note: String, open: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (!WhiteLook.on || num.isEmpty()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        return
    }
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().sectionMark(num, title).whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE))) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(sectionNumberShown(num), modifier = Modifier.width(34.dp), style = label(20, WhiteLook.BlueDeep, FontWeight.Bold))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(title, maxLines = 1, style = label(17, Color(0xFF22252B), FontWeight.SemiBold))
                if (note.isNotEmpty()) BasicText(note, maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(12, Color(0xFF6B7079)))
            }
            Box(Modifier.padding(start = 8.dp).size(30.dp).clip(RoundedCornerShape(15.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 16.dp, WhiteLook.BlueDeep, 2.4f)
            }
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/**
 * The CNC page. [onPage] opens another page of the row of page words.
 */
@Composable
internal fun CncHomeScreen(onBack: () -> Unit, onPage: (String) -> Unit) {
    ReportResult(null)
    val context = LocalContext.current
    // v0.1.320: the machine type is a dropdown: 0 Router, 1 Laser, 2 and up the owner's own types
    val ownTypes = remember { mutableStateListOf<String>().apply { addAll(CncKeep.types(context)) } }
    var typeAt by remember { mutableStateOf(CncKeep.typeAt(context).coerceIn(0, 1 + ownTypes.size)) }
    val laser = typeAt == 1
    var typeNew by remember { mutableStateOf(false) }
    var typeName by remember { mutableStateOf("") }
    // Which dropdown is open: 0 machine, 1 material, 2 bit, 3 type, 4 kind of cut, 5 side; -1 none
    var openDrop by remember { mutableStateOf(-1) }
    // The folded rows, kept after the page is closed
    var openCut by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fCut", false)) }
    var openLive by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fLive", false)) }
    var openFeeds by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fFeeds", false)) }
    var openTools by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fTools", false)) }
    var openRef by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fRef", false)) }
    // v0.1.418: section 1 (machine, material and bit) folds too in the light look
    var openMachine by remember { mutableStateOf(true) }
    var openMore by remember { mutableStateOf(WhiteLook.on || CncKeep.flag(context, "fMore", false)) }
    LaunchedEffect(typeAt) { CncKeep.putTypeAt(context, typeAt) }
    LaunchedEffect(openCut, openLive, openFeeds, openTools, openRef, openMore) {
        // v0.1.418: the light look opens every section at the start, so its folds are not kept
        if (WhiteLook.on) return@LaunchedEffect
        CncKeep.putFlag(context, "fCut", openCut); CncKeep.putFlag(context, "fLive", openLive); CncKeep.putFlag(context, "fFeeds", openFeeds)
        CncKeep.putFlag(context, "fTools", openTools); CncKeep.putFlag(context, "fRef", openRef); CncKeep.putFlag(context, "fMore", openMore)
    }
    var machineAt by remember { mutableStateOf(0) }
    var materialAt by remember { mutableStateOf(0) }
    var bitAt by remember { mutableStateOf(3) }
    var laserAt by remember { mutableStateOf(CncKeep.laserAt(context)) }
    var shelf by remember { mutableStateOf(1) } // 0 machines, 1 materials, 2 bits
    var auto by remember { mutableStateOf(true) }
    var thickText by remember { mutableStateOf("18") }
    var lengthText by remember { mutableStateOf("7.32") }
    // The typed values (used while Auto is off)
    var rpmText by remember { mutableStateOf("") }
    var feedText by remember { mutableStateOf("") }
    var plungeText by remember { mutableStateOf("") }
    var depthText by remember { mutableStateOf("") }
    var stepText by remember { mutableStateOf("") }
    // v0.1.304: the kind of cut (0 profile, 1 pocket, 2 drill) and the numbers that belong to it
    var cutKind by remember { mutableStateOf(0) }
    var side by remember { mutableStateOf(0) } // 0 outside, 1 inside, 2 on the line
    var tabsText by remember { mutableStateOf("4") }
    var finish by remember { mutableStateOf(false) }
    var pocketW by remember { mutableStateOf("200") }
    var pocketL by remember { mutableStateOf("300") }
    var holesText by remember { mutableStateOf("12") }
    var holeDepthText by remember { mutableStateOf("18") }
    // v0.1.304: the small tools of the "Everything CNC" tiles
    var toolAt by remember { mutableStateOf(-1) }
    var toolVals by remember { mutableStateOf(listOf<String>()) }

    // v0.1.301.1: the lists can be added to and edited; the ready-made entries stay first, the owner's own entries follow
    val machines = remember { mutableStateListOf<CncMachine>().apply { addAll(CNC_MACHINES); addAll(CncStore.machines(context)) } }
    val materials = remember { mutableStateListOf<CncMaterial>().apply { addAll(CNC_MATERIALS); addAll(CncStore.materials(context)) } }
    val bits = remember { mutableStateListOf<CncBit>().apply { addAll(CNC_BITS); addAll(CncStore.bits(context)) } }
    var editOpen by remember { mutableStateOf(false) }
    var editNew by remember { mutableStateOf(true) }
    var e1 by remember { mutableStateOf("") }
    var e2 by remember { mutableStateOf("") }
    var e3 by remember { mutableStateOf("") }
    var e4 by remember { mutableStateOf("") }
    val machine = machines[machineAt.coerceIn(0, machines.size - 1)]
    val material = materials[materialAt.coerceIn(0, materials.size - 1)]
    val bit = bits[bitAt.coerceIn(0, bits.size - 1)]
    val best = cncAuto(machine, material, bit)
    val now = if (auto) best else CncValues(
        cncNum(rpmText) ?: best.rpm, cncNum(feedText) ?: best.feed, cncNum(plungeText) ?: best.plunge, cncNum(depthText) ?: best.depth, cncNum(stepText) ?: best.step,
    )
    /** Leaves Auto with the given values in the boxes. */
    fun typed(v: CncValues) {
        rpmText = cncFmt(v.rpm, 0); feedText = cncFmt(v.feed, 0); plungeText = cncFmt(v.plunge, 0); depthText = cncFmt(v.depth); stepText = cncFmt(v.step, 0)
        auto = false
    }
    /** A box was typed in: Auto goes off, the other boxes keep what they showed. */
    fun edit(change: () -> Unit) {
        if (auto) typed(now)
        change()
    }

    val thick = cncNum(thickText) ?: 0.0
    val typedLength = cncNum(lengthText) ?: 0.0
    val chip = now.feed / (now.rpm * bit.flutes)
    val low = material.chipLow * bit.dia / 6.0
    val high = material.chipHigh * bit.dia / 6.0
    val mid = (low + high) / 2.0
    // v0.1.304: what the kind of cut changes. Profile: the typed length (a finish pass adds one trip). Pocket: the path is
    // rows of the pocket length, one row each step-over. Drill: pecks of the depth per pass down each hole at the plunge speed.
    val stepMm = bit.dia * now.step / 100.0
    val pocketRows = if (stepMm > 0.0) ceil((cncNum(pocketW) ?: 0.0) / stepMm - 1e-9).toInt().coerceAtLeast(1) else 1
    val pocketPath = pocketRows * (cncNum(pocketL) ?: 0.0) / 1000.0
    val holes = cncNum(holesText)?.toInt() ?: 0
    val holeDepth = cncNum(holeDepthText) ?: 0.0
    val length = if (cutKind == 1) pocketPath else typedLength
    val total = if (cutKind == 2) holeDepth else thick
    val passes = (if (now.depth > 0.0 && total > 0.0) ceil(total / now.depth - 1e-9).toInt().coerceAtLeast(1) else 0) +
        (if (cutKind == 0 && finish && thick > 0.0) 1 else 0)
    val minutes = if (cutKind == 2) { if (now.plunge > 0.0) holes * holeDepth / now.plunge else 0.0 }
        else if (now.feed > 0.0) length * 1000.0 * passes / now.feed else 0.0

    // What does not fit, each with ways out: (text, list of (name of the way, the values it sets))
    val faults = ArrayList<Pair<String, List<Pair<String, CncValues>>>>()
    if (!laser) {
        if (now.rpm > machine.maxRpm) faults.add(
            t("${cncFmt(now.rpm, 0)} rpm is above what ${machine.name} can turn (${cncFmt(machine.maxRpm, 0)} rpm).", "${cncFmt(now.rpm, 0)} rpm ${machine.name}-এর সীমার (${cncFmt(machine.maxRpm, 0)} rpm) বেশি।") to
                listOf("rpm ${cncFmt(machine.maxRpm, 0)}" to CncValues(machine.maxRpm, now.feed, now.plunge, now.depth, now.step)),
        )
        if (now.feed > machine.maxFeed) faults.add(
            t("Feed ${cncFmt(now.feed, 0)} mm/min is above what ${machine.name} can move (${cncFmt(machine.maxFeed, 0)}).", "ফিড ${cncFmt(now.feed, 0)} mm/min ${machine.name}-এর সীমার (${cncFmt(machine.maxFeed, 0)}) বেশি।") to
                listOf(t("Feed", "ফিড") + " " + cncFmt(machine.maxFeed, 0) to CncValues(now.rpm, machine.maxFeed, now.plunge, now.depth, now.step)),
        )
        if (chip > high * 1.02 || chip < low * 0.98) {
            val fixFeed = Math.round(now.rpm * bit.flutes * mid / 10.0) * 10.0
            val fixRpm = Math.round(now.feed / (bit.flutes * mid) / 100.0) * 100.0
            val ways = ArrayList<Pair<String, CncValues>>()
            if (fixFeed <= machine.maxFeed) ways.add(t("Feed", "ফিড") + " " + cncFmt(fixFeed, 0) to CncValues(now.rpm, fixFeed, fixFeed / 3.0, now.depth, now.step))
            if (fixRpm in 6000.0..machine.maxRpm) ways.add("rpm " + cncFmt(fixRpm, 0) to CncValues(fixRpm, now.feed, now.plunge, now.depth, now.step))
            faults.add(
                (if (chip > high) t(
                    "Chip load ${cncFmt(chip, 3)} mm is too large: this bit in ${material.en} takes ${cncFmt(low, 3)} to ${cncFmt(high, 3)} mm. The bit may break.",
                    "চিপ লোড ${cncFmt(chip, 3)} mm বেশি: ${material.bn}-এ এই বিট নেয় ${cncFmt(low, 3)} থেকে ${cncFmt(high, 3)} mm। বিট ভাঙতে পারে।",
                ) else t(
                    "Chip load ${cncFmt(chip, 3)} mm is too small: this bit in ${material.en} takes ${cncFmt(low, 3)} to ${cncFmt(high, 3)} mm. The bit rubs and the edge may burn.",
                    "চিপ লোড ${cncFmt(chip, 3)} mm কম: ${material.bn}-এ এই বিট নেয় ${cncFmt(low, 3)} থেকে ${cncFmt(high, 3)} mm। বিট ঘষবে, কিনারা পুড়তে পারে।",
                )) to ways,
            )
        }
        if (now.depth > bit.dia * material.depth * 1.5) faults.add(
            t("Depth per pass ${cncFmt(now.depth)} mm is deep for a ${cncFmt(bit.dia, 3)} mm bit in ${material.en}.", "${material.bn}-এ ${cncFmt(bit.dia, 3)} mm বিটের জন্য প্রতি পাসে ${cncFmt(now.depth)} mm বেশি গভীর।") to
                listOf(t("Depth", "গভীরতা") + " " + cncFmt(bit.dia * material.depth) + " mm" to CncValues(now.rpm, now.feed, now.plunge, bit.dia * material.depth, now.step)),
        )
        if (cutKind == 1 && now.step > 70.0) faults.add(
            t("Step-over ${cncFmt(now.step, 0)} % is wide for a pocket: the bit is buried and the floor gets ridges.", "পকেটের জন্য স্টেপ-ওভার ${cncFmt(now.step, 0)} % বেশি: বিটের চাপ বাড়ে, তলায় দাগ থাকে।") to
                listOf(t("Step-over", "স্টেপ-ওভার") + " 40 %" to CncValues(now.rpm, now.feed, now.plunge, now.depth, 40.0)),
        )
        if (cutKind == 2 && holeDepth > 0.0 && now.depth > bit.dia * 1.5) faults.add(
            t("Peck ${cncFmt(now.depth)} mm is deep for a ${cncFmt(bit.dia, 3)} mm bit: the chips cannot leave the hole.", "${cncFmt(bit.dia, 3)} mm বিটের জন্য পেক ${cncFmt(now.depth)} mm বেশি: কুচি বের হতে পারে না।") to
                listOf(t("Peck", "পেক") + " " + cncFmt(bit.dia) + " mm" to CncValues(now.rpm, now.feed, now.plunge, bit.dia, now.step)),
        )
        if (now.plunge > now.feed) faults.add(
            t("Plunge is faster than feed.", "প্লাঞ্জ ফিডের চেয়ে দ্রুত।") to listOf(t("Plunge", "প্লাঞ্জ") + " " + cncFmt(now.feed / 3.0, 0) to CncValues(now.rpm, now.feed, now.feed / 3.0, now.depth, now.step)),
        )
    }

    // The running time of the live picture
    var clock by remember { mutableStateOf(0f) }
    // v0.1.300.2: the switch of the live picture; off stops the frames and the picture stays where it is
    var animate by remember { mutableStateOf(CncKeep.animate(context)) }
    // v0.1.320: the picture only runs while its row is open
    LaunchedEffect(animate, openLive) {
        if (!animate || !openLive) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val t0 = withFrameNanos { it }
            clock = (clock + ((t0 - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)) % 3600f
            last = t0
        }
    }

    // Carrying a chip of the shelf to the job
    var carryText by remember { mutableStateOf<String?>(null) }
    var carryAt by remember { mutableStateOf(Offset.Zero) }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    var jobOrigin by remember { mutableStateOf(Offset.Zero) }
    var jobSize by remember { mutableStateOf(IntSize.Zero) }

    val laserRow = CNC_LASER[laserAt]
    // v0.1.301.1: the laser values can be typed; choosing another row puts that row's values back
    // v0.1.316: typed values are kept for every row, also after the app is closed
    var lPower by remember(laserAt) { mutableStateOf(CncKeep.values(context, laserAt)?.get(0) ?: laserRow.power.toString()) }
    var lSpeed by remember(laserAt) { mutableStateOf(CncKeep.values(context, laserAt)?.get(1) ?: laserRow.speed.toString()) }
    var lPasses by remember(laserAt) { mutableStateOf(CncKeep.values(context, laserAt)?.get(2) ?: laserRow.passes.toString()) }
    var lKerf by remember(laserAt) { mutableStateOf(CncKeep.values(context, laserAt)?.get(3) ?: cncFmt(laserRow.kerf)) }
    LaunchedEffect(laserAt, lPower, lSpeed, lPasses, lKerf) { CncKeep.putValues(context, laserAt, listOf(lPower, lSpeed, lPasses, lKerf)) }
    LaunchedEffect(laserAt) { CncKeep.putAt(context, laserAt) }
    LaunchedEffect(laser) { CncKeep.putFlag(context, "laserOn", laser) }
    LaunchedEffect(animate) { CncKeep.putFlag(context, "anim", animate) }

    val help = t(
        "Machine type, machine, material and bit are dropdown boxes: tap one to choose; Edit and + New are at the foot of its list. Cut, Live cut, Feeds and speeds, Everything CNC and Reference only are folded rows: tap a row to open or close it (they stay as you left them). Cut: choose Profile, Pocket or Drill; each has its own boxes. Everything CNC holds small tools (feed, sheet use, time, bit cost, units, V-bit, hole circle, arc). More CNC tools holds 28 further parts: pick one from its dropdown. Auto fills rpm, feed, plunge, depth per pass and step-over; typing in a box turns Auto off. When values do not fit, a red card says why; tap one of its buttons to mend it. The numbers of the lists are demo values (rules of thumb): check the chart of the maker of your bit before cutting.",
        "মেশিনের ধরন, মেশিন, ম্যাটেরিয়াল ও বিট ড্রপডাউন ঘর: ট্যাপ করে বেছে নিন; এডিট ও + নতুন তালিকার নিচে। কাট, লাইভ কাট, ফিড ও স্পিড, সব CNC আর রেফারেন্স ভাঁজ করা সারি: সারিতে ট্যাপ করলে খোলে-বন্ধ হয় (যেভাবে রাখবেন সেভাবেই থাকে)। কাট: প্রোফাইল, পকেট বা ড্রিল বেছে নিন; প্রতিটার নিজের ঘর আছে। সব CNC-তে ছোট টুল (ফিড, শিটের ব্যবহার, সময়, বিটের খরচ, ইউনিট, V-বিট, গর্তের বৃত্ত, চাপ)। অটো rpm, ফিড, প্লাঞ্জ, প্রতি পাসের গভীরতা ও স্টেপ-ওভার বসায়; কোনো ঘরে লিখলে অটো বন্ধ হয়। মান না মিললে লাল কার্ড কারণ বলে; তার বাটনে ট্যাপ করলে ঠিক হয়। তালিকার সংখ্যাগুলো ডেমো মান (সাধারণ নিয়ম): কাটার আগে আপনার বিটের কোম্পানির চার্ট মিলিয়ে নিন।",
    )
    val amber = GColors.Amber
    val ink = GColors.TextPrimary
    val exportPage = rememberChromePage()
    // v0.1.418: the numbered sections of the page, for the section choice of the export
    val sectionSink = remember { SectionSink() }
    PageExportLayer(exportPage, "OneMate CNC", if (WhiteLook.on) sectionSink else null)
    Box(Modifier.fillMaxSize().onGloballyPositioned { pageOrigin = it.positionInRoot() }) {
        Column(
            modifier = Modifier.fillMaxSize().background(GColors.Background).exportPageRect(exportPage)
                .pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // v0.1.317: no row of page words; the sign in the header opens the folder of shortcuts
            ToolHeader("CNC", onBack, help, onExport = { exportPage.exportOpen = true }, showBack = false, onPages = { PageChooser.show() }, oneBox = true)
            Column(Modifier.weight(1f).fillMaxWidth().exportScrollBody(exportPage), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompositionLocalProvider(LocalSectionSink provides sectionSink) {
                sectionSink.firstTitle = t("Machine, material and bit", "মেশিন, ম্যাটেরিয়াল ও বিট")
                // v0.1.320: the machine type is a dropdown (Router, Laser, then the owner's own types)
                val typeNames = listOf(t("Router", "রাউটার"), t("Laser", "লেজার")) + ownTypes
                // v0.1.418 (sample C1): the light look numbers the sections (1 machine, material and bit, then the cut,
                // the live cut, feeds and speeds, the tools and the reference), each a white card open at the start
                var cncNum = 1
                fun nextNum(): String = if (WhiteLook.on) sectionDigits(cncNum++) else ""
                val machineNum = nextNum()
                val machineNote = typeNames[typeAt.coerceIn(0, typeNames.size - 1)] + if (typeAt == 0) " · " + machine.name + " · " + t(material.en, material.bn) + " · " + bit.name else ""
                CncSection(machineNum, t("Machine, material and bit", "মেশিন, ম্যাটেরিয়াল ও বিট"), machineNote, openMachine, { openMachine = !openMachine }) {
                // v0.1.320: the machine type is a dropdown (Router, Laser, then the owner's own types)
                        CncDrop(
                        t("MACHINE TYPE", "মেশিনের ধরন"), typeNames[typeAt.coerceIn(0, typeNames.size - 1)], openDrop == 3, { openDrop = if (it) 3 else -1 }, menuWidth = 280,
                    ) {
                        CncMenuList(typeNames, typeAt) { typeAt = it; openDrop = -1 }
                        CncMenuFoot(null, t("+ Add type", "+ নতুন ধরন"), {}, { typeNew = true; typeName = ""; openDrop = -1 })
                    }
                    if (typeAt == 0) {
                    // v0.1.320: opens the editor of the machine (0), the material (1) or the bit (2); a ready-made one is kept and saved as an own copy
                    fun startEdit(which: Int) {
                        shelf = which
                        editNew = when (which) { 0 -> machineAt < CNC_MACHINES.size; 1 -> materialAt < CNC_MATERIALS.size; else -> bitAt < CNC_BITS.size }
                        when (which) {
                            0 -> { e1 = machine.name; e2 = cncFmt(machine.maxRpm, 0); e3 = cncFmt(machine.maxFeed, 0); e4 = "" }
                            1 -> { e1 = t(material.en, material.bn); e2 = cncFmt(material.chipLow, 3); e3 = cncFmt(material.chipHigh, 3); e4 = cncFmt(material.depth) }
                            else -> { e1 = bit.name; e2 = cncFmt(bit.dia, 3); e3 = bit.flutes.toString(); e4 = "" }
                        }
                        editOpen = true; openDrop = -1
                    }
                    fun startNew(which: Int) {
                        shelf = which; editNew = true
                        when (which) {
                            0 -> { e1 = ""; e2 = "24000"; e3 = "10000"; e4 = "" }
                            1 -> { e1 = ""; e2 = "0.08"; e3 = "0.12"; e4 = "1" }
                            else -> { e1 = ""; e2 = "6"; e3 = "2"; e4 = "" }
                        }
                        editOpen = true; openDrop = -1
                    }
                    val machineNames = machines.mapIndexed { k, m -> if (k >= CNC_MACHINES.size) "\u2022 " + m.name else m.name }
                    val materialNames = materials.mapIndexed { k, m -> if (k >= CNC_MATERIALS.size) "\u2022 " + t(m.en, m.bn) else t(m.en, m.bn) }
                    val bitNames = bits.mapIndexed { k, m -> if (k >= CNC_BITS.size) "\u2022 " + m.name else m.name }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CncDrop(t("MACHINE", "মেশিন"), machine.name, openDrop == 0, { openDrop = if (it) 0 else -1 }, Modifier.weight(1f)) {
                            CncMenuList(machineNames, machineAt) { machineAt = it; openDrop = -1 }
                            CncMenuFoot(t("Edit", "এডিট"), t("+ New", "+ নতুন"), { startEdit(0) }, { startNew(0) })
                        }
                        CncDrop(t("MATERIAL", "ম্যাটেরিয়াল"), t(material.en, material.bn), openDrop == 1, { openDrop = if (it) 1 else -1 }, Modifier.weight(1f)) {
                            CncMenuList(materialNames, materialAt) { materialAt = it; openDrop = -1 }
                            CncMenuFoot(t("Edit", "এডিট"), t("+ New", "+ নতুন"), { startEdit(1) }, { startNew(1) })
                        }
                        CncDrop(t("BIT", "বিট"), bit.name, openDrop == 2, { openDrop = if (it) 2 else -1 }, Modifier.weight(1f)) {
                            CncMenuList(bitNames, bitAt) { bitAt = it; openDrop = -1 }
                            CncMenuFoot(t("Edit", "এডিট"), t("+ New", "+ নতুন"), { startEdit(2) }, { startNew(2) })
                        }
                    }
                    }
                }
                if (typeNew) CncCard {
                    BasicText(t("New type", "নতুন ধরন"), style = label(14, ink, FontWeight.Bold))
                    CncNameBox(t("NAME", "নাম"), typeName) { typeName = it }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CncPill(t("Save", "সেভ"), Modifier.weight(1f), lit = true) {
                            val n = typeName.trim().replace('|', ' ').replace('\n', ' ')
                            if (n.isNotEmpty() && n !in typeNames) { ownTypes.add(n); CncKeep.putTypes(context, ownTypes); typeAt = ownTypes.size + 1; typeNew = false }
                        }
                        CncPill(t("Cancel", "বাতিল"), Modifier.weight(1f)) { typeNew = false }
                    }
                    BasicText(t("Your own type keeps four boxes of your own on this phone.", "আপনার নিজের ধরনে চারটি নিজের ঘর এই ফোনে থাকে।"), style = label(10, GColors.TextSecondary))
                }
                if (typeAt == 0) {

                    // v0.1.301.1: the editor of a machine, a material or a bit (own entries are marked with a dot on the shelf)
                    if (editOpen) CncCard {
                        BasicText(
                            (if (editNew) t("New ", "নতুন ") else t("Change ", "বদল ")) + when (shelf) { 0 -> t("machine", "মেশিন"); 1 -> t("material", "ম্যাটেরিয়াল"); else -> t("bit", "বিট") },
                            style = label(14, ink, FontWeight.Bold),
                        )
                        CncNameBox(t("NAME", "নাম"), e1) { e1 = it }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (shelf) {
                                0 -> { CncValue(t("MAX RPM", "সর্বোচ্চ rpm"), e2, CncBlue) { e2 = it }; CncValue(t("MAX FEED mm/min", "সর্বোচ্চ ফিড"), e3, CncGreen) { e3 = it } }
                                1 -> { CncValue(t("CHIP LOW mm", "চিপ কম mm"), e2, ink) { e2 = it }; CncValue(t("CHIP HIGH mm", "চিপ বেশি mm"), e3, ink) { e3 = it }; CncValue(t("DEPTH x DIA", "গভীরতা x ব্যাস"), e4, ink) { e4 = it } }
                                else -> { CncValue(t("DIAMETER mm", "ব্যাস mm"), e2, ink) { e2 = it }; CncValue(t("FLUTES", "ফ্লুট"), e3, ink) { e3 = it } }
                            }
                        }
                        if (shelf == 1) BasicText(t("Chip load is for a 6 mm bit and is scaled with the diameter. Depth x diameter: depth per pass as a share of the bit diameter (1 = as deep as the bit is wide).", "চিপ লোড 6 mm বিটের জন্য, ব্যাস অনুযায়ী বাড়ে-কমে। গভীরতা x ব্যাস: প্রতি পাসের গভীরতা বিটের ব্যাসের কত অংশ (1 = ব্যাসের সমান)।"), style = label(10, GColors.TextSecondary))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncPill(t("Save", "সেভ"), Modifier.weight(1f), lit = true) {
                                val n2 = cncNum(e2); val n3 = cncNum(e3); val n4 = cncNum(e4)
                                val name = e1.trim()
                                if (name.isNotEmpty() && n2 != null && n3 != null) {
                                    when (shelf) {
                                        0 -> { val m = CncMachine(name, n2, n3); if (editNew) { machines.add(m); machineAt = machines.size - 1 } else machines[machineAt] = m }
                                        1 -> if (n4 != null) { val m = CncMaterial(name, name, minOf(n2, n3), maxOf(n2, n3), n4); if (editNew) { materials.add(m); materialAt = materials.size - 1 } else materials[materialAt] = m }
                                        else -> { val b = CncBit(name, n2, Math.round(n3).toInt().coerceAtLeast(1)); if (editNew) { bits.add(b); bitAt = bits.size - 1 } else bits[bitAt] = b }
                                    }
                                    if (!(shelf == 1 && n4 == null)) { editOpen = false; CncStore.save(context, machines, materials, bits) }
                                }
                            }
                            CncPill(t("Cancel", "বাতিল"), Modifier.weight(1f)) { editOpen = false }
                            if (!editNew) CncPill(t("Delete", "মুছুন"), Modifier.weight(1f), lit = true, tone = CncRed) {
                                when (shelf) {
                                    0 -> { machines.removeAt(machineAt); machineAt = 0 }
                                    1 -> { materials.removeAt(materialAt); materialAt = 0 }
                                    else -> { bits.removeAt(bitAt); bitAt = 0 }
                                }
                                editOpen = false
                                CncStore.save(context, machines, materials, bits)
                            }
                        }
                        BasicText(t("Own entries are kept on this phone.", "নিজের যোগ করা এন্ট্রি এই ফোনে সেভ থাকে।"), style = label(10, GColors.TextSecondary))
                    }

                    // v0.1.304: the kind of cut, and the numbers that belong to it
                    val kindNames = listOf(t("Profile", "প্রোফাইল"), t("Pocket", "পকেট"), t("Drill", "ড্রিল"))
                    val sideNames = listOf(t("Outside", "বাইরে"), t("Inside", "ভিতরে"), t("On line", "লাইনে"))
                    val cutSummary = when (cutKind) {
                        0 -> kindNames[0] + " · " + sideNames[side] + " · " + tabsText + t(" tabs", " ট্যাব")
                        1 -> kindNames[1] + " · " + pocketW + " x " + pocketL + " mm"
                        else -> kindNames[2] + " · " + holesText + t(" holes", " গর্ত")
                    }
                    CncFold(t("Cut", "কাট"), cutSummary, openCut, { openCut = !openCut }, num = nextNum()) {
                        // v0.1.320: the kind of cut and the side are dropdowns; the side belongs to Profile only
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncDrop(t("KIND", "ধরন"), kindNames[cutKind], openDrop == 4, { openDrop = if (it) 4 else -1 }, Modifier.weight(1f), base = GColors.SurfaceHigh, menuWidth = 200) {
                                CncMenuList(kindNames, cutKind) { cutKind = it; openDrop = -1 }
                            }
                            if (cutKind == 0) CncDrop(t("SIDE", "পাশ"), sideNames[side], openDrop == 5, { openDrop = if (it) 5 else -1 }, Modifier.weight(1f), base = GColors.SurfaceHigh, menuWidth = 200) {
                                CncMenuList(sideNames, side) { side = it; openDrop = -1 }
                            } else Spacer(Modifier.weight(1f))
                        }
                        if (cutKind == 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CncValue(t("TABS", "ট্যাব"), tabsText, ink) { tabsText = it }
                                CncShown(t("PATH OFFSET mm", "পাথ অফসেট mm"), (if (side == 0) "+" else if (side == 1) "-" else "") + (if (side == 2) "0" else cncFmt(bit.dia / 2.0, 3)), CncBlue)
                                CncPill(if (finish) t("Finish pass: on", "ফিনিশ পাস: চালু") else t("Finish pass: off", "ফিনিশ পাস: বন্ধ"), Modifier.weight(1f).padding(top = 8.dp), lit = finish) { finish = !finish }
                            }
                            BasicText(t("Outside: the centre of the bit runs half a bit away from the line, outside it, so the part keeps its size. Inside is for a hole. Tabs hold the part in the sheet; cut them off after. A finish pass adds one more trip.", "বাইরে: বিটের কেন্দ্র লাইন থেকে বিটের অর্ধেক বাইরে চলে, তাই পার্টের মাপ ঠিক থাকে। ভিতরে মানে গর্ত। ট্যাব পার্টকে শিটের সাথে ধরে রাখে, পরে কেটে ফেলুন। ফিনিশ পাসে আরেকবার ঘোরে।"), style = label(10, GColors.TextSecondary))
                        } else if (cutKind == 1) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CncValue(t("WIDTH mm", "প্রস্থ mm"), pocketW, ink) { pocketW = it }
                                CncValue(t("LENGTH mm", "দৈর্ঘ্য mm"), pocketL, ink) { pocketL = it }
                                CncShown(t("ROWS", "সারি"), pocketRows.toString(), ink)
                            }
                            BasicText(t("The pocket is cleared in rows, one row for each step-over of the bit; the depth is the thickness box below. Path ${cncFmt(pocketPath, 2)} m.", "পকেট সারি ধরে কাটা হয়, বিটের প্রতি স্টেপ-ওভারে এক সারি; গভীরতা নিচের পুরুত্বের ঘর। পাথ ${cncFmt(pocketPath, 2)} m।"), style = label(10, GColors.TextSecondary))
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CncValue(t("HOLES", "গর্ত"), holesText, ink) { holesText = it }
                                CncValue(t("HOLE DEPTH mm", "গর্তের গভীরতা mm"), holeDepthText, ink) { holeDepthText = it }
                                CncShown(t("PECKS / HOLE", "পেক / গর্ত"), passes.toString(), ink)
                            }
                            BasicText(t("The bit goes down one peck (the depth per pass) at a time and comes up to clear the chips. The time counts the plunge moves only, not the fast moves between holes.", "বিট একবারে একটা পেক (প্রতি পাসের গভীরতা) নামে, কুচি বের করতে উঠে আসে। সময় শুধু নামার গতি ধরে, গর্ত থেকে গর্তে দ্রুত চলা ধরে না।"), style = label(10, GColors.TextSecondary))
                        }
                    }

                    // The live picture: the bit turns with the rpm, moves with the feed and goes down pass by pass
                    CncFold(t("Live cut", "লাইভ কাট"), cncFmt(now.rpm, 0) + " rpm · " + cncFmt(now.feed, 0) + " mm/min", openLive, { openLive = !openLive }, num = nextNum()) {
                        // v0.1.316: On, Off and Reset (back to the start of the cut); the switch is kept after the app is closed
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RefChip(t("On", "চালু"), animate) { animate = true }
                            RefChip(t("Off", "বন্ধ"), !animate) { animate = false }
                            RefChip(t("Reset", "রিসেট"), false) { clock = 0f }
                        }
                        val bad = faults.isNotEmpty()
                        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                            val left = 16.dp.toPx()
                            val right = size.width - 16.dp.toPx()
                            val top = 58.dp.toPx()
                            val stock = 44.dp.toPx()
                            drawRoundRect(Color(0xFF7A5A36), Offset(left, top), Size(right - left, stock), CornerRadius(3.dp.toPx()))
                            val count = passes.coerceIn(1, 12)
                            // One trip of the bit takes less time with more feed; after each trip the next pass starts
                            val trip = (4.0 * 4000.0 / now.feed.coerceIn(200.0, 20000.0)).toFloat().coerceIn(0.6f, 8f)
                            val whole = clock / trip
                            val pass = whole.toInt() % count
                            val along = whole - whole.toInt()
                            val width = (bit.dia.toFloat() * 2.2f).dp.toPx().coerceIn(5.dp.toPx(), 30.dp.toPx())
                            val x0 = left + 24.dp.toPx()
                            val x1 = right - 24.dp.toPx()
                            val x = x0 + (x1 - x0) * along
                            val each = stock / count
                            // What is cut already: the passes before this one over the whole way, this one up to the bit
                            if (pass > 0) drawRect(GColors.Surface, Offset(x0 - width / 2f, top), Size(x1 - x0 + width, each * pass))
                            drawRect(GColors.Surface, Offset(x0 - width / 2f, top + each * pass), Size(x - x0 + width, each))
                            // The bit: shank, flutes that run with the rpm
                            val tip = top + each * (pass + 1)
                            drawRoundRect(Color(0xFFB8BCC6), Offset(x - width * 0.7f, 4.dp.toPx()), Size(width * 1.4f, 26.dp.toPx()), CornerRadius(3.dp.toPx()))
                            drawRect(if (bad) CncRed else Color(0xFFE3E6EC), Offset(x - width / 2f, 30.dp.toPx()), Size(width, tip - 30.dp.toPx()))
                            val turn = (clock * (now.rpm / 3000.0).toFloat()) % 1f
                            var fy = 30.dp.toPx() + turn * 10.dp.toPx()
                            while (fy < tip - 4.dp.toPx()) {
                                drawLine(Color(0xFF8A8F9A), Offset(x - width / 2f, fy), Offset(x + width / 2f, fy + 5.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
                                fy += 10.dp.toPx()
                            }
                            // Chips fly behind the bit
                            for (k in 0 until 5) {
                                val f = (clock * 2.2f + k / 5f) % 1f
                                drawCircle(Color(0xFFC8A26A).copy(alpha = 1f - f), 2.2.dp.toPx(), Offset(x - width - f * 26.dp.toPx() - k * 3.dp.toPx(), top - f * (10 + k * 5).dp.toPx()))
                            }
                        }
                        BasicText(
                            if (cutKind == 2) t("$passes pecks of ${cncFmt(now.depth)} mm in ${cncFmt(holeDepth)} mm", "${cncFmt(holeDepth)} mm-এ ${cncFmt(now.depth)} mm করে $passes পেক")
                            else t("$passes passes of ${cncFmt(now.depth)} mm in ${cncFmt(thick)} mm", "${cncFmt(thick)} mm-এ ${cncFmt(now.depth)} mm করে $passes পাস"),
                            style = label(11, GColors.TextSecondary),
                        )
                    }

                    val feedsNum = nextNum()
                    CncCard(Modifier.sectionMark(feedsNum, t("Feeds and speeds", "ফিড ও স্পিড"))) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (feedsNum.isNotEmpty()) BasicText(sectionNumberShown(feedsNum), modifier = Modifier.width(26.dp), style = label(20, WhiteLook.BlueDeep, FontWeight.Bold))
                            BasicText(t("Feeds and speeds", "ফিড ও স্পিড"), modifier = Modifier.weight(1f).clickable { openFeeds = !openFeeds }.padding(vertical = 10.dp), style = if (feedsNum.isNotEmpty()) label(17, Color(0xFF22252B), FontWeight.SemiBold) else label(15, ink, FontWeight.Bold))
                            CncPill(if (auto) t("AUTO on", "অটো চালু") else t("AUTO off", "অটো বন্ধ"), lit = auto) { if (auto) typed(now) else auto = true }
                            Box(Modifier.size(if (feedsNum.isNotEmpty()) 30.dp else 34.dp).clip(RoundedCornerShape(if (feedsNum.isNotEmpty()) 15.dp else 12.dp)).background(if (feedsNum.isNotEmpty()) WhiteLook.EqSoft else Color.Transparent).clickable { openFeeds = !openFeeds }, contentAlignment = Alignment.Center) {
                                SvgIcon(listOf(if (openFeeds) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), if (feedsNum.isNotEmpty()) 16.dp else 18.dp, if (feedsNum.isNotEmpty()) WhiteLook.BlueDeep else GColors.TextSecondary, 2.4f)
                            }
                        }
                        // v0.1.320: closed, the three main values stay in view
                        if (!openFeeds) Row(Modifier.fillMaxWidth().clickable { openFeeds = true }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Triple(t("SPINDLE rpm", "স্পিন্ডল rpm"), cncFmt(now.rpm, 0), CncBlue), Triple(t("FEED mm/min", "ফিড mm/min"), cncFmt(now.feed, 0), CncGreen), Triple(t("TIME", "সময়"), cncFmt(minutes, 1) + " min", ink)).forEach { v ->
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(v.first, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
                                    BasicText(v.second, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(19, v.third, FontWeight.Bold))
                                }
                            }
                        }
                        if (openFeeds) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncValue(t("SPINDLE rpm", "স্পিন্ডল rpm"), if (auto) cncFmt(now.rpm, 0) else rpmText, CncBlue) { v -> edit { rpmText = v } }
                            CncValue(t("FEED mm/min", "ফিড mm/min"), if (auto) cncFmt(now.feed, 0) else feedText, CncGreen) { v -> edit { feedText = v } }
                            CncValue(t("PLUNGE mm/min", "প্লাঞ্জ mm/min"), if (auto) cncFmt(now.plunge, 0) else plungeText, ink) { v -> edit { plungeText = v } }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncValue(t("DEPTH/PASS mm", "গভীরতা/পাস mm"), if (auto) cncFmt(now.depth) else depthText, ink) { v -> edit { depthText = v } }
                            CncValue(t("STEP-OVER %", "স্টেপ-ওভার %"), if (auto) cncFmt(now.step, 0) else stepText, ink) { v -> edit { stepText = v } }
                            CncShown(t("STEP-OVER mm", "স্টেপ-ওভার mm"), cncFmt(bit.dia * now.step / 100.0), ink)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncValue(t("THICKNESS mm", "পুরুত্ব mm"), thickText, ink) { v -> thickText = v }
                            if (cutKind == 0) CncValue(t("CUT LENGTH m", "কাটের দৈর্ঘ্য m"), lengthText, ink) { v -> lengthText = v }
                            else CncShown(t("PATH LENGTH m", "পাথের দৈর্ঘ্য m"), if (cutKind == 1) cncFmt(pocketPath, 2) else "-", ink)
                            CncShown(if (cutKind == 2) t("PECKS", "পেক") else t("PASSES", "পাস"), passes.toString(), ink)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncShown(t("CHIP LOAD mm", "চিপ লোড mm"), cncFmt(chip, 3), if (chip > high * 1.02 || chip < low * 0.98) CncRed else amber)
                            CncShown(t("TIME", "সময়"), cncFmt(minutes, 1) + " min", ink)
                            Spacer(Modifier.weight(1f))
                        }
                        }
                    }

                    // What does not fit, with the ways out
                    faults.forEach { fault ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CncRed.copy(alpha = 0.18f)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicText(t("These do not fit", "এগুলো মিলছে না"), style = label(14, CncRed, FontWeight.Bold))
                            BasicText(fault.first, style = label(12, ink))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                fault.second.forEach { way -> CncPill(way.first, Modifier.weight(1f), lit = true, tone = CncGreen) { typed(way.second) } }
                                CncPill(t("Fix all (Auto)", "সব ঠিক (অটো)"), Modifier.weight(1f)) { auto = true }
                            }
                        }
                    }
                } else if (typeAt == 1) {
                    CncCard {
                        BasicText(t("Laser · demo values for a CO2 laser of about 80 W", "লেজার · প্রায় 80 W CO2 লেজারের ডেমো মান"), style = label(13, ink, FontWeight.Bold))
                        CNC_LASER.indices.chunked(2).forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.forEach { i -> CncPill(t(CNC_LASER[i].en, CNC_LASER[i].bn), Modifier.weight(1f), lit = laserAt == i) { laserAt = i } }
                                repeat(2 - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncValue(t("POWER %", "পাওয়ার %"), lPower, amber) { lPower = it }
                            CncValue(t("SPEED mm/s", "স্পিড mm/s"), lSpeed, CncGreen) { lSpeed = it }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncValue(t("PASSES", "পাস"), lPasses, ink) { lPasses = it }
                            CncValue(t("KERF mm", "কার্ফ mm"), lKerf, ink) { lKerf = it }
                        }
                        CncPill(t("Reset the four values of this row", "এই সারির চারটি মান আগের মতো"), Modifier.fillMaxWidth()) {
                            CncKeep.clearValues(context, laserAt)
                            lPower = laserRow.power.toString(); lSpeed = laserRow.speed.toString(); lPasses = laserRow.passes.toString(); lKerf = cncFmt(laserRow.kerf)
                        }
                        BasicText(t("Start from these and run a small test cut: lasers of the same power differ.", "এখান থেকে শুরু করে ছোট একটা টেস্ট কাট দিন: একই পাওয়ারের লেজারও আলাদা আচরণ করে।"), style = label(11, GColors.TextSecondary))
                    }
                } else {
                    // v0.1.320: an own type of machine: four boxes of the owner's own (a name and a number each), kept on the phone
                    val own = ownTypes.getOrNull(typeAt - 2) ?: ""
                    var rows by remember(own) { mutableStateOf(CncKeep.ownRows(context, own)) }
                    fun setRow(i: Int, v: String) { val n = rows.toMutableList(); n[i] = v; rows = n; CncKeep.putOwnRows(context, own, n) }
                    CncCard {
                        BasicText(own + " · " + t("your own type", "আপনার নিজের ধরন"), style = label(13, ink, FontWeight.Bold))
                        for (k in 0 until 4) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { CncNameBox(t("NAME", "নাম"), rows[2 * k]) { v -> setRow(2 * k, v) } }
                            CncValue(t("VALUE", "মান"), rows[2 * k + 1], ink) { v -> setRow(2 * k + 1, v) }
                        }
                        CncPill(t("Delete this type", "এই ধরনটি মুছুন"), Modifier.fillMaxWidth(), lit = true, tone = CncRed) {
                            CncKeep.removeOwn(context, own)
                            ownTypes.removeAt(typeAt - 2); CncKeep.putTypes(context, ownTypes); typeAt = 0
                        }
                        BasicText(t("The page keeps these boxes for you. Pick a kind of work below to get calculations for it.", "পেজ এই ঘরগুলো আপনার জন্য রাখে। হিসাব পেতে নিচে কাজের ধরন বাছুন।"), style = label(11, GColors.TextSecondary))
                        CncKindSection(own)
                    }
                }
                // v0.1.320: "Everything CNC": small tools in tiles in a folded row; a tap opens one under the tiles
                CncFold(t("Everything CNC", "সব CNC"), CNC_TOOLS.size.toString() + t(" tools", " টুল"), openTools, { openTools = !openTools }, num = nextNum()) {
                CNC_TOOLS.indices.chunked(2).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        line.forEach { i ->
                            val tool = CNC_TOOLS[i]
                            Column(
                                Modifier.weight(1f).height(66.dp).then(if (WhiteLook.on && toolAt != i) Modifier.whiteLift(RoundedCornerShape(14.dp)) else Modifier).clip(RoundedCornerShape(14.dp))
                                    .background(if (toolAt == i) (if (WhiteLook.on) WhiteLook.EqSoft else amber.copy(alpha = 0.18f)) else if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh)
                                    .clickable { if (toolAt == i) toolAt = -1 else { toolAt = i; toolVals = tool.inputs.map { it.third } } }.padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(t(tool.en, tool.bn), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, ink, FontWeight.Bold))
                                BasicText(t(tool.hintEn, tool.hintBn), maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(10, GColors.TextSecondary))
                            }
                        }
                        repeat(2 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (toolAt in CNC_TOOLS.indices) {
                    val tool = CNC_TOOLS[toolAt]
                    val numbers = tool.inputs.indices.map { k -> cncAny(toolVals.getOrNull(k) ?: "") }
                    val results = tool.calc(numbers)
                    CncCard {
                        BasicText(t(tool.en, tool.bn), style = label(14, ink, FontWeight.Bold))
                        tool.inputs.indices.chunked(3).forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.forEach { k ->
                                    CncValue(t(tool.inputs[k].first, tool.inputs[k].second), toolVals.getOrNull(k) ?: "", ink) { text ->
                                        toolVals = toolVals.mapIndexed { j, old -> if (j == k) text else old }
                                    }
                                }
                                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        if (results.isEmpty()) BasicText(t("Type the numbers to see the answer.", "উত্তর দেখতে সংখ্যা লিখুন।"), style = label(11, GColors.TextSecondary))
                        else results.chunked(3).forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.forEach { r -> CncShown(t(r.first, r.second), r.third, amber) }
                                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                }
                // v0.1.322: the 28 further parts (CncMore.kt), one dropdown inside a folded row
                CncFold(t("More CNC tools", "আরও CNC টুল"), CNC_MORE.size.toString() + t(" parts", " অংশ"), openMore, { openMore = !openMore }, num = nextNum()) {
                    val jobText = t("OneMate CNC job", "OneMate CNC কাজ") + "\n" +
                        t("Machine: ", "মেশিন: ") + machine.name + "\n" + t("Material: ", "মেটেরিয়াল: ") + material.en + "\n" + t("Bit: ", "বিট: ") + bit.name + "\n" +
                        "rpm " + cncFmt(now.rpm, 0) + " · " + t("feed ", "ফিড ") + cncFmt(now.feed, 0) + " mm/min · " + t("plunge ", "প্লাঞ্জ ") + cncFmt(now.plunge, 0) + "\n" +
                        t("depth per pass ", "প্রতি পাসে গভীরতা ") + cncFmt(now.depth) + " mm · " + t("step-over ", "স্টেপ-ওভার ") + cncFmt(now.step, 0) + " mm\n" +
                        t("thickness ", "পুরুত্ব ") + thickText + " mm · " + t("cut length ", "কাটের দৈর্ঘ্য ") + lengthText + " m"
                    CncMoreSection(
                        MoreEnv(
                            jobText = jobText,
                            exportLists = { CncStore.exportText(context) },
                            importLists = { text ->
                                val added = CncStore.importText(context, text)
                                machines.clear(); machines.addAll(CNC_MACHINES); machines.addAll(CncStore.machines(context))
                                materials.clear(); materials.addAll(CNC_MATERIALS); materials.addAll(CncStore.materials(context))
                                bits.clear(); bits.addAll(CNC_BITS); bits.addAll(CncStore.bits(context))
                                added
                            },
                        ),
                    )
                }
                CncFold(t("Reference only", "শুধু রেফারেন্স"), t("tap to read", "পড়তে ট্যাপ করুন"), openRef, { openRef = !openRef }, num = nextNum()) {
                    BasicText(
                        t("Demo values: rules of thumb, not the data of a maker. Check the chart of your bit and your machine before you cut.", "ডেমো মান: সাধারণ নিয়ম, কোনো কোম্পানির ডাটা নয়। কাটার আগে আপনার বিট ও মেশিনের চার্ট মিলিয়ে নিন।"),
                        style = label(11, amber, FontWeight.SemiBold),
                    )
                    ReferenceNoteCard()
                }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        // The chip that is being carried from the shelf to the job
        carryText?.let { text ->
            Box(
                Modifier.offset { IntOffset((carryAt.x - pageOrigin.x - 50.dp.toPx()).roundToInt(), (carryAt.y - pageOrigin.y - 44.dp.toPx()).roundToInt()) }
                    .size(100.dp, 34.dp).clip(RoundedCornerShape(12.dp)).background(amber),
                contentAlignment = Alignment.Center,
            ) { BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(11, GColors.Ink, FontWeight.Bold)) }
        }
    }
}
