package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// v0.1.322: the 28 further parts of the CNC page (samples OneMate-CNC-advanced-round1..3). Most of them are small tools made of
// typed numbers and a calculation (the same idea as "Everything CNC"); a few keep things on the phone (bit life book, care of the
// machine, job book) or take text (G-code check, lists to send and receive). ALL RULES AND NUMBERS HERE ARE DEMO VALUES
// (rules of thumb): they are not the data of any maker. Not left in: running the machine from the phone, knowing a bit from a
// photo, listening to the cut.

private val MoreGreen = Color(0xFF2FBF71)
private val MoreRed = Color(0xFFF0553F)

/** What the tools need from the CNC page: the text of the current job, and the lists to send and receive. */
internal class MoreEnv(val jobText: String, val exportLists: () -> String, val importLists: (String) -> Int)

/**
 * One further part. [inputs] are (English, Bengali, start value); [choices] (when not empty) are pills whose chosen number is
 * appended to the typed numbers; [calc] returns (English, Bengali, value) lines. A line whose English starts with "~" is a note
 * across the card (English after the "~", Bengali second, no value). [custom] is a part with its own picture or its own memory.
 */
internal class MoreTool(
    val no: String, val en: String, val bn: String, val hintEn: String, val hintBn: String,
    val inputs: List<Triple<String, String, String>> = emptyList(),
    val choices: List<Pair<String, String>> = emptyList(),
    val calc: (List<Double?>) -> List<Triple<String, String, String>> = { emptyList() },
    val custom: (@Composable (MoreEnv) -> Unit)? = null,
)

private fun inp(en: String, bn: String, v: String) = Triple(en, bn, v)
private fun mo(en: String, bn: String, v: Double, digits: Int = 2) = Triple(en, bn, cncFmt(v, digits))
private fun mt(en: String, bn: String, text: String) = Triple(en, bn, text)
private fun note(en: String, bn: String) = Triple("~$en", bn, "")
private fun List<Double?>.has(n: Int): Boolean = size >= n && take(n).none { it == null }
private fun List<Double?>.allPositive(n: Int): Boolean = has(n) && take(n).all { it!! > 0.0 }

private object MorePrefs {
    private fun prefs(c: Context) = c.getSharedPreferences("onemate_cnc_more", Context.MODE_PRIVATE)
    fun get(c: Context, key: String): String = try { prefs(c).getString(key, "") ?: "" } catch (e: Exception) { "" }
    fun put(c: Context, key: String, v: String) { try { prefs(c).edit().putString(key, v).apply() } catch (e: Exception) { } }
    fun getInt(c: Context, key: String, def: Int): Int = try { prefs(c).getInt(key, def) } catch (e: Exception) { def }
    fun putInt(c: Context, key: String, v: Int) { try { prefs(c).edit().putInt(key, v).apply() } catch (e: Exception) { } }
}

