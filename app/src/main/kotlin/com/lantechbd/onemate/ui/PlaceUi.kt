package com.lantechbd.onemate.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.lantechbd.onemate.data.AutoPlace
import com.lantechbd.onemate.data.Geo
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.engine.Districts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// ---------------------------------------------------------------------------------------------
// v0.1.454 (sample B2): the place finds itself. Used by the Islamic page and by the Weather page.
// ---------------------------------------------------------------------------------------------

/**
 * The search for the place of the phone. While [auto] is on it runs by itself when the page opens and when the user comes back to it.
 * The answer starts it by hand: it asks for the permission, and when Location is off it opens the small window of Google that
 * switches it on. [onSpot] gets every place that was found. Only the approximate place is asked for, and only while the page is open.
 */
@Composable
internal fun rememberPlaceSearch(auto: Boolean, onSpot: (AutoPlace.Spot) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun find(force: Boolean) { scope.launch { AutoPlace.find(context, force)?.let(onSpot) } }
    val switched = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { scope.launch { delay(600L); AutoPlace.find(context, true)?.let(onSpot) } }
    fun switchOn() {
        scope.launch {
            try {
                val need = LocationSettingsRequest.Builder().addLocationRequest(LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10_000L).build()).setAlwaysShow(true).build()
                LocationServices.getSettingsClient(context).checkLocationSettings(need).await()
                AutoPlace.find(context, true)?.let(onSpot)
            } catch (ex: CancellationException) { throw ex } catch (ex: ResolvableApiException) {
                try { switched.launch(IntentSenderRequest.Builder(ex.resolution).build()) } catch (e: Exception) { openLocationSettings(context) }
            } catch (ex: Exception) { openLocationSettings(context) }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) AutoPlace.state = AutoPlace.State.DENIED else if (Geo.isOn(context)) find(true) else { AutoPlace.state = AutoPlace.State.OFF; switchOn() }
    }
    fun look() {
        when {
            Geo.hasPermission(context) -> find(false)
            // The question is shown by itself only once; later the user presses the button
            !AutoPlace.asked(context) -> { AutoPlace.noteAsked(context); ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            else -> AutoPlace.state = AutoPlace.State.DENIED
        }
    }
    LaunchedEffect(auto) { if (auto) look() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, auto) {
        // Back from the phone's settings: Location may be on now
        val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME && auto && Geo.hasPermission(context) && AutoPlace.state != AutoPlace.State.SEARCHING) find(false) }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    return {
        if (!Geo.hasPermission(context)) { AutoPlace.noteAsked(context); ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
        else if (!Geo.isOn(context)) { AutoPlace.state = AutoPlace.State.OFF; switchOn() } else find(true)
    }
}

private fun openLocationSettings(context: Context) { try { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (ex: Exception) { } }

/** The page of this app in the phone's settings, for a permission that was refused for good. */
internal fun openAppSettings(context: Context) {
    try { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) } catch (ex: Exception) { }
}

/** The search for the Islamic page: the nearest of the 64 districts, or abroad the place itself. */
@Composable
internal fun rememberLocate(auto: Boolean = false): () -> Unit {
    val context = LocalContext.current
    return rememberPlaceSearch(auto) { spot ->
        val s = IslamStore.settings
        val (near, km) = Districts.nearest(spot.lat, spot.lon)
        val next = if (km < 70.0) s.copy(district = near, phonePlace = false, known = true, auto = true) else s.copy(phonePlace = true, lat = spot.lat, lon = spot.lon, known = true, auto = true)
        if (next != s) IslamStore.save(context, next)
    }
}

/** "just now", "12 minutes ago". */
internal fun agoText(at: Long, bn: Boolean = calBn): String {
    val m = ((System.currentTimeMillis() - at) / 60_000L).coerceAtLeast(0L).toInt()
    return when {
        m < 10 -> if (bn) "একটু আগে" else "just now"
        m < 60 -> if (bn) "${dg(m, true)} মিনিট আগে" else "$m minutes ago"
        m < 1440 -> (m / 60).let { if (bn) "${dg(it, true)} ঘণ্টা আগে" else if (it == 1) "1 hour ago" else "$it hours ago" }
        else -> (m / 1440).let { if (bn) "${dg(it, true)} দিন আগে" else if (it == 1) "1 day ago" else "$it days ago" }
    }
}

