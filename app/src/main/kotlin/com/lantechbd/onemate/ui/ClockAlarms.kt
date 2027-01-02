package com.lantechbd.onemate.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.ClockAlerts
import com.lantechbd.onemate.data.ClockRing
import com.lantechbd.onemate.data.ClockSound
import com.lantechbd.onemate.data.ClockStore
import com.lantechbd.onemate.data.ClockWords
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.KhataAlerts
import com.lantechbd.onemate.engine.ClockAlarm
import com.lantechbd.onemate.engine.ClockMath
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-D4 to D7): the alarms of the Clock page, the page of a new alarm and the page of a ringing one.
// ---------------------------------------------------------------------------------------------

private val DAYS_SHORT_BN = listOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র")
private val DAYS_LONG_BN = listOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহস্পতি", "শুক্র")
private val DAYS_SHORT_EN = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")

/** "প্রতিদিন", "একবার" or the names of the days. */
private fun daysText(a: ClockAlarm, bn: Boolean): String = when {
    a.prayer >= 0 && a.days == ClockMath.EVERY_DAY -> if (bn) "প্রতিদিন, নামাজের সময়ের সাথে নিজে বদলায়" else "Every day, moves with the prayer time"
    a.days == ClockMath.EVERY_DAY -> if (bn) "প্রতিদিন" else "Every day"
    a.days == 0 -> if (bn) "একবার" else "Once"
    else -> (0..6).filter { a.days and (1 shl it) != 0 }.joinToString(", ") { (if (bn) DAYS_LONG_BN else DAYS_SHORT_EN)[it] }
}

/** Asks once for the permission of notifications; without it the ringing page cannot open over the lock screen. */
internal fun askNotes(context: Context) {
    if (Build.VERSION.SDK_INT < 33 || KhataAlerts.allowed(context)) return
    var c: Context? = context
    while (c is android.content.ContextWrapper) { if (c is Activity) { c.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4620); return }; c = c.baseContext }
}

/** One card for the first thing the phone does not allow yet: exact alarms, notifications, or the page over the lock screen. */
@Composable
internal fun ClockPermission(needed: Boolean) {
    val context = LocalContext.current
    // Looked at again every few seconds, because the answer is given in the settings of the phone
    val tick = rememberNow(3000L)
    val missing = remember(tick / 3000L) {
        when {
            !IslamStore.exactAllowed(context) -> 1
            !KhataAlerts.allowed(context) -> 2
            Build.VERSION.SDK_INT >= 34 && !(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).canUseFullScreenIntent() -> 3
            else -> 0
        }
    }
    if (!needed || missing == 0) return
    KCard(h = 14.0, v = 12.0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            SvgIcon(Ki.warn, 21.dp, Kc.amber, 1.9f)
            Tx(
                when (missing) { 1 -> t("Allow \"Alarms & reminders\" so it rings at the exact minute", "ঠিক মিনিটে বাজাতে ফোনে “অ্যালার্ম ও রিমাইন্ডার” চালু করুন"); 2 -> t("Allow notifications so the alarm can show itself", "অ্যালার্ম দেখাতে নোটিফিকেশনের অনুমতি দিন"); else -> t("Allow the full screen so it opens over the lock screen", "লক স্ক্রিনের ওপরে খুলতে “ফুল স্ক্রিন” অনুমতি দিন") },
                13.5, 500, modifier = Modifier.weight(1f), line = 19.0,
            )
            KPill(t("Allow", "অনুমতি")) {
                val pack = Uri.parse("package:" + context.packageName)
                try {
                    when (missing) {
                        1 -> context.startActivity(Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", pack))
                        2 -> if (Build.VERSION.SDK_INT >= 33) askNotes(context) else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        else -> context.startActivity(Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", pack))
                    }
                } catch (ex: Exception) { openAppSettings(context) }
            }
        }
    }
}

// ---- the list (D4) ----

@Composable
internal fun AlarmsTab(onEdit: (Int) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val ms = rememberNow()
    val list = ClockStore.alarms
    val next = ClockAlerts.first(ms)
    val demo = list.isEmpty()
    KCard(v = 13.0, centre = true) {
        Tx(t("Next alarm", "পরের অ্যালার্ম"), 12.5, color = Kc.muted)
        Tx(if (next != null) ClockMath.until(next.second - ms, bn) else t("No alarm is on", "কোনো অ্যালার্ম চালু নেই"), 18.0, 600, if (next != null) Kc.blue else Kc.muted, line = 26.0, align = TextAlign.Center)
    }
    ClockPermission(list.any { it.on })
    if (demo) {
        Box { Column(Modifier.faint(true)) { AlarmCard(ClockAlarm(0, 7, 30, 0b0111110, t("Office", "অফিস")), ms, {}, {}) }; DemoTag(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 14.dp)) }
        KNote(t("Press + to set your first alarm", "নিচের + চেপে প্রথম অ্যালার্ম দিন"))
    }
    list.forEach { a -> AlarmCard(a, ms, { onEdit(a.id) }) { on -> ClockStore.put(context, a.copy(on = on, from = System.currentTimeMillis())); if (on) { askNotes(context); warnQuiet(context) } } }
    Gap(70.0)
}