internal val CNC_MORE: List<MoreTool> = listOf(
    // 1 Power and bending check
    MoreTool("1", "Power and bending check", "শক্তি ও বাঁকার পরীক্ষা", "will the spindle manage, will the bit hold?", "স্পিন্ডল পারবে কি, বিট টিকবে কি?",
        inputs = listOf(inp("BIT Ø mm", "বিট Ø mm", "6"), inp("STICK-OUT mm", "বের-হওয়া mm", "25"), inp("DEPTH mm", "গভীরতা mm", "6"), inp("WIDTH mm", "প্রস্থ mm", "6"),
            inp("FEED mm/min", "ফিড mm/min", "5000"), inp("RPM", "rpm", "18000"), inp("FLUTES", "ফ্লুট", "2"), inp("kc N/mm²", "kc N/mm²", "10"), inp("SPINDLE kW", "স্পিন্ডল kW", "3")),
        calc = { v ->
            if (!v.allPositive(9)) emptyList()
            else {
                val d = v[0]!!; val l = v[1]!!; val ap = v[2]!!; val ae = v[3]!!; val f = v[4]!!; val rpm = v[5]!!; val z = v[6]!!; val kc = v[7]!!; val kw = v[8]!!
                val power = kc * (ap * ae * f / 60.0) / 1.0e6
                val fz = f / (rpm * z)
                val force = kc * ap * fz
                val inertia = Math.PI * d * d * d * d / 64.0
                val bend = force * l * l * l / (3.0 * 600000.0 * inertia)
                listOf(
                    mo("POWER kW", "শক্তি kW", power, 2), mo("SPINDLE LOAD %", "স্পিন্ডল লোড %", power / kw * 100.0, 0), mo("BIT BENDS mm", "বিট বাঁকে mm", bend, 3),
                    mt("VERDICT", "ফল", if (power > kw) t("too much power", "শক্তি বেশি লাগছে") else if (bend > 0.05) t("bit bends too much", "বিট বেশি বাঁকছে") else t("safe", "নিরাপদ")),
                    note("kc = how hard the material is to cut (wood about 10, aluminium about 700, steel about 2000). Bending limit 0.05 mm. A rough guide only.", "kc = কাটা কত শক্ত (কাঠ প্রায় ১০, অ্যালুমিনিয়াম প্রায় ৭০০, স্টিল প্রায় ২০০০)। বাঁকার সীমা ০.০৫ mm। শুধু মোটামুটি আন্দাজ।"),
                )
            }
        }),
    // 2 More than one cut in a job
    MoreTool("2", "More than one cut in a job", "এক কাজে একাধিক কাট", "time and bit changes of three cuts", "তিন কাটের সময় ও বিট বদল",
        inputs = listOf(inp("CUT 1 min", "কাট ১ মিনিট", "3.2"), inp("BIT 1 mm", "বিট ১ mm", "6"), inp("CUT 2 min", "কাট ২ মিনিট", "0.7"), inp("BIT 2 mm", "বিট ২ mm", "5"),
            inp("CUT 3 min", "কাট ৩ মিনিট", "5.7"), inp("BIT 3 mm", "বিট ৩ mm", "6"), inp("CHANGE min", "বিট বদল মিনিট", "1")),
        calc = { v ->
            if (!v.has(7)) emptyList()
            else {
                val bits = listOf(v[1]!!, v[3]!!, v[5]!!)
                val total = v[0]!! + v[2]!! + v[4]!!
                var changes = 0
                for (i in 1 until bits.size) if (bits[i] != bits[i - 1]) changes++
                val grouped = bits.toSet().size - 1
                val change = v[6]!!
                listOf(
                    mo("TOTAL min", "মোট মিনিট", total + changes * change, 1), mo("CHANGES", "বিট বদল", changes.toDouble(), 0), mo("IF GROUPED", "একই বিট একসাথে", grouped.toDouble(), 0),
                    mo("SAVED min", "বাঁচে মিনিট", (changes - grouped) * change, 1),
                    note("Put the cuts that use the same bit one after the other to save changes. (No drag to reorder in this build.)", "একই বিটের কাট পর পর রাখলে বিট বদল কমে। (এই বিল্ডে টেনে সাজানো নেই।)"),
                )
            }
        }),
    // 3 Sheet use (nesting)
    MoreTool("3", "Sheet use (nesting)", "শিটের ব্যবহার", "sheets for a number of equal parts", "সমান পার্টের জন্য কয় শিট",
        inputs = listOf(inp("SHEET W mm", "শিট প্রস্থ mm", "2440"), inp("SHEET H mm", "শিট উচ্চতা mm", "1220"), inp("GAP mm", "ফাঁক mm", "10"),
            inp("PART W mm", "পার্ট প্রস্থ mm", "400"), inp("PART H mm", "পার্ট উচ্চতা mm", "300"), inp("PARTS", "পার্ট সংখ্যা", "8")),
        calc = { v ->
            if (!v.has(6) || v[0]!! <= 0.0 || v[1]!! <= 0.0 || v[3]!! <= 0.0 || v[4]!! <= 0.0 || v[5]!! <= 0.0) emptyList()
            else {
                val sw = v[0]!!; val sh = v[1]!!; val g = maxOf(v[2]!!, 0.0); val pw = v[3]!!; val ph = v[4]!!; val count = v[5]!!
                fun fit(w: Double, h: Double): Int = (Math.floor((sw + g) / (w + g)) * Math.floor((sh + g) / (h + g))).toInt()
                val per = maxOf(fit(pw, ph), fit(ph, pw))
                if (per <= 0) listOf(note("The part does not fit on the sheet.", "পার্টটি শিটে বসে না।"))
                else {
                    val sheets = Math.ceil(count / per)
                    listOf(mo("PER SHEET", "প্রতি শিটে", per.toDouble(), 0), mo("SHEETS", "শিট", sheets, 0), mo("WASTE %", "অপচয় %", (1.0 - count * pw * ph / (sheets * sw * sh)) * 100.0, 1))
                }
            }
        }),
    // 4 Cost and price
    MoreTool("4", "Cost and price", "খরচ ও দাম", "a quotation for the customer", "কাস্টমারের জন্য দর",
        inputs = listOf(inp("SHEETS", "শিট", "1"), inp("SHEET PRICE", "শিটের দাম", "1850"), inp("MINUTES", "মিনিট", "9.5"), inp("RATE /min", "রেট /মিনিট", "25"),
            inp("BIT WEAR", "বিটের ক্ষয়", "35"), inp("PROFIT %", "লাভ %", "30")),
        calc = { v ->
            if (!v.has(6)) emptyList()
            else {
                val material = v[0]!! * v[1]!!; val machine = v[2]!! * v[3]!!; val cost = material + machine + v[4]!!
                val profit = cost * v[5]!! / 100.0
                listOf(mo("MATERIAL", "মালামাল", material, 0), mo("MACHINE", "মেশিন", machine, 0), mo("COST", "খরচ", cost, 0), mo("PROFIT", "লাভ", profit, 0), mo("PRICE", "দাম", cost + profit, 0))
            }
        }),
    // 5 Joints
    MoreTool("5", "Joints", "জোড়", "finger joint and dog-bone corner", "ফিঙ্গার জোড় ও ডগ-বোন কোণা",
        inputs = listOf(inp("THICKNESS mm", "পুরুত্ব mm", "18"), inp("EDGE LENGTH mm", "ধারের দৈর্ঘ্য mm", "400"), inp("BIT Ø mm", "বিট Ø mm", "6"), inp("GAP mm", "ফাঁক mm", "0.1")),
        calc = { v ->
            if (!v.allPositive(3) || v[3] == null) emptyList()
            else {
                val th = v[0]!!; val len = v[1]!!; val d = v[2]!!; val gap = maxOf(v[3]!!, 0.0)
                var n = Math.round(len / th).toInt()
                if (n < 3) n = 3
                if (n % 2 == 0) n += 1
                val finger = len / n
                listOf(mo("FINGERS", "ফিঙ্গার", n.toDouble(), 0), mo("FINGER mm", "ফিঙ্গার mm", finger, 2), mo("SLOT mm", "স্লট mm", finger + gap, 2), mo("DOG-BONE mm", "ডগ-বোন mm", d / 2.0 * (Math.sqrt(2.0) - 1.0), 2),
                    note("Slot = finger + gap (tight 0.05, normal 0.10, loose 0.20). Dog-bone = how far the bit centre goes into the corner along the diagonal.", "স্লট = ফিঙ্গার + ফাঁক (টাইট ০.০৫, সাধারণ ০.১০, ঢিলা ০.২০)। ডগ-বোন = কোণায় কর্ণ বরাবর বিটের কেন্দ্র কতটা ঢোকে।"))
            }
        }),
    // 6 V-carve and inlay
    MoreTool("6", "V-carve and inlay", "V-কার্ভ ও ইনলে", "depth from the angle of the bit", "বিটের কোণ থেকে গভীরতা",
        inputs = listOf(inp("V ANGLE °", "V কোণ °", "60"), inp("WIDTH mm", "প্রস্থ mm", "10"), inp("POCKET mm", "পকেট mm", "3")),
        calc = { v ->
            if (!v.has(3) || v[0]!! <= 0.0 || v[0]!! >= 180.0) emptyList()
            else {
                val k = Math.tan(Math.toRadians(v[0]!! / 2.0))
                val depth = v[1]!! / (2.0 * k)
                listOf(mo("V DEPTH mm", "V গভীরতা mm", depth, 2), mo("PLUG mm", "প্লাগ mm", v[2]!! + 0.3, 2),
                    note("Plug thickness = pocket depth + 0.3 mm for glue room (a rule of thumb). Cut the plug V deeper than the pocket and sand it flush.", "প্লাগের পুরুত্ব = পকেটের গভীরতা + ০.৩ mm (আঠার জায়গা, সাধারণ নিয়ম)। প্লাগের V পকেটের চেয়ে গভীর কেটে পরে সমান করে ঘষুন।"))
            }
        }),
    // 7 4-axis rotary
    MoreTool("7", "4-axis rotary", "৪-অ্যাক্সিস রোটারি", "round work: degrees and wrap", "গোল কাজ: ডিগ্রি ও মোড়",
        inputs = listOf(inp("DIAMETER mm", "ব্যাস mm", "80"), inp("FEED mm/min", "ফিড mm/min", "1000"), inp("LENGTH mm", "দৈর্ঘ্য mm", "200")),
        calc = { v ->
            if (!v.allPositive(3)) emptyList()
            else {
                val wrap = Math.PI * v[0]!!
                val perDeg = wrap / 360.0
                listOf(mo("WRAP mm", "মোড় mm", wrap, 1), mo("mm PER °", "mm প্রতি °", perDeg, 3), mo("FEED °/min", "ফিড °/min", v[1]!! / perDeg, 0), mo("ONE TURN min", "এক পাক মিনিট", wrap / v[1]!!, 2))
            }
        }),
    // 8 Laser test grid
    MoreTool("8", "Laser test grid", "লেজার টেস্ট গ্রিড", "find power and speed for a new material", "নতুন মেটেরিয়ালের পাওয়ার ও স্পিড খোঁজা", custom = { _ -> MoreLaser() }),
    // 9 G-code check
    MoreTool("9", "G-code check", "G-কোড পরীক্ষা", "paste a program, see its size, time and faults", "প্রোগ্রাম পেস্ট করুন, মাপ, সময় ও ভুল দেখুন", custom = { _ -> MoreGcode() }),
    // 10 Bit life book
    MoreTool("10", "Bit life book", "বিটের আয়ু-খাতা", "how far each bit has cut", "প্রতিটি বিট কত দূর কেটেছে", custom = { _ -> MoreLifeBook() }),
    // 11 Setup sheet
    MoreTool("11", "Setup sheet", "সেটআপ শিট", "the whole job as one text to share", "পুরো কাজ একটি লেখায়, শেয়ার করার জন্য", custom = { env -> MoreSetupSheet(env) }),
    // 12 Machine setup
    MoreTool("12", "Machine setup", "মেশিন সেটআপ", "calibrate steps and squareness", "স্টেপ ও চৌকোনা ঠিক করা",
        inputs = listOf(inp("TOLD mm", "বলা mm", "100"), inp("MEASURED mm", "মাপা mm", "99.62"), inp("STEPS/mm", "স্টেপ/mm", "320"), inp("DIAG 1 mm", "কর্ণ ১ mm", "1414.2"), inp("DIAG 2 mm", "কর্ণ ২ mm", "1416")),
        calc = { v ->
            if (!v.has(5) || v[1]!! <= 0.0 || v[0]!! <= 0.0) emptyList()
            else listOf(
                mo("NEW STEPS/mm", "নতুন স্টেপ/mm", v[2]!! * v[0]!! / v[1]!!, 2), mo("ERROR %", "ভুল %", (v[0]!! - v[1]!!) / v[0]!! * 100.0, 2), mo("OUT OF SQUARE mm", "চৌকোনা ভুল mm", Math.abs(v[3]!! - v[4]!!), 2),
                note("New steps = steps now x told ÷ measured. Equal diagonals mean square. Tool length offset and spoilboard levelling are not in this tool.", "নতুন স্টেপ = এখনকার স্টেপ x বলা ÷ মাপা। দুই কর্ণ সমান হলে চৌকোনা ঠিক। টুল লেংথ অফসেট ও স্পয়েলবোর্ড লেভেল এই টুলে নেই।"),
            )
        }),
    // 13 From a fault to its cure
    MoreTool("13", "From a fault to its cure", "সমস্যা থেকে সমাধান", "pick what you see; the tool says why", "যা দেখছেন বাছুন; টুল কারণ বলবে",
        inputs = listOf(inp("RPM", "rpm", "18000"), inp("FEED mm/min", "ফিড mm/min", "2000"), inp("FLUTES", "ফ্লুট", "2"), inp("CHIP LOW mm", "চিপ কম mm", "0.08"), inp("CHIP HIGH mm", "চিপ বেশি mm", "0.2")),
        choices = listOf("Burnt edge" to "পোড়া ধার", "Fuzzy edge" to "খসখসে ধার", "Bit breaks" to "বিট ভাঙে", "Chatter" to "কাঁপুনি"),
        calc = { v ->
            if (!v.allPositive(5)) emptyList()
            else {
                val rpm = v[0]!!; val feed = v[1]!!; val z = v[2]!!; val lo = v[3]!!; val hi = v[4]!!
                val chip = feed / (rpm * z)
                val target = rpm * z * (lo + hi) / 2.0
                val which = (v.getOrNull(5) ?: 0.0).toInt()
                val why = when (which) {
                    0 -> if (chip < lo) note("The bit rubs: the chip load is too small. Raise the feed.", "বিট ঘষছে: চিপ লোড খুব কম। ফিড বাড়ান।") else note("Chip load is fine, so the bit is blunt or the rpm too high. Lower the rpm or change the bit.", "চিপ লোড ঠিক আছে, তাই বিট ভোঁতা বা rpm বেশি। rpm কমান বা বিট বদলান।")
                    1 -> if (chip > hi) note("The chip load is too high. Lower the feed.", "চিপ লোড বেশি। ফিড কমান।") else note("A blunt bit or the wrong cut direction. Try a new bit, a down-cut or a compression bit.", "ভোঁতা বিট বা ভুল কাটার দিক। নতুন বিট, ডাউন-কাট বা কম্প্রেশন বিট চেষ্টা করুন।")
                    2 -> if (chip > hi) note("The feed is too high for this bit. Lower it.", "এই বিটের জন্য ফিড বেশি। কমান।") else note("Too deep per pass or too much stick-out. Cut shallower and push the bit in the collet.", "প্রতি পাসে বেশি গভীর বা বিট বেশি বেরিয়ে আছে। কম গভীরে কাটুন, বিট কলেটে আরও ঢোকান।")
                    else -> note("Lower the rpm by 10 to 20 %, shorten the stick-out, hold the work down well." + (if (chip < lo) " The chip load is small: raise the feed too." else ""),
                        "rpm ১০–২০% কমান, বিট কম বের রাখুন, কাজ শক্ত করে ধরুন।" + (if (chip < lo) " চিপ লোড কম: ফিডও বাড়ান।" else ""))
                }
                listOf(mo("CHIP LOAD mm", "চিপ লোড mm", chip, 3), mo("TRY FEED mm/min", "চেষ্টা ফিড mm/min", target, 0), mo("TRY rpm", "চেষ্টা rpm", rpm, 0), why)
            }
        }),
    // 14 Which kind of bit
    MoreTool("14", "Which kind of bit", "কোন ধরনের বিট", "up-cut, down-cut, compression", "আপ-কাট, ডাউন-কাট, কম্প্রেশন",
        choices = listOf("Up-cut" to "আপ-কাট", "Down-cut" to "ডাউন-কাট", "Compression" to "কম্প্রেশন"),
        calc = { v ->
            when ((v.getOrNull(0) ?: 0.0).toInt()) {
                0 -> listOf(note("Pulls the chips up and out of the cut: good for deep cuts and metal-like chip clearing; the top face can fray.", "চিপ উপরে টেনে বের করে: গভীর কাটে ভালো; উপরের তল খসখসে হতে পারে।"), note("Best for: deep pockets, slots, plastic.", "ভালো: গভীর পকেট, স্লট, প্লাস্টিক।"))
                1 -> listOf(note("Pushes the chips down: the top face stays clean; the bottom can fray and chips stay in the cut.", "চিপ নিচে ঠেলে: উপরের তল পরিষ্কার; নিচের তল খসখসে হতে পারে।"), note("Best for: clean top face, veneered boards, thin sheet held by vacuum.", "ভালো: পরিষ্কার উপরের তল, ভেনিয়ার বোর্ড, ভ্যাকুয়ামে ধরা পাতলা শিট।"))
                else -> listOf(note("Up-cut flutes at the bottom, down-cut at the top: both faces stay clean. It needs a cut deeper than the down-cut part.", "নিচে আপ-কাট, উপরে ডাউন-কাট: দুই তলই পরিষ্কার। কাট ডাউন-কাট অংশের চেয়ে গভীর হওয়া চাই।"), note("Best for: plywood and laminated panels, both faces seen.", "ভালো: প্লাইউড ও ল্যামিনেটেড প্যানেল, দুই পিঠ দেখা যায় এমন কাজ।"))
            }
        }),
    // 15 Rough and finish
    MoreTool("15", "Rough and finish", "রাফ ও ফিনিশ", "fast first, clean last", "আগে দ্রুত, শেষে পরিষ্কার",
        inputs = listOf(inp("DEPTH mm", "গভীরতা mm", "18"), inp("PER PASS mm", "প্রতি পাস mm", "6"), inp("LEAVE mm", "রেখে দিন mm", "0.3"), inp("PATH m", "পথ m", "7.3"),
            inp("ROUGH mm/min", "রাফ mm/min", "5200"), inp("FINISH mm/min", "ফিনিশ mm/min", "2400")),
        calc = { v ->
            if (!v.allPositive(6)) emptyList()
            else {
                val passes = Math.ceil(v[0]!! / v[1]!!)
                val rough = passes * v[3]!! * 1000.0 / v[4]!!
                val finish = v[3]!! * 1000.0 / v[5]!!
                listOf(mo("ROUGH PASSES", "রাফ পাস", passes, 0), mo("ROUGH min", "রাফ মিনিট", rough, 1), mo("FINISH min", "ফিনিশ মিনিট", finish, 1), mo("TOTAL min", "মোট মিনিট", rough + finish, 1),
                    note("Rough leaves the stock above on every wall; one full-depth finish pass takes it off.", "রাফ প্রতিটি দেয়ালে উপরের পরিমাণ রেখে যায়; এক পূর্ণ-গভীর ফিনিশ পাসে তা কাটা হয়।"))
            }
        }),
    // 16 3D relief
    MoreTool("16", "3D relief", "৩D রিলিফ", "ball-nose bit: ridge height and time", "বল-নোজ বিট: ঢেউয়ের উচ্চতা ও সময়",
        inputs = listOf(inp("BALL Ø mm", "বল Ø mm", "6"), inp("STEP-OVER mm", "স্টেপ-ওভার mm", "0.6"), inp("WIDTH mm", "প্রস্থ mm", "300"), inp("LENGTH mm", "দৈর্ঘ্য mm", "400"), inp("FEED mm/min", "ফিড mm/min", "3000")),
        calc = { v ->
            if (!v.allPositive(5) || v[1]!! >= v[0]!!) emptyList()
            else {
                val r = v[0]!! / 2.0; val s = v[1]!!
                val ridge = r - Math.sqrt(r * r - s * s / 4.0)
                val lines = Math.ceil(v[2]!! / s)
                listOf(mo("RIDGE mm", "ঢেউ mm", ridge, 4), mo("LINES", "লাইন", lines, 0), mo("TIME min", "সময় মিনিট", lines * v[3]!! / v[4]!!, 0), mo("TIME h", "সময় ঘণ্টা", lines * v[3]!! / v[4]!! / 60.0, 2))
            }
        }),
    // 17 Text and fine detail
    MoreTool("17", "Text and fine detail", "লেখা ও সূক্ষ্ম কাজ", "the thinnest bit a design needs", "ডিজাইনের জন্য সবচেয়ে সরু বিট",
        inputs = listOf(inp("THINNEST mm", "সবচেয়ে সরু mm", "1.8"), inp("BIT Ø mm", "বিট Ø mm", "3"), inp("V ANGLE °", "V কোণ °", "60")),
        calc = { v ->
            if (!v.allPositive(3) || v[2]!! >= 180.0) emptyList()
            else {
                val maxBit = v[0]!! * 0.8
                listOf(mo("MAX FLAT BIT mm", "সর্বোচ্চ ফ্ল্যাট বিট mm", maxBit, 2), mt("THIS BIT", "এই বিট", if (v[1]!! <= maxBit) t("fits", "বসে") else t("too thick", "খুব মোটা")),
                    mo("V DEPTH mm", "V গভীরতা mm", v[0]!! / (2.0 * Math.tan(Math.toRadians(v[2]!! / 2.0))), 2),
                    note("A flat bit should be at most 0.8 of the thinnest stroke. Thinner strokes need a V-bit: it cuts that width at the depth shown.", "ফ্ল্যাট বিট সবচেয়ে সরু দাগের ০.৮ গুণের বেশি নয়। আরও সরু দাগে V-বিট লাগে: দেখানো গভীরতায় সেই প্রস্থ কাটে।"))
            }
        }),
    // 18 Vacuum hold
    MoreTool("18", "Vacuum hold", "ভ্যাকুয়াম ধরে রাখা", "will a small part stay in place?", "ছোট পার্ট জায়গায় থাকবে কি?",
        inputs = listOf(inp("VACUUM kPa", "ভ্যাকুয়াম kPa", "60"), inp("PART W mm", "পার্ট প্রস্থ mm", "100"), inp("PART L mm", "পার্ট দৈর্ঘ্য mm", "100"), inp("FRICTION", "ঘর্ষণ", "0.3"), inp("CUT FORCE N", "কাটার বল N", "60")),
        calc = { v ->
            if (!v.allPositive(5)) emptyList()
            else {
                val down = v[0]!! * v[1]!! * v[2]!! / 1000.0
                val side = down * v[3]!! * 0.5
                listOf(mo("PULL DOWN N", "টান নিচে N", down, 0), mo("SIDE HOLD N", "পাশে ধরা N", side, 0), mt("VERDICT", "ফল", if (side >= v[4]!! * 1.5) t("holds", "ধরে রাখবে") else t("may slide", "সরে যেতে পারে")),
                    note("If it may slide: use tabs, an onion skin of 0.3 mm, or a smaller bit. Side hold = pull x friction x 0.5 (a rule of thumb).", "সরে যেতে পারলে: ট্যাব, ০.৩ mm পাতলা স্তর রাখা বা ছোট বিট। পাশে ধরা = টান x ঘর্ষণ x ০.৫ (সাধারণ নিয়ম)।"))
            }
        }),
    // 19 Plasma
    MoreTool("19", "Plasma", "প্লাজমা", "amps, height, pierce, kerf for steel", "স্টিলের জন্য অ্যাম্প, উচ্চতা, পিয়ার্স, কার্ফ",
        inputs = listOf(inp("STEEL mm", "স্টিল mm", "6")),
        calc = { v ->
            if (!v.allPositive(1)) emptyList()
            else {
                val th = v[0]!!
                listOf(mo("AMPS", "অ্যাম্প", 10.0 + 6.0 * th, 0), mo("SPEED mm/min", "গতি mm/min", 11000.0 / th, 0), mo("CUT HEIGHT mm", "কাটার উচ্চতা mm", 1.5, 1), mo("PIERCE HEIGHT mm", "পিয়ার্স উচ্চতা mm", 3.75, 2),
                    mo("PIERCE DELAY s", "পিয়ার্স দেরি s", 0.3 + 0.03 * th, 2), mo("KERF mm", "কার্ফ mm", 1.2 + 0.03 * th, 2),
                    note("Rules of thumb for mild steel. Use the chart of your torch maker.", "মাইল্ড স্টিলের সাধারণ নিয়ম। আপনার টর্চ কোম্পানির চার্ট দেখুন।"))
            }
        }),
    // 20 Lathe
    MoreTool("20", "Lathe", "লেদ", "surface speed, thread, taper", "সারফেস স্পিড, থ্রেড, টেপার",
        inputs = listOf(inp("DIA mm", "ব্যাস mm", "40"), inp("Vc m/min", "Vc m/min", "120"), inp("PITCH mm", "পিচ mm", "1.5"), inp("SMALL DIA mm", "ছোট ব্যাস mm", "30"), inp("LENGTH mm", "দৈর্ঘ্য mm", "50")),
        calc = { v ->
            if (!v.allPositive(5)) emptyList()
            else {
                val d = v[0]!!; val p = v[2]!!
                listOf(mo("RPM", "rpm", 1000.0 * v[1]!! / (Math.PI * d), 0), mo("THREAD DEPTH mm", "থ্রেডের গভীরতা mm", 0.6134 * p, 2), mo("MINOR DIA mm", "মাইনর ব্যাস mm", d - 1.2269 * p, 2),
                    mo("TAPER HALF-ANGLE °", "টেপার অর্ধ-কোণ °", Math.toDegrees(Math.atan((d - v[3]!!) / (2.0 * v[4]!!))), 2))
            }
        }),
    // 21 Metal milling
    MoreTool("21", "Metal milling", "ধাতু কাটা", "aluminium, steel, brass", "অ্যালুমিনিয়াম, স্টিল, ব্রাস",
        inputs = listOf(inp("BIT Ø mm", "বিট Ø mm", "6"), inp("FLUTES", "ফ্লুট", "3"), inp("MAX rpm", "সর্বোচ্চ rpm", "24000")),
        choices = listOf("Aluminium" to "অ্যালুমিনিয়াম", "Mild steel" to "মাইল্ড স্টিল", "Brass" to "ব্রাস"),
        calc = { v ->
            if (!v.allPositive(3)) emptyList()
            else {
                val which = (v.getOrNull(3) ?: 0.0).toInt()
                val vc = if (which == 0) 250.0 else if (which == 1) 60.0 else 150.0
                val fzk = if (which == 0) 0.0083 else if (which == 1) 0.005 else 0.0094
                val d = v[0]!!
                val rpm = minOf(1000.0 * vc / (Math.PI * d), v[2]!!)
                val feed = rpm * v[1]!! * fzk * d
                listOf(mo("rpm", "rpm", rpm, 0), mo("FEED mm/min", "ফিড mm/min", feed, 0), mo("CHIP LOAD mm", "চিপ লোড mm", fzk * d, 3),
                    note("Coolant or an air blast, climb cutting, rigid machines only. Demo values: check the chart of your bit.", "কুল্যান্ট বা এয়ার ব্লাস্ট, ক্লাইম্ব কাটিং, শুধু শক্ত মেশিনে। ডেমো মান: বিটের চার্ট দেখুন।"))
            }
        }),
    // 22 Care of the machine
    MoreTool("22", "Care of the machine", "মেশিনের যত্ন", "hours and what is due", "ঘণ্টা ও কী করার সময় হলো", custom = { _ -> MoreCare() }),
    // 23 Job book
    MoreTool("23", "Job book", "কাজের খাতা", "past jobs with their values", "আগের কাজ ও তাদের মান", custom = { env -> MoreJobBook(env) }),
    // 24 mm and inch
    MoreTool("24", "mm and inch in one tap", "mm ও ইঞ্চি এক ট্যাপে", "for buyers who work in inches", "যারা ইঞ্চিতে কাজ করেন তাদের জন্য",
        inputs = listOf(inp("FEED", "ফিড", "4320"), inp("BIT", "বিট", "6"), inp("CHIP LOAD", "চিপ লোড", "0.12"), inp("SHEET W", "শিট প্রস্থ", "1220"), inp("SHEET H", "শিট উচ্চতা", "2440")),
        choices = listOf("mm → inch" to "mm → ইঞ্চি", "inch → mm" to "ইঞ্চি → mm"),
        calc = { v ->
            if (!v.has(5)) emptyList()
            else {
                val toInch = (v.getOrNull(5) ?: 0.0).toInt() == 0
                val k = if (toInch) 1.0 / 25.4 else 25.4
                val u = if (toInch) "in" else "mm"
                listOf(mo("FEED $u/min", "ফিড $u/min", v[0]!! * k, 2), mo("BIT $u", "বিট $u", v[1]!! * k, 4), mo("CHIP LOAD $u", "চিপ লোড $u", v[2]!! * k, 4), mo("SHEET W $u", "শিট প্রস্থ $u", v[3]!! * k, 2), mo("SHEET H $u", "শিট উচ্চতা $u", v[4]!! * k, 2))
            }
        }),
    // 25 My own bits and machines
    MoreTool("25", "My own bits and machines", "আমার নিজের বিট ও মেশিন", "add them yourself; the page uses them at once", "নিজে যোগ করুন; পেজ সঙ্গে সঙ্গে ব্যবহার করে",
        calc = { _ ->
            listOf(note("This is already on the page: open the Machine, Material or Bit dropdown and tap + New (Edit changes one). Your entries are kept on the phone and the page uses them at once. Send them to a friend with tool 26.", "এটা পেজে আগেই আছে: মেশিন, মেটেরিয়াল বা বিটের ড্রপডাউন খুলে + New চাপুন (Edit দিয়ে বদলান)। আপনার যোগ করা ফোনে থাকে ও পেজ সঙ্গে সঙ্গে ব্যবহার করে। বন্ধুকে পাঠাতে ২৬ নম্বর টুল।"))
        }),
    // 26 Send and receive the lists
    MoreTool("26", "Send and receive the lists", "তালিকা পাঠানো ও নেওয়া", "as text: to a friend, or as a back-up", "লেখা আকারে: বন্ধুকে বা ব্যাক-আপ হিসেবে", custom = { env -> MoreSendReceive(env) }),
    // 27 Figures of the shop
    MoreTool("27", "Figures of the shop", "দোকানের হিসাব", "jobs, hours and income by month", "মাস ধরে কাজ, ঘণ্টা ও আয়", custom = { _ -> MoreFigures() }),
    // 28 Other work of a furniture shop (four small tools)
    MoreTool("28a", "Edge banding", "এজ ব্যান্ডিং", "tape for doors and panels", "দরজা ও প্যানেলের টেপ",
        inputs = listOf(inp("DOORS", "দরজা", "8"), inp("W mm", "প্রস্থ mm", "450"), inp("H mm", "উচ্চতা mm", "700"), inp("EDGES 1-4", "ধার ১-৪", "4"), inp("WASTE %", "অপচয় %", "10")),
        calc = { v ->
            if (!v.has(5) || v[0]!! <= 0.0 || v[1]!! <= 0.0 || v[2]!! <= 0.0) emptyList()
            else {
                val w = v[1]!!; val h = v[2]!!
                val edges = v[3]!!.toInt().coerceIn(1, 4)
                val per = when (edges) { 1 -> h; 2 -> 2.0 * h; 3 -> 2.0 * h + w; else -> 2.0 * h + 2.0 * w }
                val plain = v[0]!! * per / 1000.0
                listOf(mo("PER DOOR m", "প্রতি দরজা m", per / 1000.0, 2), mo("TAPE m", "টেপ m", plain, 1), mo("WITH WASTE m", "অপচয়সহ m", plain * (1.0 + maxOf(v[4]!!, 0.0) / 100.0), 1))
            }
        }),
    MoreTool("28b", "Hinge and shelf holes", "কবজা ও তাকের গর্ত", "35 mm cup and the 32 mm system", "৩৫ mm কাপ ও ৩২ mm সিস্টেম",
        inputs = listOf(inp("DOOR H mm", "দরজা উচ্চতা mm", "1200"), inp("SIDE H mm", "পাশের উচ্চতা mm", "720"), inp("FROM EDGE mm", "ধার থেকে mm", "100")),
        calc = { v ->
            if (!v.allPositive(3) || v[0]!! <= 2.0 * v[2]!!) emptyList()
            else {
                val dh = v[0]!!
                val hinges = if (dh <= 900.0) 2 else if (dh <= 1600.0) 3 else if (dh <= 2000.0) 4 else 5
                val rows = if (v[1]!! > 74.0) Math.floor((v[1]!! - 74.0) / 32.0).toInt() + 1 else 0
                listOf(mo("HINGES", "কবজা", hinges.toDouble(), 0), mo("SPACING mm", "দূরত্ব mm", (dh - 2.0 * v[2]!!) / (hinges - 1), 1), mo("SHELF HOLES", "তাকের গর্ত সারি", rows.toDouble(), 0),
                    note("Cup hole 35 mm, about 22.5 mm from the door edge. Shelf holes 32 mm apart, the first 37 mm from the end.", "কাপের গর্ত ৩৫ mm, দরজার ধার থেকে প্রায় ২২.৫ mm। তাকের গর্ত ৩২ mm দূরে দূরে, প্রথমটি মাথা থেকে ৩৭ mm।"))
            }
        }),
    MoreTool("28c", "Drawer box", "ড্রয়ার বাক্স", "sizes of five parts from the opening", "খোলা জায়গা থেকে পাঁচ পার্টের মাপ",
        inputs = listOf(inp("OPENING W mm", "খোলা প্রস্থ mm", "500"), inp("DEPTH mm", "গভীরতা mm", "450"), inp("THICK mm", "পুরুত্ব mm", "15"), inp("CLEAR /side mm", "ফাঁক /পাশ mm", "12.5"), inp("GROOVE mm", "খাঁজ mm", "6")),
        calc = { v ->
            if (!v.has(5) || v[0]!! <= 0.0 || v[1]!! <= 0.0 || v[2]!! <= 0.0) emptyList()
            else {
                val outer = v[0]!! - 2.0 * v[3]!!
                val inner = outer - 2.0 * v[2]!!
                if (inner <= 0.0) emptyList()
                else listOf(mo("OUTER W mm", "বাইরের প্রস্থ mm", outer, 1), mo("FRONT+BACK W mm", "সামনে+পিছনে প্রস্থ mm", inner, 1), mo("SIDE L mm", "পাশের দৈর্ঘ্য mm", v[1]!!, 1),
                    mt("BOTTOM mm", "তলা mm", cncFmt(inner + 2.0 * v[4]!!, 1) + " x " + cncFmt(v[1]!! - v[2]!! + v[4]!!, 1)), note("Two sides, front, back and bottom. The bottom sits in a groove.", "দুই পাশ, সামনে, পিছনে ও তলা। তলা খাঁজে বসে।"))
            }
        }),
    MoreTool("28d", "Panel saw cut list", "প্যানেল করাতের কাট তালিকা", "how many pieces from sheets", "শিট থেকে কয়টা টুকরো",
        inputs = listOf(inp("SHEET W mm", "শিট প্রস্থ mm", "2440"), inp("SHEET H mm", "শিট উচ্চতা mm", "1220"), inp("SAW KERF mm", "করাত mm", "3"), inp("PIECE W mm", "টুকরো প্রস্থ mm", "560"), inp("PIECE H mm", "টুকরো উচ্চতা mm", "720"), inp("PIECES", "টুকরো", "23")),
        calc = { v ->
            if (!v.has(6) || v[0]!! <= 0.0 || v[1]!! <= 0.0 || v[3]!! <= 0.0 || v[4]!! <= 0.0 || v[5]!! <= 0.0) emptyList()
            else {
                val sw = v[0]!!; val sh = v[1]!!; val g = maxOf(v[2]!!, 0.0); val pw = v[3]!!; val ph = v[4]!!
                fun fit(w: Double, h: Double): Int = (Math.floor((sw + g) / (w + g)) * Math.floor((sh + g) / (h + g))).toInt()
                val per = maxOf(fit(pw, ph), fit(ph, pw))
                if (per <= 0) listOf(note("The piece does not fit on the sheet.", "টুকরোটি শিটে বসে না।"))
                else listOf(mo("PER SHEET", "প্রতি শিটে", per.toDouble(), 0), mo("SHEETS", "শিট", Math.ceil(v[5]!! / per), 0),
                    note("Equal pieces only, in straight rows (guillotine cuts). Mixed sizes need a cutting program.", "শুধু সমান টুকরো, সোজা সারিতে। মিশ্র মাপে কাটিং প্রোগ্রাম লাগে।"))
            }
        }),
)

