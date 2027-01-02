package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.BanglaFind
import com.lantechbd.onemate.engine.Json
import com.lantechbd.onemate.engine.QuranInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The translation of one ayah and its foot notes ("" when it has none). */
class AyahText(val text: String, val notes: String)

/**
 * v0.1.452: the Quran. The Arabic text is in the app (assets/quran_ar.txt, one ayah on a line). The Bangla and English translations
 * of the Rowwad Translation Center come from QuranEnc.com, a surah at a time, and stay on the phone. Its conditions: the text is not
 * changed, the publisher, QuranEnc.com and the version are shown, and a newer version takes the place of the old one.
 */
object QuranStore {
    private const val PREFS = "onemate_quran"
    private const val HOME = "https://quranenc.com/api/v1/"

    /** The two translations: 0 Bangla, 1 English. */
    private val KEYS = listOf("bengali_rwwad", "english_rwwad")
    private val CODES = listOf("bn", "en")

    var arabic by mutableStateOf<List<String>>(emptyList())
        private set

    /** v0.1.453: how the ayahs are said, in Bangla letters (assets/quran_say_bn.txt, made from the marked Arabic text). */
    var say by mutableStateOf<List<String>>(emptyList())
        private set

    /** How many surahs of each translation are saved. */
    var saved by mutableStateOf(listOf(0, 0))
        private set

    /** The versions of the saved translations, "" while unknown. */
    var versions by mutableStateOf(listOf("", ""))
        private set

    /** The translation that is being downloaded, or -1. */
    var loading by mutableStateOf(-1)
        private set

    /** True when the last download stopped before the end. */
    var failed by mutableStateOf(false)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var loaded = false
    private val memory = HashMap<Int, List<AyahText>>()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun folder(context: Context, lang: Int) = File(File(context.filesDir, "islam"), "quran_" + CODES[lang])
    private fun file(context: Context, lang: Int, surah: Int) = File(folder(context, lang), "$surah.txt")

    suspend fun ensure(context: Context) {
        if (arabic.isEmpty()) arabic = withContext(Dispatchers.IO) {
            try { context.assets.open("quran_ar.txt").bufferedReader().use { it.readLines() }.filter { it.isNotBlank() } } catch (e: java.io.IOException) { emptyList() }
        }
        if (!loaded) {
            loaded = true
            versions = KEYS.map { prefs(context).getString("version_$it", "") ?: "" }
            count(context)
        }
    }

    /** Reads the pronunciation once; it is large, so only when it is shown. */
    suspend fun ensureSay(context: Context) {
        if (say.isEmpty()) say = withContext(Dispatchers.IO) {
            try { context.assets.open("quran_say_bn.txt").bufferedReader().use { it.readLines() }.filter { it.isNotBlank() } } catch (e: java.io.IOException) { emptyList() }
        }
    }

    private suspend fun count(context: Context) {
        saved = withContext(Dispatchers.IO) { KEYS.indices.map { l -> folder(context, l).list()?.count { it.endsWith(".txt") } ?: 0 } }
    }

    /** The Arabic ayahs of a surah. */
    fun ayahs(surah: Int): List<String> {
        val from = QuranInfo.starts[surah - 1]
        val n = QuranInfo.surahs[surah - 1].ayahs
        return if (arabic.size < from + n) emptyList() else arabic.subList(from, from + n)
    }

    /** The pronunciation of the ayahs of a surah; empty until [ensureSay] has read it. */
    fun sayings(surah: Int): List<String> {
        val from = QuranInfo.starts[surah - 1]
        val n = QuranInfo.surahs[surah - 1].ayahs
        return if (say.size < from + n) emptyList() else say.subList(from, from + n)
    }

    /** The translation of a surah: the saved copy, or with [online] the one of the internet, which is then saved. Null when there is none. */
    suspend fun surah(context: Context, lang: Int, surah: Int, online: Boolean = true): List<AyahText>? {
        val at = lang * 1000 + surah
        memory[at]?.let { return it }
        val got = withContext(Dispatchers.IO) { read(file(context, lang, surah), QuranInfo.surahs[surah - 1].ayahs) ?: if (online) fetch(context, lang, surah) else null }
        if (got != null) {
            // Only a few surahs are kept in memory
            if (memory.size > 12) memory.clear()
            memory[at] = got
        }
        return got
    }

    private fun read(f: File, ayahs: Int): List<AyahText>? = try {
        if (!f.exists()) null else f.readLines().map { line -> line.split('\u001F').let { AyahText(it[0].replace('\u001E', '\n'), it.getOrElse(1) { "" }.replace('\u001E', '\n')) } }.takeIf { it.size == ayahs }
    } catch (e: java.io.IOException) { null }

