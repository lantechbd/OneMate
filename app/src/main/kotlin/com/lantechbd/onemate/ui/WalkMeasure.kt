package com.lantechbd.onemate.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableLongStateOf
import com.lantechbd.onemate.engine.GeoFix
import com.lantechbd.onemate.engine.WalkRecord
import com.lantechbd.onemate.engine.MoreScenes
import com.lantechbd.onemate.engine.Scene
import com.lantechbd.onemate.engine.Shape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.MeasureMath

/** The saved walks are kept on this phone: one line of the index per walk, and its points as CSV text. */
private object WalkStore {
    private const val PREFS = "onemate_walks"

    class Saved(val id: Long, val name: String, val csv: String)

    fun load(context: Context): List<Saved> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = (p.getString("ids", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }
        return ids.mapNotNull { id -> p.getString("csv$id", null)?.let { Saved(id, p.getString("name$id", "") ?: "", it) } }
    }

    fun add(context: Context, name: String, fixes: List<GeoFix>) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = System.currentTimeMillis()
        val ids = (p.getString("ids", "") ?: "").split(',').filter { it.isNotEmpty() }
        p.edit().putString("ids", (listOf(id.toString()) + ids).take(50).joinToString(",")).putString("name$id", name).putString("csv$id", WalkRecord.csv(fixes)).apply()
    }

    fun remove(context: Context, id: Long) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = (p.getString("ids", "") ?: "").split(',').filter { it.isNotEmpty() && it != id.toString() }
        p.edit().putString("ids", ids.joinToString(",")).remove("name$id").remove("csv$id").apply()
    }
}

