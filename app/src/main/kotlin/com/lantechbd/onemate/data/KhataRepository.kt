package com.lantechbd.onemate.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Shop ledger (khata): customers and their credit / payment entries.
 * Signed out: stored on the device. Signed in: stored in the user's own Firestore area
 * (users/{uid}/khata_customers and users/{uid}/khata_entries). Nothing is limited or expires.
 */
class KhataRepository(
    private val local: KhataLocalStore,
    private val auth: AuthManager,
    scope: CoroutineScope,
) {
    /** Everything, including what is in the Recycle Bin. */
    private val _customers = MutableStateFlow(local.loadCustomers())
    private val _entries = MutableStateFlow(local.loadEntries())

    /** Customers that are not in the Recycle Bin. */
    val customers: StateFlow<List<KhataCustomer>> = _customers.map { l -> l.filter { it.deletedAt == 0L } }
        .stateIn(scope, SharingStarted.Eagerly, _customers.value.filter { it.deletedAt == 0L })

    /** Entries that are not in the Recycle Bin (and belong to a customer that is not in it either). */
    val entries: StateFlow<List<KhataEntry>> = combine(_customers, _entries) { cs, es -> liveEntries(cs, es) }
        .stateIn(scope, SharingStarted.Eagerly, liveEntries(_customers.value, _entries.value))

    /** Every entry, also deleted ones (used to count the entries of a deleted customer). */
    val allEntries: StateFlow<List<KhataEntry>> = _entries.asStateFlow()

    /** Customers in the Recycle Bin, the most recently deleted first. */
    val trashCustomers: StateFlow<List<KhataCustomer>> = _customers.map { l -> l.filter { it.deletedAt > 0L }.sortedByDescending { it.deletedAt } }
        .stateIn(scope, SharingStarted.Eagerly, _customers.value.filter { it.deletedAt > 0L })

    /** Single entries in the Recycle Bin whose customer is still active. */
    val trashEntries: StateFlow<List<KhataEntry>> = combine(_customers, _entries) { cs, es -> binEntries(cs, es) }
        .stateIn(scope, SharingStarted.Eagerly, binEntries(_customers.value, _entries.value))

    private fun liveEntries(cs: List<KhataCustomer>, es: List<KhataEntry>): List<KhataEntry> {
        val live = cs.filter { it.deletedAt == 0L }.map { it.id }.toSet()
        return es.filter { it.deletedAt == 0L && it.customerId in live }
    }

    private fun binEntries(cs: List<KhataCustomer>, es: List<KhataEntry>): List<KhataEntry> {
        val live = cs.filter { it.deletedAt == 0L }.map { it.id }.toSet()
        return es.filter { it.deletedAt > 0L && it.customerId in live }.sortedByDescending { it.deletedAt }
    }

    private var regCustomers: ListenerRegistration? = null
    private var regEntries: ListenerRegistration? = null
    private var currentUid: String? = null

    init {
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { onUserChanged(it) }
        }
    }

    private fun root(uid: String) = FirebaseFirestore.getInstance().collection("users").document(uid)
    private fun customerCol(uid: String) = root(uid).collection("khata_customers")
    private fun entryCol(uid: String) = root(uid).collection("khata_entries")

    /** The signed-in uid when the cloud is in use, otherwise null (device storage). */
    private fun cloudUid(): String? = currentUid?.takeIf { auth.isConfigured }

    private fun onUserChanged(uid: String?) {
        regCustomers?.remove(); regCustomers = null
        regEntries?.remove(); regEntries = null
        currentUid = uid
        if (uid == null || !auth.isConfigured) {
            _customers.value = local.loadCustomers()
            _entries.value = local.loadEntries()
            return
        }
        // Khata kept on this device before signing in is uploaded once.
        val deviceCustomers = local.loadCustomers()
        val deviceEntries = local.loadEntries()
        // Data kept from a deleted account stays on the device (it waits in the Recycle Bin)
        val pendingCustomers = deviceCustomers.filter { !it.archived }
        val pendingEntries = deviceEntries.filter { !it.archived }
        if (pendingCustomers.isNotEmpty() || pendingEntries.isNotEmpty()) {
            val ops = pendingCustomers.map { Triple(customerCol(uid).document(it.id), it.toMap(), true) } +
                pendingEntries.map { Triple(entryCol(uid).document(it.id), it.toMap(), true) }
            val db = FirebaseFirestore.getInstance()
            val batches = ops.chunked(400).map { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data, _) -> batch.set(ref, data) }
                batch.commit()
            }
            if (batches.isNotEmpty()) batches.last().addOnSuccessListener { local.save(deviceCustomers.filter { it.archived }, deviceEntries.filter { it.archived }) }
        }
        regCustomers = customerCol(uid).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            _customers.value = snap.documents.mapNotNull { it.toCustomer() }
        }
        regEntries = entryCol(uid).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            _entries.value = snap.documents.mapNotNull { it.toEntry() }
        }
    }

    /** Pull to refresh: reads customers and entries from the server right now. Returns false when the server could not be reached. */
    suspend fun refresh(): Boolean {
        val id = cloudUid()
        if (id == null) {
            _customers.value = local.loadCustomers()
            _entries.value = local.loadEntries()
            return true
        }
        return try {
            val customers = customerCol(id).get(Source.SERVER).await()
            val entries = entryCol(id).get(Source.SERVER).await()
            _customers.value = customers.documents.mapNotNull { it.toCustomer() }
            _entries.value = entries.documents.mapNotNull { it.toEntry() }
            true
        } catch (ex: Exception) {
            false
        }
    }

    // ---- Customers ----

    fun addCustomer(name: String, phone: String, photo: String, kind: Int = 0, limit: String = "", tag: String = ""): String {
        val c = KhataCustomer(UUID.randomUUID().toString(), name.trim(), phone.trim(), System.currentTimeMillis(), photo, geo = Geo.stamp(), kind = kind, limit = limit, tag = tag.trim())
        val uid = cloudUid()
        if (uid != null) customerCol(uid).document(c.id).set(c.toMap())
        else saveLocal(customers = _customers.value + c, entries = _entries.value)
        return c.id
    }

    fun updateCustomer(edited: KhataCustomer) {
        // Remember where and when the edit was made; the original place stays as it was.
        val c = edited.copy(editGeo = Geo.stamp(), editedAt = System.currentTimeMillis())
        val uid = cloudUid()
        if (uid != null) customerCol(uid).document(c.id).set(c.toMap())
        else saveLocal(customers = _customers.value.map { if (it.id == c.id) c else it }, entries = _entries.value)
    }

    /** Moves the customer to the Recycle Bin (the entries go with the customer and come back with it). */
    fun deleteCustomer(id: String) = markCustomers(listOf(id), System.currentTimeMillis())

    fun restoreCustomer(id: String) = markCustomers(listOf(id), 0L)

    private fun markCustomers(ids: List<String>, at: Long) {
        if (ids.isEmpty()) return
        val uid = cloudUid()
        if (uid != null) {
            val db = FirebaseFirestore.getInstance()
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.update(customerCol(uid).document(it), "deletedAt", at) }
                batch.commit()
            }
        } else {
            val set = ids.toSet()
            saveLocal(customers = _customers.value.map { if (it.id in set) it.copy(deletedAt = at) else it }, entries = _entries.value)
        }
    }

    /** Deletes customers for good, with every entry of them (from the Recycle Bin). */
    fun purgeCustomers(ids: List<String>) {
        if (ids.isEmpty()) return
        val set = ids.toSet()
        val uid = cloudUid()
        val entryIds = _entries.value.filter { it.customerId in set }.map { it.id }
        if (uid != null) {
            val db = FirebaseFirestore.getInstance()
            val refs = entryIds.map { entryCol(uid).document(it) } + ids.map { customerCol(uid).document(it) }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit()
            }
        } else {
            saveLocal(customers = _customers.value.filterNot { it.id in set }, entries = _entries.value.filterNot { it.customerId in set })
        }
    }

    // ---- Entries ----

    fun saveEntry(input: KhataEntry) {
        val old = _entries.value.firstOrNull { it.id == input.id }
        val e = if (old != null) {
            // Keep the older version of an entry that really changed, so the edit history shows it
            val now = System.currentTimeMillis()
            input.copy(geo = old.geo, editGeo = Geo.stamp(), editedAt = now, history = KhataInsights.addHistory(old, input, now))
        } else input.copy(geo = Geo.stamp())
        val uid = cloudUid()
        if (uid != null) {
            entryCol(uid).document(e.id).set(e.toMap())
        } else {
            val exists = _entries.value.any { it.id == e.id }
            val list = if (exists) _entries.value.map { if (it.id == e.id) e else it } else _entries.value + e
            saveLocal(customers = _customers.value, entries = list)
        }
    }

    /** Moves one entry to the Recycle Bin. */
    fun deleteEntry(id: String) = markEntries(listOf(id), System.currentTimeMillis())

    fun restoreEntry(id: String) = markEntries(listOf(id), 0L)

    private fun markEntries(ids: List<String>, at: Long) {
        if (ids.isEmpty()) return
        val uid = cloudUid()
        if (uid != null) {
            val db = FirebaseFirestore.getInstance()
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.update(entryCol(uid).document(it), "deletedAt", at) }
                batch.commit()
            }
        } else {
            val set = ids.toSet()
            saveLocal(customers = _customers.value, entries = _entries.value.map { if (it.id in set) it.copy(deletedAt = at) else it })
        }
    }

    /** Deletes single entries for good (from the Recycle Bin). */
    fun purgeEntries(ids: List<String>) {
        if (ids.isEmpty()) return
        val set = ids.toSet()
        val uid = cloudUid()
        if (uid != null) {
            val db = FirebaseFirestore.getInstance()
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(entryCol(uid).document(it)) }
                batch.commit()
            }
        } else {
            saveLocal(customers = _customers.value, entries = _entries.value.filterNot { it.id in set })
        }
    }

    /**
     * Adds customers and entries from a backup file. Anything whose id is already here is left as it is,
     * so restoring never overwrites newer work. Returns how many customers and entries were added.
     */
    fun importMissing(cs: List<KhataCustomer>, es: List<KhataEntry>): Pair<Int, Int> {
        val haveC = _customers.value.map { it.id }.toSet()
        val haveE = _entries.value.map { it.id }.toSet()
        val newC = cs.filter { it.id !in haveC }.map { it.copy(deletedAt = 0L, archived = false) }
        val newE = es.filter { it.id !in haveE }.map { it.copy(deletedAt = 0L, archived = false) }
        if (newC.isEmpty() && newE.isEmpty()) return 0 to 0
        val uid = cloudUid()
        if (uid != null) {
            val ops = newC.map { customerCol(uid).document(it.id) to it.toMap() } + newE.map { entryCol(uid).document(it.id) to it.toMap() }
            ops.chunked(400).forEach { chunk ->
                val batch = FirebaseFirestore.getInstance().batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit()
            }
        } else {
            saveLocal(_customers.value + newC, _entries.value + newE)
        }
        return newC.size to newE.size
    }

    // ---- Deleted account: its khata waits in the Recycle Bin on this device ----

    /** Copies the whole khata of the signed-in account to this device, marked as deleted at [at], before the account is wiped. */
    fun archiveAll(at: Long) {
        val cs = _customers.value.map { if (it.deletedAt == 0L) it.copy(deletedAt = at, archived = true) else it.copy(archived = true) }
        val es = _entries.value.map { if (it.deletedAt == 0L) it.copy(deletedAt = at, archived = true) else it.copy(archived = true) }
        local.save(local.loadCustomers() + cs, local.loadEntries() + es)
    }

    /** Brings the khata of the account deleted at [at] back (into the cloud when signed in, else on the device). */
    fun restoreArchived(at: Long) {
        val cs = local.loadCustomers(); val es = local.loadEntries()
        val mineC = cs.filter { it.archived && it.deletedAt == at }.map { it.copy(deletedAt = 0L, archived = false) }
        val mineE = es.filter { it.archived && it.deletedAt == at }.map { it.copy(deletedAt = 0L, archived = false) }
        val restC = cs.filterNot { it.archived && it.deletedAt == at }
        val restE = es.filterNot { it.archived && it.deletedAt == at }
        val uid = cloudUid()
        if (uid != null) {
            val ops = mineC.map { customerCol(uid).document(it.id) to it.toMap() } + mineE.map { entryCol(uid).document(it.id) to it.toMap() }
            ops.chunked(400).forEach { chunk ->
                val batch = FirebaseFirestore.getInstance().batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit()
            }
            local.save(restC, restE)
        } else {
            saveLocal(restC + mineC, restE + mineE)
        }
    }

    /** Deletes the archived khata of the account deleted at [at] for good. */
    fun purgeArchived(at: Long) {
        val restC = local.loadCustomers().filterNot { it.archived && it.deletedAt == at }
        val restE = local.loadEntries().filterNot { it.archived && it.deletedAt == at }
        if (cloudUid() != null) local.save(restC, restE) else saveLocal(restC, restE)
    }

    /** Deletes the whole khata of [uid] (used when the account is deleted). */
    suspend fun deleteAllCloud(uid: String) {
        val db = FirebaseFirestore.getInstance()
        for (col in listOf(entryCol(uid), customerCol(uid))) {
            while (true) {
                val snap = col.limit(400).get().await()
                if (snap.isEmpty) break
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }

    private fun saveLocal(customers: List<KhataCustomer>, entries: List<KhataEntry>) {
        local.save(customers, entries)
        _customers.value = customers
        _entries.value = entries
    }

    // ---- Mapping ----

    private fun KhataCustomer.toMap() = mapOf(
        "name" to name, "phone" to phone, "photo" to photo, "createdAt" to createdAt,
        "geo" to geo, "editGeo" to editGeo, "editedAt" to editedAt,
    ).let { if (deletedAt > 0L) it + ("deletedAt" to deletedAt) else it }
        .let { if (kind != 0) it + ("kind" to kind.toLong()) else it }
        .let { if (limit.isNotEmpty()) it + ("limit" to limit) else it }
        .let { if (tag.isNotEmpty()) it + ("tag" to tag) else it }

    private fun KhataEntry.toMap() = mapOf(
        "customerId" to customerId, "kind" to (if (gave) "gave" else "got"), "amount" to amount,
        "item" to item, "qty" to qty, "rate" to rate, "note" to note, "date" to date, "createdAt" to createdAt,
        "geo" to geo, "editGeo" to editGeo, "editedAt" to editedAt, "detail" to detail,
    ).let { if (deletedAt > 0L) it + ("deletedAt" to deletedAt) else it }
        .let { if (dueDate > 0L) it + ("dueDate" to dueDate) else it }
        .let { if (history.isNotEmpty()) it + ("history" to history) else it }
        .let { if (receipt.isNotEmpty()) it + ("receipt" to receipt) else it }
        .let { if (parts > 0) it + ("parts" to parts.toLong()) else it }

    private fun DocumentSnapshot.toCustomer(): KhataCustomer? {
        val n = getString("name") ?: return null
        return KhataCustomer(id, n, getString("phone").orEmpty(), getLong("createdAt") ?: 0L, getString("photo").orEmpty(),
            getString("geo").orEmpty(), getString("editGeo").orEmpty(), getLong("editedAt") ?: 0L, getLong("deletedAt") ?: 0L,
            kind = (getLong("kind") ?: 0L).toInt(), limit = getString("limit").orEmpty(), tag = getString("tag").orEmpty())
    }

    private fun DocumentSnapshot.toEntry(): KhataEntry? {
        val c = getString("customerId") ?: return null
        val a = getString("amount") ?: return null
        return KhataEntry(
            id = id, customerId = c, gave = getString("kind") != "got", amount = a,
            item = getString("item").orEmpty(), qty = getString("qty").orEmpty(), rate = getString("rate").orEmpty(),
            note = getString("note").orEmpty(), date = getLong("date") ?: 0L, createdAt = getLong("createdAt") ?: 0L,
            geo = getString("geo").orEmpty(), editGeo = getString("editGeo").orEmpty(), editedAt = getLong("editedAt") ?: 0L,
            detail = getString("detail").orEmpty(), deletedAt = getLong("deletedAt") ?: 0L,
            dueDate = getLong("dueDate") ?: 0L, history = getString("history").orEmpty(), receipt = getString("receipt").orEmpty(),
            parts = (getLong("parts") ?: 0L).toInt(),
        )
    }
}