@Composable
private fun AlarmCard(a: ClockAlarm, now: Long, onOpen: () -> Unit, onSwitch: (Boolean) -> Unit) {
    val bn = calBn
    val off = if (WhiteLook.on) Color(0xFFA7ADB6) else Kc.faint
    val at = if (a.prayer >= 0) ClockAlerts.next(a, now)?.let { Instant.ofEpochMilli(it).atZone(IslamStore.place(IslamStore.settings).zone) } else null
    val minute = if (a.prayer >= 0) at?.let { it.hour * 60 + it.minute } else a.hour * 60 + a.minute
    KCard(h = 14.0, v = 13.0, gap = 10.0, onClick = onOpen) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                if (minute != null) TimeMix(minute, 27.0, 14.0, ink = if (a.on) Kc.ink else off, line = 34.0) else Tx("–", 27.0, 600, off, line = 34.0)
                val name = ClockWords.name(a.name, a.prayer, a.shift, bn)
                if (name.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (a.prayer >= 0) SvgIcon(IslamIcons.minaret, 15.dp, if (a.on) Kc.green else Kc.faint, 2f)
                    Tx(name, 13.0, 500, if (a.on) Kc.soft else off, line = 19.0, lines = 1)
                }
                val put = ClockStore.later[a.id]
                if (put != null && put > now) Tx(t("Put off, rings ", "পরে বাজবে, ") + ClockMath.until(put - now, bn), 12.0, 600, Kc.blue, line = 19.0, lines = 1)
                else Tx(daysText(a, bn), 12.0, 500, if (a.on) Kc.muted else (if (WhiteLook.on) Color(0xFFB8BDC6) else Kc.faint), line = 19.0, lines = 2)
            }
            Box(Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSwitch(!a.on) }.padding(vertical = 8.dp)) { SettingSwitch(a.on) }
        }
    }
}

/** An alarm nobody can hear is told at once. */
private fun warnQuiet(context: Context) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (am.getStreamVolume(AudioManager.STREAM_ALARM) == 0) islamToast(context, t("The alarm volume of the phone is off. Turn it up.", "ফোনের অ্যালার্মের আওয়াজ শূন্য। বাড়িয়ে নিন।"))
}

// ---- a new alarm (D5, D6) ----

