package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.HadithBooks
import com.lantechbd.onemate.engine.Json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** One sahih hadith in Arabic, Bangla and English. [refs] are codes with numbers ("B13", "M45"); [both]: agreed upon by Bukhari and Muslim. */
class Hadith(
    val id: Int, val arabic: String, val bangla: String, val english: String, val titleBn: String, val titleEn: String,
    val refs: List<String>, val both: Boolean, val fromBn: String, val fromEn: String,
) {
    fun number(book: Char): Int? = refs.firstOrNull { it[0] == book }?.substring(1)?.toIntOrNull()
    fun inBook(book: Char): Boolean = both || refs.any { it[0] == book }
}

/** A part of a topic: [id] is the number of its category on HadeethEnc.com. */
class HadithPart(val id: Int, val en: String, val bn: String)
class HadithTopic(val key: String, val en: String, val bn: String, val underEn: String, val underBn: String, val parts: List<HadithPart>)

/**
 * v0.1.452: the hadith of HadeethEnc.com (Encyclopedia of Translated Prophetic Hadiths). Only those graded sahih are kept; hasan and
 * weaker ones are left out (the owner's rule). They are downloaded by topic and stay on the phone. The conditions of the site: the text
 * is not changed, HadeethEnc.com is shown as the source, and the hadith stay free for everyone (never behind a payment).
 */
object HadithStore {
    private const val PREFS = "onemate_hadith"
    private const val HOME = "https://hadeethenc.com/api/v1/hadeeths/"
    private const val CHUNK = 20

    val TOPICS: List<HadithTopic> = listOf(
        HadithTopic("faith", "Faith and belief", "ঈমান ও আকিদা", "Allah, the messengers, the Hereafter", "আল্লাহ, রাসূল, আখিরাত", listOf(HadithPart(3, "All", "সব"))),
        HadithTopic("worship", "Worship", "ইবাদত", "Purification, prayer, fasting, zakat, Hajj", "পবিত্রতা, নামাজ, রোজা, যাকাত, হজ", listOf(
            HadithPart(133, "Purification", "পবিত্রতা"), HadithPart(134, "Prayer", "নামাজ"), HadithPart(137, "Fasting", "রোজা"),
            HadithPart(136, "Zakat", "যাকাত"), HadithPart(138, "Hajj", "হজ"), HadithPart(135, "Funerals", "জানাজা"),
        )),
        HadithTopic("quran", "Virtues of the Quran", "কুরআনের ফজিলত", "Learning, reciting, surahs", "শেখা, তিলাওয়াত, সূরা", listOf(HadithPart(12, "Virtues", "ফজিলত"), HadithPart(11, "Manners and rulings", "আদব ও বিধান"))),
        HadithTopic("dua", "Dua and zikr", "দোয়া ও জিকির", "Morning, evening, every day", "সকাল, সন্ধ্যা, প্রতিদিন", listOf(HadithPart(268, "All", "সব"))),
        HadithTopic("manners", "Manners and character", "আদব ও আখলাক", "Speech, conduct, neighbours", "কথা, ব্যবহার, প্রতিবেশী", listOf(HadithPart(267, "Manners", "আদব"), HadithPart(266, "Character", "আখলাক"))),
        HadithTopic("virtues", "Virtues and the heart", "ফজিলত ও অন্তর", "Good deeds, repentance, Paradise", "নেক কাজ, তওবা, জান্নাত", listOf(HadithPart(265, "Virtues", "ফজিলত"), HadithPart(269, "The heart", "অন্তর"))),
        HadithTopic("family", "Family", "পরিবার", "Marriage, children, parents", "বিয়ে, সন্তান, মা-বাবা", listOf(HadithPart(124, "All", "সব"))),
        HadithTopic("trade", "Trade and dealings", "কেনাবেচা ও লেনদেন", "Business, debt, honest income", "ব্যবসা, ঋণ, হালাল আয়", listOf(HadithPart(122, "Dealings", "লেনদেন"), HadithPart(126, "Food and drink", "খাদ্য ও পানীয়"))),
        HadithTopic("life", "Life of the Prophet ﷺ", "নবী ﷺ-এর জীবনী", "Seerah and history", "সীরাত ও ইতিহাস", listOf(HadithPart(367, "All", "সব"))),
    )

