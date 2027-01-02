package com.lantechbd.onemate.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.BuildConfig
import com.lantechbd.onemate.engine.DonateMath
import com.lantechbd.onemate.engine.NumberWords

// ---------------------------------------------------------------------------------------------
// v0.1.457 (samples OneMate-Donate-6 to 10): "Stay with us". The line at the foot of the shortcut folder and the page behind it.
// The numbers and addresses come from donate.properties. This is the version of the app that is given outside the Play Store: a build
// for the Play Store must set Features.donate to false, because there only Google Play's own billing may take the money.
// ---------------------------------------------------------------------------------------------

/** What the owner wrote into donate.properties; a wallet without a number and a way without an address are not shown. */
internal object DonateSetup {
    class Wallet(val id: String, val en: String, val bn: String, val letter: String, val ink: Color, val number: String?, val app: String)

    val wallets: List<Wallet> by lazy {
        listOf(
            Wallet("bkash", "bKash", "বিকাশ", "বি", Color(0xFFD6246E), DonateMath.number(BuildConfig.DONATE_BKASH), "com.bKash.customerapp"),
            Wallet("nagad", "Nagad", "নগদ", "ন", Color(0xFFE9762B), DonateMath.number(BuildConfig.DONATE_NAGAD), "com.konasl.nagad"),
            Wallet("rocket", "Rocket", "রকেট", "র", Color(0xFF7B3A96), DonateMath.number(BuildConfig.DONATE_ROCKET), "com.dbbl.mbs.apps.main"),
        )
    }

    /** The donation page of the website with a payment gateway, for this country and for people abroad. */
    val gateway: Boolean get() = DonateMath.address(BuildConfig.DONATE_LINK, 1, "card") != null
    val abroad: Boolean get() = DonateMath.address(BuildConfig.DONATE_LINKABROAD, 1, "card") != null

    /** True when there is at least one way to give. */
    val ready: Boolean get() = gateway || abroad || wallets.any { it.number != null }

    /** The line in the folder: shown when a way to give is there. While the app is tried out it is shown without one too, so the owner sees it. */
    val shown: Boolean get() = Features.donate && (ready || BuildConfig.DEBUG)
}

private const val HEART = "M12 20.3C7 16.4 3.2 13 3.2 8.9 3.2 6.2 5.3 4.2 7.8 4.2c1.700 0 3.300.9 4.200 2.400.9-1.500 2.500-2.400 4.200-2.400 2.500 0 4.600 2 4.600 4.700 0 4.100-3.800 7.500-8.800 11.400z"

/** The small heart with a light on it. */
@Composable
internal fun HeartSign(size: Dp, top: Color = Color(0xFFFF6B81), foot: Color = Color(0xFFE0314F), modifier: Modifier = Modifier) {
    val heart = remember { PathParser().parsePathString(HEART).toPath() }
    val light = remember { PathParser().parsePathString("M6.100 9.200c0-1.500 1-2.500 2.200-2.600").toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            drawPath(heart, Brush.linearGradient(listOf(top, foot), Offset(5f, 4f), Offset(17f, 20f)))
            drawPath(light, Color.White.copy(alpha = 0.75f), style = Stroke(1.3f, cap = StrokeCap.Round))
        }
    }
}

/** The line at the foot of the shortcut folder. */
@Composable
internal fun DonateLine(top: Int = 14, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 10.dp, end = 10.dp, top = top.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        HeartSign(19.dp)
        Tx(t("Stay with us, with love,", "ভালোবেসে পাশে থাকুন,"), 13.0, 500, if (WhiteLook.on) Color(0xFF3A4150) else Kc.ink, line = 19.0, lines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tx(t("donate", "ডোনেট করুন"), 13.0, 600, Kc.blue, line = 19.0, lines = 1)
            SvgIcon(Ki.right, 15.dp, Kc.blue, 2.5f)
        }
    }
}

// ---- the page ----

