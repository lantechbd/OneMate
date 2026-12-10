package com.lantechbd.onemate.data

import android.content.Context
import android.util.Base64
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * One PIN for all protected history entries. Only a salted PBKDF2 hash is stored: on this device,
 * and (when signed in) in the user's own Firestore area users/{uid}/meta/pin so that the PIN survives
 * a reinstall and works on every device.
 */
class PinRepository(
    context: Context,
    private val auth: AuthManager,
    scope: CoroutineScope,
) {
    private val prefs = context.getSharedPreferences("pin_store", Context.MODE_PRIVATE)
    private val _hasPin = MutableStateFlow(prefs.contains(KEY_HASH))
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    private var registration: ListenerRegistration? = null
    private var currentUid: String? = null
    @Volatile private var cloudChecked = false

    /** Signed in, but the server has not told us yet whether a PIN already exists in the cloud. */
    val syncing: Boolean get() = currentUid != null && auth.isConfigured && !cloudChecked

    init {
        scope.launch {
            auth.user.map { it?.uid }.distinctUntilChanged().collect { onUserChanged(it) }
        }
    }

    private fun doc(uid: String) =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection("meta").document("pin")

    private fun onUserChanged(uid: String?) {
        registration?.remove()
        registration = null
        currentUid = uid
        cloudChecked = false
        if (uid == null || !auth.isConfigured) return
        registration = doc(uid).addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            val salt = snap.getString("salt")
            val hash = snap.getString("hash")
            if (snap.exists() && salt != null && hash != null) {
                cloudChecked = true
                saveLocal(salt, hash)
            } else if (!snap.metadata.isFromCache) {
                cloudChecked = true
                // A PIN created while signed out is uploaded once after signing in.
                val localSalt = prefs.getString(KEY_SALT, null)
                val localHash = prefs.getString(KEY_HASH, null)
                if (localSalt != null && localHash != null) upload(uid, localSalt, localHash)
            }
        }
    }

    private fun upload(uid: String, salt: String, hash: String) {
        doc(uid).set(mapOf("salt" to salt, "hash" to hash, "updatedAt" to System.currentTimeMillis()))
    }

    private fun saveLocal(salt: String, hash: String) {
        prefs.edit().putString(KEY_SALT, salt).putString(KEY_HASH, hash).apply()
        _hasPin.value = true
    }

    /** Creates or replaces the PIN. */
    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = withContext(Dispatchers.Default) { derive(pin, salt) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashText = Base64.encodeToString(hash, Base64.NO_WRAP)
        saveLocal(saltText, hashText)
        val uid = currentUid
        if (uid != null && auth.isConfigured) upload(uid, saltText, hashText)
    }

    /** True when [pin] matches the saved PIN. */
    suspend fun verify(pin: String): Boolean {
        val saltText = prefs.getString(KEY_SALT, null) ?: return false
        val hashText = prefs.getString(KEY_HASH, null) ?: return false
        return withContext(Dispatchers.Default) {
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            val actual = derive(pin, Base64.decode(saltText, Base64.NO_WRAP))
            MessageDigest.isEqual(expected, actual)
        }
    }

    /** Removes the PIN from this device (after the account was deleted). */
    fun clearLocal() {
        prefs.edit().clear().apply()
        _hasPin.value = false
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private companion object {
        const val KEY_SALT = "salt"
        const val KEY_HASH = "hash"
        const val ITERATIONS = 120_000
    }
}
