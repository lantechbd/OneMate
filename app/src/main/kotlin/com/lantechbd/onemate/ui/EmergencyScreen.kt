package com.lantechbd.onemate.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.lantechbd.onemate.data.EmergencyStore
import com.lantechbd.onemate.data.Geo
import com.lantechbd.onemate.data.Siren
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-H1 to H4): the Emergency page: one large button for 999, the own people, all helplines, a siren,
// the own health facts. A tap only opens the dialler with the number; the user presses call, so no permission is needed.
// ---------------------------------------------------------------------------------------------

private object Ei {
    val siren = listOf("M7 18v-6a5 5 0 0 1 10 0v6", "M4 18h16v3H4z", "M12 2v2.5M4.5 5l1.7 1.7M19.5 5l-1.7 1.7")
    val call = listOf("M6 4h4l2 5-2.5 1.5a11 11 0 0 0 4 4L15 12l5 2v4a2 2 0 0 1-2 2C10 20 4 14 4 6a2 2 0 0 1 2-2z")
    val card = listOf("M3 6h18v13H3z", "M8.5 10a2 2 0 1 0 .01 0M5.5 16c.5-2 1.5-2.5 3-2.5s2.5.5 3 2.5", "M14.5 10.5H18M14.5 14H18")
    val fire = listOf("M12 3c1 4 6 6 6 11a6 6 0 0 1-12 0c0-2 1-4 2.5-5 0 2 1 3 2 3 1-3-1-6 1.5-9z")
    val heart = listOf("M12 20S3.5 15 3.5 9a4.5 4.5 0 0 1 8.5-2 4.5 4.5 0 0 1 8.5 2c0 6-8.5 11-8.5 11z", "M6.5 12h3l1.5-2.5 2 4.5 1.5-2h2.5")
    val woman = listOf("M12 3a4 4 0 1 0 .01 0", "M12 11v10M9 17h6")
    val kid = listOf("M12 4a3.5 3.5 0 1 0 .01 0", "M7 21v-5a5 5 0 0 1 10 0v5", "M9.5 21v-3M14.5 21v-3")
    val storm = listOf("M7 15a4 4 0 0 1 .4-8 5.5 5.5 0 0 1 10.6 1.5A3.3 3.3 0 0 1 17.5 15", "M13 11l-3 5h4l-2 5")
    val torch = listOf("M7 3h10v4l-2 3v11H9V10L7 7z", "M7 7h10", "M12 13v2")
    val info = listOf("M12 3a9 9 0 1 0 .01 0", "M12 11v5M12 8h.01")
    val law = listOf("M12 4v16M7 20h10M5 8h14", "M5 8l-2.5 6h5zM19 8l-2.5 6h5z")
    val guard = listOf("M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z", "M9 12l2 2 4-4")
    val basket = listOf("M3 9h18l-2 11H5z", "M8 9l3-6M16 9l-3-6", "M9 13v3M15 13v3")
    val bolt = listOf("M13 3L5 13.5h6L10 21l9-11h-6.5z")
    val train = listOf("M7 4h10a2 2 0 0 1 2 2v9a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a2 2 0 0 1 2-2z", "M5 11h14M9 15h.01M15 15h.01M8 18l-2 3M16 18l2 3")
    val land = listOf("M4 20V8l5-3 6 3 5-3v12l-5 3-6-3z", "M9 5v12M15 8v12")
    val leaf = listOf("M5 19C4 11 9 5 20 4c0 11-6 16-13 14", "M5 20c2-6 5-9 10-11")
    val medicine = listOf("M8 4h8v4H8z", "M7 8h10v12H7z", "M12 11.5v5M9.5 14h5")
    val warn = listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01")
    val menu = listOf("M5 7h14M5 12h14M5 17h14")
}

private val ORANGE = Color(0xFFE8590C)
private val PINK = Color(0xFFC2255C)