private val TEA = listOf("M5 9h11l-1 9.500H6z", "M16 11h1.500a2.300 2.300 0 0 1 0 4.800H15.400", "M8.500 6c0-1.200 1-1.200 1-2.500", "M12 6c0-1.200 1-1.200 1-2.500")
private val SNACK = listOf("M12 4L3.800 18.500h16.400z", "M8.500 14.500h.01M12 11.500h.01M14.800 15h.01")
private val DINNER = listOf("M17.500 20.500V3.500c-2.300 1-3.600 3.600-3.600 6.800 0 1.700.9 2.700 2.100 2.700h1.500", "M6.500 3.500v6.200M4.300 3.500v4a2.200 2.200 0 0 0 4.400 0v-4M6.500 9.700v10.800")
private val TRIP = listOf("M2.800 19.500L9 9.500l3.800 6", "M10.800 19.500l5-7.500 5.400 7.500z", "M2.800 19.500h18.400", "M17.300 7.800a2.100 2.100 0 1 0-.01 0z")
private val OWN = listOf("M15.200 9.800a2.300 2.300 0 1 0-.01 0z", "M8.700 18.800a2.300 2.300 0 1 0-.01 0z", "M4 7.500h9M17.500 7.500H20M4 16.500h2.500M11 16.500h9")
private val CARD = listOf("M3 6.500h18v11.500H3z", "M3 10h18", "M6.500 14.500h4")
private val SHARE = listOf("M18 8a2.600 2.600 0 1 0-.01 0z", "M6 14.600a2.600 2.600 0 1 0-.01 0z", "M18 21.200a2.600 2.600 0 1 0-.01 0z", "M8.300 10.700l7.400-4M8.300 13.300l7.400 4")
private val SHIELD = listOf("M12 3.500l7 2.800v5.200c0 4.300-2.900 7.600-7 9-4.100-1.400-7-4.700-7-9V6.300z", "M9 12l2.200 2.200L15.200 10")

private const val OWN_AMOUNT = 4

/** A way to pay as it stands in the row of small tiles. */
private class Way(val id: String, val name: String, val wallet: DonateSetup.Wallet? = null, val ink: Color = Color.Unspecified)

