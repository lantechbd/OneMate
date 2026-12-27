package com.lantechbd.onemate.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.NetLab
import com.lantechbd.onemate.engine.AlgoSteps
import com.lantechbd.onemate.engine.OledBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Four Programmer-mode pages: image to OLED bytes (P25), sorting animation (P28), request / DNS / certificate (P34, P35), device info (P40).

/** The shell every page shares: the tool covers the calculator, so touches stop here; the page scrolls under its header. */
@Composable
private fun ProgPage(title: String, onBack: () -> Unit, help: String?, body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    // These pages have no picture; an older one from another tool is cleared
    ReportResult(null)
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(title, onBack, help, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = body)
    }
}

/** A line of answer: a small label over a value; a tap copies the value. */
@Composable
private fun CopyRow(name: String, value: String, copied: String, onCopy: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onCopy)) {
        BasicText(name + (if (copied == name) "  ✓ " + t("copied", "কপি হয়েছে") else ""), style = label(13, if (copied == name) GColors.AmberText else GColors.TextSecondary, FontWeight.SemiBold))
        BasicText(value, style = label(15, GColors.TextPrimary, FontWeight.Medium))
    }
}

// ---------- P25 image to OLED bytes ----------

/** A picture from the gallery as the C array of a small monochrome display: size, brightness limit, invert and byte order are chosen here. */
@Composable
internal fun OledScreen(onBack: () -> Unit, help: String? = null) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var bmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var size by remember { mutableStateOf(0) }
    var level by remember { mutableStateOf(2) }
    var invert by remember { mutableStateOf(0) }
    var order by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("image") }
    var copied by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) PhotoUtil.loadBitmap(context, uri)?.let { bmp = it; copied = false }
    }
    val sizes = OledBytes.SIZES
    val limits = listOf(30, 40, 50, 60, 70)
    // The gray value of every pixel of the picture, transparent parts counted as white
    val gray = remember(bmp) {
        bmp?.let { b ->
            val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            IntArray(px.size) { i ->
                val c = px[i]; val a = (c ushr 24) and 255
                val g = (((c shr 16) and 255) * 299 + ((c shr 8) and 255) * 587 + (c and 255) * 114) / 1000
                (g * a + 255 * (255 - a)) / 255
            }
        }
    }
    val w = sizes[size].first; val h = sizes[size].second
    val mono = remember(gray, size, level, invert) {
        val g = gray; val b = bmp
        if (g == null || b == null) null else OledBytes.toMono(g, b.width, b.height, w, h, limits[level] * 255 / 100, invert == 1)
    }
    val bytes = remember(mono, order) {
        mono?.let { when (order) { 0 -> OledBytes.pages(it, w, h); 1 -> OledBytes.rowsMsb(it, w, h); else -> OledBytes.rowsLsb(it, w, h) } }
    }
    val code = remember(bytes, name) { bytes?.let { OledBytes.cArray(name, it, w, h) } }
    ProgPage(t("Image to OLED bytes", "ছবি থেকে OLED বাইট"), onBack, help) {
        BasicText(t("Choose a picture; it is fitted inside the display and turned into black and white. Everything stays on this phone.", "একটি ছবি বাছুন; ডিসপ্লের মাপে বসিয়ে সাদা-কালো করা হয়। সবকিছু এই ফোনেই থাকে।"), style = label(13))
        RefButton(if (bmp == null) t("Choose a picture", "ছবি বাছুন") else t("Choose another picture", "অন্য ছবি বাছুন"), { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
        ToolChips(sizes.map { it.first.toString() + "×" + it.second }, size) { size = it; copied = false }
        ToolChips(limits.map { t("Light ", "আলো ") + it + " %" }, level) { level = it; copied = false }
        ToolChips(listOf(t("Normal", "স্বাভাবিক"), t("Inverted", "উল্টো")), invert) { invert = it; copied = false }
        ToolChips(listOf(t("Pages (SSD1306)", "পেজ (SSD1306)"), t("Rows MSB", "সারি MSB"), t("Rows LSB (XBM)", "সারি LSB (XBM)")), order) { order = it; copied = false }
        RefField(name, { name = it; copied = false }, t("Array name", "অ্যারের নাম"))
        if (mono != null) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(w / h.toFloat()).clip(RoundedCornerShape(6.dp)).background(Color.Black)) {
                val cell = this.size.width / w
                for (y in 0 until h) for (x in 0 until w) if (mono[y * w + x]) drawRect(Color.White, Offset(x * cell, y * cell), Size(cell, cell))
            }
            RefButton(if (copied) t("Copied ✓", "কপি হয়েছে ✓") else t("Copy the C array", "C অ্যারে কপি করুন"), { clipboard.setText(AnnotatedString(code ?: "")); copied = true })
            RefCard { BasicText(code ?: "", style = label(12, GColors.TextPrimary)) }
            BasicText(t("Pages: 8 pixels of a column per byte, lowest bit on top (SSD1306, SH1106). Rows MSB: leftmost pixel in the top bit (Adafruit drawBitmap).", "পেজ: কলামের ৮ পিক্সেল প্রতি বাইটে, নিচের বিট ওপরে (SSD1306, SH1106)। সারি MSB: বাঁ-পিক্সেল সর্বোচ্চ বিটে (Adafruit drawBitmap)।"), style = label(12))
        }
    }
}

