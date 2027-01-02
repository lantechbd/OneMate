package com.lantechbd.onemate.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.lantechbd.onemate.engine.Coins
import com.lantechbd.onemate.engine.Currency
import com.lantechbd.onemate.engine.CurrencyRates
import com.lantechbd.onemate.engine.MoneyMath
import com.lantechbd.onemate.engine.NumberWords
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import com.lantechbd.onemate.ui.UiSettings
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** v0.1.454: a wish to be told when 1 [from] reaches [goal] of [to]; [up] = the goal was above the rate when it was written. */
data class RateAlert(val id: Int, val from: String, val to: String, val goal: Double, val up: Boolean, val on: Boolean)

/** v0.1.454 (samples E1 to E7): the rates of the Currency page, kept on the phone, and the choices of the user. */
object MoneyStore {
    /** The same file as before, because the other Convert pages read the rates from it too. */
    private const val PREFS = "onemate_currency"
    private const val DAY = 24 * 3600L + 600L
    val TODAY = listOf("USD", "SAR", "AED", "MYR", "QAR", "KWD", "OMR", "SGD", "EUR", "GBP", "INR")
    private var loaded = false

    var rates by mutableStateOf<CurrencyRates?>(null)
        private set
    /** The list of the day before, to say whether a rate went up or down. */
    var before by mutableStateOf<CurrencyRates?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var from by mutableStateOf("USD")
        private set
    var to by mutableStateOf("BDT")
        private set
    /** The list of the page "Today". */
    var list by mutableStateOf(TODAY)
        private set
    /** The starred currencies, first in the list to choose from. */
    var stars by mutableStateOf(listOf("BDT", "USD", "SAR"))
        private set
    var alerts by mutableStateOf(emptyList<RateAlert>())
        private set
    /** What was typed on the page "You get": a name of a box and its text. */
    var boxes by mutableStateOf(emptyMap<String, String>())
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The money of the country the app is set to. */
    val home: String get() = try { if (UiSettings.country == "BD") "BDT" else java.util.Currency.getInstance(java.util.Locale("", UiSettings.country)).currencyCode.takeIf { Coins.has(it) } ?: "BDT" } catch (ex: Exception) { "BDT" }

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        rates = try { p.getString("json", null)?.let { Currency.parse(it) } } catch (ex: Exception) { null }
        before = try { p.getString("before", null)?.let { Currency.parse(it) } } catch (ex: Exception) { null }
        from = p.getString("from", null) ?: "USD"
        to = p.getString("to", null) ?: home.let { if (it == "USD") "EUR" else it }
        list = p.getString("list", null)?.split(',')?.filter { it.isNotEmpty() } ?: TODAY.filter { it != home }
        stars = p.getString("stars", null)?.split(',')?.filter { it.isNotEmpty() } ?: listOf(home, "USD", "SAR").distinct()
        alerts = p.getString("alerts", null)?.split('\n')?.filter { it.isNotBlank() }?.map { SavedCells(it) }?.map { c -> RateAlert(c.int(0), c.text(1), c.text(2), c.num(3), c.on(4), c.on(5)) } ?: emptyList()
        boxes = p.getString("boxes", null)?.split('\n')?.filter { it.isNotBlank() }?.map { SavedCells(it) }?.associate { it.text(0) to it.text(1) } ?: emptyMap()
    }

    fun pair(context: Context, a: String, b: String) { from = a; to = b; prefs(context).edit().putString("from", a).putString("to", b).apply() }
    fun keepList(context: Context, v: List<String>) { list = v; prefs(context).edit().putString("list", v.joinToString(",")).apply() }
    fun keepStars(context: Context, v: List<String>) { stars = v; prefs(context).edit().putString("stars", v.joinToString(",")).apply() }
    fun box(context: Context, name: String, text: String) { boxes = boxes + (name to text); prefs(context).edit().putString("boxes", boxes.entries.joinToString("\n") { SavedRow.row(it.key, it.value) }).apply() }

    /** v0.1.455: Reset. The two currencies, the lists, the stars and what was typed go back; the rates and the alerts of the user stay. */
    fun reset(context: Context): () -> Unit = resetKeys(context, PREFS, listOf("from", "to", "list", "stars", "boxes")) { loaded = false; ensure(context) }
    fun changed(): Boolean = from != "USD" || to != home.let { if (it == "USD") "EUR" else it } || list != TODAY.filter { it != home } || stars != listOf(home, "USD", "SAR").distinct() || boxes.values.any { it.isNotEmpty() }

    fun rate(from: String, to: String, of: CurrencyRates? = rates): Double? = of?.let { Currency.convert(it, 1.0, from, to) }

    /** How much 1 [from] moved since the day before, or null when that day is not known. */
    fun moved(from: String, to: String): Double? { val a = rate(from, to) ?: return null; val b = rate(from, to, before) ?: return null; return a - b }

    /** Brings new rates when the kept ones are old (or [force]). Answers false when the service could not be reached. */
    suspend fun refresh(context: Context, force: Boolean = false): Boolean {
        ensure(context)
        val kept = rates
        val now = System.currentTimeMillis() / 1000L
        // The service makes a new list once a day; asking more often brings nothing new
        if (!force && kept != null && (now - kept.updated < DAY || now - prefs(context).getLong("asked", 0L) < 1800L)) return true
        if (busy) return false
        busy = true
        failed = false
        prefs(context).edit().putLong("asked", now).apply()
        try {
            val answer = withContext(Dispatchers.IO) { WebFetch.get(Currency.URL) }
            val fresh = if (answer != null && answer.code in 200..299) Currency.parse(answer.body) else null
            if (fresh == null) { failed = true; return false }
            val e = prefs(context).edit().putString("json", answer!!.body)
            // The list is made once a day; the last one of an earlier day is kept beside it
            if (kept != null && fresh.updated - kept.updated in 12 * 3600L..72 * 3600L) { before = kept; e.putString("before", prefs(context).getString("json", null)) }
            else if (kept != null && fresh.updated - kept.updated > 72 * 3600L) { before = null; e.remove("before") }
            rates = fresh
            e.apply()
            return true
        } finally { busy = false }
    }

    // ---- the history for the chart ----

    private val days = HashMap<LocalDate, Map<String, Double>>()
    private var daysRead = false
    private val order = Coins.all.map { it.code }
    private fun file(context: Context) = File(context.filesDir, "rate_days.tsv")

    private fun readDays(context: Context) {
        if (daysRead) return
        daysRead = true
        try {
            file(context).takeIf { it.exists() }?.forEachLine { l ->
                val c = l.split('\t')
                val codes = c.drop(1).mapNotNull { x -> x.substringBefore('=').let { k -> x.substringAfter('=', "").toDoubleOrNull()?.let { k to it } } }.toMap()
                if (codes.isNotEmpty()) days[LocalDate.parse(c[0])] = codes
            }
        } catch (ex: Exception) { }
    }

    private fun writeDays(context: Context) {
        try {
            val first = LocalDate.now().minusDays(400L)
            days.keys.filter { it < first }.forEach { days.remove(it) }
            val text = days.entries.sortedBy { it.key }.joinToString("\n") { (d, m) -> d.toString() + "\t" + order.mapNotNull { k -> m[k]?.let { "$k=" + it.toBigDecimal().round(java.math.MathContext(8)).toPlainString() } }.joinToString("\t") }
            val tmp = File(context.filesDir, "rate_days.tmp")
            tmp.writeText(text)
            tmp.renameTo(file(context))
        } catch (ex: Exception) { }
    }

    /** The value of 1 [from] in [to] on each of the days; what is missing on the phone is brought from the history service. The last one is the rate of today. */
    suspend fun history(context: Context, from: String, to: String, count: Int): List<Pair<LocalDate, Double>> {
        val today = LocalDate.now()
        val want = MoneyMath.points(today, count)
        withContext(Dispatchers.IO) { readDays(context) }
        val missing = want.filter { it !in days && it < today }
        if (missing.isNotEmpty()) {
            val gate = Semaphore(6)
            val got = coroutineScope {
                missing.map { d -> async(Dispatchers.IO) { gate.withPermit { MoneyMath.dayUrls(d).firstNotNullOfOrNull { u -> WebFetch.get(u, 9000)?.takeIf { it.code == 200 }?.let { MoneyMath.parseDay(it.body) } }?.let { d to it } } } }.mapNotNull { it.await() }
            }
            if (got.isNotEmpty()) { days.putAll(got); withContext(Dispatchers.IO) { writeDays(context) } }
        }
        val out = want.filter { it < today }.mapNotNull { d -> days[d]?.let { m -> val a = if (from == "USD") 1.0 else m[from]; val b = if (to == "USD") 1.0 else m[to]; if (a != null && b != null) d to b / a else null } }
        return out + listOfNotNull(rate(from, to)?.let { today to it })
    }

    // ---- to be told when a rate is reached ----

    fun putAlert(context: Context, from: String, to: String, goal: Double) {
        val now = rate(from, to) ?: return
        keepAlerts(context, alerts + RateAlert((alerts.maxOfOrNull { it.id } ?: 0) + 1, from, to, goal, goal >= now, true))
    }
    fun switchAlert(context: Context, id: Int, on: Boolean) { keepAlerts(context, alerts.map { if (it.id == id) it.copy(on = on, up = rate(it.from, it.to)?.let { r -> it.goal >= r } ?: it.up) else it }) }
    fun dropAlert(context: Context, id: Int) = keepAlerts(context, alerts.filter { it.id != id })
    /** v0.1.455: puts an alert back that was just deleted. */
    fun bring(context: Context, a: RateAlert) { if (alerts.none { it.id == a.id }) keepAlerts(context, alerts + a) }

    private fun keepAlerts(context: Context, v: List<RateAlert>) {
        alerts = v
        prefs(context).edit().putString("alerts", v.joinToString("\n") { SavedRow.row(it.id, it.from, it.to, it.goal, it.up, it.on) }).apply()
        plan(context)
    }

    private const val JOB = 47_001
    private const val CHANNEL = "rate_alert"

    /** Once a day, with the internet, while an alert is on. Android chooses the moment, so the battery is not woken for it. */
    fun plan(context: Context) {
        try {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (alerts.none { it.on }) { js.cancel(JOB); return }
            if (js.getPendingJob(JOB) != null) return
            js.schedule(
                JobInfo.Builder(JOB, ComponentName(context, RateJob::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(24 * 3600_000L, 6 * 3600_000L).setPersisted(true).build(),
            )
        } catch (ex: Exception) { }
    }

    /** Looks at the new rates and tells what was reached; an alert that was told is switched off. */
    suspend fun check(context: Context) {
        ensure(context)
        if (alerts.none { it.on }) { plan(context); return }
        if (!refresh(context)) return
        val hit = alerts.filter { a -> a.on && rate(a.from, a.to)?.let { if (a.up) it >= a.goal else it <= a.goal } == true }
        if (hit.isEmpty()) return
        keepAlerts(context, alerts.map { a -> if (hit.any { it.id == a.id }) a.copy(on = false) else a })
        if (KhataAlerts.allowed(context)) hit.forEach { tell(context, it) }
    }

    /** Set when the app was opened from a notification of a rate. */
    var openAsked by mutableStateOf(false)

    private fun tell(context: Context, a: RateAlert) {
        try {
            val bn = UiSettings.bangla
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(NotificationChannel(CHANNEL, if (bn) "টাকার রেট" else "Exchange rates", NotificationManager.IMPORTANCE_DEFAULT))
            val now = NumberWords.amount(rate(a.from, a.to) ?: return, bn)
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                it.putExtra("openMoney", true)
                PendingIntent.getActivity(context, 4702, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val x = Coins.of(a.from)
            val y = Coins.of(a.to)
            nm.notify(JOB + a.id, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(com.lantechbd.onemate.R.drawable.ic_launcher_monochrome)
                .setContentTitle(if (bn) "১ ${x.word} এখন $now ${y.word}" else "1 ${a.from} is now $now ${a.to}")
                .setContentText(if (bn) "আপনার দেওয়া রেট ছুঁয়েছে। এটি বাজারের রেট।" else "It reached the rate you asked for. This is the market rate.")
                .setAutoCancel(true).apply { if (open != null) setContentIntent(open) }.build())
        } catch (ex: Exception) { }
    }
}

/** The daily look at the rates for the alerts of the Currency page. */
class RateJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var work: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        work = scope.launch { try { MoneyStore.check(this@RateJob) } catch (ex: Exception) { } finally { jobFinished(params, false) } }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { work?.cancel(); return true }
}