@Composable
internal fun DonateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val nav = rememberKNav("page")
    // 0 = from Bangladesh, 1 = from abroad
    var side by remember { mutableStateOf(if (!DonateSetup.abroad || DonateSetup.gateway || DonateSetup.wallets.any { it.number != null }) 0 else 1) }
    var pick by remember { mutableStateOf(1) }
    var own by remember { mutableStateOf("") }
    var way by remember { mutableStateOf(0) }
    val bn = calBn
    if (nav.at == "thanks") { Thanks { if (!nav.back()) onBack() }; return }
    val dollar = side == 1
    val sums = if (dollar) DonateMath.DOLLAR else DonateMath.TAKA
    val amount = if (pick == OWN_AMOUNT) DonateMath.amount(own) else sums[pick]
    val ways = when {
        dollar -> listOf(Way("card", "Visa", ink = Kc.blue), Way("card", "Mastercard", ink = Color(0xFFE0662B)), Way("card", "AMEX", ink = Kc.teal))
        DonateSetup.gateway -> DonateSetup.wallets.map { Way(it.id, if (bn) it.bn else it.en, it) } + Way("card", t("Card", "কার্ড"), ink = Kc.blue)
        else -> DonateSetup.wallets.filter { it.number != null }.map { Way(it.id, if (bn) it.bn else it.en, it) }
    }
    val chosen = ways.getOrNull(way.coerceIn(0, (ways.size - 1).coerceAtLeast(0)))
    fun money(n: Long): String = if (dollar) "$" + NumberWords.group(n.toString(), false) else "৳" + NumberWords.group(n.toString(), bn)

    KPage(
        t("Stay with us", "পাশে থাকুন"), onBack,
        over = {
            // The button stays at the foot, on a sheet of its own, while the page scrolls under it
            val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().shadow(14.dp, sheet, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f)).clip(sheet).background(Kc.card)
                    .padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val on = amount != null && chosen != null
                val shape = RoundedCornerShape(26.dp)
                Row(
                    Modifier.fillMaxWidth().height(52.dp).then(if (on) Modifier.shadow(7.dp, shape, false, Color(0x402F6FDB), Color(0x662F6FDB)) else Modifier.alpha(0.5f)).clip(shape)
                        .background(if (WhiteLook.on) Brush.verticalGradient(listOf(Color(0xFF3D7DE8), Color(0xFF2A66CF))) else SolidColor(GColors.Amber))
                        .then(if (on) Modifier.clickable { give(context, amount!!, chosen!!, dollar) { nav.go("thanks") } } else Modifier),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                ) {
                    HeartSign(22.dp, Color(0xFFFFD3DA), Color(0xFFFF93A5))
                    Tx(if (amount == null) t("Donate", "ডোনেট করুন") else if (bn) money(amount) + " ডোনেট করুন" else "Donate " + money(amount), 16.5, 600, if (WhiteLook.on) Color.White else GColors.Ink, line = 24.0, lines = 1)
                }
                Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SvgIcon(SHIELD, 15.dp, Kc.muted, 1.8f)
                    Tx(
                        if (chosen == null) t("No number has been set yet (donate.properties)", "এখনো কোনো নম্বর বসানো হয়নি (donate.properties)")
                        else if (dollar || DonateSetup.gateway) t("A safe payment page opens; you pay only once", "নিরাপদ পেমেন্ট পেজ খুলবে, একবারই কাটবে")
                        else t("You send it yourself, from your own wallet app", "আপনি নিজেই আপনার অ্যাপ থেকে পাঠাবেন"),
                        12.0, 500, Kc.muted, line = 17.0, lines = 1,
                    )
                }
            }
        },
    ) {
        TeaCup(160.dp, false, Modifier.align(Alignment.CenterHorizontally))
        Letter()
        if (DonateSetup.abroad && (DonateSetup.gateway || DonateSetup.wallets.any { it.number != null })) Sides(side) { side = it; way = 0 }
        KGrid(3, 3, 9.0, 10.0) { i, m ->
            val icon = listOf(TEA, SNACK, DINNER)[i]
            val ink = listOf(Color(0xFFC9701F), Kc.blue, Kc.green)[i]
            SumTile(icon, ink, money(sums[i]), listOf(t("A cup of tea", "এক কাপ চা"), t("Tea and snacks", "চা-নাশতা"), t("Dinner", "ডিনার"))[i], pick == i, m) { pick = i }
        }
        SumRow(TRIP, Kc.teal, t("A refreshing trip", "মন ফ্রেশ করার ট্রিপ"), t("Go and travel somewhere for a while", "যান, কোথাও একটু বেড়িয়ে আসুন"), pick == 3, money(sums[3])) { pick = 3 }
        OwnAmount(own, pick == OWN_AMOUNT, if (dollar) "$" else "৳", bn && !dollar, { pick = OWN_AMOUNT }) { own = it }
        if (ways.isNotEmpty()) {
            Tx(t("How to give", "কী দিয়ে দেবেন"), 14.5, 600, modifier = Modifier.padding(start = 3.dp, top = 8.dp, bottom = 9.dp), line = 21.0, lines = 1)
            KGrid(ways.size, ways.size.coerceAtMost(4), 9.0, 12.0) { i, m -> WayTile(ways[i], ways[i] === chosen, m) { way = i } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { tellFriends(context) }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SvgIcon(SHARE, 20.dp, Kc.green, 1.8f)
                Tx(t("Tell a friend", "বন্ধুকে জানান"), 13.5, 600, line = 20.0, lines = 1)
            }
        }
        Tx(
            t("The money goes to the developer of OneMate.\nEvery feature stays open without a donation too.", "টাকা পাবেন OneMate-এর ডেভেলপার।\nডোনেট না করলেও সব ফিচার খোলা থাকবে।"), 11.5, 500, Kc.muted,
            Modifier.fillMaxWidth().padding(top = 9.dp), line = 17.0, align = TextAlign.Center,
        )
        // Room for the button at the foot
        Spacer(Modifier.height(112.dp))
    }
}

