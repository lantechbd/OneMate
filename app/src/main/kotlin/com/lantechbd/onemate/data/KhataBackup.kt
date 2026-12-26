package com.lantechbd.onemate.data

import org.json.JSONArray
import org.json.JSONObject

/** The whole khata as one JSON text, for saving a copy to a file and for bringing it back. */
object KhataBackup {
    private const val KIND = "onemate-khata-backup"
    private const val VERSION = 1

    fun toJson(customers: List<KhataCustomer>, entries: List<KhataEntry>, at: Long): String {
        val c = JSONArray()
        customers.forEach { c.put(JSONObject().put("id", it.id).put("n", it.name).put("p", it.phone).put("t", it.createdAt).put("ph", it.photo).put("gs", it.geo).put("eg", it.editGeo).put("et", it.editedAt).put("kd", it.kind).put("lm", it.limit).put("tg", it.tag)) }
        val e = JSONArray()
        entries.forEach {
            e.put(
                JSONObject().put("id", it.id).put("c", it.customerId).put("g", it.gave).put("a", it.amount)
                    .put("i", it.item).put("q", it.qty).put("r", it.rate).put("o", it.note)
                    .put("d", it.date).put("t", it.createdAt).put("gs", it.geo).put("eg", it.editGeo).put("et", it.editedAt)
                    .put("dt", it.detail).put("du", it.dueDate).put("hs", it.history).put("rc", it.receipt).put("pt", it.parts),
            )
        }
        return JSONObject().put("kind", KIND).put("version", VERSION).put("savedAt", at).put("customers", c).put("entries", e).toString()
    }

    /** The customers and entries of a backup text, or null when the text is not a khata backup. */
    fun parse(text: String): Pair<List<KhataCustomer>, List<KhataEntry>>? = try {
        val root = JSONObject(text)
        if (root.optString("kind") != KIND) null else {
            val ca = root.getJSONArray("customers")
            val ea = root.getJSONArray("entries")
            val cs = (0 until ca.length()).map { i ->
                val o = ca.getJSONObject(i)
                KhataCustomer(o.getString("id"), o.getString("n"), o.optString("p", ""), o.optLong("t", 0L), o.optString("ph", ""), o.optString("gs", ""), o.optString("eg", ""), o.optLong("et", 0L), kind = o.optInt("kd", 0), limit = o.optString("lm", ""), tag = o.optString("tg", ""))
            }
            val es = (0 until ea.length()).map { i ->
                val o = ea.getJSONObject(i)
                KhataEntry(
                    id = o.getString("id"), customerId = o.getString("c"), gave = o.getBoolean("g"), amount = o.getString("a"),
                    item = o.optString("i", ""), qty = o.optString("q", ""), rate = o.optString("r", ""), note = o.optString("o", ""),
                    date = o.getLong("d"), createdAt = o.optLong("t", 0L), geo = o.optString("gs", ""), editGeo = o.optString("eg", ""),
                    editedAt = o.optLong("et", 0L), detail = o.optString("dt", ""), dueDate = o.optLong("du", 0L),
                    history = o.optString("hs", ""), receipt = o.optString("rc", ""), parts = o.optInt("pt", 0),
                )
            }
            cs to es
        }
    } catch (ex: Exception) {
        null
    }
}