/** The row of the CNC page that holds all further parts: a dropdown to choose one, then its card. */
@Composable
internal fun CncMoreSection(env: MoreEnv) {
    var at by remember { mutableStateOf(0) }
    var dropOpen by remember { mutableStateOf(false) }
    val tool = CNC_MORE[at.coerceIn(0, CNC_MORE.size - 1)]
    val ink = GColors.TextPrimary
    val amber = GColors.Amber
    var vals by remember(at) { mutableStateOf(tool.inputs.map { it.third }) }
    var choice by remember(at) { mutableStateOf(0) }
    CncDrop(t("Part", "অংশ"), tool.no + " · " + t(tool.en, tool.bn), dropOpen, { dropOpen = it }, modifier = Modifier.fillMaxWidth(), menuWidth = 300) {
        CncMenuList(CNC_MORE.map { it.no + " · " + t(it.en, it.bn) }, at) { at = it; dropOpen = false }
    }
    BasicText(t(tool.hintEn, tool.hintBn) + " · " + t("demo rules", "ডেমো নিয়ম"), style = label(11, GColors.TextSecondary))
    CncCard {
        val custom = tool.custom
        if (custom != null) custom(env)
        else {
            if (tool.choices.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tool.choices.forEachIndexed { i, c -> CncPill(t(c.first, c.second), Modifier.weight(1f), lit = choice == i) { choice = i } }
            }
            tool.inputs.indices.chunked(3).forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { k ->
                        CncValue(t(tool.inputs[k].first, tool.inputs[k].second), vals.getOrNull(k) ?: "", ink) { text ->
                            vals = vals.mapIndexed { j, old -> if (j == k) text else old }
                        }
                    }
                    repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            val numbers: List<Double?> = tool.inputs.indices.map { k -> cncAny(vals.getOrNull(k) ?: "") } + (if (tool.choices.isEmpty()) emptyList<Double?>() else listOf<Double?>(choice.toDouble()))
            val results = tool.calc(numbers)
            if (results.isEmpty()) BasicText(t("Type the numbers to see the answer.", "উত্তর দেখতে সংখ্যা লিখুন।"), style = label(11, GColors.TextSecondary))
            else {
                val notes = results.filter { it.first.startsWith("~") }
                val boxes = results.filter { !it.first.startsWith("~") }
                boxes.chunked(3).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        line.forEach { r -> CncShown(t(r.first, r.second), r.third, amber) }
                        repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                notes.forEach { n -> BasicText(t(n.first.drop(1), n.second), style = label(11, GColors.TextSecondary)) }
            }
        }
    }
}

