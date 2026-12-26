package com.lantechbd.onemate.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.lantechbd.onemate.OneMateApp
import kotlinx.coroutines.flow.StateFlow

/** Gives the khata screens access to the repository. */
class KhataViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as OneMateApp).khata
    private val trash = (app as OneMateApp).trash

    val customers: StateFlow<List<KhataCustomer>> = repo.customers
    val entries: StateFlow<List<KhataEntry>> = repo.entries

    fun addCustomer(name: String, phone: String, photo: String, kind: Int = 0, limit: String = "", tag: String = ""): String = repo.addCustomer(name, phone, photo, kind, limit, tag)
    fun updateCustomer(c: KhataCustomer) {
        // A removed or replaced photo goes to the Recycle Bin
        val old = repo.customers.value.firstOrNull { it.id == c.id }
        if (old != null && old.photo.isNotEmpty() && old.photo != c.photo) trash.addPhoto(c.id, old.photo)
        repo.updateCustomer(c)
    }
    fun deleteCustomer(id: String) = repo.deleteCustomer(id)
    fun saveEntry(e: KhataEntry) = repo.saveEntry(e)
    fun deleteEntry(id: String) = repo.deleteEntry(id)
    fun importMissing(cs: List<KhataCustomer>, es: List<KhataEntry>) = repo.importMissing(cs, es)
}