/** One helpline of Bangladesh. [find] holds more words for the search. Numbers checked on 1 January 2027. */
private class Line(val number: String, val group: Int, val icon: List<String>, val ink: () -> Color, val en: String, val bn: String, val subEn: String, val subBn: String, val find: String)
private val LINES = listOf(
    Line("999", 0, Ei.siren, { Kc.red }, "National emergency", "জাতীয় জরুরি সেবা", "Police, fire, ambulance", "পুলিশ, ফায়ার, অ্যাম্বুলেন্স", "police পুলিশ থানা চুরি ডাকাতি ছিনতাই হামলা accident দুর্ঘটনা ambulance এম্বুলেন্স আগুন fire thief"),
    Line("102", 0, Ei.fire, { ORANGE }, "Fire service", "ফায়ার সার্ভিস", "Fire and rescue", "আগুন ও উদ্ধার", "আগুন fire rescue উদ্ধার দমকল লিফট ডুবে"),
    Line("109", 0, Ei.woman, { PINK }, "Violence against women and children", "নারী ও শিশু নির্যাতন", "Prevention and help", "প্রতিরোধ ও সহায়তা", "women নারী মহিলা নির্যাতন যৌতুক বাল্যবিবাহ ইভটিজিং harassment dowry"),
    Line("1098", 0, Ei.kid, { Kc.green }, "Child helpline", "শিশু সহায়তা", "A child in danger", "বিপদে থাকা শিশু", "child শিশু হারানো lost পথশিশু"),
    Line("1090", 0, Ei.storm, { Kc.blue }, "Early warning of disasters", "দুর্যোগের আগাম বার্তা", "Storm, flood", "ঝড়, বন্যা", "storm ঝড় বন্যা flood cyclone ঘূর্ণিঝড় আবহাওয়া weather"),
    Line("16263", 0, Ei.heart, { Kc.red }, "Shastho Batayon (health)", "স্বাস্থ্য বাতায়ন", "Advice from a doctor", "ডাক্তারের পরামর্শ", "doctor ডাক্তার অসুখ হাসপাতাল hospital health ambulance অ্যাম্বুলেন্স"),
    Line("333", 1, Ei.info, { Kc.blue }, "Government information", "সরকারি তথ্য ও সেবা", "", "", "government সরকার অভিযোগ জেলা প্রশাসন information ভেজাল"),
    Line("16430", 1, Ei.law, { Kc.violet }, "Government legal aid", "সরকারি আইনি সহায়তা", "Free of charge", "বিনা খরচে", "law lawyer উকিল মামলা আদালত আইন court"),
    Line("106", 1, Ei.guard, { Kc.green }, "Anti-Corruption Commission", "দুর্নীতি দমন কমিশন", "", "", "corruption ঘুষ দুদক bribe"),
    Line("16121", 1, Ei.basket, { Kc.amber }, "Consumer rights", "ভোক্তা অধিকার", "Complain when cheated", "ঠকলে অভিযোগ", "consumer ভোক্তা দোকান দাম ভেজাল shop price"),
    Line("16999", 2, Ei.bolt, { Kc.amber }, "Electricity complaints", "বিদ্যুতের অভিযোগ", "", "", "electricity বিদ্যুৎ লোডশেডিং কারেন্ট লাইন মিটার power"),
    Line("131", 2, Ei.train, { Kc.blue }, "Railway", "রেলওয়ে", "Train information", "ট্রেনের তথ্য", "train ট্রেন টিকিট ticket রেল"),
    Line("16122", 2, Ei.land, { Kc.green }, "Land service", "ভূমি সেবা", "", "", "land জমি খতিয়ান নামজারি খাজনা পর্চা"),
    Line("16123", 2, Ei.leaf, { Kc.green }, "Farmers' call centre", "কৃষি কল সেন্টার", "", "", "farm কৃষি ফসল সার পোকা মাছ গরু crop"),
    Line("105", 2, Ei.card, { Kc.violet }, "National ID card", "জাতীয় পরিচয়পত্র", "", "", "nid ভোটার আইডি কার্ড voter id এনআইডি"),
)
private val GROUPS = listOf("IN DANGER" to "বিপদে", "COMPLAINTS AND ADVICE" to "অভিযোগ ও পরামর্শ", "USEFUL SERVICES" to "দরকারি সেবা")

private fun dial(context: Context, number: String) {
    try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(en(number))))) } catch (ex: Exception) { islamToast(context, t("No dialler app found.", "ফোন অ্যাপ পাওয়া যায়নি।")) }
}

/** The same spelling for the two ways to write য়, ড় and ঢ়, and small letters. */
private fun same(s: String): String = java.text.Normalizer.normalize(en(s), java.text.Normalizer.Form.NFC).lowercase()