/** A box for a longer text (pasted G-code, pasted lists). */
@Composable
private fun MoreTextBox(value: String, hint: String, boxHeight: Int, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().height(boxHeight.dp).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(10.dp)) {
        BasicTextField(
            value = value, onValueChange = { onChange(it.take(60000)) },
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            cursorBrush = SolidColor(GColors.Amber), modifier = Modifier.fillMaxWidth(),
        )
        if (value.isEmpty()) BasicText(hint, style = label(12, GColors.TextSecondary))
    }
}

// ---- 8 Laser test grid ----

@Composable
private fun MoreLaser() {
    val context = LocalContext.current
    var pMin by remember { mutableStateOf("20") }
    var pMax by remember { mutableStateOf("80") }
    var sMin by remember { mutableStateOf("5") }
    var sMax by remember { mutableStateOf("40") }
    var pick by remember { mutableStateOf(MorePrefs.getInt(context, "lgPick", -1)) }
    val rows = 4
    val cols = 6
    val p0 = cncAny(pMin); val p1 = cncAny(pMax); val s0 = cncAny(sMin); val s1 = cncAny(sMax)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("POWER MIN %", "পাওয়ার কম %"), pMin, GColors.TextPrimary) { pMin = it }
            CncValue(t("POWER MAX %", "পাওয়ার বেশি %"), pMax, GColors.TextPrimary) { pMax = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("SPEED MIN mm/s", "স্পিড কম mm/s"), sMin, GColors.TextPrimary) { sMin = it }
            CncValue(t("SPEED MAX mm/s", "স্পিড বেশি mm/s"), sMax, GColors.TextPrimary) { sMax = it }
        }
        if (p0 == null || p1 == null || s0 == null || s1 == null) BasicText(t("Type the four numbers.", "চারটি সংখ্যা লিখুন।"), style = label(11, GColors.TextSecondary))
        else {
            BasicText(t("Power grows down the rows, speed along the columns. Burn the grid, then tap the best square.", "পাওয়ার নিচের দিকে বাড়ে, স্পিড ডানে বাড়ে। গ্রিড পুড়িয়ে সেরা ঘরে ট্যাপ করুন।"), style = label(11, GColors.TextSecondary))
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until cols) {
                        val id = r * cols + c
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                                .background(if (pick == id) MoreGreen else GColors.Amber.copy(alpha = 0.10f + 0.4f * r / (rows - 1)))
                                .clickable { pick = id; MorePrefs.putInt(context, "lgPick", id) },
                        )
                    }
                }
            }
            if (pick in 0 until rows * cols) {
                val r = pick / cols; val c = pick % cols
                val power = p0 + (p1 - p0) * r / (rows - 1)
                val speed = s0 + (s1 - s0) * c / (cols - 1)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CncShown(t("BEST POWER %", "সেরা পাওয়ার %"), cncFmt(power, 1), MoreGreen)
                    CncShown(t("BEST SPEED mm/s", "সেরা স্পিড mm/s"), cncFmt(speed, 1), MoreGreen)
                }
            }
        }
    }
}