/** The large box of the hour or the minute: type it with the keypad, or push it up and down. */
@Composable
private fun TimeBox(text: String, demo: String, lit: Boolean, onLit: () -> Unit, onStep: (Int) -> Unit, onText: (String) -> Unit) {
    val pad = rememberNumberPad()
    val step by rememberUpdatedState(onStep)
    NumberPadHost(pad, true, text, onText, allowDot = false)
    LaunchedEffect(pad.focused) { if (pad.focused) onLit() }
    BasicTextField(
        value = text, onValueChange = onText, singleLine = true, readOnly = true, textStyle = txStyle(42.0, 600, align = TextAlign.Center), cursorBrush = SolidColor(Color.Transparent),
        modifier = Modifier.size(width = 88.dp, height = 72.dp).numberPadFocus(pad, true).then(if (lit) Modifier.clip(RoundedCornerShape(16.dp)).background(Kc.blueBg) else Modifier.kBox(16))
            .pointerInput(Unit) { var sum = 0f; detectVerticalDragGestures(onDragStart = { sum = 0f }) { change, by -> change.consume(); sum += by; val one = 20.dp.toPx(); while (sum > one) { step(-1); sum -= one }; while (sum < -one) { step(1); sum += one } } },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // The typed digits are written by the page itself, in Bangla when Bangla is shown
                Box(Modifier.alpha(0f)) { inner() }
                Tx(dg(text.ifEmpty { demo }), 42.0, 600, if (lit) Kc.blue else Kc.ink, Modifier.faint(text.isEmpty()), lines = 1)
            }
        },
    )
}

@Composable
private fun Choice(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(40.dp).then(if (on) Modifier.clip(RoundedCornerShape(13.dp)).background(Kc.blueBg) else Modifier.kBox(13)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Tx(text, 14.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, lines = 1)
    }
}