@Composable
internal fun EmergencyScreen(onTorch: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { EmergencyStore.ensure(context); true }
    ReportResult(null)
    val nav = rememberKNav("main", setOf("all", "mine"))
    val back: () -> Unit = { if (!nav.back()) onBack() }
    // The siren ends with the page, and when the user goes to another app; with the screen switched off it goes on
    DisposableEffect(Unit) { onDispose { Siren.stop(context) } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP && Siren.on && (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive == true) Siren.stop(context) }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    when (nav.at) {
        "all" -> AllNumbers(back)
        "mine" -> MyInfo({ nav.go("edit") }, { nav.go("all") }, back)
        "edit" -> EditInfo(back)
        else -> MainPage(nav, onTorch, back)
    }
}

// ---- H1, H4 ----

@Composable
private fun MainPage(nav: KNav, onTorch: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var form by remember { mutableStateOf<EmergencyStore.Person?>(null) }
    val place = rememberSendPlace()
    val people = EmergencyStore.people
    KPage(
        t("Emergency", "জরুরি নম্বর"), onBack, onSearch = { nav.go("all") },
        help = t(
            "Tap a number: it comes up in the phone app and you press call. Keep a finger on one of your people to change or remove them.",
            "নম্বরে চাপলে সেটি ফোনের ডায়ালে আসবে, কল আপনি দেবেন। আপনজনের নাম বা নম্বর বদলাতে বা মুছতে তাঁর ওপর চেপে ধরে রাখুন।",
        ),
    ) {
        Gap(6.0)
        KCard(h = 16.0, v = 16.0, round = 22) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(20.dp)).background(Kc.redBg), contentAlignment = Alignment.Center) { SvgIcon(Ei.siren, 34.dp, Kc.red, 1.8f) }
                Column(Modifier.weight(1f)) {
                    Mix(Bit(dg("999", bn), 40.0, 600, Kc.red), line = 46.0)
                    Tx(t("Police, fire service, ambulance", "পুলিশ, ফায়ার সার্ভিস, অ্যাম্বুলেন্স"), 13.5, 500, line = 19.0, lines = 2)
                }
            }
            RedCall(t("Call now", "কল করুন")) { dial(context, "999") }
        }
        KCard(v = 12.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(Ki.place, 24.dp, Kc.blue, 1.9f)
                Column(Modifier.weight(1f)) {
                    Tx(t("I am here now", "আমি এখন এখানে"), 14.5, 600, line = 20.0, lines = 1)
                    Tx(if (place.busy) t("Finding where you are", "জায়গা খোঁজা হচ্ছে") else t("Send the map link to family", "পরিবারকে ম্যাপের লিংক পাঠান"), 12.5, color = Kc.muted, line = 18.0, lines = 1)
                }
                Row(
                    Modifier.height(38.dp).clip(RoundedCornerShape(11.dp)).background(Kc.blueBg).clickable { if (!place.busy) place.send() }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) { if (place.busy) Spinner(15) else SvgIcon(Ki.share, 15.dp, Kc.blueInk, 2.2f); Tx(t("Send", "পাঠান"), 13.5, 600, Kc.blueInk, lines = 1) }
            }
        }
        KHead(t("MY PEOPLE", "আমার আপনজন"), extra = { if (people.isEmpty()) DemoTag() })
        KCard(h = 10.0, v = 13.0) {
            val demo = listOf(t("Mother", "মা"), t("Father", "বাবা"), t("Brother", "ভাই"), t("Doctor", "ডাক্তার")).map { EmergencyStore.Person(0, it, "") }
            val shown = people.ifEmpty { demo }
            val fill: @Composable () -> Unit = {
                shown.forEachIndexed { i, p -> Face(i, p.name, people.isEmpty(), { if (people.isEmpty()) form = p else dial(context, p.phone) }) { form = p } }
                Column(Modifier.width(62.dp).clickable { form = EmergencyStore.Person(0, "", "") }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(50.dp).shadow(3.dp, CircleShape, clip = false).clip(CircleShape).background(Kc.card), contentAlignment = Alignment.Center) { SvgIcon(Ki.plus, 20.dp, Kc.blue, 2.3f) }
                    Tx(t("Add", "যোগ"), 12.5, 500, modifier = Modifier.padding(top = 5.dp), lines = 1)
                }
            }
            if (shown.size <= 4) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { fill() } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { fill() }
        }
        val quick = listOf("102", "16263", "109", "1098", "1090").map { n -> LINES.first { it.number == n } }
        val words = listOf(t("Fire service", "ফায়ার সার্ভিস"), t("Health line", "ডাক্তারের পরামর্শ"), t("Women & kids", "নারী ও শিশু"), t("Child helpline", "শিশু সহায়তা"), t("Disaster alert", "দুর্যোগের খবর"))
        for (r in 0..1) Row(Modifier.fillMaxWidth().padding(bottom = if (r == 0) 9.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            for (i in r * 3 until r * 3 + 3) {
                if (i < 5) Column(Modifier.weight(1f).height(95.dp).kBox(18).clickable { dial(context, quick[i].number) }.padding(start = 4.dp, end = 4.dp, top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    SvgIcon(quick[i].icon, 24.dp, quick[i].ink(), 1.8f)
                    Tx(dg(quick[i].number, bn), 20.0, 600, line = 27.0, modifier = Modifier.padding(top = 3.dp), lines = 1)
                    Tx(words[i], 12.5, 500, line = 17.0, lines = 1)
                } else Column(Modifier.weight(1f).height(95.dp).kBox(18).clickable { nav.go("all") }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                    SvgIcon(Ei.menu, 24.dp, Kc.blue, 2f)
                    Tx(t("All numbers", "সব নম্বর"), 13.5, 600, Kc.blue, lines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Tool(Ei.siren, Kc.red, if (Siren.on) t("Stop", "থামান") else t("Siren", "সাইরেন"), Siren.on) { Siren.toggle(context) }
            Tool(Ei.torch, Kc.amber, t("SOS light", "SOS আলো"), false, onTorch)
            Tool(Ei.card, Kc.violet, t("My info", "আমার তথ্য"), false) { nav.go("mine") }
        }
        Tx(t("Tapping opens the dialler; you press call", "চাপলে নম্বরটি ডায়ালে আসবে, কল আপনি দেবেন"), 12.0, color = Kc.muted, line = 17.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    form?.let { PersonForm(it) { form = null } }
}

@Composable
private fun RedCall(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().shadow(5.dp, shape, clip = false, ambientColor = Color(0xFFD93025), spotColor = Color(0xFFD93025)).clip(shape).background(Color(0xFFD93025)).clickable(onClick = onClick).height(54.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) { SvgIcon(Ei.call, 22.dp, Color.White, 2f); Tx(text, 18.0, 600, Color.White, lines = 1) }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Tool(icon: List<String>, ink: Color, name: String, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.weight(1f).kBox(18, if (on) Color(0xFFD93025) else null).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 11.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SvgIcon(icon, 23.dp, if (on) Color.White else ink, 1.8f)
        Tx(name, 12.5, 500, if (on) Color.White else Kc.ink, Modifier.padding(top = 5.dp), line = 17.0, lines = 1)
    }
}

/** The first letter of a name with its signs: মা from মামা, ডা from ডাক্তার, M from Mother. */
private fun firstLetter(name: String): String {
    val s = name.trim()
    if (s.isEmpty()) return "?"
    val out = StringBuilder().append(s[0])
    var i = 1
    while (i < s.length) {
        val c = s[i]
        if (c == '\u09CD' && i + 1 < s.length) { out.append(c).append(s[i + 1]); i += 2 }
        else if (c in '\u09BE'..'\u09CC' || c == '\u09BC' || c == '\u09D7' || c in '\u0981'..'\u0983') { out.append(c); i++ } else break
    }
    return out.toString().uppercase()
}

@Composable
private fun Face(i: Int, name: String, demo: Boolean, onTap: () -> Unit, onHold: () -> Unit) {
    val (ink, fill) = listOf(Kc.red to Kc.redBg, Kc.blueInk to Kc.blueBg, Kc.green to Kc.greenBg, Kc.violet to Kc.violetBg, Kc.amber to Kc.amberBg)[i % 5]
    Column(Modifier.width(62.dp).faint(demo).pointerInput(name, demo) { detectTapGestures(onLongPress = { onHold() }) { onTap() } }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(50.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) { Tx(firstLetter(name), 19.0, 600, ink, lines = 1) }
        Tx(name, 12.5, 500, modifier = Modifier.padding(top = 5.dp), lines = 1)
    }
}

/** The name and number of one of the own people; also from the contacts of the phone. */
@Composable
private fun PersonForm(p: EmergencyStore.Person, onClose: () -> Unit) {
    val context = LocalContext.current
    val old = p.id > 0
    var name by remember { mutableStateOf(p.name) }
    var phone by remember { mutableStateOf(p.phone) }
    var remove by remember { mutableStateOf(false) }
    val pick = rememberContact { n, number -> if (name.isBlank()) name = n.take(30); phone = number }
    CalDialog(onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Tx(if (old) t("Change", "বদলান") else t("Add a person", "আপনজন যোগ"), 17.0, 600, modifier = Modifier.weight(1f), lines = 1)
            if (old) KIcon(Ki.bin, Kc.red, 19) { remove = true }
        }
        KField(t("Name", "নাম"), name, t("Mother", "মা"), Modifier.fillMaxWidth()) { name = it.take(30) }
        KField(t("Phone number", "ফোন নম্বর"), phone, if (calBn) "০১৭xx-xxxxxx" else "017xx-xxxxxx", Modifier.fillMaxWidth(), KeyboardType.Phone) { phone = it.filter { c -> c.isDigit() || c in "+-() " }.take(20) }
        KBtn(t("Take from contacts", "ফোনের তালিকা থেকে নিন"), Modifier.fillMaxWidth(), Ki.people, white = true, height = 44, size = 14.0, onClick = pick)
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = {
            KBtn(t("Save", "সেভ করুন"), it, height = 44, size = 14.5) {
                if (name.isBlank() || phone.none { c -> c.isDigit() }) islamToast(context, t("Write the name and the number.", "নাম ও নম্বর লিখুন।"))
                else { EmergencyStore.put(context, p.id, name, phone); if (!old) islamToast(context, t("Saved. Keep a finger on the picture to change it.", "সেভ হয়েছে। বদলাতে ছবির ওপর চেপে ধরে রাখুন।")); onClose() }
            }
        })
    }
    if (remove) KAsk(t("Remove ${p.name}?", "${p.name}: মুছবেন?"), "", t("Remove", "মুছুন"), danger = true, onClose = { remove = false }) {
        val at = EmergencyStore.people.indexOfFirst { it.id == p.id }
        EmergencyStore.remove(context, p.id)
        onClose()
        Undo.say(t("${p.name} was removed", "${p.name}: মুছে গেছে")) { EmergencyStore.bring(context, p, at) }
    }
}

/** Opens the contacts of the phone for one number. Only the contact that is tapped is given to the app, so no permission is needed. */
@Composable
private fun rememberContact(onPick: (String, String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val open = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (uri != null) try {
            context.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) onPick(c.getString(1).orEmpty(), c.getString(0).orEmpty()) }
        } catch (ex: Exception) { islamToast(context, t("The contact could not be read.", "কন্টাক্ট পড়া যায়নি।")) }
    }
    return { try { open.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) } catch (ex: Exception) { islamToast(context, t("No contacts app found.", "কন্টাক্ট অ্যাপ পাওয়া যায়নি।")) } }
}