// ---- 9 G-code check ----

private class GcodeResult(val lines: Int, val seconds: Double, val minX: Double, val maxX: Double, val minY: Double, val maxY: Double, val minZ: Double, val faults: List<String>)

private val GCODE_WORD = Regex("([A-Z])\\s*(-?\\d*\\.?\\d+)")

/** Reads straight moves (arcs are counted as their chord), the time, the size of the path and a few faults. */
private fun gcodeCheck(text: String, tableW: Double, tableH: Double, rapid: Double): GcodeResult {
    var x = 0.0; var y = 0.0; var z = 0.0
    var feed = 0.0
    var mode = 0
    var unit = 1.0
    var spindle = false
    var seconds = 0.0
    var minX = Double.MAX_VALUE; var maxX = -Double.MAX_VALUE; var minY = Double.MAX_VALUE; var maxY = -Double.MAX_VALUE; var minZ = 0.0
    var count = 0
    val faults = ArrayList<String>()
    var noSpindle = false; var noFeed = false; var outside = false
    text.lines().forEachIndexed { index, raw ->
        val line = raw.substringBefore(';').replace(Regex("\\([^)]*\\)"), "").uppercase(Locale.US).trim()
        if (line.isEmpty()) return@forEachIndexed
        count++
        var nx = x; var ny = y; var nz = z
        var moved = false
        for (m in GCODE_WORD.findAll(line)) {
            val letter = m.groupValues[1]
            val num = m.groupValues[2].toDoubleOrNull() ?: continue
            when (letter) {
                "G" -> {
                    val g = num.toInt()
                    if (g in 0..3) mode = g
                    else if (g == 20) unit = 25.4
                    else if (g == 21) unit = 1.0
                }
                "M" -> {
                    val mc = num.toInt()
                    if (mc == 3 || mc == 4) spindle = true
                    else if (mc == 5) spindle = false
                }
                "F" -> feed = num * unit
                "X" -> { nx = num * unit; moved = true }
                "Y" -> { ny = num * unit; moved = true }
                "Z" -> { nz = num * unit; moved = true }
            }
        }
        if (moved) {
            val dist = Math.sqrt((nx - x) * (nx - x) + (ny - y) * (ny - y) + (nz - z) * (nz - z))
            if (mode == 0) seconds += dist / rapid * 60.0
            else if (feed > 0.0) seconds += dist / feed * 60.0
            else if (dist > 0.0 && !noFeed) { noFeed = true; faults.add(t("line ", "লাইন ") + (index + 1) + t(" cuts with no feed (F)", " ফিড (F) ছাড়া কাটে")) }
            if (mode != 0 && nz <= 0.0 && !spindle && !noSpindle) { noSpindle = true; faults.add(t("line ", "লাইন ") + (index + 1) + t(": cut starts before the spindle (M3)", ": স্পিন্ডল (M3) চালুর আগে কাট শুরু")) }
            if ((nx < 0.0 || nx > tableW || ny < 0.0 || ny > tableH) && !outside) { outside = true; faults.add(t("line ", "লাইন ") + (index + 1) + t(" leaves the table", " টেবিলের বাইরে যায়")) }
            x = nx; y = ny; z = nz
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            if (z < minZ) minZ = z
        }
    }
    if (minX == Double.MAX_VALUE) { minX = 0.0; maxX = 0.0; minY = 0.0; maxY = 0.0 }
    return GcodeResult(count, seconds, minX, maxX, minY, maxY, minZ, faults)
}