@Composable
internal fun AlarmEditPage(id: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val old = remember(id) { ClockStore.alarms.firstOrNull { it.id == id } }
    var a by remember(id) { mutableStateOf(old ?: ClockAlarm(0, 7, 30)) }
    var hour by remember(id) { mutableStateOf(((a.hour + 11) % 12 + 1).toString()) }
    var minute by remember(id) { mutableStateOf(a.minute.toString().padStart(2, '0')) }
    var pm by remember(id) { mutableStateOf(a.hour >= 12) }
    var lit by remember { mutableStateOf(0) }
    var more by remember { mutableStateOf(false) }
    var drop by remember { mutableStateOf(false) }
    val h = hour.toIntOrNull()?.takeIf { it in 1..12 } ?: 7
    val m = minute.toIntOrNull()?.coerceIn(0, 59) ?: 30
    val now = rememberNow()
    val set = a.copy(hour = h % 12 + if (pm) 12 else 0, minute = m, on = true, from = now, shift = a.shift)
    DisposableEffect(Unit) { onDispose { ClockSound.stop() } }
    fun save() {
        ClockStore.put(context, set.copy(id = if (old == null) ClockStore.newId() else old.id, from = System.currentTimeMillis()))
        askNotes(context)
        warnQuiet(context)
        onBack()
    }
    KPage(
        if (old == null) t("New alarm", "নতুন অ্যালার্ম") else t("Change alarm", "অ্যালার্ম বদলান"), onBack,
        more = listOfNotNull(
            HeaderAction(t("Try it now", "এখন বাজিয়ে দেখুন"), ClockIc.play) { ClockRing.add(context, ClockRing.of(set, System.currentTimeMillis(), test = true)) },
            if (a.prayer >= 0) HeaderAction(t("Sound and more", "শব্দ ও অন্য পছন্দ"), ClockIc.sound) { more = true } else null,
            if (old != null) HeaderAction(t("Delete this alarm", "এই অ্যালার্ম মুছুন"), Ki.bin) { drop = true } else null,
        ),
    ) {
        Gap(6.0)
        KSegment(listOf(t("At a time", "নির্দিষ্ট সময়ে"), t("With a prayer", "নামাজের সাথে")), if (a.prayer >= 0) 1 else 0, gap = 14.0) { i ->
            a = if (i == 0) a.copy(prayer = -1, shift = 0, days = if (a.prayer >= 0) 0 else a.days) else if (a.prayer >= 0) a else a.copy(prayer = 0, shift = -15, days = ClockMath.EVERY_DAY)
        }
        if (a.prayer < 0) {
            KCard(h = 14.0, v = 0.0, centre = true) {
                Gap(15.0)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox(hour, "7", lit == 0, { lit = 0 }, { by -> val x = (h % 12 + if (pm) 12 else 0) + by; val y = Math.floorMod(x, 24); pm = y >= 12; hour = ((y + 11) % 12 + 1).toString() }) { v ->
                        lit = 0
                        val d = en(v).filter { it.isDigit() }
                        hour = if (d.length > 2 || (d.toIntOrNull() ?: 0) > 12) d.takeLast(1) else d
                    }
                    Tx(":", 36.0, 600)
                    TimeBox(minute, "30", lit == 1, { lit = 1 }, { by -> minute = Math.floorMod(m + by, 60).toString().padStart(2, '0') }) { v ->
                        lit = 1
                        val d = en(v).filter { it.isDigit() }
                        minute = if (d.length > 2 || (d.toIntOrNull() ?: 0) > 59) d.takeLast(1) else d
                    }
                    Column(Modifier.padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AM" to false, "PM" to true).forEach { (w, x) ->
                            val on = pm == x
                            Box((if (on) Modifier.clip(RoundedCornerShape(10.dp)).background(Kc.blueBg) else Modifier.kBox(10)).clickable { pm = x }.padding(horizontal = 11.dp, vertical = 5.dp)) { Tx(w, 13.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, lines = 1) }
                        }
                    }
                }
                Tx(ClockAlerts.next(set, now)?.let { at -> nextLine(at, now, bn) } ?: "", 12.5, color = Kc.muted, modifier = Modifier.padding(top = 10.dp), lines = 1)
                Gap(13.0)
            }
            KCard(h = 12.0, v = 13.0) {
                Tx(t("On which days", "কোন কোন দিন"), 14.0, 600, modifier = Modifier.padding(start = 2.dp, bottom = 10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (0..6).forEach { i ->
                        val on = a.days and (1 shl i) != 0
                        Box((if (on) Modifier.size(38.dp).clip(CircleShape).background(Kc.blue) else Modifier.size(38.dp).kShape(CircleShape)).clickable { a = a.copy(days = a.days xor (1 shl i)) }, contentAlignment = Alignment.Center) {
                            Tx((if (bn) DAYS_SHORT_BN else DAYS_SHORT_EN)[i], 12.0, 600, if (on) Color.White else Kc.soft, lines = 1)
                        }
                    }
                }
                if (a.days == 0) Tx(t("No day chosen: it rings once", "দিন না বাছলে একবারই বাজবে"), 12.0, color = Kc.muted, modifier = Modifier.padding(start = 2.dp, top = 9.dp))
            }
            KCard(h = 14.0, v = 3.0) { AlarmChoices(a) { a = it } }
        } else PrayerAlarm(a, now) { a = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KBtn(t("Cancel", "বাতিল"), Modifier.weight(1f), white = true, onClick = onBack)
            KBtn(t("Save", "সংরক্ষণ"), Modifier.weight(1.4f), on = a.prayer < 0 || IslamStore.settings.known) { save() }
        }
    }
    if (more) CalDialog({ ClockSound.stop(); more = false }) {
        Tx(t("Sound and more", "শব্দ ও অন্য পছন্দ"), 17.0, 600)
        Column(Modifier.fillMaxWidth()) { AlarmChoices(a) { a = it } }
        KBtn(t("Done", "ঠিক আছে"), Modifier.fillMaxWidth(), height = 44, size = 14.5) { ClockSound.stop(); more = false }
    }
    if (drop) KAsk(t("Delete this alarm?", "এই অ্যালার্ম মুছবেন?"), "", t("Delete", "মুছুন"), danger = true, onClose = { drop = false }) {
        val old = ClockStore.alarms.firstOrNull { it.id == id }
        ClockStore.remove(context, id)
        onBack()
        if (old != null) Undo.say(t("The alarm was deleted", "অ্যালার্ম মুছে গেছে")) { ClockStore.put(context, old) }
    }
}