// ---- "I am here now" ----

private class SendPlace(val busy: Boolean, val send: () -> Unit)

/** Finds the place as exactly as the phone can and opens the share list with a map link. The question for the exact place comes only now. */
@Composable
private fun rememberSendPlace(): SendPlace {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val nowhere = { islamToast(context, t("The place was not found. Go near a window or outside and try again.", "জায়গা পাওয়া গেল না। জানালার কাছে বা বাইরে গিয়ে আবার চাপুন।")) }
    fun find() {
        busy = true
        scope.launch {
            try {
                val at = Geo.exact(context)
                if (at == null) nowhere() else {
                    val bn = calBn
                    val link = "https://maps.google.com/?q=" + "%.5f,%.5f".format(Locale.US, at.latitude, at.longitude)
                    val time = LocalTime.now().let { it.hour * 60 + it.minute }
                    val near = Math.round(at.accuracy)
                    shareText(context, if (bn) "আমি এখন এখানে: $link\n${islamTime(time, true)}" + (if (near > 0) ", প্রায় ${dg(near, true)} মিটারের মধ্যে" else "") else "I am here now: $link\n${islamTime(time, false)}" + if (near > 0) ", within about $near m" else "")
                }
            } catch (ex: CancellationException) { throw ex } catch (ex: Exception) { nowhere() } finally { busy = false }
        }
    }
    val switched = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { if (Geo.isOn(context)) find() else busy = false }
    fun phoneSettings() { busy = false; try { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (ex: Exception) { } }
    fun look() {
        if (Geo.isOn(context)) { find(); return }
        busy = true
        scope.launch {
            try {
                LocationServices.getSettingsClient(context).checkLocationSettings(LocationSettingsRequest.Builder().addLocationRequest(LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L).build()).setAlwaysShow(true).build()).await()
                find()
            } catch (ex: CancellationException) { throw ex } catch (ex: ResolvableApiException) { try { switched.launch(IntentSenderRequest.Builder(ex.resolution).build()) } catch (e: Exception) { phoneSettings() } } catch (ex: Exception) { phoneSettings() }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { got ->
        if (got.values.any { it } || Geo.hasPermission(context)) look() else { islamToast(context, t("Allow Location for OneMate to send your place.", "জায়গা পাঠাতে OneMate-কে লোকেশনের অনুমতি দিন।")); openAppSettings(context) }
    }
    return SendPlace(busy) { if (Geo.hasPrecise(context)) look() else ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
}

// ---- H2 ----

@Composable
private fun AllNumbers(onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by remember { mutableStateOf("") }
    val q = same(query.trim())
    val found = if (q.isEmpty()) LINES else LINES.filter { l -> same(listOf(l.number, l.en, l.bn, l.subEn, l.subBn, l.find).joinToString(" ")).let { all -> q.split(' ').all { it in all } } }
    KPage(t("All numbers", "সব নম্বর"), onBack, export = true) {
        KSearch(query, t("Write the problem or the service", "সমস্যা বা সেবার নাম লিখুন"), top = 0.0) { query = it.take(40) }
        GROUPS.forEachIndexed { g, (e, b) ->
            val rows = found.filter { it.group == g }
            if (rows.isNotEmpty()) {
                KHead(t(e, b))
                KCard(h = 0.0, v = 3.0) { Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp)) { rows.forEachIndexed { i, l -> LineRow(l, i > 0, bn) { dial(context, l.number) } } } }
            }
        }
        if (found.isEmpty()) {
            Tx(t("Nothing found. In danger call 999.", "এমন কিছু পাওয়া গেল না। বিপদে ৯৯৯-এ কল করুন।"), 13.0, color = Kc.muted, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
            KCard(h = 0.0, v = 3.0) { Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp)) { LineRow(LINES[0], false, bn) { dial(context, "999") } } }
        }
    }
}

