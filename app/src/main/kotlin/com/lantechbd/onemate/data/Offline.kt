package com.lantechbd.onemate.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.OfflineMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * v0.1.457 (samples OneMate-Offline-1 and 2): everything that can be read without the internet, in one queue. The names in it:
 * "quran:0" and "quran:1" (the Bangla and English translation), "surah:18" (one surah in the chosen translations), "hadith:faith" (a topic),
 * "book:tajweed_sikkha" (a book or a table of duas). One thing is fetched at a time, in the order it was asked for. The queue is kept: it goes on
 * when another page is opened, and after a lost connection or a closed app Android calls [OfflineJob] as soon as the internet is back.
 */
object Offline {
    private const val PREFS = "onemate_offline"
    private const val JOB = 47_011

    /** What waits, the running one first; what was finished since the queue was filled. */
    var queue by mutableStateOf<List<String>>(emptyList())
        private set
    var finished by mutableStateOf<List<String>>(emptyList())
        private set

    /** The thing that is being fetched ("" none), how much of it is there (0 to 1) and its bytes, where they are known. */
    var now by mutableStateOf("")
        private set
    var part by mutableStateOf(0f)
        private set
    var bytes by mutableStateOf(0L)
        private set

    /** Why nothing is being fetched although something waits. */
    const val RUNS = 0
    const val PAUSED = 1
    const val NO_NET = 2
    const val WAITS_WIFI = 3
    const val NO_ROOM = 4
    /** The internet is there, but the site does not give the thing; it is not tried again by itself. */
    const val NO_ANSWER = 5
    var why by mutableStateOf(RUNS)
        private set

    var wifiOnly by mutableStateOf(true)
        private set