/** "রবিবার সকাল ৭:৩০, ১ দিন ২০ ঘণ্টা পরে". */
private fun nextLine(at: Long, now: Long, bn: Boolean): String {
    val d = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    return CalText.dayName(d.dayOfWeek.value, bn) + " " + islamTime(d.hour * 60 + d.minute, bn) + ", " + ClockMath.until(at - now, bn)
}

/** Name, sound, soft to loud, shaking, ringing again, and how it is stopped. */
@Composable
private fun AlarmChoices(a: ClockAlarm, onChange: (ClockAlarm) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val now by rememberUpdatedState(a)
    var name by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        @Suppress("DEPRECATION") val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) onChange(now.copy(tone = uri.toString(), toneName = try { RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "" } catch (ex: Exception) { "" }))
    }
    KRow(t("Name", "নাম"), icon = ClockIc.name, line = false, pad = 11.0, gap = 11.0, onClick = { name = true }) { KValue(a.name.ifEmpty { if (a.prayer >= 0) ClockWords.prayer(a.prayer, a.shift, bn) else t("Office", "অফিস") }, demo = a.name.isEmpty() && a.prayer < 0) }
    TonePick(a.tone, a.toneName, { onChange(a.copy(tone = it, toneName = "")) }) {
        try { pick.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)) } catch (ex: Exception) { }
    }
    SwitchLine(t("From soft to loud", "আস্তে থেকে জোরে বাজবে"), ClockIc.rising, a.rise) { onChange(a.copy(rise = it)) }
    SwitchLine(t("Shake", "কাঁপবে"), ClockIc.buzz, a.buzz) { onChange(a.copy(buzz = it)) }
    val times = listOf(0, 5, 10, 15, 20, 30)
    KPickRow(t("Ring again", "আবার বাজবে"), times.map { Opt(if (it == 0) t("No", "না") else if (bn) dg(it, true) + " মিনিট পরে" else "After $it minutes") }, times.indexOf(a.snooze).coerceAtLeast(0), ClockIc.snooze) { onChange(a.copy(snooze = times[it])) }
    KPickRow(t("How to stop it", "বন্ধ করার উপায়"), listOf(Opt(t("With a button", "বোতাম চেপে")), Opt(t("With a sum", "অঙ্ক করে"), t("For those who fall asleep again", "যারা আবার ঘুমিয়ে পড়েন"))), if (a.sum) 1 else 0, ClockIc.sum) { onChange(a.copy(sum = it == 1)) }
    if (name) KAskText(t("Name of the alarm", "অ্যালার্মের নাম"), a.name, t("Office", "অফিস"), max = 30, onClose = { name = false }) { onChange(now.copy(name = it)) }
}

@Composable
private fun SwitchLine(title: String, icon: List<String>, on: Boolean, onChange: (Boolean) -> Unit) { KRow(title, icon = icon, pad = 11.0, gap = 11.0, onClick = { onChange(!on) }) { SettingSwitch(on) } }

