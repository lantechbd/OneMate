package com.lantechbd.onemate.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Keeps the khata on this device while the user is signed out. */
class KhataLocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("khata_local", Context.MODE_PRIVATE)

    fun loadCustomers(): List<KhataCustomer> = readArray("customers") { o ->
        KhataCustomer(o.getString("id"), o.getString("n"), o.optString("p", ""), o.getLong("t"), o.optString("ph", ""), o.optString("gs", ""), o.optString("eg", ""), o.optLong("et", 0L), o.optLong("dl", 0L), o.optBoolean("ac", false), o.optInt("kd", 0), o.optString("lm", ""), o.optString("tg", ""))
    }

    fun loadEntries(): List<KhataEntry> = readArray("entries") { o ->
        KhataEntry(
            id = o.getString("id"), customerId = o.getString("c"), gave = o.getBoolean("g"),
            amount = o.getString("a"), item = o.optString("i", ""), qty = o.optString("q", ""),
            rate = o.optString("r", ""), note = o.optString("o", ""), date = o.getLong("d"), createdAt = o.getLong("t"),
            geo = o.optString("gs", ""), editGeo = o.optString("eg", ""), editedAt = o.optLong("et", 0L),
            detail = o.optString("dt", ""), deletedAt = o.optLong("dl", 0L), archived = o.optBoolean("ac", false),
            dueDate = o.optLong("du", 0L), history = o.optString("hs", ""), receipt = o.optString("rc", ""), parts = o.optInt("pt", 0),
        )
    }

    fun save(customers: List<KhataCustomer>, entries: List<KhataEntry>) {
        val c = JSONArray()
        customers.forEach { c.put(JSONObject().put("id", it.id).put("n", it.name).put("p", it.phone).put("t", it.createdAt).put("ph", it.photo).put("gs", it.geo).put("eg", it.editGeo).put("et", it.editedAt).put("dl", it.deletedAt).put("ac", it.archived).put("kd", it.kind).put("lm", it.limit).put("tg", it.tag)) }
        val e = JSONArray()
        entries.forEach {
            e.put(
                JSONObject().put("id", it.id).put("c", it.customerId).put("g", it.gave).put("a", it.amount)
                    .put("i", it.item).put("q", it.qty).put("r", it.rate).put("o", it.note)
                    .put("d", it.date).put("t", it.createdAt).put("gs", it.geo).put("eg", it.editGeo).put("et", it.editedAt).put("dt", it.detail).put("dl", it.deletedAt).put("ac", it.archived)
                    .put("du", it.dueDate).put("hs", it.history).put("rc", it.receipt).put("pt", it.parts),
            )
        }
        prefs.edit().putString("customers", c.toString()).putString("entries", e.toString()).apply()
    }

    fun clear() = prefs.edit().clear().apply()

    private fun <T> readArray(key: String, parse: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        } catch (ex: Exception) {
            emptyList()
        }
    }
}
