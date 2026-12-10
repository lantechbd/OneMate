package com.lantechbd.onemate.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

enum class TrashKind { CALC, CUSTOMER, ENTRY, PHOTO, ACCOUNT }

/** One row of the Recycle Bin. [id] is the entry / customer id, or the deletion time of an account. */
data class TrashItem(val kind: TrashKind, val id: String, val title: String, val detail: String, val deletedAt: Long)

/** A customer photo that was removed or replaced; [id] is the time it was removed. */
private data class PhotoBin(val id: Long, val customerId: String, val photo: String)

/** A deleted account whose data waits in the Recycle Bin (only on this device). [id] is the deletion time. */
private data class AccountBundle(val id: Long, val email: String, val name: String, val phone: String, val calcs: Int, val customers: Int, val entries: Int)

/**
 * The Recycle Bin: everything the user deletes (calculations, customers, khata entries, a whole account) waits here for
 * [KEEP_DAYS] days. It can be restored to exactly where it was, or deleted for good. After the time is over the
 * oldest items are removed first.
 */
class TrashRepository(
    context: Context,
    private val history: HistoryRepository,
    private val khata: KhataRepository,
    private val profile: ProfileRepository,
    scope: CoroutineScope,
) {
    private val prefs = context.getSharedPreferences("trash_meta", Context.MODE_PRIVATE)
    private val bundles = MutableStateFlow(loadBundles())
    private val photos = MutableStateFlow(loadPhotos())
    private val extras = combine(bundles, photos) { a, p -> a to p }

    val items: StateFlow<List<TrashItem>> = combine(history.trash, khata.trashCustomers, khata.trashEntries, khata.allEntries, extras) { calcs, customers, entries, allEntries, extra ->
        build(calcs, customers, entries, allEntries, extra.first, extra.second)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun build(calcs: List<HistoryEntry>, customers: List<KhataCustomer>, entries: List<KhataEntry>, allEntries: List<KhataEntry>, accounts: List<AccountBundle>, photoList: List<PhotoBin>): List<TrashItem> {
        val archivedAt = accounts.map { it.id }.toSet()
        val out = ArrayList<TrashItem>()
        calcs.filter { it.deletedAt !in archivedAt }.forEach {
            out.add(TrashItem(TrashKind.CALC, it.id, it.name.ifBlank { it.expression }, "${it.expression} = ${it.result}", it.deletedAt))
        }
        customers.filter { it.deletedAt !in archivedAt }.forEach { c ->
            val n = allEntries.count { it.customerId == c.id && true }
            out.add(TrashItem(TrashKind.CUSTOMER, c.id, c.name, com.lantechbd.onemate.ui.t("$n entries", "$n টি লেনদেন") + c.phones.firstOrNull()?.let { " · $it" }.orEmpty(), c.deletedAt))
        }
        val names = khata.customers.value.associate { it.id to it.name }
        entries.filter { it.deletedAt !in archivedAt }.forEach { e ->
            val kind = if (e.gave) com.lantechbd.onemate.ui.t("Given", "দেওয়া") else com.lantechbd.onemate.ui.t("Received", "পাওয়া")
            out.add(TrashItem(TrashKind.ENTRY, e.id, names[e.customerId].orEmpty() + " · " + kind + " " + e.amount, listOf(e.item, e.note).filter { it.isNotBlank() }.joinToString(" · "), e.deletedAt))
        }
        val customerNames = khata.customers.value.associate { it.id to it.name }
        photoList.filter { it.customerId in customerNames }.forEach {
            out.add(TrashItem(TrashKind.PHOTO, it.id.toString(), customerNames[it.customerId].orEmpty(), com.lantechbd.onemate.ui.t("Customer photo", "কাস্টমারের ছবি"), it.id))
        }
        accounts.forEach { a ->
            out.add(
                TrashItem(
                    TrashKind.ACCOUNT, a.id.toString(), a.email.ifBlank { a.name }.ifBlank { com.lantechbd.onemate.ui.t("Deleted account", "মুছে ফেলা অ্যাকাউন্ট") },
                    com.lantechbd.onemate.ui.t("${a.calcs} calculations · ${a.customers} customers · ${a.entries} entries", "${a.calcs}টি হিসাব · ${a.customers} জন কাস্টমার · ${a.entries}টি লেনদেন"), a.id,
                ),
            )
        }
        return out.sortedByDescending { it.deletedAt }
    }

    fun restore(item: TrashItem) {
        when (item.kind) {
            TrashKind.CALC -> history.restore(item.id)
            TrashKind.CUSTOMER -> khata.restoreCustomer(item.id)
            TrashKind.ENTRY -> khata.restoreEntry(item.id)
            TrashKind.PHOTO -> {
                val p = photos.value.firstOrNull { it.id.toString() == item.id }
                val c = khata.customers.value.firstOrNull { it.id == p?.customerId }
                if (p != null && c != null) khata.updateCustomer(c.copy(photo = p.photo))
                savePhotos(photos.value.filterNot { it.id.toString() == item.id })
            }
            TrashKind.ACCOUNT -> {
                val at = item.id.toLong()
                val b = bundles.value.firstOrNull { it.id == at }
                history.restoreArchived(at)
                khata.restoreArchived(at)
                // Put the owner's details back only when none are filled in now
                if (b != null && profile.profile.value == Profile()) profile.update(Profile(b.name, b.phone, b.email))
                saveBundles(bundles.value.filterNot { it.id == at })
            }
        }
    }

    fun purge(items: List<TrashItem>) {
        history.purge(items.filter { it.kind == TrashKind.CALC }.map { it.id })
        khata.purgeCustomers(items.filter { it.kind == TrashKind.CUSTOMER }.map { it.id })
        khata.purgeEntries(items.filter { it.kind == TrashKind.ENTRY }.map { it.id })
        val gone = items.filter { it.kind == TrashKind.PHOTO }.map { it.id }.toSet()
        if (gone.isNotEmpty()) savePhotos(photos.value.filterNot { it.id.toString() in gone })
        items.filter { it.kind == TrashKind.ACCOUNT }.forEach {
            val at = it.id.toLong()
            history.purgeArchived(at)
            khata.purgeArchived(at)
            saveBundles(bundles.value.filterNot { b -> b.id == at })
        }
    }

    /** Removes what has been in the Recycle Bin longer than [KEEP_DAYS] days, the oldest first. */
    fun purgeExpired() {
        val cutoff = System.currentTimeMillis() - KEEP_DAYS * DAY_MS
        purge(items.value.filter { it.deletedAt in 1 until cutoff })
    }

    /** Keeps a photo that was removed or replaced, so it can be restored. */
    fun addPhoto(customerId: String, photo: String) {
        if (photo.isBlank()) return
        savePhotos((photos.value + PhotoBin(System.currentTimeMillis(), customerId, photo)).takeLast(40))
    }

    /**
     * Called just before an account is deleted: keeps a copy of its history, khata and owner details on this device,
     * so everything can still be restored from the Recycle Bin.
     */
    fun archiveAccount(user: AuthUser?, owner: Profile) {
        val at = System.currentTimeMillis()
        val bundle = AccountBundle(
            at, user?.email.orEmpty().ifBlank { owner.email }, user?.name.orEmpty().ifBlank { owner.name }, owner.phone,
            history.entries.value.size, khata.customers.value.size, khata.entries.value.size,
        )
        history.archiveAll(at)
        khata.archiveAll(at)
        saveBundles(bundles.value + bundle)
    }

    private fun loadBundles(): List<AccountBundle> = try {
        val arr = JSONArray(prefs.getString("accounts", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            AccountBundle(o.getLong("id"), o.optString("e"), o.optString("n"), o.optString("p"), o.optInt("c"), o.optInt("u"), o.optInt("t"))
        }
    } catch (ex: Exception) { emptyList() }

    private fun loadPhotos(): List<PhotoBin> = try {
        val arr = JSONArray(prefs.getString("photos", "[]"))
        (0 until arr.length()).map { val o = arr.getJSONObject(it); PhotoBin(o.getLong("id"), o.getString("c"), o.getString("p")) }
    } catch (ex: Exception) { emptyList() }

    private fun savePhotos(list: List<PhotoBin>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("c", it.customerId).put("p", it.photo)) }
        prefs.edit().putString("photos", arr.toString()).apply()
        photos.value = list
    }

    private fun saveBundles(list: List<AccountBundle>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("e", it.email).put("n", it.name).put("p", it.phone).put("c", it.calcs).put("u", it.customers).put("t", it.entries)) }
        prefs.edit().putString("accounts", arr.toString()).apply()
        bundles.value = list
    }

    companion object {
        const val KEEP_DAYS = 90L
        const val DAY_MS = 86_400_000L
    }
}