// ---------- P28 sorting animation ----------

/** Bars that move as a sorting method works: step, play, speed, and the counts of compares and moves. */
@Composable
internal fun AlgoScreen(onBack: () -> Unit, help: String? = null) {
    var kind by remember { mutableStateOf(0) }
    var count by remember { mutableStateOf(1) }
    var seed by remember { mutableStateOf(1L) }
    var pos by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(1) }
    val counts = listOf(8, 16, 24, 32)
    val steps = remember(kind, count, seed) { AlgoSteps.run(kind, AlgoSteps.random(counts[count], seed)) }
    val last = steps.size - 1
    val delays = listOf(400L, 120L, 30L)
    LaunchedEffect(playing, pos, speed, steps) {
        if (playing) { delay(delays[speed]); if (pos < last) pos += 1 else playing = false }
    }
    val st = steps[pos.coerceIn(0, last)]
    ProgPage(t("Algorithm animation", "অ্যালগরিদম অ্যানিমেশন"), onBack, help) {
        ToolChips(listOf(t("Bubble", "বাবল"), t("Selection", "সিলেকশন"), t("Insertion", "ইনসারশন"), t("Quick", "কুইক"), t("Merge", "মার্জ")), kind) { kind = it; pos = 0; playing = false }
        ToolChips(counts.map { it.toString() + t(" bars", " বার") }, count) { count = it; pos = 0; playing = false }
        Canvas(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Surface)) {
            val n = st.data.size; val gap = 3f; val bw = (size.width - gap * (n + 1)) / n; val top = size.height - 8f
            val finished = pos >= last
            for (i in 0 until n) {
                val hh = (top - 8f) * st.data[i] / n
                val c = if (finished) GColors.Receive else if (i == st.a || i == st.b) GColors.Amber else GColors.TextSecondary
                drawRect(c, Offset(gap + i * (bw + gap), top - hh), Size(bw, hh))
            }
        }
        BasicText(
            (if (pos >= last) t("Sorted", "সাজানো শেষ") else when (st.note) { "compare" -> t("Comparing the two bars", "দুটি বার তুলনা"); "swap" -> t("Swapping them", "বদলাবদলি"); "write" -> t("Writing a value", "মান লেখা হচ্ছে"); else -> t("Start", "শুরু") }) +
                "   ·   " + t("compares ", "তুলনা ") + st.compares + "   ·   " + t("moves ", "বদল ") + st.moves,
            style = label(14, GColors.TextPrimary, FontWeight.Medium),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefButton("⏮", { pos = 0; playing = false }, Modifier.weight(1f), filled = false)
            RefButton("◀", { pos = (pos - 1).coerceAtLeast(0); playing = false }, Modifier.weight(1f), filled = false)
            RefButton(if (playing) "⏸" else "▶", { if (pos >= last) pos = 0; playing = !playing }, Modifier.weight(1.4f))
            RefButton("▶|", { pos = (pos + 1).coerceAtMost(last); playing = false }, Modifier.weight(1f), filled = false)
        }
        ToolChips(listOf(t("Slow", "ধীর"), t("Normal", "মাঝারি"), t("Fast", "দ্রুত")), speed) { speed = it }
        RefButton(t("New random bars", "নতুন এলোমেলো বার"), { seed += 1L; pos = 0; playing = false }, filled = false)
        BasicText(t("Step ", "ধাপ ") + pos + " / " + last + t(". Amber bars are the two being looked at. Worst-case cost: bubble, selection, insertion n²; quick n² (usually n log n); merge n log n.", "। অ্যাম্বার বার দুটি এখন দেখা হচ্ছে। সবচেয়ে খারাপ খরচ: বাবল, সিলেকশন, ইনসারশন n²; কুইক n² (সাধারণত n log n); মার্জ n log n।"), style = label(12))
    }
}