@Composable
private fun MoreGcode() {
    var text by remember { mutableStateOf("") }
    var tw by remember { mutableStateOf("1300") }
    var th by remember { mutableStateOf("2500") }
    var rapid by remember { mutableStateOf("8000") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MoreTextBox(text, t("Paste the G-code here (copy it from your file).", "এখানে G-কোড পেস্ট করুন (ফাইল থেকে কপি করে)।"), 140) { text = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("TABLE X mm", "টেবিল X mm"), tw, GColors.TextPrimary) { tw = it }
            CncValue(t("TABLE Y mm", "টেবিল Y mm"), th, GColors.TextPrimary) { th = it }
            CncValue(t("RAPID mm/min", "র‍্যাপিড mm/min"), rapid, GColors.TextPrimary) { rapid = it }
        }
        val w = cncAny(tw); val h = cncAny(th); val r = cncAny(rapid)
        if (text.isBlank() || w == null || h == null || r == null || r <= 0.0) BasicText(t("Paste a program to see its size, time and faults.", "মাপ, সময় ও ভুল দেখতে প্রোগ্রাম পেস্ট করুন।"), style = label(11, GColors.TextSecondary))
        else {
            val res = gcodeCheck(text, w, h, r)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CncShown(t("LINES", "লাইন"), res.lines.toString(), GColors.Amber)
                CncShown(t("TIME min", "সময় মিনিট"), cncFmt(res.seconds / 60.0, 1), GColors.Amber)
                CncShown(t("DEEPEST mm", "সবচেয়ে গভীর mm"), cncFmt(-res.minZ, 1), GColors.Amber)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CncShown(t("X mm", "X mm"), cncFmt(res.minX, 0) + " … " + cncFmt(res.maxX, 0), GColors.Amber)
                CncShown(t("Y mm", "Y mm"), cncFmt(res.minY, 0) + " … " + cncFmt(res.maxY, 0), GColors.Amber)
            }
            if (res.faults.isEmpty()) BasicText(t("No fault found by these simple checks.", "এই সহজ পরীক্ষায় কোনো ভুল পাওয়া যায়নি।"), style = label(11, MoreGreen, FontWeight.SemiBold))
            else res.faults.forEach { BasicText(it, style = label(11, MoreRed, FontWeight.SemiBold)) }
            BasicText(t("Arcs are counted as straight chords; time is a guess from the feed. Not a simulation.", "চাপ সোজা রেখা ধরা হয়; সময় ফিড থেকে আন্দাজ। সিমুলেশন নয়।"), style = label(10, GColors.TextSecondary))
        }
    }
}

