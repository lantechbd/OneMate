package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private val CncGreen = Color(0xFF2FBF71)
private val CncRed = Color(0xFFF0553F)
private val CncBlue = Color(0xFF8FB4F0)

private fun cncFmt(d: Double, digits: Int = 2): String {
    val s = String.format(Locale.US, "%." + digits + "f", d)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

private fun cncNum(text: String): Double? {
    val d = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    return if (d.isNaN() || d.isInfinite() || d <= 0.0) null else d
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
private fun CncCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
)

@Composable
private fun CncPill(text: String, modifier: Modifier = Modifier, lit: Boolean = false, tone: Color = GColors.Amber, onClick: () -> Unit) = Box(
    modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (lit) tone else GColors.SurfaceHigh).clickable(onClick = onClick).padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, if (lit) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }

/** A box with a name over a value that can be typed. */
@Composable
private fun RowScope.CncValue(name: String, value: String, color: Color, onChange: (String) -> Unit) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 7.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(9, GColors.TextSecondary, FontWeight.Bold))
    BasicTextField(
        value = value, onValueChange = { onChange(it.take(8)) }, singleLine = true,
        textStyle = TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().height(24.dp),
    )
}

/** A box with a name over a value that follows from the others. */
@Composable
private fun RowScope.CncShown(name: String, value: String, color: Color) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 7.dp),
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
        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (chosen) GColors.Amber else GColors.SurfaceHigh)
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

/**
 * The CNC page. [onPage] opens another page of the row of page words.
 */
