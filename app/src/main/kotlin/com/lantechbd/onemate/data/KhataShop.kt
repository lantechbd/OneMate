package com.lantechbd.onemate.data

import android.content.Context

/** The shop's own name, phone and address, printed at the top of khata statements. Kept on this device only. */
object KhataShop {
    data class Info(val name: String, val phone: String, val address: String) {
        val isBlank: Boolean get() = name.isBlank() && phone.isBlank() && address.isBlank()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("khata_shop", Context.MODE_PRIVATE)

    fun load(context: Context): Info {
        val p = prefs(context)
        return Info(p.getString("name", "").orEmpty(), p.getString("phone", "").orEmpty(), p.getString("address", "").orEmpty())
    }

    fun save(context: Context, info: Info) {
        prefs(context).edit().putString("name", info.name.trim().take(80)).putString("phone", info.phone.trim().take(40))
            .putString("address", info.address.trim().take(160)).apply()
    }
}
