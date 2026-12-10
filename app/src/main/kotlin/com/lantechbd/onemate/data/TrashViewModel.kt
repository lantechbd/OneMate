package com.lantechbd.onemate.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.lantechbd.onemate.OneMateApp
import kotlinx.coroutines.flow.StateFlow

/** Gives the Recycle Bin screen access to the repository. */
class TrashViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as OneMateApp).trash

    val items: StateFlow<List<TrashItem>> = repo.items

    fun restore(item: TrashItem) = repo.restore(item)
    fun purge(items: List<TrashItem>) = repo.purge(items)
    fun purgeExpired() = repo.purgeExpired()
}