/** The words of the developer, signed with his name as he writes it. */
@Composable
private fun Letter() {
    val ink = if (WhiteLook.on) Color(0xFF3A4150) else Kc.soft
    KCard(h = 18.0, v = 16.0, gap = 14.0, round = 22) {
        Tx(t("Dear friend,", "প্রিয় বন্ধু,"), 17.0, 600, line = 25.0)
        listOf(
            t(
                "I made OneMate with love, so it is free for you. But the road behind it was not easy. Behind every page there are long days of work, a great deal of time, and a lot of money from my own pocket.",
                "ভালোবেসে বানিয়েছি, তাই OneMate আপনার জন্য ফ্রি। তবে এর পেছনের পথটা সহজ ছিল না। প্রতিটি পাতার পেছনে আছে দিনের পর দিন পরিশ্রম, অনেকটা সময়, আর নিজের পকেট থেকে করা অনেক খরচ।",
            ),
            t(
                "Still I kept going, because if it makes even one of your days a little easier, all of it was worth it.",
                "তবু থামিনি। কারণ এটা আপনার একটা দিনও যদি একটু সহজ করে, আমার সব কষ্ট সার্থক।",
            ),
            t(
                "Keeping the app running and making it better will cost more. Even a small help from you will mean a great deal to me.",
                "অ্যাপটা চালু রাখতে আর আরও ভালো করতে সামনেও খরচ আছে। আপনার ছোট্ট একটু সাহায্যও আমার অনেক বড় উপকারে আসবে।",
            ),
        ).forEach { Tx(it, 14.3, color = ink, modifier = Modifier.padding(top = 8.dp), line = 23.5) }
        Tx(t("With gratitude and love", "কৃতজ্ঞতা ও ভালোবাসায়"), 13.5, color = Kc.muted, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), line = 20.0, align = TextAlign.End)
        Row(Modifier.fillMaxWidth().padding(top = 1.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.End)) {
            HeartSign(17.dp)
            Tx(t("Md Kawser Ahmed", "মো: কাওসার আহমেদ"), 14.5, 600, Kc.blue, line = 21.0, lines = 1)
        }
    }
}

/** From Bangladesh or from abroad: the words look like the tabs of the home page. */
@Composable
private fun Sides(at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)) {
        listOf(t("From Bangladesh", "বাংলাদেশ থেকে"), t("From abroad", "বিদেশ থেকে")).forEachIndexed { i, word ->
            val on = i == at
            Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { onPick(i) }) {
                Tx(word, 15.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, Modifier.padding(start = 9.dp, end = 9.dp, top = 6.dp, bottom = 10.dp), line = 22.0, lines = 1)
                if (on) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom).padding(horizontal = 5.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(Kc.blue))
            }
        }
    }
}

private fun Modifier.pickBox(on: Boolean, round: Int): Modifier = if (on) this.clip(RoundedCornerShape(round.dp)).background(Kc.blueBg) else this.kBox(round)

@Composable
private fun SumTile(icon: List<String>, ink: Color, sum: String, name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(104.dp).pickBox(on, 18).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        SoftIcon(icon, 28.dp, ink, 1.8f, listOf(0))
        Tx(sum, 18.0, 600, if (on) Kc.blueInk else Kc.ink, Modifier.padding(top = 4.dp), line = 24.0, lines = 1)
        Tx(name, 12.5, 500, if (on) Kc.blueInk else Kc.muted, line = 18.0, lines = 1)
    }
}

@Composable
private fun SumRow(icon: List<String>, ink: Color, name: String, sub: String, on: Boolean, sum: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).heightIn(min = 68.dp).pickBox(on, 18).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SoftIcon(icon, 32.dp, ink, 1.8f, listOf(1, 3))
        Column(Modifier.weight(1f)) {
            Tx(name, 15.0, 600, if (on) Kc.blueInk else Kc.ink, line = 21.0, lines = 1)
            Tx(sub, 12.0, 500, if (on) Kc.blueInk else Kc.muted, line = 17.0, lines = 2)
        }
        Tx(sum, 18.0, 600, if (on) Kc.blueInk else Kc.ink, line = 24.0, lines = 1)
    }
}