// ---------- P34 API tester, P35 DNS and SSL ----------

/** Three small network checks the user starts by hand: a request, a name lookup and a certificate. */
@Composable
internal fun NetLabScreen(onBack: () -> Unit, help: String? = null) {
    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableStateOf(0) }
    var method by remember { mutableStateOf(0) }
    var address by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var run by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var out by remember { mutableStateOf<NetLab.Out?>(null) }
    var copied by remember { mutableStateOf("") }
    val methods = listOf("GET", "HEAD", "POST", "PUT", "DELETE")
    LaunchedEffect(run) {
        if (run > 0) {
            busy = true
            val m = methods[method]; val a = address; val hd = headers; val b = body; val tb = tab
            out = withContext(Dispatchers.IO) { if (tb == 0) NetLab.api(m, a, hd, b) else if (tb == 1) NetLab.dns(a) else NetLab.ssl(a) }
            busy = false
        }
    }
    ProgPage(t("API · DNS · SSL", "API · DNS · SSL"), onBack, help) {
        ToolChips(listOf(t("API test", "API টেস্ট"), "DNS", "SSL"), tab) { tab = it; out = null; copied = "" }
        BasicText(
            when (tab) {
                0 -> t("Sends one request to the address you type, with the headers and body you type. Redirects are shown, not followed.", "আপনার লেখা ঠিকানায় আপনার লেখা হেডার ও বডিসহ একটি অনুরোধ যায়। রিডাইরেক্ট দেখানো হয়, অনুসরণ করা হয় না।")
                1 -> t("Finds the IP addresses of a host name.", "হোস্ট নামের IP ঠিকানা খোঁজে।")
                else -> t("Shows the certificate a server presents (port 443, or type host:port) and whether this phone trusts it.", "সার্ভারের সার্টিফিকেট (পোর্ট ৪৪৩, বা host:port লিখুন) ও ফোন সেটি বিশ্বাস করে কি না দেখায়।")
            }, style = label(13),
        )
        RefField(address, { address = it }, if (tab == 0) "https://api.github.com" else "example.com")
        if (tab == 0) {
            ToolChips(methods, method) { method = it }
            RefField(headers, { headers = it }, t("Headers, one per line: Name: value", "হেডার, প্রতি লাইনে একটি: Name: value"), Modifier.height(84.dp), singleLine = false, tall = true)
            if (method == 2 || method == 3) RefField(body, { body = it }, t("Body (for example JSON)", "বডি (যেমন JSON)"), Modifier.height(84.dp), singleLine = false, tall = true)
        }
        RefButton(if (busy) t("Working…", "কাজ চলছে…") else t("Run", "চালান"), { if (!busy) run += 1 }, enabled = !busy)
        val o = out
        if (o != null) {
            if (o.error != null) BasicText(o.error, style = label(15, GColors.Give, FontWeight.Medium))
            for ((k, v) in o.rows) CopyRow(k, v, copied) { clipboard.setText(AnnotatedString(v)); copied = k }
        }
        BasicText(t("Only what you type goes to the address you type; nothing is kept. Plain http is blocked by Android: use https.", "শুধু আপনার লেখা জিনিস আপনার লেখা ঠিকানায় যায়; কিছু রাখা হয় না। সাধারণ http অ্যান্ড্রয়েড আটকায়: https ব্যবহার করুন।"), style = label(12))
    }
}