// ---- 10 Bit life book ----

@Composable
private fun MoreLifeBook() {
    val context = LocalContext.current
    // Each row: name, metres used, life in metres
    val rows = remember {
        mutableStateListOf<List<String>>().apply {
            MorePrefs.get(context, "lifebook").split('\n').filter { it.isNotBlank() }.forEach { line -> val f = line.split('\t'); if (f.size == 3) add(f) }
        }
    }
    fun save() { MorePrefs.put(context, "lifebook", rows.joinToString("\n") { it.joinToString("\t") }) }
    var sel by remember { mutableStateOf(0) }
    var addText by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newLife by remember { mutableStateOf("300") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rows.isEmpty()) BasicText(t("No bit yet. Add one below.", "এখনও কোনো বিট নেই। নিচে যোগ করুন।"), style = label(11, GColors.TextSecondary))
        rows.forEachIndexed { i, row ->
            val used = row[1].toDoubleOrNull() ?: 0.0
            val life = row[2].toDoubleOrNull() ?: 1.0
            val frac = (used / life).coerceIn(0.0, 1.0).toFloat()
            val tone = if (used >= life) MoreRed else if (used >= life * 0.8) GColors.Amber else MoreGreen
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (sel == i) GColors.Amber.copy(alpha = 0.16f) else GColors.SurfaceHigh)
                    .clickable { sel = i }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(row[0], modifier = Modifier.weight(1f), maxLines = 1, style = label(13, GColors.TextPrimary, FontWeight.Bold))
                    BasicText(cncFmt(used, 1) + " / " + cncFmt(life, 0) + " m" + (if (used >= life) t(" · change", " · বদলান") else ""), style = label(11, tone, FontWeight.SemiBold))
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(GColors.Surface)) {
                    Box(Modifier.fillMaxWidth(frac).height(8.dp).background(tone))
                }
            }
        }
        if (rows.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CncValue(t("ADD m (chosen bit)", "যোগ m (বাছা বিট)"), addText, GColors.TextPrimary) { addText = it }
                CncPill(t("Add", "যোগ"), Modifier, lit = true) {
                    val add = cncNum(addText)
                    val k = sel.coerceIn(0, rows.size - 1)
                    if (add != null) { rows[k] = listOf(rows[k][0], cncFmt((rows[k][1].toDoubleOrNull() ?: 0.0) + add, 2), rows[k][2]); addText = ""; save() }
                }
                CncPill(t("Reset", "শূন্য")) { val k = sel.coerceIn(0, rows.size - 1); rows[k] = listOf(rows[k][0], "0", rows[k][2]); save() }
                CncPill(t("Delete", "মুছুন"), Modifier, lit = true, tone = MoreRed) { val k = sel.coerceIn(0, rows.size - 1); rows.removeAt(k); sel = 0; save() }
            }
        }
        CncNameBox(t("NEW BIT NAME", "নতুন বিটের নাম"), newName) { newName = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CncValue(t("LIFE m", "আয়ু m"), newLife, GColors.TextPrimary) { newLife = it }
            CncPill(t("Add bit", "বিট যোগ"), Modifier, lit = true) {
                val life = cncNum(newLife)
                if (newName.isNotBlank() && life != null) { rows.add(listOf(newName.trim().replace('\t', ' ').replace('\n', ' '), "0", cncFmt(life, 0))); newName = ""; save() }
            }
        }
    }
}

// ---- 11 Setup sheet ----

@Composable
private fun MoreSetupSheet(env: MoreEnv) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(env.jobText, style = label(12, GColors.TextPrimary, FontWeight.Medium))
        CncPill(t("Share this sheet", "এই শিট শেয়ার করুন"), Modifier.fillMaxWidth(), lit = true) { shareText(context, env.jobText) }
        BasicText(t("Shared as text (not a PDF). It follows the machine, material, bit and values set on the page.", "লেখা আকারে শেয়ার হয় (PDF নয়)। পেজে বাছা মেশিন, মেটেরিয়াল, বিট ও মান অনুযায়ী বদলায়।"), style = label(10, GColors.TextSecondary))
    }
}

// ---- 22 Care of the machine ----

private class CareTask(val key: String, val en: String, val bn: String, val every: Double)

private val CARE_TASKS = listOf(
    CareTask("rails", "Grease the rails", "রেলে গ্রিজ দিন", 100.0), CareTask("belt", "Belt tension", "বেল্টের টান দেখুন", 200.0),
    CareTask("bearing", "Spindle bearings", "স্পিন্ডল বিয়ারিং", 1000.0), CareTask("filter", "Vacuum filter", "ভ্যাকুয়াম ফিল্টার", 150.0),
)

@Composable
private fun MoreCare() {
    val context = LocalContext.current
    var hoursText by remember { mutableStateOf(MorePrefs.get(context, "careHours").ifBlank { "0" }) }
    var tick by remember { mutableStateOf(0) }
    val hours = cncAny(hoursText) ?: 0.0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("SPINDLE HOURS", "স্পিন্ডল ঘণ্টা"), hoursText, GColors.TextPrimary) { hoursText = it; MorePrefs.put(context, "careHours", it) }
        }
        tick.let { }
        CARE_TASKS.forEach { task ->
            val last = MorePrefs.get(context, "care_" + task.key).toDoubleOrNull() ?: 0.0
            val left = task.every - (hours - last)
            val tone = if (left <= 0.0) MoreRed else if (left <= task.every * 0.1) GColors.Amber else MoreGreen
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.height(10.dp).clip(RoundedCornerShape(5.dp)).background(tone).padding(horizontal = 5.dp))
                BasicText(t(task.en, task.bn), modifier = Modifier.weight(1f), maxLines = 1, style = label(13, GColors.TextPrimary, FontWeight.Bold))
                BasicText(if (left <= 0.0) t("due now", "এখনই") else t("in ", "আরও ") + cncFmt(left, 0) + " h", style = label(11, tone, FontWeight.SemiBold))
                CncPill(t("Done", "হয়েছে")) { MorePrefs.put(context, "care_" + task.key, cncFmt(hours, 2)); tick += 1 }
            }
        }
        BasicText(t("Type the hours the spindle has run; tap Done after each job of care. The intervals are demo values.", "স্পিন্ডল কত ঘণ্টা চলেছে লিখুন; যত্নের পর Done চাপুন। ব্যবধানগুলো ডেমো মান।"), style = label(10, GColors.TextSecondary))
    }
}

