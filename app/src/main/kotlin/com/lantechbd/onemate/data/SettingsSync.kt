package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.lantechbd.onemate.engine.SettingsSpec
import com.lantechbd.onemate.ui.UiSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Keeps the app settings in the user's own cloud area (users/{uid}/meta/settings) while signed in.
 * Every change is saved there. After a sign-in, when the saved settings differ from this phone's, they wait
 * in [pending] until the user chooses: restore the saved settings, or go back to the defaults.
 */
class SettingsSync(private val auth: AuthManager, scope: CoroutineScope) {
    private val _pending = MutableStateFlow<Map<String, String>?>(null)
    /** Saved settings waiting for the user's choice (null when nothing is waiting). */
    val pending: StateFlow<Map<String, String>?> = _pending.asStateFlow()
    private var uid: String? = null

    init {
        UiSettings.onChanged = { push() }
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { id ->
                uid = id
                _pending.value = null
                if (id != null && auth.isConfigured) check(id)
            }
        }
    }

    private fun doc(id: String) = FirebaseFirestore.getInstance().collection("users").document(id).collection("meta").document("settings")

    private fun read(snapshot: com.google.firebase.firestore.DocumentSnapshot): Map<String, String>? {
        val raw = snapshot.get("values") as? Map<*, *> ?: return null
        // v0.1.456: a dark look kept in the account is no difference to ask about while the dark look is switched off
        return UiSettings.lightOnly(SettingsSpec.sanitize(raw.entries.associate { it.key.toString() to it.value.toString() }))
    }

    /** Looks at the saved copy after a sign-in. */
    private suspend fun check(id: String) {
        try {
            val saved = read(doc(id).get().await())
            if (saved == null) {
                push()
                return
            }
            val here = UiSettings.toMap()
            // A setting the saved copy does not know yet (added by an update) is not a difference
            if (SettingsSpec.differences(here + saved, here).isNotEmpty()) {
                _pending.value = saved
            } else if (!saved.keys.containsAll(here.keys)) {
                push()
            }
        } catch (ex: Exception) {
            // Offline or rules not published yet: the settings stay on the phone and are compared at the next sign-in.
        }
    }

    /** Saves the current settings to the account (nothing happens when signed out or while a choice is waiting). */
    fun push() {
        val id = uid ?: return
        if (!auth.isConfigured || _pending.value != null) return
        try {
            doc(id).set(mapOf("values" to UiSettings.toMap(), "updatedAt" to System.currentTimeMillis()))
        } catch (ex: Exception) {
            // A failed save is tried again with the next change.
        }
    }

    /** Takes the saved settings (the user chose "restore"). */
    fun restorePending(context: Context) {
        val saved = _pending.value ?: return
        _pending.value = null
        UiSettings.apply(context, saved)
    }

    /** Goes back to the defaults and replaces the saved copy with them (the user chose "defaults"). */
    fun useDefaults(context: Context) {
        _pending.value = null
        UiSettings.resetAllSettings(context)
    }

    /** Reads the saved copy and applies it. Returns false when signed out, nothing is saved, or there is no connection. */
    suspend fun restoreNow(context: Context): Boolean {
        val id = uid ?: return false
        if (!auth.isConfigured) return false
        return try {
            val saved = read(doc(id).get().await()) ?: return false
            UiSettings.apply(context, saved)
            true
        } catch (ex: Exception) {
            false
        }
    }

    /** Removes the saved copy (account deletion). */
    suspend fun deleteCloud(id: String) {
        doc(id).delete().await()
    }
}