/** Any amount: the box is typed in with the keypad of the app, which comes up from the foot of the screen. */
@Composable
private fun OwnAmount(value: String, on: Boolean, sign: String, bn: Boolean, onOpen: () -> Unit, onChange: (String) -> Unit) {
    val pad = rememberNumberPad()
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).pickBox(on, 18).clickable(enabled = !on) { onOpen() }.padding(horizontal = 16.dp, vertical = 13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            SoftIcon(OWN, 29.dp, Kc.violet, 1.8f, listOf(0, 1))
            Column(Modifier.weight(1f)) {
                Tx(t("Your own amount", "নিজের ইচ্ছামতো"), 15.0, 600, if (on) Kc.blueInk else Kc.ink, line = 21.0, lines = 1)
                Tx(t("Type as much as you like", "যত মন চায় লিখুন"), 12.0, 500, if (on) Kc.blueInk else Kc.muted, line = 17.0, lines = 1)
            }
            if (!on) SvgIcon(Ki.right, 18.dp, Kc.faint, 2.3f)
        }
        if (on) {
            val put: (String) -> Unit = { v -> onChange(DonateMath.typed("", en(v).filter { it.isDigit() })) }
            NumberPadHost(pad, true, value, put, allowDot = false)
            // The box takes the keypad as soon as it opens: the user has just asked to type
            androidx.compose.runtime.LaunchedEffect(Unit) { try { focus.requestFocus() } catch (ex: IllegalStateException) { } }
            BasicTextField(
                value = value, onValueChange = put, singleLine = true, readOnly = true, textStyle = txStyle(30.0, 600), cursorBrush = SolidColor(Color.Transparent),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(focus).numberPadFocus(pad, true),
                decorationBox = { inner ->
                    Row(
                        Modifier.fillMaxWidth().height(60.dp).kBox(16), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    ) {
                        Tx(sign, 24.0, 500, Kc.muted, line = 40.0, lines = 1)
                        Box(contentAlignment = Alignment.CenterStart) {
                            Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                            Tx(NumberWords.group(value.ifEmpty { "0" }, bn), 31.0, 600, Kc.ink, Modifier.faint(value.isEmpty()), line = 42.0, lines = 1)
                        }
                        if (pad.focused) Box(Modifier.size(width = 2.dp, height = 31.dp).background(Kc.blue))
                    }
                },
            )
        }
    }
}

@Composable
private fun WayTile(way: Way, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(78.dp).pickBox(on, 17).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
        if (way.wallet != null) Letter(way.wallet, 32) else SoftIcon(CARD, 32.dp, way.ink, 1.8f, listOf(0))
        Tx(way.name, 12.5, 600, if (on) Kc.blueInk else Kc.ink, line = 17.0, lines = 1)
    }
}

@Composable
private fun Letter(w: DonateSetup.Wallet, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(w.ink), contentAlignment = Alignment.Center) { Tx(if (calBn) w.letter else w.en.take(1).uppercase(), size * 0.47, 600, Color.White, lines = 1) }
}

/** What the blue button does: the page of the website opens, or the sheet that tells how to send the money by hand. */
private fun give(context: Context, amount: Long, way: Way, dollar: Boolean, onSent: () -> Unit) {
    val address = DonateMath.address(if (dollar) BuildConfig.DONATE_LINKABROAD else BuildConfig.DONATE_LINK, amount, way.id)
    if (address != null) { context.openUrl(address); return }
    val wallet = way.wallet ?: return
    val number = wallet.number ?: return
    BottomSheet.open { close -> SendByHand(context, wallet, number, amount, close, onSent) }
}