@Composable
private fun LineRow(l: Line, line: Boolean, bn: Boolean, onClick: () -> Unit) {
    KRow(if (bn) l.bn else l.en, if (bn) l.subBn else l.subEn, lead = { SvgIcon(l.icon, 22.dp, l.ink(), 1.8f) }, line = line, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tx(dg(l.number, bn), 17.5, 600, lines = 1)
            Box(Modifier.size(38.dp).clip(CircleShape).background(Kc.greenBg), contentAlignment = Alignment.Center) { SvgIcon(Ei.call, 18.dp, Kc.green, 2f) }
        }
    }
}

// ---- H3 ----

private val BLOOD = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

/** What the page shows: the saved facts, or an example while nothing was written. */
private fun shownInfo(bn: Boolean): EmergencyStore.Info {
    val i = EmergencyStore.info
    if (!i.empty) return i
    val year = LocalDate.now().year - 32
    return if (bn) EmergencyStore.Info("রাশেদ হাসান", year, "B+", "হাঁপানি", "ইনহেলার", "পেনিসিলিন", "স্ত্রী", "০১৭xx-xxxxxx") else EmergencyStore.Info("Rashed Hasan", year, "B+", "Asthma", "Inhaler", "Penicillin", "Wife", "017xx-xxxxxx")
}