    /** Shown before anything is downloaded. */
    private val FIRST = listOf(
        Hadith(
            5913, "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ", "তোমাদের মধ্যে ঐ ব্যক্তি সর্বোত্তম যে নিজে কুরআন শিখে এবং অন্যকে শিখায়।",
            "The best of you are those who learn the Qur'an and teach it.", "তোমাদের মধ্যে ঐ ব্যক্তি সর্বোত্তম যে নিজে কুরআন শিখে এবং অন্যকে শিখায়।", "The best of you are those who learn the Qur'an and teach it",
            listOf("B5027"), false, "সহীহ বুখারী", "Bukhari",
        ),
        Hadith(
            4717, "لاَ يُؤْمِنُ أَحَدُكُمْ، حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ", "তোমাদের কেউ প্রকৃত মুমিন হতে পারবে না, যতক্ষণ না সে তার ভাইয়ের জন্য সেটাই পছন্দ করবে, যা তার নিজের জন্য পছন্দ করে।",
            "None of you believes until he loves for his brother what he loves for himself.", "তোমাদের কেউ প্রকৃত মুমিন হতে পারবে না, যতক্ষণ না সে তার ভাইয়ের জন্য সেটাই পছন্দ করবে, যা তার নিজের জন্য পছন্দ করে।", "None of you believes until he loves for his brother what he loves for himself",
            listOf("B13", "M45"), true, "সহীহ বুখারী ও মুসলিম", "Bukhari and Muslim",
        ),
    )

    /** Every saved hadith by its number on HadeethEnc.com. */
    var items by mutableStateOf<Map<Int, Hadith>>(emptyMap())
        private set

    /** The parts whose list of hadith is known: part to the numbers of its hadith (also those that were left out). */
    var lists by mutableStateOf<Map<Int, List<Int>>>(emptyMap())
        private set
    private var rejected: Set<Int> = emptySet()

    /** The part being downloaded (-1 none), how many of its hadith are done and how many there are. */
    var busy by mutableStateOf(-1)
        private set
    var done by mutableStateOf(0)
        private set
    var total by mutableStateOf(0)
        private set
    var failed by mutableStateOf(false)
        private set

    var ready by mutableStateOf(false)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun file(context: Context) = File(File(context.filesDir, "islam"), "hadith.txt")
    private fun numbers(text: String?): List<Int> = (text ?: "").split(',').mapNotNull { it.toIntOrNull() }

    suspend fun ensure(context: Context) {
        if (ready) return
        val p = prefs(context)
        val known = TOPICS.flatMap { it.parts }.mapNotNull { part -> numbers(p.getString("part_${part.id}", "")).takeIf { it.isNotEmpty() }?.let { part.id to it } }.toMap()
        val read = withContext(Dispatchers.IO) {
            try { file(context).takeIf { it.exists() }?.readLines()?.mapNotNull { decode(it) } ?: emptyList() } catch (e: java.io.IOException) { emptyList() }
        }
        if (ready) return
        rejected = numbers(p.getString("rejected", "")).toSet()
        lists = known
        items = (FIRST + read).associateBy { it.id }
        ready = true
    }

    /** The saved hadith of a part, in the order of the site. */
    fun inPart(part: Int): List<Hadith> = lists[part].orEmpty().mapNotNull { items[it] }

    /** Is every hadith of this part saved (or left out)? */
    fun complete(part: Int): Boolean = lists[part]?.all { it in items || it in rejected } == true
    fun allComplete(): Boolean = TOPICS.all { t -> t.parts.all { complete(it.id) } }

    /** The saved hadith of a chapter of Bukhari ('B') or Muslim ('M'), by number. */
    fun chapter(book: Char, from: Int, to: Int): List<Hadith> = items.values.filter { (it.number(book) ?: 0) in from..to }.sortedBy { it.number(book) }

    /** A short hadith that changes every day. */
    fun ofDay(epochDay: Long): Hadith {
        val short = items.values.filter { it.bangla.length < 240 && it.english.length < 260 && it.refs.any { r -> r[0] == 'B' || r[0] == 'M' } }.sortedBy { it.id }
        val from = short.ifEmpty { FIRST }
        return from[(Math.floorMod(epochDay * 7919L, from.size.toLong())).toInt()]
    }

    /** Downloads the part that is open; another part that was opened before is stopped first. */
    fun open(context: Context, part: Int) {
        if (busy == part || complete(part)) return
        val app = context.applicationContext
        val before = job
        job = scope.launch {
            before?.cancel()
            before?.join()
            ensure(app)
            one.withLock {
                failed = false
                try { if (!load(app, part)) failed = true } finally { busy = -1 }
            }
        }
    }

