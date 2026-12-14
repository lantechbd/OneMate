package com.lantechbd.onemate.data

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.lantechbd.onemate.OneMateApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Account and history operations for the account and history screens. */
class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val auth = (app as OneMateApp).auth
    private val history = (app as OneMateApp).history

    val configured: Boolean get() = auth.isConfigured
    val user: StateFlow<AuthUser?> = auth.user
    val entries: StateFlow<List<HistoryEntry>> = history.entries
    val syncError: StateFlow<Boolean> = history.syncError
    private val pin = (app as OneMateApp).pin
    private val khata = (app as OneMateApp).khata
    private val trash = (app as OneMateApp).trash
    private val profileRepo = (app as OneMateApp).profile
    val profile: StateFlow<Profile> = profileRepo.profile
    fun saveProfile(p: Profile) = profileRepo.update(p)
    fun clearProfile() = profileRepo.clearLocal()
    private val sync = (app as OneMateApp).sync
    private val settingsSync = (app as OneMateApp).settingsSync
    val syncMode: StateFlow<SyncMode> = sync.mode
    val lastSync: StateFlow<Long> = sync.lastSync
    val syncBusy: StateFlow<Boolean> = sync.busy
    val customSeconds: StateFlow<Long> = sync.customSeconds
    fun setSyncMode(m: SyncMode) = sync.setMode(m)
    fun setCustomSeconds(s: Long) = sync.setCustomSeconds(s)
    suspend fun syncNow(): Boolean = sync.syncNow()
    val hasPin: StateFlow<Boolean> = pin.hasPin
    /** Number of items in the Recycle Bin. */
    val trashCount: StateFlow<Int> = trash.items.map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    /** True while a signed-in user's cloud PIN has not been checked yet (a new PIN must wait). */
    val pinSyncing: Boolean get() = pin.syncing

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    suspend fun signIn(activity: Activity): SignInResult = busyWhile { auth.signIn(activity) }

    suspend fun signOut() { busyWhile { auth.signOut(); SignInResult.Success } }

    suspend fun deleteAccount(activity: Activity): SignInResult {
        val result = busyWhile { auth.deleteAccount(activity) { uid -> sync.goOnline(); trash.archiveAccount(auth.user.value, profileRepo.profile.value); history.deleteAllCloud(uid); khata.deleteAllCloud(uid); try { profileRepo.deleteCloud(uid) } catch (ex: Exception) { /* no profile saved */ }; try { settingsSync.deleteCloud(uid) } catch (ex: Exception) { /* no settings saved */ } } }
        if (result == SignInResult.Success) pin.clearLocal()
        return result
    }

    suspend fun reauthenticate(activity: Activity): SignInResult = busyWhile { auth.reauthenticate(activity) }

    fun rename(id: String, name: String) = history.rename(id, name)

    fun setNotes(id: String, notes: String) = history.setNotes(id, notes)

    fun setLocked(id: String, locked: Boolean) = history.setLocked(id, locked)

    suspend fun verifyPin(value: String): Boolean = pin.verify(value)

    suspend fun setPin(value: String) = pin.setPin(value)

    fun deleteEntry(id: String) = history.delete(id)

    /** v0.1.280: splits a chained card after step [index]; the second part becomes a card of its own. Returns false when nothing was split. */
    fun splitEntry(id: String, index: Int): Boolean {
        val e = history.entries.value.firstOrNull { it.id == id } ?: return false
        if (e.locked) return false
        val (a, b) = HistoryChain.split(HistoryChain.steps(e), index) ?: return false
        history.updateChain(id, HistoryChain.expression(a), a.last().result, if (a.size > 1) HistoryChain.encode(a) else "")
        history.add(HistoryChain.expression(b), b.last().result, steps = if (b.size > 1) HistoryChain.encode(b) else "")
        return true
    }

    /** v0.1.280: joins cards that continue each other (each starts with the result before it) into the oldest one. Returns false when they are not one chain. */
    fun mergeEntries(ids: Collection<String>): Boolean {
        val chosen = history.entries.value.filter { it.id in ids && it.deletedAt == 0L }.sortedBy { it.createdAt }
        if (chosen.size < 2 || chosen.any { it.locked }) return false
        val steps = HistoryChain.merge(chosen) ?: return false
        val first = chosen.first()
        history.updateChain(first.id, HistoryChain.expression(steps), steps.last().result, HistoryChain.encode(steps))
        val notes = chosen.map { it.notes }.filter { it.isNotBlank() }.joinToString("\n")
        if (notes != first.notes) history.setNotes(first.id, notes)
        history.deleteMany(chosen.drop(1).map { it.id })
        return true
    }

    /** Moves the marked lines to the Recycle Bin (locked ones stay); returns how many moved. */
    fun deleteEntries(ids: Collection<String>): Int = history.deleteMany(ids)

    val writeError: StateFlow<String?> = history.writeError
    fun clearWriteError() = history.clearWriteError()

    fun clearHistory() = history.clearAll()

    /** v0.1.232: the room the account's history and khata take, counted by the app (Recycle Bin included). */
    val storage: StateFlow<StorageUse> = combine(history.entries, history.trash, khata.customers, khata.trashCustomers, khata.allEntries) { h, ht, c, ct, e ->
        StorageMath.use(h + ht, c + ct, e)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StorageUse())

    /** Deletes every history line for good, the Recycle Bin too; locked lines stay. Returns how many were deleted. */
    fun purgeHistory(): Int {
        val ids = (history.entries.value + history.trash.value).filter { !it.locked && !it.archived }.map { it.id }
        history.purge(ids)
        return ids.size
    }

    /** Deletes every khata customer with all entries for good, the Recycle Bin too. Returns how many customers were deleted. */
    fun purgeKhata(): Int {
        val ids = (khata.customers.value + khata.trashCustomers.value).filter { !it.archived }.map { it.id }
        khata.purgeCustomers(ids)
        return ids.size
    }

    private suspend fun busyWhile(block: suspend () -> SignInResult): SignInResult {
        _busy.value = true
        return try { block() } finally { _busy.value = false }
    }
}