private fun age(born: Int, bn: Boolean): String = if (born <= 0) "" else dg((LocalDate.now().year - born).coerceAtLeast(0), bn)

@Composable
private fun MyInfo(onEdit: () -> Unit, onFind: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val demo = EmergencyStore.info.empty
    val i = shownInfo(bn)
    var large by remember { mutableStateOf(false) }
    KPage(t("My info", "আমার তথ্য"), onBack, onSearch = onFind) {
        Gap(6.0)
        KCard(h = 16.0, v = 14.0, round = 22, onClick = onEdit) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(58.dp).faint(demo).clip(CircleShape).background(Kc.redBg), contentAlignment = Alignment.Center) { Tx(i.blood.ifEmpty { "?" }, 22.0, 600, Kc.red, lines = 1) }
                Column(Modifier.weight(1f).faint(demo)) {
                    Tx(i.name.ifEmpty { t("Your name", "আপনার নাম") }, 18.0, 600, line = 25.0, lines = 1)
                    val years = age(i.born, bn)
                    Tx(listOf(if (years.isEmpty()) "" else if (bn) "বয়স $years" else "Age $years", if (i.blood.isEmpty()) "" else if (bn) "রক্তের গ্রুপ ${i.blood}" else "blood group ${i.blood}").filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { t("Blood group not written", "রক্তের গ্রুপ লেখা নেই") }, 13.0, color = Kc.muted, line = 19.0, lines = 1)
                }
                if (demo) DemoTag()
                SvgIcon(Ki.edit, 20.dp, Kc.blue, 1.9f)
            }
        }
        KCard(v = 3.0, onClick = onEdit) {
            infoRows(i, bn).forEachIndexed { k, r -> KRow(r.name, lead = { SvgIcon(r.icon, 21.dp, r.ink, 1.8f) }, line = k > 0) { Box(Modifier.faint(demo || r.value.isEmpty())) { Tx(r.value.ifEmpty { t("not written", "লেখা নেই") }, 15.0, 600, align = TextAlign.End, lines = 2) } } }
        }
        KBtn(t("Show in large letters", "বড় করে দেখান"), Modifier.fillMaxWidth(), ClockIc.full) { if (demo) { islamToast(context, t("Write your facts first.", "আগে আপনার তথ্য লিখুন।")); onEdit() } else large = true }
        Gap(14.0)
        KHead(t("WHAT TO SAY TO 999", "৯৯৯-এ ফোন করে যা বলবেন"))
        KCard(v = 3.0) {
            listOf(
                t("Where", "কোথায়") to t("District, police station, road, a known place nearby", "জেলা, থানা, রাস্তা, কাছের চেনা জায়গা"), t("What happened", "কী হয়েছে") to t("Fire, accident, attack, illness", "আগুন, দুর্ঘটনা, হামলা, অসুস্থতা"),
                t("How many", "কতজন") to t("How many are in danger or hurt", "কতজন বিপদে বা আহত"), t("Do not hang up", "ফোন কাটবেন না") to t("Only when they say so", "তারা বলার পর রাখুন"),
            ).forEachIndexed { k, (a, b) ->
                if (k > 0) KLine()
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(Kc.redBg), contentAlignment = Alignment.Center) { Tx(dg(k + 1, bn), 13.5, 600, Kc.red) }
                    Column(Modifier.weight(1f)) { Tx(a, 14.5, 500, line = 20.0); Tx(b, 12.0, color = Kc.muted, line = 17.0) }
                }
            }
        }
        Tx(t("These facts stay only on this phone and go nowhere", "এসব তথ্য শুধু এই ফোনে থাকে, কোথাও যায় না"), 12.0, color = Kc.muted, line = 17.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    if (large) LargeInfo(i, bn) { large = false }
}