/** The melodies; each can be heard before it is chosen. */
@Composable
private fun TonePick(tone: String, toneName: String, onPick: (String) -> Unit, onPhone: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var open by remember { mutableStateOf(false) }
    val close = { open = false; ClockSound.stop() }
    Box(Modifier.fillMaxWidth()) {
        KRow(t("Sound", "শব্দ"), icon = ClockIc.sound, pad = 11.0, gap = 11.0, onClick = { open = true }) { KValue(ClockWords.tone(tone, toneName, bn)) }
        Box(Modifier.align(Alignment.BottomEnd)) {
            KSheet(open, close, 270.dp) {
                ClockMath.TONES.forEach { x ->
                    val on = x == tone
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { onPick(x); ClockSound.listen(context, x) }.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tx(ClockWords.tone(x, "", bn), 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, Modifier.weight(1f), lines = 1)
                        if (on) { SvgIcon(Ki.tick, 17.dp, Kc.blueInk, 2.4f); Spacer(Modifier.width(4.dp)) }
                        KIcon(if (ClockSound.sample == x) ClockIc.pause else ClockIc.play, Kc.blue, 18, 36, 2f) { ClockSound.listen(context, x) }
                    }
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (":" in tone) Kc.blueBg else Color.Transparent).clickable { close(); onPhone() }.padding(horizontal = 10.dp, vertical = 10.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Tx(t("Choose from the phone", "ফোন থেকে বেছে নিন"), 14.5, 500, if (":" in tone) Kc.blueInk else Kc.ink, lines = 1)
                        if (":" in tone && toneName.isNotEmpty()) Tx(toneName, 11.5, color = Kc.muted, lines = 1)
                    }
                    SvgIcon(Ki.right, 15.dp, Kc.faint, 2.2f)
                }
            }
        }
    }
}

/** Which prayer, how long before or after it, and the next three days. */
@Composable
private fun PrayerAlarm(a: ClockAlarm, now: Long, onChange: (ClockAlarm) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var number by remember { mutableStateOf(false) }
    KCard(h = 14.0, v = 14.0) {
        val names = if (bn) listOf("ফজর", "যোহর", "আসর", "মাগরিব", "এশা", "সেহরি") else listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Sehri")
        for (row in 0..1) Row(Modifier.fillMaxWidth().padding(top = if (row == 0) 0.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (i in row * 3..row * 3 + 2) Choice(names[i], a.prayer == i, Modifier.weight(1f)) { onChange(a.copy(prayer = i)) }
        }
    }
    var kept by remember { mutableStateOf(if (a.shift == 0) 15 else Math.abs(a.shift)) }
    KCard(h = 14.0, v = 14.0, centre = true) {
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(t("Before", "আগে") to -1, t("On time", "ঠিক সময়ে") to 0, t("After", "পরে") to 1).forEach { (w, x) -> Choice(w, Integer.signum(a.shift) == x, Modifier.weight(1f)) { onChange(a.copy(shift = x * kept)) } }
        }
        fun put(v: Int) { kept = v.coerceIn(1, 180); onChange(a.copy(shift = Integer.signum(a.shift) * kept)) }
        Row(Modifier.then(if (a.shift == 0) Modifier.alpha(0.35f) else Modifier), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Kc.blueBg).clickable { if (a.shift != 0) put(if (kept <= 10) kept - 1 else (kept - 1) / 5 * 5) }, contentAlignment = Alignment.Center) { Tx("−", 24.0, 600, Kc.blueInk) }
            Box(Modifier.widthIn(min = 130.dp).clip(RoundedCornerShape(10.dp)).clickable { if (a.shift != 0) number = true }, contentAlignment = Alignment.Center) { Mix(Bit(dg(kept, bn), 34.0, 600), Bit(t(" min", " মিনিট"), 17.0, 500)) }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Kc.blueBg).clickable { if (a.shift != 0) put(if (kept < 10) kept + 1 else (kept + 5) / 5 * 5) }, contentAlignment = Alignment.Center) { Tx("+", 24.0, 600, Kc.blueInk) }
        }
    }
    val s = IslamStore.settings
    val place = IslamStore.place(s).let { if (bn) it.bn else it.en }
    KCard(h = 14.0, v = 5.0) {
        if (!s.known) {
            var ask by remember { mutableStateOf(false) }
            val locate = rememberLocate(false)
            Tx(t("Your district is needed for the prayer times", "নামাজের সময়ের জন্য আপনার জেলা লাগবে"), 14.0, 600, modifier = Modifier.padding(top = 9.dp, bottom = 10.dp), line = 20.0)
            KBtn(t("Choose a district", "জেলা বেছে নিন"), Modifier.fillMaxWidth().padding(bottom = 9.dp), Ki.place, height = 44, size = 14.5) { ask = true }
            if (ask) DistrictDialog(s.district, s.phonePlace, { ask = false }, { IslamStore.save(context, IslamStore.settings.copy(auto = true)); locate() }) { i -> ask = false; IslamStore.pick(context, i) }
        } else {
            Tx(if (bn) (if (s.phonePlace) "এখানে বাজবে" else ClockMath.inPlace(place) + " বাজবে") else "It rings in $place", 13.0, 600, Kc.muted, Modifier.padding(top = 9.dp, bottom = 3.dp))
            var at = now
            for (i in 0..2) {
                at = ClockAlerts.next(a.copy(on = true), at) ?: break
                val d = Instant.ofEpochMilli(at).atZone(IslamStore.place(s).zone)
                // The day of the prayer itself: an alarm two hours after Isha can be on the next date
                val base = d.minusMinutes(a.shift.toLong())
                if (i > 0) KLine()
                Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tx(islamDay(d.toLocalDate(), bn), 14.5, 500, modifier = Modifier.weight(1f), lines = 1)
                    val name = if (bn) listOf("ফজর", "যোহর", "আসর", "মাগরিব", "এশা", "শেষ")[a.prayer] else listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Ends")[a.prayer]
                    Tx(name + " " + islamClock(base.hour * 60 + base.minute, bn), 13.0, color = Kc.muted, modifier = Modifier.padding(end = 12.dp), lines = 1)
                    Tx(islamTime(d.hour * 60 + d.minute, bn), 14.5, 600, Kc.blue, lines = 1)
                }
            }
        }
    }
    Tx(t("When the prayer time moves, the alarm moves with it", "নামাজের সময় বদলালে অ্যালার্মও নিজে বদলাবে"), 12.5, color = Kc.muted, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), line = 18.0, align = TextAlign.Center)
    if (number) KAskText(t("How many minutes", "কত মিনিট"), "", "15", keyboard = KeyboardType.Number, max = 3, onClose = { number = false }) { v ->
        en(v).toIntOrNull()?.let { kept = it.coerceIn(1, 180); onChange(a.copy(shift = (if (a.shift < 0) -1 else 1) * kept)) }
    }
}