/** Sending by hand: the number with a copy button, three short steps and the user's own wallet app. */
@Composable
private fun ColumnScope.SendByHand(context: Context, w: DonateSetup.Wallet, number: String, amount: Long, close: () -> Unit, onSent: () -> Unit) {
    val bn = calBn
    val sum = "৳" + NumberWords.group(amount.toString(), bn)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Letter(w, 40)
        Column {
            Tx(if (bn) "${w.bn}ে $sum পাঠান" else "Send $sum with ${w.en}", 17.0, 600, line = 24.0, lines = 1)
            Tx(t("To the developer of OneMate", "OneMate-এর ডেভেলপারের কাছে"), 12.0, 500, Kc.muted, line = 17.0, lines = 1)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp).kBox(18, if (WhiteLook.on) Color.White else Kc.field).padding(start = 17.dp, end = 11.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(DonateMath.shown(number), 21.0, 600, modifier = Modifier.weight(1f), line = 30.0, lines = 1, steady = true)
        PillBtn(t("Copy", "কপি")) { ExportKit.copyText(context, number); ExportKit.saidCopied(context) }
    }
    val steps = listOf(
        t("Copy the number.", "নম্বরটা কপি করুন।"),
        if (bn) "${w.bn} অ্যাপে “সেন্ড মানি”-তে যান।" else "Open “Send Money” in the ${w.en} app.",
        if (bn) "নম্বরটা বসিয়ে $sum পাঠান।" else "Put the number in and send $sum.",
    )
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        steps.forEachIndexed { i, s ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(Kc.blueBg), contentAlignment = Alignment.Center) { Tx(dg(i + 1, bn), 12.5, 600, Kc.blueInk, lines = 1) }
                Tx(s, 14.0, 500, Kc.ink, Modifier.weight(1f), line = 20.0)
            }
        }
    }
    val open = remember { context.packageManager.getLaunchIntentForPackage(w.app) }
    Row(Modifier.fillMaxWidth().padding(top = 19.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (open != null) PillBtn(if (bn) "${w.bn} খুলুন" else "Open ${w.en}", Modifier.weight(1f)) {
            ExportKit.copyText(context, number)
            try { context.startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (ex: ActivityNotFoundException) { islamToast(context, t("The app could not be opened", "অ্যাপটা খোলা যায়নি")) }
        }
        PillBtn(t("I have sent it", "পাঠিয়েছি"), Modifier.weight(1f), main = true) { close(); onSent() }
    }
}

private fun tellFriends(context: Context) {
    val text = t("OneMate: one free app for calculations, notes, calendar, prayer times and much more.", "OneMate: হিসাব, নোট, ক্যালেন্ডার, নামাজের সময়সহ অনেক কিছু এক অ্যাপে, একদম ফ্রি।") + "\nhttps://lantechbd.com/onemate"
    try { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)) } catch (ex: ActivityNotFoundException) { }
}

@Composable
private fun Thanks(onBack: () -> Unit) {
    val context = LocalContext.current
    KPage(t("Stay with us", "পাশে থাকুন"), onBack) {
        Spacer(Modifier.height(46.dp))
        TeaCup(226.dp, true, Modifier.align(Alignment.CenterHorizontally))
        Tx(t("Thank you from the heart!", "হৃদয় থেকে ধন্যবাদ!"), 26.0, 600, modifier = Modifier.fillMaxWidth().padding(top = 20.dp), line = 37.0, align = TextAlign.Center)
        Tx(
            t("Because people like you stand by it,\nOneMate has the courage to go on.", "আপনার মতো মানুষ পাশে আছেন বলেই\nOneMate এগিয়ে যাওয়ার সাহস পায়।"), 15.0, 500, Kc.soft,
            Modifier.fillMaxWidth().padding(top = 9.dp), line = 24.0, align = TextAlign.Center,
        )
        Spacer(Modifier.height(30.dp))
        PillBtn(t("Done", "শেষ"), Modifier.fillMaxWidth(), main = true, onClick = onBack)
        Tx(
            t("Tell a friend about OneMate", "বন্ধুকে OneMate-এর কথা জানান"), 14.0, 600, Kc.blue,
            Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).clickable { tellFriends(context) }.padding(horizontal = 12.dp, vertical = 8.dp), line = 20.0, lines = 1,
        )
    }
}

// ---- the picture: a glass of tea with a heart above it ----

private class CupPaths {
    private fun p(d: String) = PathParser().parsePathString(d).toPath()
    val heart = p(HEART)
    val handle = p("M149 104c17-3 25 5 23 17-2 13-15 20-30 20")
    val glass = p("M76 88h74l-7 62c-.8 6.500-5 10-11.500 10h-37c-6.500 0-10.700-3.500-11.500-10z")
    val tea = p("M78.300 103h69.400l-5.300 46c-.7 5.600-4.400 8.500-10 8.500H93.600c-5.600 0-9.300-2.900-10-8.500z")
    val shine = p("M86 99l5 47")
    val light = p("M99 44c0-5.500 3.600-9 8-9.400")
}