/** Shares a text file (GPX, CSV) through the phone's share sheet. */
private fun shareFile(context: Context, name: String, mime: String, text: String) {
    try {
        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
        val file = java.io.File(dir, name)
        file.writeText(text)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mime
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(send, null))
    } catch (ex: Exception) {
        android.widget.Toast.makeText(context, t("Could not share the file.", "ফাইল শেয়ার করা যায়নি।"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

/**
 * Long distances by walking: the phone's GPS adds up the steps of the walk. Good for fields, roads and plots;
 * a few metres of error is normal, so it is not for short things. Every walk can be saved with its distance, time,
 * speed and path, shown again later, and exported as CSV or GPX.
 */
@Composable
internal fun WalkMeasure(onUse: (String) -> Unit) {
    val context = LocalContext.current
    var permitted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permitted = it }
    var running by remember { mutableStateOf(false) }
    var accuracy by remember { mutableStateOf<Float?>(null) }
    val fixes = remember { mutableStateListOf<GeoFix>() }
    var unit by remember { mutableIntStateOf(MeasureMath.unitIndex(UiSettings.lengthUnit)) }
    var last by remember { mutableStateOf<Location?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var saved by remember { mutableStateOf(WalkStore.load(context)) }
    var showing by remember { mutableStateOf<Long?>(null) }

    // The clock of the walk ticks every second while it runs
    LaunchedEffect(running) {
        while (running) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }

    DisposableEffect(running, permitted) {
        var manager: LocationManager? = null
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                accuracy = loc.accuracy
                // A weak fix is skipped; tiny moves inside the error of the fix (standing still) are not counted
                if (loc.accuracy > 25f) return
                val prev = last
                if (prev == null) {
                    last = loc
                    fixes.add(GeoFix(loc.latitude, loc.longitude, System.currentTimeMillis(), loc.accuracy.toDouble()))
                    return
                }
                val step = MeasureMath.haversine(prev.latitude, prev.longitude, loc.latitude, loc.longitude)
                if (step >= Math.max(2.0, loc.accuracy / 2.0)) {
                    last = loc
                    fixes.add(GeoFix(loc.latitude, loc.longitude, System.currentTimeMillis(), loc.accuracy.toDouble()))
                }
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Kept for older Android versions")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        if (running && permitted) {
            try {
                manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                @SuppressLint("MissingPermission")
                val unused = manager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener, Looper.getMainLooper())
            } catch (ex: Exception) {
                running = false
            }
        }
        onDispose { try { manager?.removeUpdates(listener) } catch (ex: Exception) { /* nothing to remove */ } }
    }

    val list = fixes.toList()
    val metres = WalkRecord.distance(list)
    val elapsed = if (startedAt > 0L) (if (running) now else (list.lastOrNull()?.timeMs ?: now)) - startedAt else 0L
    val speed = if (elapsed > 0L) metres / (elapsed / 1000.0) * 3.6 else 0.0

    val full = ArFull.on
    FullScreenBars(full)
    DisposableEffect(Unit) { onDispose { ArFull.on = false } }
    // The how-to card is only needed before the walk: Start hides it, and "?" brings it back
    var helpOpen by remember { mutableStateOf(true) }
    var unitOpen by remember { mutableStateOf(false) }
    LaunchedEffect(running) { if (running) helpOpen = false }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    if (!full && helpOpen && !running) {
    // The steps in plain words
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        BasicText(t("How to measure by walking", "হেঁটে মাপার নিয়ম"), style = label(14, GColors.TextPrimary, FontWeight.Bold))
        BasicText(t("1. Go outdoors and wait until the signal below says Good.", "১. খোলা জায়গায় যান, নিচের সিগন্যাল Good না হওয়া পর্যন্ত অপেক্ষা করুন।"), style = label(13, GColors.TextSecondary))
        BasicText(t("2. Press Start and walk along the line at a steady pace.", "২. Start চেপে রেখার ধার ধরে সমান গতিতে হাঁটুন।"), style = label(13, GColors.TextSecondary))
        BasicText(t("3. At the end press Stop, then Save to keep this walk.", "৩. শেষে Stop চাপুন, তারপর Save করলে এই হাঁটা জমা থাকবে।"), style = label(13, GColors.TextSecondary))
    }
    }
    if (!full && !helpOpen && !running) RefChip("?  " + t("How to measure", "কীভাবে মাপবেন"), false) { helpOpen = true }
    if (!permitted) {
        BasicText(t("Location is used only while this tool is open, only to add up the distance. It is not sent anywhere.", "লোকেশন শুধু এই টুল খোলা থাকলে, শুধু দূরত্ব যোগ করতে ব্যবহার হয়। কোথাও পাঠানো হয় না।"), style = label(13, GColors.TextSecondary))
        RefButton(t("Allow location", "লোকেশনের অনুমতি দিন"), { ask.launch(Manifest.permission.ACCESS_FINE_LOCATION) })
    } else {
        // Signal meter: three bars from the accuracy of the last fix
        val acc = accuracy
        val level = if (acc == null) 0 else if (acc <= 8f) 3 else if (acc <= 15f) 2 else 1
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                for (i in 1..3) Box(Modifier.width(8.dp).height((8 + i * 7).dp).clip(RoundedCornerShape(2.dp)).background(if (i <= level) GColors.Amber else GColors.SurfaceHigh))
            }
            BasicText(
                when (level) {
                    0 -> t("Waiting for GPS…", "জিপিএসের অপেক্ষা…")
                    3 -> t("Signal: Good (±", "সিগন্যাল: ভালো (±") + Math.round(acc!!) + " m)"
                    2 -> t("Signal: Fair (±", "সিগন্যাল: মোটামুটি (±") + Math.round(acc!!) + " m)"
                    else -> t("Signal: Weak (±", "সিগন্যাল: দুর্বল (±") + Math.round(acc!!) + t(" m): go to an open place", " m): খোলা জায়গায় যান")
                },
                style = label(13, GColors.TextSecondary),
            )
        }
        BasicText(lengthShown(metres, unit), style = label(34, GColors.AmberText, FontWeight.Bold))
        BasicText(
            t("Time ", "সময় ") + WalkRecord.durationText(elapsed) + "  ·  " + t("Speed ", "গতি ") + plainNumber(speed) + " km/h  ·  " + list.size + " " + t("points", "বিন্দু"),
            style = label(13, GColors.TextSecondary),
        )
        if (!full) UnitPicker(unit) { unit = it } else {
            RefChip(MeasureMath.UNITS[unit].first + " ▾", unitOpen) { unitOpen = !unitOpen }
            if (unitOpen) UnitPicker(unit) { unit = it; unitOpen = false }
        }
        // The path so far, drawn like a small map
        if (list.size >= 2) {
            val scene = remember(list.size, unit, UiSettings.shownDark) {
                val path = WalkRecord.thin(WalkRecord.localPath(list), 80)
                MoreScenes.track(path, UiSettings.shownDark, MeasureMath.UNITS[unit].first, MeasureMath.UNITS[unit].second.let { 1000.0 / it })?.let { Scene(904.0, 420.0, 0, it) }
            }
            if (scene != null) WalkTrack(scene, tall = full)
        }
        if (!running && list.size >= 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RefButton(t("Save this walk", "এই হাঁটা সেভ করুন"), {
                    val name = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(list.first().timeMs))
                    WalkStore.add(context, name, list)
                    saved = WalkStore.load(context)
                    android.widget.Toast.makeText(context, t("Saved in the list below", "নিচের তালিকায় রাখা হয়েছে"), android.widget.Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Use in the calculator", "ক্যালকুলেটরে নিন"), { onUse(plainNumber(MeasureMath.inUnit(metres * 1000.0, unit))) }, modifier = Modifier.weight(1f), filled = false)
            }
            PicturePeek()
            ReportResult(com.lantechbd.onemate.ui.ResultData(
                t("Measure", "মাপ"), t("Walk (GPS)", "হাঁটা (জিপিএস)"),
                listOf(t("Time", "সময়") to WalkRecord.durationText(elapsed), t("Points", "বিন্দু") to list.size.toString()),
                listOf(t("Distance", "দূরত্ব") to lengthShown(metres, unit), t("Speed", "গতি") to plainNumber(speed) + " km/h", t("Error about", "ভুল প্রায়") to "± " + plainNumber(WalkRecord.errorMetres(list)) + " m"),
                null, emptyList(),
                listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                    t("Path", "পথ") to { dark -> MoreScenes.track(WalkRecord.thin(WalkRecord.localPath(list), 80), dark, MeasureMath.UNITS[unit].first, 1000.0 / MeasureMath.UNITS[unit].second) },
                ),
            ))
        }
        }
    // Saved walks
    if (!full && saved.isNotEmpty()) {
        BasicText(t("Saved walks", "সেভ করা হাঁটা"), style = label(15, GColors.TextPrimary, FontWeight.Bold))
        saved.forEach { w ->
            val pts = WalkRecord.fromCsv(w.csv)
            val d = WalkRecord.distance(pts)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(w.name, style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
                BasicText(
                    lengthShown(d, unit) + "  ·  " + WalkRecord.durationText(WalkRecord.durationMs(pts)) + "  ·  " + plainNumber(WalkRecord.speedKmh(pts)) + " km/h  ·  " + pts.size + " " + t("points", "বিন্দু"),
                    style = label(13, GColors.TextSecondary),
                )
                Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RefChip(if (showing == w.id) t("Hide path", "পথ লুকান") else t("Show path", "পথ দেখান"), showing == w.id) { showing = if (showing == w.id) null else w.id }
                    // v0.1.455: the path and its numbers on one page
                    if (pts.size >= 2) RefChip("PDF", false) {
                        val track = MoreScenes.track(WalkRecord.thin(WalkRecord.localPath(pts), 80), false, MeasureMath.UNITS[unit].first, 1000.0 / MeasureMath.UNITS[unit].second)
                        if (track != null) {
                            val ink = 0xFF22252B.toInt()
                            val words = lengthShown(d, unit) + "  ·  " + WalkRecord.durationText(WalkRecord.durationMs(pts)) + "  ·  " + plainNumber(WalkRecord.speedKmh(pts)) + " km/h"
                            val page = Scene(904.0, 520.0, 0xFFFFFFFF.toInt(), track + Shape.Label(452.0, 458.0, w.name, 26.0, ink, true, 1) + Shape.Label(452.0, 494.0, words, 22.0, ink, false, 1))
                            ExportKit.share(context, w.name, ExportFormat.PDF, ExportKit.bytes(ExportFormat.PDF, page, "", ""))
                        }
                    }
                    RefChip("CSV", false) { shareFile(context, "walk-" + w.id + ".csv", "text/csv", w.csv) }
                    RefChip("GPX", false) { shareFile(context, "walk-" + w.id + ".gpx", "application/gpx+xml", WalkRecord.gpx(pts, w.name)) }
                    RefChip(t("Use", "নিন"), false) { onUse(plainNumber(MeasureMath.inUnit(d * 1000.0, unit))) }
                    RefChip(t("Delete", "মুছুন"), false) { WalkStore.remove(context, w.id); saved = WalkStore.load(context); if (showing == w.id) showing = null }
                }
                if (showing == w.id && pts.size >= 2) {
                    val scene = MoreScenes.track(WalkRecord.thin(WalkRecord.localPath(pts), 80), UiSettings.shownDark, MeasureMath.UNITS[unit].first, 1000.0 / MeasureMath.UNITS[unit].second)?.let { Scene(904.0, 420.0, 0, it) }
                    if (scene != null) WalkTrack(scene)
                }
            }
        }
    }
    }
    if (permitted) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefButton(
                if (running) t("Stop", "থামান") else t("Start", "শুরু করুন"),
                {
                    if (!running) {
                        if (list.isEmpty()) { startedAt = System.currentTimeMillis(); now = startedAt }
                    }
                    running = !running
                },
                modifier = Modifier.weight(1f),
            )
            RefButton(t("Reset", "রিসেট"), { running = false; fixes.clear(); last = null; startedAt = 0L }, modifier = Modifier.weight(1f), filled = false)
            if (full) RefChip(t("Exit", "বের হন"), false) { ArFull.on = false }
            else Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color(0x33808080)).clickable { ArFull.on = true },
                contentAlignment = Alignment.Center,
            ) { BasicText("⛶", style = label(20, GColors.TextPrimary, FontWeight.Medium)) }
        }
    }
    }

}