// ---- it rings (D7) ----

/** The page of a ringing alarm or timer, over the lock screen. */
@Composable
internal fun ClockRingPage(r: ClockRing.Item) {
    val context = LocalContext.current
    val bn = UiSettings.bangla
    fun w(en: String, b: String) = if (bn) b else en
    val at = Instant.ofEpochMilli(r.at).atZone(ZoneId.systemDefault())
    val minute = at.hour * 60 + at.minute
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Gap(34.0)
        Box(Modifier.size(74.dp).clip(CircleShape).background(Kc.blueBg), contentAlignment = Alignment.Center) { SvgIcon(ClockIc.alarm, 38.dp, Kc.blue, 1.8f) }
        Gap(14.0)
        if (r.timer) {
            val over = rememberNow() - r.at
            Tx((if (over >= 1000L) "−" else "") + dg(ClockMath.clock(over.coerceAtLeast(0L)), bn), 60.0, 600, line = 74.0, lines = 1)
            Tx(listOf(w("Time is up", "সময় শেষ"), r.name).filter { it.isNotEmpty() }.joinToString(", "), 16.0, 500, align = TextAlign.Center)
        } else {
            Tx(islamClock(minute, bn), 60.0, 600, line = 74.0, lines = 1)
            val name = ClockWords.name(r.name, r.prayer, r.shift, bn)
            Tx(CalText.dayName(at.dayOfWeek.value, bn) + " " + dayPart(minute, bn) + (if (name.isEmpty()) "" else ", $name"), 16.0, 500, align = TextAlign.Center, lines = 2)
        }
        Gap(26.0)
        if (r.sum && !r.timer) SumCard(bn) { ClockRing.stop(context) }
        else { KBtn(w("Stop", "বন্ধ করুন"), Modifier.fillMaxWidth(), height = 64, size = 18.0, round = 20) { ClockRing.stop(context) }; Gap(14.0) }
        if (r.timer) KBtn(w("+1 minute", "+১ মিনিট"), Modifier.fillMaxWidth(), white = true) { ClockRing.later(context) }
        else if (r.snooze > 0) KBtn(w("Again in ${r.snooze} minutes", dg(r.snooze, true) + " মিনিট পরে আবার"), Modifier.fillMaxWidth(), ClockIc.snooze, white = true) { ClockRing.later(context) }
        if (r.test) Tx(w("This is only a try", "এটি শুধু পরীক্ষা"), 12.5, color = Kc.muted, modifier = Modifier.padding(top = 12.dp))
        Gap(18.0)
    }
}

