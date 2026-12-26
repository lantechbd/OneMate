package com.lantechbd.onemate.data

import android.content.Context

/** The shop's own name, phone and address, printed at the top of khata statements. Kept on this device only. */
object KhataShop {
    /** v0.1.430: [bkash], [nagad] and [rocket] are the shop's own wallet numbers, added to payment reminders when filled. */
    data class Info(
        val name: String, val phone: String, val address: String,
        val bkash: String = "", val nagad: String = "", val rocket: String = "",
    ) {
        val isBlank: Boolean get() = name.isBlank() && phone.isBlank() && address.isBlank()

        /** "bKash: …" lines for the filled wallet numbers, one per line, or empty. */
        val payLines: String get() = listOf("bKash" to bkash, "Nagad" to nagad, "Rocket" to rocket)
            .filter { it.second.isNotBlank() }.joinToString("\n") { "${it.first}: ${it.second.trim()}" }
    }

    private fun prefs(context: Context) = context.getSharedPreferences("khata_shop", Context.MODE_PRIVATE)

    fun load(context: Context): Info {
        val p = prefs(context)
        return Info(
            p.getString("name", "").orEmpty(), p.getString("phone", "").orEmpty(), p.getString("address", "").orEmpty(),
            p.getString("bkash", "").orEmpty(), p.getString("nagad", "").orEmpty(), p.getString("rocket", "").orEmpty(),
        )
    }

    fun save(context: Context, info: Info) {
        prefs(context).edit().putString("name", info.name.trim().take(80)).putString("phone", info.phone.trim().take(40))
            .putString("address", info.address.trim().take(160))
            .putString("bkash", info.bkash.trim().take(20)).putString("nagad", info.nagad.trim().take(20)).putString("rocket", info.rocket.trim().take(20)).apply()
    }
}
