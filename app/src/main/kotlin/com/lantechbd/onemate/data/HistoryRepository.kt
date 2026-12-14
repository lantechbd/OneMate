package com.lantechbd.onemate.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Calculation history. Signed out: stored on the device. Signed in: stored in the user's own
 * Firestore area users/{uid}/history and synced across devices. Local entries are uploaded once
 * after the first sign-in. History has no time limit: nothing is removed unless the user clears it.
 */
class HistoryRepository(
    private val local: LocalHistoryStore,
    private val auth: AuthManager,
    scope: CoroutineScope,
) {
    /** Every entry, including the ones in the Recycle Bin. */
    private val _entries = MutableStateFlow(local.load())
    /** Newest first; the Recycle Bin items are not in this list. */
    val entries: StateFlow<List<HistoryEntry>> = _entries.map { l -> l.filter { it.deletedAt == 0L } }
        .stateIn(scope, SharingStarted.Eagerly, _entries.value.filter { it.deletedAt == 0L })
    /** Entries in the Recycle Bin, the most recently deleted first. */
    val trash: StateFlow<List<HistoryEntry>> = _entries.map { l -> l.filter { it.deletedAt > 0L }.sortedByDescending { it.deletedAt } }
        .stateIn(scope, SharingStarted.Eagerly, _entries.value.filter { it.deletedAt > 0L })

    private val _syncError = MutableStateFlow(false)
    /** True when the cloud history could not be read (offline first start, rules not published, ...). */
    val syncError: StateFlow<Boolean> = _syncError.asStateFlow()

    private val _writeError = MutableStateFlow<String?>(null)
    /** Text of the last cloud write that the server refused (null when none); the screen shows it once and clears it. */
    val writeError: StateFlow<String?> = _writeError.asStateFlow()
    fun clearWriteError() { _writeError.value = null }

    private var registration: ListenerRegistration? = null
    private var currentUid: String? = null

    init {
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { onUserChanged(it) }
        }
    }

    private fun collection(uid: String) =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection("history")

    private fun onUserChanged(uid: String?) {
        registration?.remove()
        registration = null
        currentUid = uid
        _syncError.value = false
        if (uid == null || !auth.isConfigured) {
            _entries.value = local.load()
            return
        }
        val col = collection(uid)
        val onDevice = local.load()
        val pending = onDevice.filter { !it.archived }
        if (pending.isNotEmpty()) {
            val batch = FirebaseFirestore.getInstance().batch()
            pending.forEach { batch.set(col.document(it.id), it.toMap()) }
            // Entries kept from a deleted account stay on the device (they wait in the Recycle Bin)
            batch.commit().addOnSuccessListener { local.save(onDevice.filter { it.archived }) }
        }
        registration = col.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    _syncError.value = true
                    return@addSnapshotListener
                }
                _syncError.value = false
                _entries.value = snap.documents.mapNotNull { it.toHistoryEntry() }
            }
    }

    private fun DocumentSnapshot.toHistoryEntry(): HistoryEntry? {
        val e = getString("expression") ?: return null
        val r = getString("result") ?: return null
        return HistoryEntry(id, e, r, getLong("createdAt") ?: 0L, getBoolean("locked") ?: false, getString("geo").orEmpty(), getString("name").orEmpty(), getString("notes").orEmpty(), getLong("deletedAt") ?: 0L, steps = getString("steps").orEmpty())
    }

    /** Pull to refresh: reads the history from the server right now. Returns false when the server could not be reached. */
    suspend fun refresh(): Boolean {
        val uid = currentUid
        if (uid == null || !auth.isConfigured) {
            _entries.value = local.load()
            return true
        }
        return try {
            val snap = collection(uid).orderBy("createdAt", Query.Direction.DESCENDING).get(Source.SERVER).await()
            _entries.value = snap.documents.mapNotNull { it.toHistoryEntry() }
            _syncError.value = false
            true
        } catch (ex: Exception) {
            false
        }
    }

    /** Adds a finished calculation and returns its id (so the calculator can name it later). */
    fun add(expression: String, result: String, notes: String = "", name: String = "", steps: String = ""): String {
        val entry = HistoryEntry(UUID.randomUUID().toString(), expression, result, System.currentTimeMillis(), geo = Geo.stamp(), name = name.take(NAME_MAX), notes = notes.take(780), steps = steps.take(6000))
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(entry.id).set(entry.toMap())
        } else {
            val updated = trim(listOf(entry) + local.load())
            local.save(updated)
            _entries.value = updated
        }
        return entry.id
    }

    /** Saves the number labels of an entry ("number<TAB>label" lines). */
    fun setNotes(id: String, notes: String) {
        val clean = notes.take(780)
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(id).update("notes", clean)
        } else {
            val updated = local.load().map { if (it.id == id) it.copy(notes = clean) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** Changes the text of an entry made by a tool page while its numbers are still being edited (the time stays). */
    fun updateText(id: String, expression: String, result: String) {
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(id).update(mapOf("expression" to expression, "result" to result))
        } else {
            val updated = local.load().map { if (it.id == id) it.copy(expression = expression, result = result) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** v0.1.280: replaces the calculation of a chained entry (a step was added, or the chain was split or joined); the time stays. */
    fun updateChain(id: String, expression: String, result: String, steps: String) {
        val clean = steps.take(6000)
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(id).update(mapOf("expression" to expression, "result" to result, "steps" to clean))
        } else {
            val updated = local.load().map { if (it.id == id) it.copy(expression = expression, result = result, steps = clean) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** Gives an entry a name (empty text removes the name). */
    fun rename(id: String, name: String) {
        val clean = name.trim().take(NAME_MAX)
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(id).update("name", clean)
        } else {
            val updated = local.load().map { if (it.id == id) it.copy(name = clean) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** Moves one entry to the Recycle Bin. Protected (locked) entries are never moved here; unlock them first. */
    fun delete(id: String) {
        if (_entries.value.firstOrNull { it.id == id }?.locked == true) return
        markDeleted(listOf(id), System.currentTimeMillis())
    }

    /** Moves several entries to the Recycle Bin at once; locked ones are skipped. Returns how many were moved. */
    fun deleteMany(ids: Collection<String>): Int {
        val open = _entries.value.filter { it.id in ids && !it.locked && it.deletedAt == 0L }.map { it.id }
        markDeleted(open, System.currentTimeMillis())
        return open.size
    }

    /** Takes an entry out of the Recycle Bin: it is back where it was. */
    fun restore(id: String) = markDeleted(listOf(id), 0L)

    /** Sets the Recycle Bin time of the entries ([at] = 0 brings them back). */
    private fun markDeleted(ids: List<String>, at: Long) {
        if (ids.isEmpty()) return
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            val db = FirebaseFirestore.getInstance()
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.update(collection(uid).document(it), "deletedAt", at) }
                batch.commit().addOnFailureListener { _writeError.value = it.message ?: it.javaClass.simpleName }
            }
        } else {
            val set = ids.toSet()
            val updated = local.load().map { if (it.id in set) it.copy(deletedAt = at) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** Deletes one entry for good (from the Recycle Bin). */
    fun purge(ids: List<String>) {
        if (ids.isEmpty()) return
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            val db = FirebaseFirestore.getInstance()
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(collection(uid).document(it)) }
                batch.commit()
            }
        } else {
            val set = ids.toSet()
            val updated = local.load().filterNot { it.id in set }
            local.save(updated)
            _entries.value = updated
        }
    }

    // ---- Deleted account: its data waits in the Recycle Bin on this device ----

    /** Copies everything of the signed-in account to this device, marked as deleted at [at], before the account is wiped. */
    fun archiveAll(at: Long) {
        val kept = _entries.value.map { if (it.deletedAt == 0L) it.copy(deletedAt = at, archived = true) else it.copy(archived = true) }
        local.save(local.load() + kept)
    }

    /** Brings the archived entries of the account deleted at [at] back (into the cloud when signed in, else on the device). */
    fun restoreArchived(at: Long) {
        val all = local.load()
        val mine = all.filter { it.archived && it.deletedAt == at }.map { it.copy(deletedAt = 0L, archived = false) }
        val rest = all.filterNot { it.archived && it.deletedAt == at }
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            mine.chunked(400).forEach { chunk ->
                val batch = FirebaseFirestore.getInstance().batch()
                chunk.forEach { batch.set(collection(uid).document(it.id), it.toMap()) }
                batch.commit()
            }
            local.save(rest)
        } else {
            local.save(rest + mine)
            _entries.value = local.load()
        }
    }

    /** Deletes the archived entries of the account deleted at [at] for good. */
    fun purgeArchived(at: Long) {
        local.save(local.load().filterNot { it.archived && it.deletedAt == at })
        if (currentUid == null || !auth.isConfigured) _entries.value = local.load()
    }

    /** Locks or unlocks one entry. The PIN check happens in the UI before an unlock. */
    fun setLocked(id: String, locked: Boolean) {
        val uid = currentUid
        if (uid != null && auth.isConfigured) {
            collection(uid).document(id).update("locked", locked)
        } else {
            val updated = local.load().map { if (it.id == id) it.copy(locked = locked) else it }
            local.save(updated)
            _entries.value = updated
        }
    }

    /** Moves the whole history to the Recycle Bin but keeps every locked entry. */
    fun clearAll() = markDeleted(_entries.value.filter { !it.locked && it.deletedAt == 0L }.map { it.id }, System.currentTimeMillis())

    /** Local list limit: unlocked entries are capped, locked entries are always kept. */
    private fun trim(list: List<HistoryEntry>): List<HistoryEntry> {
        var room = LOCAL_LIMIT - list.count { it.locked }
        return list.filter { it.locked || room-- > 0 }
    }

    /** Deletes every history document of [uid] (used for "clear history" and account deletion). */
    suspend fun deleteAllCloud(uid: String) {
        val db = FirebaseFirestore.getInstance()
        while (true) {
            val snap = collection(uid).limit(400).get().await()
            if (snap.isEmpty) break
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        // The PIN hash belongs to the account too.
        db.collection("users").document(uid).collection("meta").document("pin").delete().await()
    }

    private fun HistoryEntry.toMap() = mapOf(
        "expression" to expression,
        "result" to result,
        "createdAt" to createdAt,
        "locked" to locked,
        "geo" to geo,
        "name" to name,
        "notes" to notes,
    ).let { if (deletedAt > 0L) it + ("deletedAt" to deletedAt) else it }.let { if (steps.isNotEmpty()) it + ("steps" to steps) else it }

    private companion object {
        const val LOCAL_LIMIT = 5000
    }
}