// ---------- P40 device info ----------

/** The facts the phone gives an app without any permission: model, Android version, memory, storage, screen and battery. No identifiers. */
@Composable
internal fun DeviceInfoScreen(onBack: () -> Unit, help: String? = null) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf("") }
    val rows = remember { deviceRows(context) }
    ProgPage(t("Device info", "ডিভাইস তথ্য"), onBack, help) {
        for ((k, v) in rows) CopyRow(k, v, copied) { clipboard.setText(AnnotatedString(v)); copied = k }
        BasicText(t("Tap a line to copy it. Nothing here identifies you, and nothing is sent anywhere.", "কপি করতে লাইনে ট্যাপ করুন। এখানে আপনাকে চেনার মতো কিছু নেই, কিছু কোথাও পাঠানোও হয় না।"), style = label(12))
    }
}

private fun gb(bytes: Long) = String.format(java.util.Locale.US, "%.2f GB", bytes / 1073741824.0)

private fun deviceRows(context: android.content.Context): List<Pair<String, String>> {
    val rows = ArrayList<Pair<String, String>>()
    rows += "model" to (android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)
    rows += "device · board · hardware" to (android.os.Build.DEVICE + " · " + android.os.Build.BOARD + " · " + android.os.Build.HARDWARE)
    rows += "Android" to (android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")")
    rows += "security patch" to android.os.Build.VERSION.SECURITY_PATCH
    rows += "CPU ABIs · cores" to (android.os.Build.SUPPORTED_ABIS.joinToString(", ") + " · " + Runtime.getRuntime().availableProcessors())
    try {
        val mi = android.app.ActivityManager.MemoryInfo()
        (context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(mi)
        rows += "memory (RAM) total · free now" to (gb(mi.totalMem) + " · " + gb(mi.availMem))
    } catch (e: Exception) { /* the value is simply left out */ }
    try {
        val fs = android.os.StatFs(android.os.Environment.getDataDirectory().path)
        rows += "storage total · free" to (gb(fs.totalBytes) + " · " + gb(fs.availableBytes))
    } catch (e: Exception) { /* the value is simply left out */ }
    val dm = context.resources.displayMetrics
    rows += "screen (pixels)" to (dm.widthPixels.toString() + " × " + dm.heightPixels)
    rows += "screen (dp) · density" to (Math.round(dm.widthPixels / dm.density).toString() + " × " + Math.round(dm.heightPixels / dm.density) + " dp · " + dm.densityDpi + " dpi (×" + String.format(java.util.Locale.US, "%.2f", dm.density) + ")")
    try {
        @Suppress("DEPRECATION")
        val hz = (context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.refreshRate
        rows += "refresh rate" to (String.format(java.util.Locale.US, "%.0f", hz) + " Hz")
    } catch (e: Exception) { /* the value is simply left out */ }
    rows += "font scale · language · time zone" to (String.format(java.util.Locale.US, "%.2f", context.resources.configuration.fontScale) + " · " + java.util.Locale.getDefault().toLanguageTag() + " · " + java.util.TimeZone.getDefault().id)
    try {
        val bi = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        if (bi != null) {
            val lv = bi.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1); val sc = bi.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
            val tp = bi.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0
            val plugged = bi.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) != 0
            rows += "battery" to ((if (lv >= 0) (lv * 100 / sc).toString() + " %" else "?") + " · " + (if (plugged) "charging or plugged" else "on battery") + " · " + String.format(java.util.Locale.US, "%.1f", tp) + " °C")
        }
    } catch (e: Exception) { /* the value is simply left out */ }
    try {
        val v = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        rows += "this app" to ("OneMate " + v)
    } catch (e: Exception) { /* the value is simply left out */ }
    return rows
}
