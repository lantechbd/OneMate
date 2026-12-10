package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** The user's own details. Kept on the phone; copied to the cloud account only after sign-in. */
data class Profile(val name: String = "", val phone: String = "", val email: String = "", val photo: String = "")

/**
 * Profile of the owner (name, phone, email). It works without any account: it is saved on the device.
 * When the user signs in, local and cloud copies are merged (what is filled on the phone wins, empty fields are
 * filled from the cloud, then from the Google account) and the merged profile is saved to both places.
 * A Google sign-in already proves the e-mail address, and one e-mail is always one account, so the same
 * person never becomes two accounts.
 */
class ProfileRepository(context: Context, private val auth: AuthManager, scope: CoroutineScope) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(load())
    val profile: StateFlow<Profile> = _profile.asStateFlow()
    private var uid: String? = null

    init {
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { id ->
                uid = id
                val user = auth.user.value
                if (id != null && auth.isConfigured && user != null) mergeWithCloud(id, user)
            }
        }
    }

    private fun load() = Profile(prefs.getString("name", "").orEmpty(), prefs.getString("phone", "").orEmpty(), prefs.getString("email", "").orEmpty(), prefs.getString("photo", "").orEmpty())

    private fun saveLocal(p: Profile) {
        prefs.edit().putString("name", p.name).putString("phone", p.phone).putString("email", p.email).putString("photo", p.photo).apply()
        _profile.value = p
    }

    private fun doc(id: String) = FirebaseFirestore.getInstance().collection("users").document(id).collection("meta").document("profile")

    private fun Profile.toMap(): Map<String, Any> = buildMap {
        put("name", name); put("phone", phone); put("email", email); put("updatedAt", System.currentTimeMillis())
        if (photo.isNotEmpty()) put("photo", photo)
    }

    /** Saves on the phone and, when signed in, to the cloud account as well. */
    fun update(p: Profile) {
        val clean = Profile(p.name.trim().take(100), p.phone.trim().take(40), p.email.trim().take(120), p.photo.take(85000))
        saveLocal(clean)
        val id = uid
        if (id != null && auth.isConfigured) doc(id).set(clean.toMap())
    }

    private suspend fun mergeWithCloud(id: String, user: AuthUser) {
        try {
            val snap = doc(id).get().await()
            val local = _profile.value
            val merged = Profile(
                name = local.name.ifBlank { snap.getString("name").orEmpty() }.ifBlank { user.name },
                phone = local.phone.ifBlank { snap.getString("phone").orEmpty() },
                email = local.email.ifBlank { snap.getString("email").orEmpty() }.ifBlank { user.email },
                photo = local.photo.ifBlank { snap.getString("photo").orEmpty() },
            )
            saveLocal(merged)
            doc(id).set(merged.toMap()).await()
        } catch (ex: Exception) {
            // Offline or rules not published yet: the local profile stays and is merged on the next sign-in.
        }
    }

    /** Removes the details from this phone only (the cloud copy of a signed-in account stays). */
    fun clearLocal() = saveLocal(Profile())

    /** Removes the cloud copy (account deletion). */
    suspend fun deleteCloud(id: String) {
        doc(id).delete().await()
    }
}