    /** Only one download at a time: the page that is open, or the download page ([Offline]). */
    private val one = Mutex()

    fun topicReady(topic: HadithTopic): Boolean = topic.parts.all { complete(it.id) }

    /** v0.1.457: fetches a topic for the download page; [onPart] is told how much is there and answers false when it may not go on. */
    suspend fun bring(context: Context, topic: HadithTopic, onPart: (Int, Int) -> Boolean): Boolean {
        ensure(context)
        for (p in topic.parts) {
            if (complete(p.id)) continue
            val ok = one.withLock { try { load(context, p.id, onPart) } finally { busy = -1 } }
            if (!ok) return false
        }
        return true
    }

    /** About how much room the hadith of a topic take on the phone; counted once for each state of the list. */
    fun size(topic: HadithTopic): Long {
        if (sizedFor !== items) { sizedFor = items; sized.clear() }
        return sized.getOrPut(topic.key) {
            topic.parts.flatMap { lists[it.id].orEmpty() }.distinct().sumOf { id -> items[id]?.let { h -> h.arabic.length * 2L + h.bangla.length * 3L + h.english.length + h.titleBn.length * 3L + 60L } ?: 0L }
        }
    }
    private var sizedFor: Map<Int, Hadith>? = null
    private val sized = HashMap<String, Long>()

    /** Takes a topic off the phone (a hadith that another saved topic holds too stays); the answer brings it back. */
    fun remove(context: Context, topic: HadithTopic): () -> Unit {
        val app = context.applicationContext
        val parts = topic.parts.map { it.id }
        val oldLists = lists
        val oldItems = items
        val oldFetched = fetched
        val stay = lists.filterKeys { it !in parts }.values.flatten().toSet() + FIRST_IDS
        val go = parts.flatMap { lists[it].orEmpty() }.filter { it !in stay }.toSet()
        fun keep(l: Map<Int, List<Int>>, i: Map<Int, Hadith>, f: Set<Int>) {
            lists = l; items = i; fetched = f
            prefs(app).edit().apply { parts.forEach { p -> val x = l[p]; if (x == null) remove("part_$p") else putString("part_$p", x.joinToString(",")) } }.apply()
            scope.launch { one.withLock { withContext(Dispatchers.IO) {
                try {
                    val to = file(app)
                    to.parentFile?.mkdirs()
                    val fresh = File(to.path + ".new")
                    fresh.writeText(items.values.filter { it.id in fetched }.joinToString("") { encode(it) + "\n" })
                    fresh.renameTo(to)
                } catch (e: java.io.IOException) { }
            } } }
        }
        keep(lists.filterKeys { it !in parts }, items.filterKeys { it !in go }, fetched - go)
        return { keep(lists + oldLists.filterKeys { it in parts }, items + oldItems.filterKeys { it in go }, fetched + oldFetched.filter { it in go }) }
    }

    /** True when the whole part is saved afterwards. */
    private suspend fun load(context: Context, part: Int, onPart: (Int, Int) -> Boolean = { _, _ -> true }): Boolean {
        busy = part
        done = 0
        total = 0
        val ids = lists[part] ?: withContext(Dispatchers.IO) { listOfPart(part) }?.also { found ->
            lists = lists + (part to found)
            prefs(context).edit().putString("part_$part", found.joinToString(",")).apply()
        } ?: return false
        total = ids.size
        val missing = ids.filter { it !in items && it !in rejected || it in FIRST_IDS && it !in fetched }
        done = total - missing.size
        for (some in missing.chunked(CHUNK)) {
            if (!onPart(done, total)) return false
            val got = fetch(some) ?: return false
            val (good, out) = got
            withContext(Dispatchers.IO) {
                try {
                    val f = file(context)
                    f.parentFile?.mkdirs()
                    if (good.isNotEmpty()) f.appendText(good.joinToString("") { encode(it) + "\n" })
                } catch (e: java.io.IOException) { }
            }
            items = items + good.associateBy { it.id }
            fetched = fetched + some
            if (out.isNotEmpty()) {
                rejected = rejected + out
                prefs(context).edit().putString("rejected", rejected.joinToString(",")).apply()
            }
            done += some.size
        }
        return true
    }

    /** The two hadith that come with the app are fetched too, so that they also get their full text. */
    private val FIRST_IDS = FIRST.map { it.id }.toSet()
    private var fetched: Set<Int> = emptySet()