/** The drawing of a walk (a scene) on the screen. */
@Composable
internal fun WalkTrack(scene: Scene, tall: Boolean = false) {
    val zoom = rememberZoomState()
    var pan by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Box(Modifier.fillMaxWidth().height(if (tall) 400.dp else 260.dp).clip(RoundedCornerShape(14.dp))) {
        Canvas(
            Modifier.fillMaxSize().mouseGrab().pinchZoom(zoom).pointerInput(zoom.hand) {
                if (zoom.hand) detectDragGestures { change, amount -> change.consume(); pan += amount }
            },
        ) {
            val k = minOf(size.width / scene.width.toFloat(), size.height / scene.height.toFloat())
            drawIntoCanvas { c ->
                c.nativeCanvas.save()
                // Hand tool: move the picture; zoom: scale it about the middle
                c.nativeCanvas.translate(pan.x, pan.y)
                c.nativeCanvas.scale(zoom.scale, zoom.scale, size.width / 2f, size.height / 2f)
                c.nativeCanvas.translate((size.width - scene.width.toFloat() * k) / 2f, 0f)
                SceneDraw.draw(c.nativeCanvas, scene, k)
                c.nativeCanvas.restore()
            }
        }
        ZoomBar(zoom, Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp))
    }
}

private fun plainNumber(v: Double): String =
    if (v.isNaN() || v.isInfinite()) "" else java.math.BigDecimal(v).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun lengthShown(metres: Double, unit: Int): String = plainNumber(MeasureMath.inUnit(metres * 1000.0, unit)) + " " + MeasureMath.UNITS[unit].first