@Composable
internal fun CncHomeScreen(onBack: () -> Unit, onPage: (String) -> Unit) {
    ReportResult(null)
    var laser by remember { mutableStateOf(false) }
    var machineAt by remember { mutableStateOf(0) }
    var materialAt by remember { mutableStateOf(0) }
    var bitAt by remember { mutableStateOf(3) }
    var laserAt by remember { mutableStateOf(0) }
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

    val machine = CNC_MACHINES[machineAt]
    val material = CNC_MATERIALS[materialAt]
    val bit = CNC_BITS[bitAt]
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
    val length = cncNum(lengthText) ?: 0.0
    val chip = now.feed / (now.rpm * bit.flutes)
    val low = material.chipLow * bit.dia / 6.0
    val high = material.chipHigh * bit.dia / 6.0
    val mid = (low + high) / 2.0
    val passes = if (now.depth > 0.0 && thick > 0.0) ceil(thick / now.depth - 1e-9).toInt().coerceAtLeast(1) else 0
    val minutes = if (now.feed > 0.0) length * 1000.0 * passes / now.feed else 0.0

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
        if (now.plunge > now.feed) faults.add(
            t("Plunge is faster than feed.", "প্লাঞ্জ ফিডের চেয়ে দ্রুত।") to listOf(t("Plunge", "প্লাঞ্জ") + " " + cncFmt(now.feed / 3.0, 0) to CncValues(now.rpm, now.feed, now.feed / 3.0, now.depth, now.step)),
        )
    }

    // The running time of the live picture
    var clock by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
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
    val shareText = if (laser) {
        "OneMate · CNC · " + t("Laser", "লেজার") + "\n" + t(laserRow.en, laserRow.bn) + "\n" + t("Power", "পাওয়ার") + ": " + laserRow.power + " %\n" + t("Speed", "স্পিড") + ": " + laserRow.speed + " mm/s\n" +
            t("Passes", "পাস") + ": " + laserRow.passes + "\n" + t("Kerf", "কার্ফ") + ": " + cncFmt(laserRow.kerf) + " mm"
    } else {
        "OneMate · CNC\n" + t("Machine", "মেশিন") + ": " + machine.name + "\n" + t("Material", "ম্যাটেরিয়াল") + ": " + t(material.en, material.bn) + " " + cncFmt(thick) + " mm\n" +
            t("Bit", "বিট") + ": " + bit.name + "\n" + t("Spindle", "স্পিন্ডল") + ": " + cncFmt(now.rpm, 0) + " rpm\n" + t("Feed", "ফিড") + ": " + cncFmt(now.feed, 0) + " mm/min\n" +
            t("Plunge", "প্লাঞ্জ") + ": " + cncFmt(now.plunge, 0) + " mm/min\n" + t("Depth per pass", "প্রতি পাসে গভীরতা") + ": " + cncFmt(now.depth) + " mm (" + passes + " " + t("passes", "পাস") + ")\n" +
            t("Step-over", "স্টেপ-ওভার") + ": " + cncFmt(now.step, 0) + " %\n" + t("Chip load", "চিপ লোড") + ": " + cncFmt(chip, 3) + " mm\n" + t("Time", "সময়") + ": " + cncFmt(minutes, 1) + " min"
    }

    val help = t(
        "Shelf: tap a machine, a material or a bit, or drag it onto the job cards. Auto fills rpm, feed, plunge, depth per pass and step-over; typing in a box turns Auto off. When values do not fit, a red card says why; tap one of its buttons to mend it. The numbers of the lists are demo values (rules of thumb): check the chart of the maker of your bit before cutting.",
        "শেলফ: মেশিন, ম্যাটেরিয়াল বা বিটে ট্যাপ করুন, অথবা টেনে জবের কার্ডের উপর ছাড়ুন। অটো rpm, ফিড, প্লাঞ্জ, প্রতি পাসের গভীরতা ও স্টেপ-ওভার বসায়; কোনো ঘরে লিখলে অটো বন্ধ হয়। মান না মিললে লাল কার্ড কারণ বলে; তার বাটনে ট্যাপ করলে ঠিক হয়। তালিকার সংখ্যাগুলো ডেমো মান (সাধারণ নিয়ম): কাটার আগে আপনার বিটের কোম্পানির চার্ট মিলিয়ে নিন।",
    )
    val amber = GColors.Amber
    val ink = GColors.TextPrimary
    Box(Modifier.fillMaxSize().onGloballyPositioned { pageOrigin = it.positionInRoot() }) {
        Column(
            modifier = Modifier.fillMaxSize().background(GColors.Background)
                .pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToolHeader("CNC", onBack, help)
            PageWords("cnc", onPage)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CncPill(t("Router", "রাউটার"), Modifier.weight(1f), lit = !laser) { laser = false }
                    CncPill(t("Laser", "লেজার"), Modifier.weight(1f), lit = laser) { laser = true }
                }
                if (!laser) {
                    // The job: three cards; a card shows what is set and opens its shelf
                    Row(
                        Modifier.fillMaxWidth().onGloballyPositioned { jobOrigin = it.positionInRoot(); jobSize = it.size },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            Triple(t("MACHINE", "মেশিন"), machine.name, cncFmt(machine.maxRpm, 0) + " rpm"),
                            Triple(t("MATERIAL", "ম্যাটেরিয়াল"), t(material.en, material.bn), cncFmt(thick) + " mm"),
                            Triple(t("BIT", "বিট"), bit.name, t("chip", "চিপ") + " " + cncFmt(low, 3) + "–" + cncFmt(high, 3)),
                        ).forEachIndexed { i, card ->
                            Column(
                                Modifier.weight(1f).height(78.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface)
                                    .border(1.5.dp, if (shelf == i) amber else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { shelf = i }.padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(card.first, maxLines = 1, style = label(9, amber, FontWeight.Bold))
                                BasicText(card.second, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, ink, FontWeight.SemiBold))
                                BasicText(card.third, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(10, GColors.TextSecondary))
                            }
                        }
                    }
                    // The shelf of the open card
                    val names = when (shelf) { 0 -> CNC_MACHINES.map { it.name }; 1 -> CNC_MATERIALS.map { t(it.en, it.bn) }; else -> CNC_BITS.map { it.name } }
                    val chosen = when (shelf) { 0 -> machineAt; 1 -> materialAt; else -> bitAt }
                    fun pick(i: Int) { when (shelf) { 0 -> machineAt = i; 1 -> materialAt = i; else -> bitAt = i } }
                    BasicText(t("SHELF · tap, or drag onto the job", "শেলফ · ট্যাপ করুন, বা টেনে জবে ছাড়ুন"), style = label(10, GColors.TextSecondary, FontWeight.Bold))
                    names.indices.chunked(3).forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            line.forEach { i ->
                                CncShelfChip(
                                    names[i], chosen == i, onPick = { pick(i) },
                                    onCarry = { at -> if (at == null) carryText = null else { carryText = names[i]; carryAt = at } },
                                    onDrop = { at ->
                                        carryText = null
                                        val local = at - jobOrigin
                                        if (local.x >= 0f && local.y >= 0f && local.x <= jobSize.width && local.y <= jobSize.height) pick(i)
                                    },
                                )
                            }
                            repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }

                    // The live picture: the bit turns with the rpm, moves with the feed and goes down pass by pass
                    CncCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(t("Live cut", "লাইভ কাট"), modifier = Modifier.weight(1f), style = label(15, ink, FontWeight.Bold))
                            BasicText(cncFmt(now.rpm, 0) + " rpm · " + cncFmt(now.feed, 0) + " mm/min", style = label(11, GColors.TextSecondary))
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
                        BasicText(t("$passes passes of ${cncFmt(now.depth)} mm in ${cncFmt(thick)} mm", "${cncFmt(thick)} mm-এ ${cncFmt(now.depth)} mm করে $passes পাস"), style = label(11, GColors.TextSecondary))
                    }

                    CncCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(t("Feeds and speeds", "ফিড ও স্পিড"), modifier = Modifier.weight(1f), style = label(15, ink, FontWeight.Bold))
                            CncPill(if (auto) t("AUTO on", "অটো চালু") else t("AUTO off", "অটো বন্ধ"), lit = auto) { if (auto) typed(now) else auto = true }
                        }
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
                            CncValue(t("CUT LENGTH m", "কাটের দৈর্ঘ্য m"), lengthText, ink) { v -> lengthText = v }
                            CncShown(t("PASSES", "পাস"), passes.toString(), ink)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncShown(t("CHIP LOAD mm", "চিপ লোড mm"), cncFmt(chip, 3), if (chip > high * 1.02 || chip < low * 0.98) CncRed else amber)
                            CncShown(t("TIME", "সময়"), cncFmt(minutes, 1) + " min", ink)
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    // What does not fit, with the ways out
                    faults.forEach { fault ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CncRed.copy(alpha = 0.14f)).border(1.5.dp, CncRed, RoundedCornerShape(18.dp)).padding(14.dp),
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
                } else {
                    CncCard {
                        BasicText(t("Laser · demo values for a CO2 laser of about 80 W", "লেজার · প্রায় 80 W CO2 লেজারের ডেমো মান"), style = label(13, ink, FontWeight.Bold))
                        CNC_LASER.indices.chunked(2).forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.forEach { i -> CncPill(t(CNC_LASER[i].en, CNC_LASER[i].bn), Modifier.weight(1f), lit = laserAt == i) { laserAt = i } }
                                repeat(2 - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncShown(t("POWER", "পাওয়ার"), laserRow.power.toString() + " %", amber)
                            CncShown(t("SPEED", "স্পিড"), laserRow.speed.toString() + " mm/s", CncGreen)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CncShown(t("PASSES", "পাস"), laserRow.passes.toString(), ink)
                            CncShown(t("KERF", "কার্ফ"), cncFmt(laserRow.kerf) + " mm", ink)
                        }
                        BasicText(t("Start from these and run a small test cut: lasers of the same power differ.", "এখান থেকে শুরু করে ছোট একটা টেস্ট কাট দিন: একই পাওয়ারের লেজারও আলাদা আচরণ করে।"), style = label(11, GColors.TextSecondary))
                    }
                }
                PageShareRow("OneMate CNC", shareText)
                BasicText(
                    t("Demo values: rules of thumb, not the data of a maker. Check the chart of your bit and your machine before you cut.", "ডেমো মান: সাধারণ নিয়ম, কোনো কোম্পানির ডাটা নয়। কাটার আগে আপনার বিট ও মেশিনের চার্ট মিলিয়ে নিন।"),
                    style = label(11, amber, FontWeight.SemiBold),
                )
                ReferenceNoteCard()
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