// ---- 23 Job book and 27 Figures of the shop ----

private class MoreJob(val date: String, val name: String, val hours: Double, val income: Double, val cost: Double, val text: String)

private object MoreJobs {
    fun load(c: Context): List<MoreJob> = try {
        MorePrefs.get(c, "jobs").split('\n').filter { it.isNotBlank() }.mapNotNull { line ->
            val f = line.split('\t')
            if (f.size < 6) null else MoreJob(f[0], f[1], f[2].toDoubleOrNull() ?: 0.0, f[3].toDoubleOrNull() ?: 0.0, f[4].toDoubleOrNull() ?: 0.0, f[5].replace('¶', '\n'))
        }
    } catch (e: Exception) { emptyList() }

    fun save(c: Context, jobs: List<MoreJob>) {
        MorePrefs.put(c, "jobs", jobs.joinToString("\n") { j ->
            j.date + "\t" + j.name.replace('\t', ' ').replace('\n', ' ') + "\t" + j.hours + "\t" + j.income + "\t" + j.cost + "\t" + j.text.replace('\t', ' ').replace('\n', '¶')
        })
    }
}

@Composable
private fun MoreJobBook(env: MoreEnv) {
    val context = LocalContext.current
    val jobs = remember { mutableStateListOf<MoreJob>().apply { addAll(MoreJobs.load(context)) } }
    var sel by remember { mutableStateOf(-1) }
    var name by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var income by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CncNameBox(t("JOB NAME", "কাজের নাম"), name) { name = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("HOURS", "ঘণ্টা"), hours, GColors.TextPrimary) { hours = it }
            CncValue(t("INCOME", "আয়"), income, GColors.TextPrimary) { income = it }
            CncValue(t("COST", "খরচ"), cost, GColors.TextPrimary) { cost = it }
        }
        CncPill(t("Save the job on the page now", "পেজের এখনকার কাজটি সংরক্ষণ"), Modifier.fillMaxWidth(), lit = true) {
            if (name.isNotBlank()) {
                val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                jobs.add(0, MoreJob(date, name.trim(), cncAny(hours) ?: 0.0, cncAny(income) ?: 0.0, cncAny(cost) ?: 0.0, env.jobText))
                MoreJobs.save(context, jobs); name = ""; hours = ""; income = ""; cost = ""; sel = -1
            }
        }
        if (jobs.isEmpty()) BasicText(t("No job saved yet.", "এখনও কোনো কাজ সংরক্ষিত নেই।"), style = label(11, GColors.TextSecondary))
        jobs.forEachIndexed { i, j ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (sel == i) GColors.Amber.copy(alpha = 0.16f) else GColors.SurfaceHigh).clickable { sel = if (sel == i) -1 else i }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(j.name, modifier = Modifier.weight(1f), maxLines = 1, style = label(13, GColors.TextPrimary, FontWeight.Bold))
                    BasicText(j.date, style = label(11, GColors.TextSecondary))
                }
                if (sel == i) {
                    BasicText(cncFmt(j.hours, 1) + " h · " + t("income ", "আয় ") + cncFmt(j.income, 0) + " · " + t("cost ", "খরচ ") + cncFmt(j.cost, 0), style = label(11, GColors.Amber, FontWeight.SemiBold))
                    BasicText(j.text, style = label(11, GColors.TextPrimary))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CncPill(t("Share", "শেয়ার")) { shareText(context, j.name + " (" + j.date + ")\n" + j.text) }
                        CncPill(t("Delete", "মুছুন"), Modifier, lit = true, tone = MoreRed) { jobs.removeAt(i); MoreJobs.save(context, jobs); sel = -1 }
                    }
                }
            }
        }
        BasicText(t("The page values are written into the saved job as text; tap a job to read them again. The values are not put back on the page.", "পেজের মান লেখা আকারে কাজের সঙ্গে সংরক্ষিত হয়; ট্যাপ করলে আবার পড়া যায়। মানগুলো পেজে ফেরত বসে না।"), style = label(10, GColors.TextSecondary))
    }
}

@Composable
private fun MoreFigures() {
    val context = LocalContext.current
    val jobs = remember { MoreJobs.load(context) }
    val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val cal = java.util.Calendar.getInstance()
    val keys = ArrayList<String>()
    val labels = ArrayList<String>()
    for (back in 5 downTo 0) {
        val c = cal.clone() as java.util.Calendar
        c.add(java.util.Calendar.MONTH, -back)
        keys.add(String.format(Locale.US, "%04d-%02d", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1))
        labels.add(names[c.get(java.util.Calendar.MONTH)])
    }
    val income = keys.map { k -> jobs.filter { it.date.startsWith(k) }.sumOf { it.income } }
    val top = (income.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val last = keys.size - 1
    val here = jobs.filter { it.date.startsWith(keys[last]) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            income.forEachIndexed { i, v ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height((64f * (v / top).toFloat()).coerceAtLeast(4f).dp).clip(RoundedCornerShape(6.dp)).background(if (i == last) GColors.Amber else GColors.SurfaceHigh))
                    BasicText(labels[i], style = label(10, GColors.TextSecondary))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncShown(t("JOBS", "কাজ"), here.size.toString(), GColors.Amber)
            CncShown(t("HOURS", "ঘণ্টা"), cncFmt(here.sumOf { it.hours }, 1), GColors.Amber)
            CncShown(t("INCOME", "আয়"), cncFmt(here.sumOf { it.income }, 0), MoreGreen)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncShown(t("COST", "খরচ"), cncFmt(here.sumOf { it.cost }, 0), GColors.Amber)
            CncShown(t("LEFT", "থাকে"), cncFmt(here.sumOf { it.income - it.cost }, 0), MoreGreen)
        }
        BasicText(t("From the job book (tool 23), this month in amber; nothing leaves the phone.", "কাজের খাতা (টুল ২৩) থেকে, এই মাস অ্যাম্বারে; কিছুই ফোনের বাইরে যায় না।"), style = label(10, GColors.TextSecondary))
    }
}

// ---- 26 Send and receive the lists ----

@Composable
private fun MoreSendReceive(env: MoreEnv) {
    val context = LocalContext.current
    var paste by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CncPill(t("Share my lists (machines, materials, bits)", "আমার তালিকা শেয়ার (মেশিন, মেটেরিয়াল, বিট)"), Modifier.fillMaxWidth(), lit = true) { shareText(context, env.exportLists()) }
        MoreTextBox(paste, t("Paste a list you received here.", "পাওয়া তালিকা এখানে পেস্ট করুন।"), 110) { paste = it; done = -1 }
        CncPill(t("Add the pasted list", "পেস্ট করা তালিকা যোগ করুন"), Modifier.fillMaxWidth()) { done = env.importLists(paste); if (done > 0) paste = "" }
        if (done >= 0) BasicText(if (done > 0) done.toString() + t(" rows added to your lists.", " সারি আপনার তালিকায় যোগ হয়েছে।") else t("No valid row found in the text.", "লেখায় কোনো সঠিক সারি পাওয়া যায়নি।"), style = label(11, if (done > 0) MoreGreen else MoreRed, FontWeight.SemiBold))
        BasicText(t("Only your own entries are sent, as plain text; the ready-made demo lists stay out. Receiving adds to your lists and does not remove anything. Updates of maker data by the internet are not in this build.", "শুধু আপনার নিজের যোগ করা সারি সাধারণ লেখায় যায়; তৈরি ডেমো তালিকা যায় না। নিলে আপনার তালিকায় যোগ হয়, কিছু মোছে না। ইন্টারনেটে কোম্পানির ডাটা আপডেট এই বিল্ডে নেই।"), style = label(10, GColors.TextSecondary))
    }
}