/** A small turning ring. */
@Composable
internal fun Spinner(size: Int = 17, ink: Color = Kc.blue) {
    var turn by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { delay(40L); turn = (turn + 14f) % 360f } }
    Canvas(Modifier.size(size.dp)) {
        val w = size.dp.toPx() * 0.13f
        val box = Size(this.size.width - w, this.size.height - w)
        drawArc(ink.copy(alpha = 0.18f), 0f, 360f, false, Offset(w / 2f, w / 2f), box, style = Stroke(w))
        drawArc(ink, turn - 90f, 100f, false, Offset(w / 2f, w / 2f), box, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** A grey bar where a word will stand soon. */
@Composable
internal fun Bone(width: Int, height: Int, modifier: Modifier = Modifier) { Box(modifier.size(width = width.dp, height = height.dp).clip(RoundedCornerShape(8.dp)).background(if (WhiteLook.on) Color(0xFFECEFF3) else Kc.field)) }

/** While no place is known: the search, or what stands in its way. It is never filled with Dhaka without a word. */
@Composable
internal fun PlaceWait(date: String, onChoose: () -> Unit, onAgain: () -> Unit) {
    val context = LocalContext.current
    when (AutoPlace.state) {
        AutoPlace.State.OFF, AutoPlace.State.DENIED, AutoPlace.State.MISSING -> {
            val off = AutoPlace.state == AutoPlace.State.OFF
            val denied = AutoPlace.state == AutoPlace.State.DENIED
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SvgIcon(listOf("M12 21c-4-5-7-8-7-11a7 7 0 0 1 14 0c0 3-3 6-7 11z", "M4 3l16 18"), 20.dp, Kc.red, 2f)
                Tx(if (off) t("Location is off on the phone", "ফোনের লোকেশন বন্ধ") else if (denied) t("Location is not allowed yet", "লোকেশনের অনুমতি নেই") else t("The place was not found", "জায়গা পাওয়া যায়নি"), 16.0, 600, lines = 2)
            }
            Tx(
                if (off) t("When it is on, your district is set by itself.", "চালু করলে আপনার জেলা নিজে থেকেই ঠিক হবে।") else if (denied) t("Allow it and your district is set by itself. The place stays on the phone.", "অনুমতি দিলে আপনার জেলা নিজে থেকেই ঠিক হবে। জায়গার তথ্য ফোনেই থাকে।")
                else t("Try again near a window, or choose your district.", "জানালার কাছে গিয়ে আবার দেখুন, অথবা জেলা বেছে নিন।"),
                13.0, color = Kc.muted, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp), line = 19.0,
            )
            KTwo(gap = 0.0, space = 10.0, a = { KBtn(t("Choose a district", "জেলা বেছে নিন"), it, white = true, height = 44, size = 14.5, onClick = onChoose) },
                b = { KBtn(if (off) t("Switch on", "চালু করুন") else if (denied) t("Allow", "অনুমতি দিন") else t("Try again", "আবার দেখুন"), it, height = 44, size = 14.5) {
                    // After two refusals Android shows no question any more; then only the phone's settings help
                    if (denied && AutoPlace.asked(context) && !canStillAsk(context)) openAppSettings(context) else onAgain()
                } })
        }
        else -> {
            // A tap opens the list, for those who do not want to wait
            Row(Modifier.fillMaxWidth().clickable(onClick = onChoose), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spinner()
                Tx(t("Looking for your district…", "আপনার জেলা খোঁজা হচ্ছে…"), 14.5, 500, Kc.soft, Modifier.weight(1f), lines = 1)
                Tx(date, 12.0, 500, Kc.muted, lines = 1)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) { Bone(64, 11); Spacer(Modifier.height(8.dp)); Bone(96, 24) }
                Bone(110, 24)
            }
        }
    }
}

/** False after the permission was refused for good, when Android shows no question any more. */
private fun canStillAsk(context: Context): Boolean {
    var c: Context? = context
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION); c = c.baseContext }
    return true
}

/** The 64 districts with a search box; above them the switch of the place that finds itself. */
@Composable
internal fun DistrictDialog(at: Int, phone: Boolean, onClose: () -> Unit, onPhone: () -> Unit, onPick: (Int) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    val name: (Int) -> String = { i -> Districts.all[i].let { if (bn) it.bn else it.en } }
    var query by remember { mutableStateOf("") }
    val found = remember(query) { Districts.all.indices.filter { i -> query.isBlank() || Districts.all[i].en.contains(query.trim(), ignoreCase = true) || Districts.all[i].bn.contains(query.trim()) } }
    val on = s.auto && Geo.hasPermission(context)
    CalDialog(onClose) {
        val spot = AutoPlace.spot
        KRow(
            t("Automatic place", "অটো লোকেশন"),
            if (on && s.known && spot != null) t("Now ${name(at)}, checked ${agoText(spot.at, false)}", "এখন ${name(at)}, ${agoText(spot.at, true)} দেখা হয়েছে") else if (on) t("The district is found when the page opens", "পেজ খুললে নিজে জেলা খুঁজবে")
            else t("Off. Choose the district yourself.", "বন্ধ। নিজে জেলা বেছে নিন।"),
            line = false, pad = 2.0, weight = 600, size = 15.5, onClick = { if (on) IslamStore.save(context, s.copy(auto = false)) else onPhone() },
        ) { SettingSwitch(on) }
        KSearch(query, t("Search a district", "জেলা খুঁজুন"), gap = 0.0, top = 0.0) { query = it.take(30) }
        val list = rememberLazyListState(if (phone || !s.known) 0 else (at - 1).coerceAtLeast(0))
        LazyColumn(state = list, modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
            items(found.size) { n ->
                val i = found[n]
                val lit = i == at && !phone && s.known
                Row(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(if (lit) AccentFill else Color.Transparent).clickable { onPick(i) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { Tx(name(i), 15.0, if (lit) 600 else 500, if (lit) AccentInk else Kc.ink, lines = 1) }
            }
        }
    }
}

/** The word after the name of a place that found itself. */
@Composable
internal fun AutoTag() { KTag(t("Auto", "অটো"), Kc.green, Kc.greenBg) }

/** The place of the page: a tap opens the list of the 64 districts. */
@Composable
internal fun IslamPlaceButton(onPhone: () -> Unit) {
    val context = LocalContext.current
    val s = IslamStore.settings
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable { open = true }.padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SvgIcon(IslamIcons.pin, 17.dp, CalInk.accent, 2f)
        Tx(if (!s.known) t("Choose a district", "জেলা বেছে নিন") else IslamStore.place(s).let { if (calBn) it.bn else it.en }, 15.0, 600, lines = 1)
        SvgIcon(CalIcons.down, 15.dp, GColors.TextPrimary, 2.2f)
        if (s.known && s.auto && Geo.hasPermission(context)) { Spacer(Modifier.width(1.dp)); AutoTag() }
    }
    if (open) DistrictDialog(s.district, s.phonePlace, onClose = { open = false }, onPhone = { IslamStore.save(context, IslamStore.settings.copy(auto = true)); onPhone() }) { i ->
        open = false
        IslamStore.pick(context, i)
    }
}