    /** The numbers of all hadith of a part, or null when the site cannot be reached. */
    private fun listOfPart(part: Int): List<Int>? {
        val out = ArrayList<Int>()
        var page = 1
        while (page < 60) {
            val answer = WebFetch.get("${HOME}list/?language=bn&category_id=$part&page=$page&per_page=50", 30000) ?: return null
            if (answer.code != 200) return null
            val root = Json.parse(answer.body) as? Map<*, *> ?: return null
            val data = root["data"] as? List<*> ?: return null
            data.forEach { x -> (x as? Map<*, *>)?.get("id")?.toString()?.substringBefore('.')?.toIntOrNull()?.let { out.add(it) } }
            val last = (root["meta"] as? Map<*, *>)?.get("last_page")?.toString()?.substringBefore('.')?.toIntOrNull() ?: 1
            if (page >= last || data.isEmpty()) break
            page++
        }
        return out.distinct()
    }

    /** Some hadith in the three languages: the sahih ones, and the numbers of those left out. Null when a request failed. */
    private suspend fun fetch(ids: List<Int>): Pair<List<Hadith>, List<Int>>? = coroutineScope {
        val answers = listOf("bn", "en", "ar").map { lang -> async(Dispatchers.IO) { WebFetch.get("${HOME}multiple/?ids=${ids.joinToString(",")}&language=$lang", 45000)?.takeIf { it.code == 200 }?.body } }
        val bn = answers[0].await()
        val en = answers[1].await()
        val ar = answers[2].await()
        if (bn == null || en == null || ar == null) null else withContext(Dispatchers.Default) { join(ids, bn, en, ar) }
    }

    private fun byId(body: String): Map<Int, Map<*, *>>? = (Json.parse(body) as? List<*>)?.mapNotNull { x ->
        val m = x as? Map<*, *>
        val id = m?.get("id")?.toString()?.substringBefore('.')?.toIntOrNull()
        if (m == null || id == null) null else id to m
    }?.toMap()

    /** Joins the answers of the three languages. */
    internal fun join(ids: List<Int>, bnBody: String, enBody: String, arBody: String): Pair<List<Hadith>, List<Int>>? {
        val bn = byId(bnBody) ?: return null
        val en = byId(enBody) ?: return null
        val ar = byId(arBody) ?: return null
        val good = ArrayList<Hadith>()
        val out = ArrayList<Int>()
        for (id in ids) {
            val b = bn[id]
            val a = ar[id]
            val e = en[id]
            fun word(m: Map<*, *>?, key: String) = (m?.get(key) as? String ?: "").trim()
            if (b == null || a == null || !isSahih(word(a, "grade"))) { out.add(id); continue }
            val source = word(a, "attribution")
            val refs = HadithBooks.numbers(word(a, "reference"))
            good.add(
                Hadith(
                    id, word(a, "hadeeth"), word(b, "hadeeth"), word(e, "hadeeth"), plain(word(b, "title")), plain(word(e, "title")), refs,
                    source.contains("متفق") || (source.contains("البخاري") && source.contains("مسلم")), word(b, "attribution"), word(e, "attribution"),
                ),
            )
        }
        return good to out
    }

    /** Only the grade sahih is taken; "hasan", "hasan sahih", "weak" and every other word is not. */
    internal fun isSahih(grade: String): Boolean = grade.contains("صحيح") && listOf("حسن", "ضعيف", "غير", "ليس", "لا ").none { grade.contains(it) }

    /** A title without the quotation marks around it. */
    internal fun plain(title: String): String {
        val t = title.trim().trim('"', '“', '”', '«', '»').trim()
        // The closing mark can stand before the last full stop
        return if ('“' !in t && '”' in t) t.replace("”", "") else t
    }

    private fun encode(h: Hadith): String = listOf(
        h.id.toString(), h.refs.joinToString(" "), if (h.both) "1" else "0", h.arabic, h.bangla, h.english, h.titleBn, h.titleEn, h.fromBn, h.fromEn,
    ).joinToString("\u001F") { it.replace("\r", "").replace('\n', '\u001E') }

    private fun decode(line: String): Hadith? {
        val p = line.split('\u001F').map { it.replace('\u001E', '\n') }
        if (p.size < 10) return null
        val id = p[0].toIntOrNull() ?: return null
        fetched = fetched + id
        return Hadith(id, p[3], p[4], p[5], p[6], p[7], p[1].split(' ').filter { it.length > 1 }, p[2] == "1", p[8], p[9])
    }
}
