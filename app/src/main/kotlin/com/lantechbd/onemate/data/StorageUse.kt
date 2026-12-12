package com.lantechbd.onemate.data

import java.util.Locale

/** How much room the account's records take in the cloud, as counted by the app (an estimate, not the server's own number). */
data class StorageUse(
    val historyBytes: Long = 0L,
    val historyLines: Int = 0,
    val khataBytes: Long = 0L,
    val customers: Int = 0,
    val khataEntries: Int = 0,
)

/**
 * v0.1.232: counts the size of the saved records the way the cloud database counts a document: the bytes of every
 * text, eight bytes for a number, one for yes/no, and a fixed amount for the names of the fields and the document itself.
 */
object StorageMath {
    fun text(s: String): Long = s.toByteArray(Charsets.UTF_8).size + 1L

    private fun line(e: HistoryEntry): Long =
        120L + text(e.id) + text(e.expression) + text(e.result) + text(e.geo) + text(e.name) + text(e.notes) + 8L + 8L + 1L

    private fun customer(c: KhataCustomer): Long =
        110L + text(c.id) + text(c.name) + text(c.phone) + text(c.photo) + text(c.geo) + text(c.editGeo) + 8L * 3

    private fun entry(e: KhataEntry): Long =
        200L + text(e.id) + text(e.customerId) + text(e.amount) + text(e.item) + text(e.qty) + text(e.rate) + text(e.note) +
            text(e.geo) + text(e.editGeo) + text(e.detail) + text(e.history) + text(e.receipt) + 8L * 5 + 1L

    /** The size of a map of texts, such as the settings. */
    fun map(values: Map<String, String>): Long {
        var sum = 60L
        for ((k, v) in values) sum += text(k) + text(v)
        return sum
    }

    /** Records that were kept from a deleted account stay on the phone only, so they are not counted. */
    fun use(history: List<HistoryEntry>, customers: List<KhataCustomer>, entries: List<KhataEntry>): StorageUse {
        val h = history.filter { !it.archived }
        val c = customers.filter { !it.archived }
        val e = entries.filter { !it.archived }
        var hb = 0L
        for (x in h) hb += line(x)
        var kb = 0L
        for (x in c) kb += customer(x)
        for (x in e) kb += entry(x)
        return StorageUse(hb, h.size, kb, c.size, e.size)
    }

    /** A short size: "412 B", "8.4 KB", "148 KB", "1.24 MB". */
    fun words(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 10L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L -> String.format(Locale.US, "%d KB", Math.round(bytes / 1024.0))
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / 1048576.0)
        else -> String.format(Locale.US, "%.2f GB", bytes / 1073741824.0)
    }

    /** The same size in bytes, kilobytes and megabytes, in one line. */
    fun allUnits(bytes: Long): String =
        String.format(Locale.US, "%,d bytes · %.1f KB · %.2f MB", bytes, bytes / 1024.0, bytes / 1048576.0)
}