    /** Was the page of the first time shown? */
    var seen by mutableStateOf(true)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var work: Job? = null
    private var step: Job? = null
    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        queue = (p.getString("queue", "") ?: "").split(',').filter { known(it) }
        wifiOnly = p.getBoolean("wifi", true)
        seen = p.getBoolean("seen", false)
        if (p.getBoolean("paused", false)) why = PAUSED
        BookStore.ensure(context)
    }

    private fun keep(context: Context) { prefs(context).edit().putString("queue", queue.joinToString(",")).putBoolean("paused", why == PAUSED).apply() }
    fun sawFirst(context: Context) { if (!seen) { seen = true; prefs(context).edit().putBoolean("seen", true).apply() } }

    fun setWifiOnly(context: Context, on: Boolean) {
        wifiOnly = on
        prefs(context).edit().putBoolean("wifi", on).apply()
        if (queue.isNotEmpty() && why != PAUSED) { plan(context); run(context) }
    }

    /** Is this the name of something that can be fetched? */
    fun known(id: String): Boolean {
        val rest = id.substringAfter(':', "")
        return when (id.substringBefore(':')) {
            "quran" -> rest == "0" || rest == "1"
            "surah" -> (rest.toIntOrNull() ?: 0) in 1..114
            "hadith" -> HadithStore.TOPICS.any { it.key == rest }
            "book" -> BookList.find(rest) != null
            else -> false
        }
    }

    /** The translations a single surah is fetched in: the ones that are switched on. */
    fun langs(): List<Int> = IslamStore.settings.let { s -> listOfNotNull(if (s.showBangla) 0 else null, if (s.showEnglish) 1 else null) }.ifEmpty { listOf(0) }

    /** Is it on the phone? */
    fun has(id: String): Boolean {
        val rest = id.substringAfter(':')
        return when (id.substringBefore(':')) {
            "quran" -> QuranStore.saved[rest.toInt()] >= 114
            "surah" -> langs().all { rest.toInt() in QuranStore.savedSurahs[it] }
            "hadith" -> HadithStore.TOPICS.firstOrNull { it.key == rest }?.let { HadithStore.topicReady(it) } ?: false
            else -> rest in BookStore.have
        }
    }

    /** Everything that can be fetched, in the order of the download page. */
    fun everything(): List<String> = listOf("quran:0", "quran:1") + HadithStore.TOPICS.map { "hadith:" + it.key } + BookList.subjects.flatMap { s -> BookList.inSubject(s.key) }.map { "book:" + it.id }

    /**
     * v0.1.458: what the page of the first time fetches with one press: the translations, the hadith, the tables of duas and the chosen books. The
     * whole library would fill hundreds of megabytes, so the other books are taken on the download page, one by one, by subject or all of them.
     */
    fun essentials(): List<String> = listOf("quran:0", "quran:1") + HadithStore.TOPICS.map { "hadith:" + it.key } + (BookList.inSubject("doa").filter { it.chart } + BookList.chosen).map { "book:" + it.id }

    // ---- the queue ----

    fun add(context: Context, ids: List<String>) {
        ensure(context)
        val fresh = ids.distinct().filter { known(it) && !has(it) && it !in queue }
        if (queue.isEmpty()) finished = emptyList()
        queue = queue + fresh
        if (queue.isEmpty()) return
        why = RUNS
        keep(context)
        plan(context)
        run(context)
    }

    /** Takes one thing out of the queue; what was loaded of a book is thrown away. */
    fun cancel(context: Context, id: String) {
        queue = queue - id
        val mine = if (now == id) step else null
        mine?.cancel()
        if (id.startsWith("book:")) BookList.find(id.substringAfter(':'))?.let { b -> val app = context.applicationContext; scope.launch { mine?.join(); BookStore.dropPart(app, b) } }
        keep(context)
        if (queue.isEmpty()) plan(context)
    }

    /** The user stops the downloads; what is there stays, and [resume] goes on with the rest. */
    fun stop(context: Context) {
        why = PAUSED
        keep(context)
        plan(context)
        work?.cancel()
    }

    fun resume(context: Context) {
        ensure(context)
        if (queue.isEmpty()) return
        why = RUNS
        keep(context)
        plan(context)
        run(context)
    }

    /** Called when a page of Islam opens and by the job of Android: goes on, unless the user has stopped the downloads. */
    fun goOn(context: Context) { ensure(context); if (queue.isNotEmpty() && why != PAUSED) run(context) }

    val running: Boolean get() = now.isNotEmpty()

    private fun run(context: Context) {
        if (work?.isActive == true) return
        val app = context.applicationContext
        work = scope.launch {
            try {
                IslamStore.ensure(app)
                QuranStore.ensure(app)
                HadithStore.ensure(app)
                var tries = 0
                while (queue.isNotEmpty()) {
                    val id = queue.first()
                    if (has(id)) { queue = queue - id; keep(app); continue }
                    val net = net(app)
                    if (net != RUNS) { why = net; break }
                    why = RUNS
                    now = id
                    part = 0f
                    bytes = 0L
                    var end = BookStore.NO_NET
                    val one = launch { end = fetch(app, id) }
                    step = one
                    one.join()
                    // Cancelled by the user meanwhile
                    if (id !in queue) { tries = 0; continue }
                    if (end == BookStore.DONE) {
                        tries = 0
                        queue = queue - id
                        finished = finished + id
                        keep(app)
                    } else if (end == BookStore.NO_ROOM) { why = NO_ROOM; break }
                    else if (end == BookStore.NO_NET && ++tries < 3) delay(2500L)
                    else {
                        val reason = net(app)
                        // The internet is there but this one thing does not come: it goes to the end, so it does not hold up the others
                        if (reason == RUNS && queue.size > 1 && tries >= 3 && skipped.add(id)) { queue = queue - id + id; tries = 0; keep(app) }
                        else { why = if (reason == RUNS) NO_ANSWER else reason; break }
                    }
                }
                if (queue.isEmpty()) skipped.clear()
            } finally {
                now = ""
                step = null
                keep(app)
                plan(app)
            }
        }
    }

    private val skipped = HashSet<String>()

    private suspend fun fetch(context: Context, id: String): Int {
        val rest = id.substringAfter(':')
        fun told(done: Int, all: Int): Boolean { part = if (all > 0) done.toFloat() / all else 0f; return net(context) == RUNS }
        fun end(ok: Boolean) = if (ok) BookStore.DONE else BookStore.NO_NET
        return when (id.substringBefore(':')) {
            "quran" -> end(QuranStore.bring(context, rest.toInt()) { a, b -> told(a, b) })
            "surah" -> end(QuranStore.bringSurah(context, rest.toInt(), langs()))
            "hadith" -> end(HadithStore.bring(context, HadithStore.TOPICS.first { it.key == rest }) { a, b -> told(a, b) })
            else -> BookStore.bring(context, BookList.find(rest) ?: return BookStore.NO_NET) { got, whole ->
                bytes = got
                part = if (whole > 0L) (got.toDouble() / whole).toFloat() else 0f
                net(context) == RUNS
            }
        }
    }

    /** May something be fetched now? [RUNS], [NO_NET], or [WAITS_WIFI] when only Wi-Fi is allowed and the phone is on mobile data. */
    private fun net(context: Context): Int {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return RUNS
        val c = try { cm.getNetworkCapabilities(cm.activeNetwork) } catch (ex: SecurityException) { return RUNS }
        val free = c != null && (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) || c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
        return OfflineMath.state(c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET), free, wifiOnly)
    }

    // ---- what is on the phone ----

    /** The size of a thing: on the phone what it takes there, else what the site told; 0 while it is not known. */
    fun size(id: String): Long {
        val rest = id.substringAfter(':')
        return when (id.substringBefore(':')) {
            "quran" -> QuranStore.room[rest.toInt()]
            "hadith" -> HadithStore.TOPICS.firstOrNull { it.key == rest }?.let { HadithStore.size(it) } ?: 0L
            "book" -> BookStore.have[rest] ?: BookStore.sizes[rest] ?: 0L
            else -> 0L
        }
    }

    /** Takes a thing off the phone; the answer brings it back. */
    fun remove(context: Context, id: String): () -> Unit {
        finished = finished - id
        val rest = id.substringAfter(':')
        return when (id.substringBefore(':')) {
            "quran" -> QuranStore.remove(context, rest.toInt())
            "hadith" -> HadithStore.TOPICS.firstOrNull { it.key == rest }?.let { HadithStore.remove(context, it) } ?: ({ })
            "book" -> BookList.find(rest)?.let { BookStore.remove(context, it) } ?: ({ })
            else -> ({ })
        }
    }

    // ---- Android goes on with it ----

    /** While something waits, Android is asked to call [OfflineJob] when the right kind of internet is there. */
    private fun plan(context: Context) {
        try {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (queue.isEmpty() || why == PAUSED || why == NO_ROOM || why == NO_ANSWER) { js.cancel(JOB); return }
            val kind = if (wifiOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY
            if (js.getPendingJob(JOB)?.networkType == kind) return
            js.schedule(JobInfo.Builder(JOB, ComponentName(context, OfflineJob::class.java)).setRequiredNetworkType(kind).setPersisted(true).build())
        } catch (ex: Exception) { }
    }

    /** Waits until nothing is being fetched any more. True when something is still waiting for the internet. */
    internal suspend fun untilQuiet(context: Context): Boolean {
        goOn(context)
        work?.join()
        return queue.isNotEmpty() && (why == RUNS || why == NO_NET || why == WAITS_WIFI)
    }
}

/** Android starts this when the internet is back, also when the app is closed. */
class OfflineJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var wait: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        wait = scope.launch { jobFinished(params, Offline.untilQuiet(applicationContext)) }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { wait?.cancel(); return true }
}
