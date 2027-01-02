package com.lantechbd.onemate.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.EverydayMath

/** The pages of the new EVERYDAY tools (v0.1.450). [key] is "ev_" + the tile id. */
@Composable
internal fun EverydayToolScreen(key: String, onBack: () -> Unit) {
    val tile = EVERY_TILES.firstOrNull { "ev_" + it.id == key } ?: return
    // These pages have no result picture; an older one from another tool is cleared
    ReportResult(null)
    Column(
        Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(tApp(tile.full, tile.fullBn), onBack, null, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        Column(
            Modifier.weight(1f).fillMaxWidth().pageScroll().padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (tile.id) {
                "counter" -> CounterPage()
                "discount" -> DiscountPage()
                "compass" -> CompassPage()
                "bazaar" -> BazaarPage()
            }
        }
    }
}

private fun prefs(context: Context) = context.getSharedPreferences("everyday_tools", Context.MODE_PRIVATE)

@Composable
private fun Say(text: String, size: Int = 14, strong: Boolean = false, soft: Boolean = false, modifier: Modifier = Modifier) {
    BasicText(
        text, modifier = modifier,
        style = TextStyle(
            color = if (soft) GColors.TextSecondary else GColors.TextPrimary, fontSize = size.sp,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal, fontFamily = InterFamily, textAlign = TextAlign.Center,
        ),
    )
}

/** A soft blue button without a border (design rules of the light look). */
@Composable
private fun Soft(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(Kc.blueBg).clickable(onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, maxLines = 1, style = TextStyle(color = Kc.blueInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
}

@Composable
private fun CounterPage() {
    val context = LocalContext.current
    var count by remember { mutableStateOf(prefs(context).getInt("count", 0)) }
    fun set(v: Int) { count = v.coerceAtLeast(0); prefs(context).edit().putInt("count", count).apply() }
    Spacer(Modifier.height(20.dp))
    Say(count.toString(), 72, strong = true)
    Box(Modifier.size(190.dp).clip(CircleShape).background(Kc.blueBg).clickable { set(count + 1) }, contentAlignment = Alignment.Center) {
        SvgIcon(listOf("M12 7v10M7 12h10"), 72.dp, Kc.blueInk, 1.8f)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Soft("−1") { set(count - 1) }
        Soft(t("Reset", "রিসেট")) { val old = count; set(0); if (old > 0) Undo.say(t("The counter is at 0", "কাউন্টার ০ হয়েছে"), RESET_ICON) { set(old) } }
    }
}

/** v0.1.454: while nothing is typed a faint sample and its answer stand here, so the page never looks dead. */
@Composable
private fun DiscountPage() {
    var price by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf("") }
    var people by remember { mutableStateOf("") }
    val bn = UiSettings.shownBangla
    val demo = price.isEmpty() && percent.isEmpty() && people.isEmpty()
    Column(Modifier.fillMaxWidth()) {
        KCard(h = 13.0, v = 0.0) {
            Gap(13.0)
            KField(t("Price", "দাম"), price, "1200", Modifier.fillMaxWidth().padding(bottom = 9.dp), KeyboardType.Decimal, unit = t("Tk", "টাকা")) { price = it }
            Row(Modifier.fillMaxWidth().padding(bottom = 13.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                KField(t("Discount", "ছাড়"), percent, if (demo) "15" else "0", Modifier.weight(1f), KeyboardType.Decimal, unit = "%", tag = false) { percent = it }
                KField(t("Shared by", "কতজনে ভাগ"), people, if (demo) "4" else "1", Modifier.weight(1f), KeyboardType.Number, unit = t("people", "জন"), tag = false) { people = it.filter(Char::isDigit).take(4) }
            }
        }
        val p = if (demo) 1200.0 else price.toDoubleOrNull()
        val n = if (demo) 4 else people.toIntOrNull() ?: 1
        val result = if (p == null) null else EverydayMath.discount(p, if (demo) 15.0 else percent.toDoubleOrNull() ?: 0.0, n)
        fun tk(v: Double): String = money(java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP), bn) + t(" Tk", " টাকা")
        if (result == null) KNote(if (p == null) t("Write the price first.", "আগে দামটা লিখুন।") else t("Check the numbers.", "সংখ্যাগুলো দেখে নিন।"), Ki.edit, Kc.muted, top = 20.0)
        else KCard(h = 15.0, v = 15.0) {
            if (demo) Box(Modifier.padding(bottom = 6.dp)) { DemoTag() }
            Column(Modifier.fillMaxWidth().faint(demo)) {
                Tx(t("To pay", "দিতে হবে"), 13.0, color = Kc.muted, line = 18.0)
                Tx(tk(result.first), 30.0, 600, Kc.blue, line = 40.0, lines = 1)
                KRow(t("You save", "বাঁচল"), right = { Tx(tk(result.second), 15.0, 600, Kc.green) })
                if (n > 1) KRow(t("Each person", "প্রতিজন"), right = { Tx(tk(result.third), 15.0, 600) })
            }
        }
    }
}

@Composable
private fun CompassPage() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    var heading by remember { mutableStateOf(0f) }
    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val matrix = FloatArray(9)
                val angles = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                SensorManager.getOrientation(matrix, angles)
                heading = ((Math.toDegrees(angles[0].toDouble()) + 360.0) % 360.0).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
    if (sensor == null) { Say(t("This phone has no compass sensor.", "এই ফোনে কম্পাস সেন্সর নেই।")); return }
    val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    Say("${Math.round(heading) % 360}°  " + names[(Math.round(heading / 45f)) % 8], 40, strong = true)
    val ink = GColors.TextSecondary
    Canvas(Modifier.size(260.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.width / 2f - 4f
        drawCircle(Color(0xFFE3ECFD), r, c)
        rotate(-heading, c) {
            for (i in 0 until 36) rotate(i * 10f, c) {
                drawLine(ink, Offset(c.x, c.y - r), Offset(c.x, c.y - r + if (i % 9 == 0) 28f else 12f), if (i % 9 == 0) 6f else 3f, StrokeCap.Round)
            }
            // The red half of the needle points north, the blue half south
            drawLine(Color(0xFFD93025), c, Offset(c.x, c.y - r * 0.7f), 16f, StrokeCap.Round)
            drawLine(Color(0xFF2F6FDB), c, Offset(c.x, c.y + r * 0.7f), 16f, StrokeCap.Round)
        }
    }
    Say(t("Magnetic north. Keep the phone flat, away from metal and magnets.", "চৌম্বক উত্তর। ফোন সমতল রাখুন, লোহা ও চুম্বক থেকে দূরে।"), 13, soft = true)
}

@Composable
private fun BazaarPage() {
    val context = LocalContext.current
    // Each entry is "0|name" (to buy) or "1|name" (bought)
    val items = remember {
        mutableStateListOf<String>().apply { addAll((prefs(context).getString("bazaar", "") ?: "").split("\n").filter { it.length > 2 }) }
    }
    var text by remember { mutableStateOf("") }
    fun save() { prefs(context).edit().putString("bazaar", items.joinToString("\n")).apply() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        KField(t("Item and amount", "জিনিস ও পরিমাণ"), text, t("Rice 5 kg", "চাল ৫ কেজি"), Modifier.weight(1f), white = true) { text = it.replace("\n", " ") }
        Soft(t("Add", "যোগ")) { if (text.isNotBlank()) { items.add("0|" + text.trim()); text = ""; save() } }
    }
    // Before the first thing the list shows how it will look
    if (items.isEmpty()) listOf(t("Rice 5 kg", "চাল ৫ কেজি"), t("Lentil 1 kg", "ডাল ১ কেজি"), t("Oil 2 L", "তেল ২ লিটার")).forEachIndexed { i, name ->
        Row(Modifier.fillMaxWidth().calBox(RoundedCornerShape(12.dp)).padding(horizontal = 14.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).faint(true)) { Say((if (i == 0) "✓  " else "○  ") + name, 16, soft = i == 0) }
            if (i == 0) DemoTag()
        }
    }
    items.forEachIndexed { i, entry ->
        val bought = entry.startsWith("1|")
        Row(
            Modifier.fillMaxWidth().calBox(RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).height(48.dp).clickable { items[i] = (if (bought) "0|" else "1|") + entry.substring(2); save() }, contentAlignment = Alignment.CenterStart) {
                Say((if (bought) "✓  " else "○  ") + entry.substring(2), 16, soft = bought)
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { items.removeAt(i); save(); Undo.say(t("Taken off the list", "ফর্দ থেকে মুছে গেছে")) { items.add(i.coerceAtMost(items.size), entry); save() } }, contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M7 7l10 10M17 7L7 17"), 16.dp, GColors.TextSecondary, 2f)
            }
        }
    }
}