private class InfoRow(val icon: List<String>, val ink: Color, val name: String, val value: String)
private fun infoRows(i: EmergencyStore.Info, bn: Boolean): List<InfoRow> = listOf(
    InfoRow(Ei.heart, Kc.red, if (bn) "অসুখ" else "Illness", i.illness), InfoRow(Ei.medicine, Kc.violet, if (bn) "নিয়মিত ওষুধ" else "Daily medicine", i.medicine),
    InfoRow(Ei.warn, Kc.amber, if (bn) "অ্যালার্জি" else "Allergy", i.allergy), InfoRow(Ei.call, Kc.green, if (bn) "আগে জানাবেন" else "Tell first", listOf(i.contact, dg(i.phone, bn)).filter { it.isNotEmpty() }.joinToString(", ")),
)

/** All facts in large black letters on white, to hold in front of a doctor or a helper. */
@Composable
private fun LargeInfo(i: EmergencyStore.Info, bn: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val ink = Color(0xFF16181D)
    val soft = Color(0xFF6B7280)
    KFull(onClose, Color.White, bright = 1f) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 30.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Tx(i.name.ifEmpty { if (bn) "আমার তথ্য" else "My info" }, 32.0, 600, ink, line = 42.0)
                    if (i.born > 0) Tx((if (bn) "বয়স " else "Age ") + age(i.born, bn), 22.0, 500, soft, line = 30.0)
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFF1F3F6)).clickable(onClick = onClose), contentAlignment = Alignment.Center) { SvgIcon(Ki.close, 20.dp, ink, 2.2f) }
            }
            if (i.blood.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFFDECEA)).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Tx(if (bn) "রক্তের গ্রুপ" else "Blood group", 20.0, 500, Color(0xFFD93025))
                Tx(i.blood, 84.0, 600, Color(0xFFD93025), line = 100.0)
            }
            infoRows(i, bn).filter { it.value.isNotEmpty() }.forEach { r ->
                Column(Modifier.fillMaxWidth().padding(top = 20.dp).then(if (r.icon === Ei.call && i.phone.any { it.isDigit() }) Modifier.clickable { dial(context, i.phone) } else Modifier)) { Tx(r.name, 18.0, 500, soft); Tx(r.value, 30.0, 600, ink, line = 40.0) }
            }
        }
    }
}