/** A sum with its own keys; the right answer stops the alarm. */
@Composable
private fun SumCard(bn: Boolean, onRight: () -> Unit) {
    var seed by remember { mutableStateOf((System.nanoTime() / 1000L % 100_000L).toInt()) }
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val (a, b) = ClockMath.sum(seed)
    KCard(v = 16.0, gap = 14.0, centre = true) {
        Tx(if (wrong) (if (bn) "মেলেনি, আবার দেখুন" else "Not right, try this one") else if (bn) "অঙ্কটি মেলালেই অ্যালার্ম বন্ধ হবে" else "Solve the sum to stop the alarm", 13.0, color = if (wrong) Kc.red else Kc.muted, lines = 1)
        Mix(Bit(dg(a, bn) + " × " + dg(b, bn) + " = ", 30.0, 600), Bit(if (typed.isEmpty()) "?" else dg(typed, bn), 30.0, 600, if (typed.isEmpty()) Kc.blue.copy(alpha = 0.4f) else Kc.blue), modifier = Modifier.padding(top = 2.dp), line = 44.0)
    }
    fun done() { if (typed.isEmpty()) return; if (typed.toIntOrNull() == a * b) onRight() else { wrong = true; typed = ""; seed += 13 } }
    KGrid(12, 3, gap = 18.0) { i, m ->
        val digit = when (i) { in 0..2 -> 7 + i; in 3..5 -> 1 + i; in 6..8 -> i - 5; 10 -> 0; else -> -1 }
        when {
            digit >= 0 -> Box(m.height(50.dp).kBox(15).clickable { wrong = false; if (typed.length < 3) typed += digit }, contentAlignment = Alignment.Center) { Tx(dg(digit, bn), 21.0, 500) }
            i == 9 -> Box(m.height(50.dp).kBox(15).clickable { typed = typed.dropLast(1) }, contentAlignment = Alignment.Center) { Tx(if (bn) "মুছুন" else "Delete", 15.0, 600, Kc.red) }
            else -> Box(m.height(50.dp).clip(RoundedCornerShape(15.dp)).background(Kc.blueBg).clickable { done() }, contentAlignment = Alignment.Center) { Tx(if (bn) "ঠিক আছে" else "OK", 15.0, 600, Kc.blueInk) }
        }
    }
}

/** While the app itself is open, a ringing alarm opens its page at once. */
@Composable
internal fun ClockRingHost() {
    val context = LocalContext.current
    val ring = ClockRing.now
    LaunchedEffect(ring) { if (ring != null) try { context.startActivity(Intent(context, com.lantechbd.onemate.AlarmActivity::class.java)) } catch (ex: Exception) { } }
}
