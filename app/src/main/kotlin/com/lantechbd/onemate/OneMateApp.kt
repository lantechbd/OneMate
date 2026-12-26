package com.lantechbd.onemate

import android.app.Application
import com.lantechbd.onemate.data.AuthManager
import com.lantechbd.onemate.data.HistoryRepository
import com.lantechbd.onemate.data.KhataLocalStore
import com.lantechbd.onemate.data.KhataRepository
import com.lantechbd.onemate.data.LocalHistoryStore
import com.lantechbd.onemate.data.PinRepository
import com.lantechbd.onemate.data.ProfileRepository
import com.lantechbd.onemate.data.SettingsSync
import com.lantechbd.onemate.data.SyncManager
import com.lantechbd.onemate.data.TrashRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Application class: owns the long-lived account and history objects. */
class OneMateApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.lantechbd.onemate.ui.UiSettings.load(this)
        // Unexpected crashes go to the problem log first, then to Android as usual
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { com.lantechbd.onemate.data.ProblemLog.add(this@OneMateApp, "crash", error.stackTraceToString().take(900)) } catch (ex: Throwable) { }
            previousHandler?.uncaughtException(thread, error)
        }
        com.lantechbd.onemate.data.Geo.init(this)
        com.lantechbd.onemate.data.FeatureGate.init(this)
        com.lantechbd.onemate.ui.UiSettings.applyCountry(this, com.lantechbd.onemate.data.Geo.countryCode(this))
        // Start the PIN sync early so a PIN saved in the cloud is known before the user can create a new one.
        pin
        profile
        settingsSync
        sync
        // v0.1.430: the daily khata notifications (return dates, night summary), when switched on
        com.lantechbd.onemate.data.KhataAlerts.schedule(this)
        // Recycle Bin: remove what has stayed there for more than 90 days (a few seconds after start, when the cloud copy has loaded)
        appScope.launch { delay(6000); trash.purgeExpired() }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val auth: AuthManager by lazy { AuthManager(this) }
    val khata: KhataRepository by lazy { KhataRepository(KhataLocalStore(this), auth, appScope) }
    val pin: PinRepository by lazy { PinRepository(this, auth, appScope) }
    val profile: ProfileRepository by lazy { ProfileRepository(this, auth, appScope) }
    val settingsSync: SettingsSync by lazy { SettingsSync(auth, appScope) }
    val history: HistoryRepository by lazy { HistoryRepository(LocalHistoryStore(this), auth, appScope) }
    val trash: TrashRepository by lazy { TrashRepository(this, history, khata, profile, appScope) }

    val sync: SyncManager by lazy { SyncManager(this, auth, { refreshAll() }, appScope) }

    /** Reloads history and khata from the server (or the phone when signed out): reloads history and khata from the server. Returns false when the server could not be reached. */
    suspend fun refreshAll(): Boolean {
        val a = history.refresh()
        val b = khata.refresh()
        return a && b
    }
}