@Composable
private fun EditInfo(onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val old = EmergencyStore.info
    var i by remember { mutableStateOf(old) }
    var years by remember { mutableStateOf(if (old.born > 0) (LocalDate.now().year - old.born).toString() else "") }
    val pick = rememberContact { n, number -> i = i.copy(contact = i.contact.ifBlank { n.take(40) }, phone = number.take(20)) }
    var ask by remember { mutableStateOf(false) }
    val d = if (bn) EmergencyStore.Info("রাশেদ হাসান", 32, "B+", "হাঁপানি", "ইনহেলার", "পেনিসিলিন", "স্ত্রী", "০১৭xx-xxxxxx") else EmergencyStore.Info("Rashed Hasan", 32, "B+", "Asthma", "Inhaler", "Penicillin", "Wife", "017xx-xxxxxx")
    KPage(t("Write my info", "আমার তথ্য লিখুন"), onBack, bottom = {
        KTwo(gap = 0.0, a = { KBtn(t("Clear all", "সব মুছুন"), it, white = true, ink = Kc.red) { ask = true } }, b = {
            KBtn(t("Save", "সেভ করুন"), it, Ki.tick) {
                val y = en(years).toIntOrNull() ?: 0
                EmergencyStore.save(context, i.copy(name = i.name.trim(), born = if (y in 1..120) LocalDate.now().year - y else 0, illness = i.illness.trim(), medicine = i.medicine.trim(), allergy = i.allergy.trim(), contact = i.contact.trim(), phone = i.phone.trim()))
                onBack()
            }
        })
    }) {
        Gap(6.0)
        KCard {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KField(t("Name", "নাম"), i.name, d.name, Modifier.fillMaxWidth()) { i = i.copy(name = it.take(40)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KField(t("Age", "বয়স"), years, dg(32, bn), Modifier.weight(1f), KeyboardType.Number) { years = it.take(3) }
                    KDrop(t("Blood group", "রক্তের গ্রুপ"), listOf(Opt(t("Choose", "বেছে নিন"))) + BLOOD.map { Opt(it) }, BLOOD.indexOf(i.blood) + 1, Modifier.weight(1f), inner = true) { k -> i = i.copy(blood = BLOOD.getOrElse(k - 1) { "" }) }
                }
                KField(t("Illness", "অসুখ"), i.illness, d.illness, Modifier.fillMaxWidth()) { i = i.copy(illness = it.take(80)) }
                KField(t("Daily medicine", "নিয়মিত ওষুধ"), i.medicine, d.medicine, Modifier.fillMaxWidth()) { i = i.copy(medicine = it.take(80)) }
                KField(t("Allergy", "অ্যালার্জি"), i.allergy, d.allergy, Modifier.fillMaxWidth()) { i = i.copy(allergy = it.take(80)) }
            }
        }
        KHead(t("TELL FIRST", "আগে জানাবেন"))
        KCard {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KField(t("Who", "কে"), i.contact, d.contact, Modifier.fillMaxWidth()) { i = i.copy(contact = it.take(40)) }
                KField(t("Phone number", "ফোন নম্বর"), i.phone, d.phone, Modifier.fillMaxWidth(), KeyboardType.Phone) { i = i.copy(phone = it.filter { c -> c.isDigit() || c in "+-() " }.take(20)) }
                KBtn(t("Take from contacts", "ফোনের তালিকা থেকে নিন"), Modifier.fillMaxWidth(), Ki.people, white = true, height = 44, size = 14.0, onClick = pick)
            }
        }
        KNote(t("These facts stay only on this phone and go nowhere", "এসব তথ্য শুধু এই ফোনে থাকে, কোথাও যায় না"), Ki.shield)
    }
    if (ask) KAsk(t("Clear all facts?", "সব তথ্য মুছবেন?"), "", t("Clear", "মুছুন"), danger = true, onClose = { ask = false }) { EmergencyStore.save(context, EmergencyStore.Info()); onBack() }
}