    private fun fetch(context: Context, lang: Int, surah: Int): List<AyahText>? {
        val answer = WebFetch.get(HOME + "translation/sura/" + KEYS[lang] + "/" + surah, 30000) ?: return null
        if (answer.code != 200) return null
        val got = parse(answer.body, QuranInfo.surahs[surah - 1].ayahs) ?: return null
        return try {
            val f = file(context, lang, surah)
            f.parentFile?.mkdirs()
            val part = File(f.path + ".part")
            part.writeText(got.joinToString("\n") { (it.text + "\u001F" + it.notes).replace("\r", "").replace('\n', '\u001E') })
            part.renameTo(f)
            got
        } catch (e: java.io.IOException) { got }
    }

    /** Reads the answer of QuranEnc.com; null unless it has every ayah in order. */
    internal fun parse(body: String, ayahs: Int): List<AyahText>? {
        val list = ((Json.parse(body) as? Map<*, *>)?.get("result") as? List<*>) ?: return null
        if (list.size != ayahs) return null
        return list.mapIndexed { i, x ->
            val m = x as? Map<*, *> ?: return null
            if (m["aya"].toString().substringBefore('.') != (i + 1).toString()) return null
            val text = m["translation"] as? String ?: return null
            AyahText(text.trim(), (m["footnotes"] as? String ?: "").trim())
        }
    }

    /** The version of a translation on QuranEnc.com now, or null. */
    private fun versionNow(lang: Int): String? {
        val answer = WebFetch.get(HOME + "translations/list/" + CODES[lang], 20000) ?: return null
        if (answer.code != 200) return null
        val list = ((Json.parse(answer.body) as? Map<*, *>)?.get("translations") as? List<*>) ?: return null
        return list.mapNotNull { it as? Map<*, *> }.firstOrNull { it["key"] == KEYS[lang] }?.get("version")?.toString()
    }

    private fun keepVersion(context: Context, lang: Int, version: String) {
        versions = versions.toMutableList().also { it[lang] = version }
        prefs(context).edit().putString("version_" + KEYS[lang], version).apply()
    }

    /** Learns the version number once after the first surah was fetched, so it can be shown under the text. */
    suspend fun learnVersion(context: Context) {
        for (l in KEYS.indices) if (versions[l].isEmpty()) withContext(Dispatchers.IO) { versionNow(l) }?.let { keepVersion(context, l, it) }
    }

    /** Downloads what is missing of a translation; it goes on when the page is left. */
    fun download(context: Context, lang: Int) {
        val app = context.applicationContext
        if (loading >= 0) return
        loading = lang
        failed = false
        job = scope.launch {
            try {
                if (versions[lang].isEmpty()) withContext(Dispatchers.IO) { versionNow(lang) }?.let { keepVersion(app, lang, it) }
                count(app)
                for (n in 1..114) {
                    val ok = withContext(Dispatchers.IO) { file(app, lang, n).exists() || fetch(app, lang, n) != null }
                    if (!ok) { failed = true; break }
                    if (n % 3 == 0 || n == 114) count(app)
                }
            } finally {
                loading = -1
                count(app)
            }
        }
    }

    fun stop() { job?.cancel() }

    /** Looks for newer translations. Gives 0 = could not reach the site, 1 = nothing newer, 2 = a newer one is being downloaded. */
    suspend fun update(context: Context): Int {
        var result = 0
        for (l in KEYS.indices) {
            val now = withContext(Dispatchers.IO) { versionNow(l) } ?: continue
            if (result == 0) result = 1
            if (versions[l].isNotEmpty() && versions[l] != now) {
                withContext(Dispatchers.IO) { folder(context, l).listFiles()?.forEach { it.delete() } }
                memory.clear()
                result = 2
            }
            keepVersion(context, l, now)
        }
        count(context)
        if (result == 2) KEYS.indices.firstOrNull { saved[it] == 0 }?.let { download(context, it) }
        return result
    }

    /** The ayahs whose saved translation holds [query], as surah to ayah; at most [limit]. */
    suspend fun find(context: Context, lang: Int, query: String, limit: Int): List<Triple<Int, Int, String>> = withContext(Dispatchers.IO) {
        val out = ArrayList<Triple<Int, Int, String>>()
        val key = BanglaFind.key(query)
        for (s in 1..114) {
            if (out.size >= limit) break
            read(file(context, lang, s), QuranInfo.surahs[s - 1].ayahs)?.forEachIndexed { i, a -> if (out.size < limit && BanglaFind.has(a.text, key)) out.add(Triple(s, i + 1, a.text)) }
        }
        out
    }
}