private fun DrawScope.oval(x: Float, y: Float, rx: Float, ry: Float, brush: Brush) { drawOval(brush, Offset(x - rx, y - ry), Size(rx * 2, ry * 2)) }

@Composable
private fun TeaCup(width: Dp, glad: Boolean, modifier: Modifier = Modifier) {
    val c = remember { CupPaths() }
    val page = if (WhiteLook.on) WhiteLook.Page else GColors.Background
    Canvas(modifier.size(width = width, height = width * (200f / 226f))) {
        val k = size.width / 226f
        withTransform({ scale(k, k, Offset.Zero) }) {
            drawCircle(Brush.radialGradient(0f to Color(0xFFDCE8FE), 0.7f to Color(0xFFEAF1FE), 1f to page, center = Offset(113f, 95f), radius = 97f), 95f, Offset(113f, 100f))
            oval(113f, 169f, 60f, 12f, SolidColor(Color(0x141F3F7A)))
            oval(113f, 163f, 62f, 12f, Brush.verticalGradient(listOf(Color.White, Color(0xFFCFDCF3)), 151f, 175f))
            oval(113f, 160f, 44f, 7f, SolidColor(Color(0xFFDCE6F7)))
            drawPath(c.handle, Color.White, style = Stroke(9f, cap = StrokeCap.Round))
            drawPath(c.handle, Color(0xFFD6E2F6), style = Stroke(3.4f, cap = StrokeCap.Round))
            drawPath(c.glass, Color(0xFFF4F8FF))
            drawPath(c.tea, Brush.verticalGradient(listOf(Color(0xFFE49A45), Color(0xFFA9551A)), 103f, 158f))
            oval(113f, 103f, 34.7f, 5.6f, SolidColor(Color(0xFFF2B56A)))
            drawPath(c.glass, Brush.horizontalGradient(0f to Color(0x94FFFFFF), 0.25f to Color(0x36FFFFFF), 0.75f to Color(0x1CFFFFFF), 1f to Color(0x7DFFFFFF), startX = 76f, endX = 150f))
            oval(113f, 88f, 37f, 6.4f, SolidColor(Color(0xD9FFFFFF)))
            oval(113f, 88.6f, 32.5f, 4.7f, SolidColor(Color(0xFFE3ECFB)))
            drawPath(c.shine, Color(0xB3FFFFFF), style = Stroke(4f, cap = StrokeCap.Round))
            fun heart(x: Float, y: Float, s: Float, turn: Float, brush: Brush) = withTransform({ translate(x, y); rotate(turn, Offset.Zero); scale(s, s, Offset.Zero) }) { drawPath(c.heart, brush) }
            heart(85f, 20f, 2.33f, 0f, Brush.linearGradient(listOf(Color(0xFFFF7C90), Color(0xFFE0314F)), Offset(5f, 4f), Offset(17f, 20f)))
            drawPath(c.light, Color(0xCCFFFFFF), style = Stroke(3.4f, cap = StrokeCap.Round))
            if (glad) {
                listOf(floatArrayOf(24f, 44f, -18f, .85f), floatArrayOf(184f, 34f, 16f, 1f), floatArrayOf(12f, 104f, 8f, .6f), floatArrayOf(201f, 96f, -12f, .7f), floatArrayOf(52f, 12f, 20f, .6f), floatArrayOf(160f, 8f, -14f, .55f))
                    .forEachIndexed { i, h -> heart(h[0], h[1], h[3], h[2], SolidColor(listOf(Color(0xFFFFB3BF), Color(0xFF8FB6FA), Color(0xFF9AD7B0), Color(0xFFFFD08A))[i % 4])) }
                listOf(floatArrayOf(44f, 84f, 3.2f), floatArrayOf(182f, 76f, 3.6f), floatArrayOf(74f, 30f, 2.6f), floatArrayOf(151f, 30f, 2.6f), floatArrayOf(29f, 134f, 3f), floatArrayOf(200f, 134f, 3f))
                    .forEachIndexed { i, d -> drawCircle(listOf(Color(0xFFFFD08A), Color(0xFF9AD7B0), Color(0xFFFF9CAC), Color(0xFF8FB6FA))[i % 4], d[2], Offset(d[0], d[1])) }
            }
        }
    }
}
