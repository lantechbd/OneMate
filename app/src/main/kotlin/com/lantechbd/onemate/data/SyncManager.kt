package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** How often the signed-in data is sent to and read from the cloud. */
enum class SyncMode(val key: String) {
    INSTANT("instant"),
    CUSTOM("custom"),
    MANUAL("manual"),
}

/**
 * Sync schedule. Instant (default): Firestore syncs by itself within seconds. Other modes keep the Firestore network
 * switched off between syncs: changes are saved on the phone at once (and survive a restart) and are sent when a sync
 * runs: once when the app starts, then on the chosen interval while the app is running, and on "Sync now".
 */
class SyncManager(
    context: Context,
    private val auth: AuthManager,
    private val reload: suspend () -> Boolean,
    scope: CoroutineScope,
) {
    private val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    // Older versions had fixed choices (5 min, 15 min, 1 hour): they become a custom time
    private val savedKey = prefs.getString("mode", "instant")
    private val _mode = MutableStateFlow(
        when (savedKey) {
            "m5", "m15", "h1" -> SyncMode.CUSTOM
            else -> SyncMode.values().firstOrNull { it.key == savedKey } ?: SyncMode.INSTANT
        },
    )
    val mode: StateFlow<SyncMode> = _mode.asStateFlow()
    private val _customSeconds = MutableStateFlow(
        when (savedKey) {
            "m5" -> 300L
            "m15" -> 900L
            "h1" -> 3600L
            else -> prefs.getLong("customSeconds", 900L)
        }.coerceIn(MIN_SECONDS, MAX_SECONDS),
    )
    /** Interval of the custom mode, in seconds. */
    val customSeconds: StateFlow<Long> = _customSeconds.asStateFlow()
    private val _last = MutableStateFlow(prefs.getLong("last", 0L))
    /** Time of the last successful sync (0 = never). */
    val lastSync: StateFlow<Long> = _last.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val mutex = Mutex()

    init {
        scope.launch {
            combine(auth.user.map { it?.uid }.distinctUntilChanged(), _mode, _customSeconds) { uid, m, sec -> Triple(uid, m, sec) }.collectLatest { (uid, m, sec) ->
                if (uid == null || !auth.isConfigured || m == SyncMode.INSTANT) {
                    setNetwork(true)
                    return@collectLatest
                }
                // Let the sign-in merge of profile and history finish first
                delay(6000)
                while (true) {
                    syncNow()
                    if (m == SyncMode.MANUAL) break
                    delay(sec * 1000L)
                }
            }
        }
    }

    fun setMode(m: SyncMode) {
        prefs.edit().putString("mode", m.key).apply()
        _mode.value = m
    }

    /** Sets the custom interval (kept between 30 seconds and 365 days). */
    fun setCustomSeconds(seconds: Long) {
        val v = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
        prefs.edit().putLong("customSeconds", v).apply()
        _customSeconds.value = v
    }

    companion object {
        const val MIN_SECONDS = 30L
        const val MAX_SECONDS = 365L * 24 * 3600
    }

    /** Puts Firestore online (needed before cloud operations such as deleting the account). */
    suspend fun goOnline() = setNetwork(true)

    private suspend fun setNetwork(on: Boolean) {
        try {
            val db = FirebaseFirestore.getInstance()
            if (on) db.enableNetwork().await() else db.disableNetwork().await()
        } catch (ex: Exception) {
            // Firebase is not configured in this build
        }
    }

    /** Sends the waiting changes, reloads from the server and records the time. Returns false when the server could not be reached. */
    suspend fun syncNow(): Boolean = mutex.withLock {
        _busy.value = true
        val cloud = auth.user.value != null && auth.isConfigured
        try {
            if (!cloud) return@withLock reload()
            setNetwork(true)
            val sent = withTimeoutOrNull(15_000L) { FirebaseFirestore.getInstance().waitForPendingWrites().await(); true } ?: false
            val read = reload()
            val ok = sent && read
            if (ok) {
                val now = System.currentTimeMillis()
                _last.value = now
                prefs.edit().putLong("last", now).apply()
            }
            ok
        } catch (ex: Exception) {
            false
        } finally {
            withContext(NonCancellable) {
                if (cloud && _mode.value != SyncMode.INSTANT) setNetwork(false)
                _busy.value = false
            }
        }
    }
}
