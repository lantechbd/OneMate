package com.lantechbd.onemate.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import java.io.IOException
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.lantechbd.onemate.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/** Outcome of a sign-in attempt. */
sealed interface SignInResult {
    data object Success : SignInResult
    data object Cancelled : SignInResult
    data object NoAccount : SignInResult
    data class Failed(val kind: FailKind) : SignInResult
}

/** Why a sign-in or deletion failed; the UI turns this into a message in the current language. */
enum class FailKind { Network, Config, WrongAccount, NotConfigured, Other }

/**
 * Optional Google sign-in (Credential Manager + Firebase Auth).
 * When Firebase is not set up ([isConfigured] is false) the app works fully without an account.
 */
class AuthManager(private val appContext: Context) {
    /**
     * Web client ID: the value typed into google_auth.xml wins; otherwise the one the Google services
     * plugin generates from google-services.json ("default_web_client_id") is used, so no manual copy is needed.
     */
    private val webClientId: String = run {
        val manual = appContext.getString(R.string.google_web_client_id).trim()
        if (manual.isNotEmpty()) manual else {
            val id = appContext.resources.getIdentifier("default_web_client_id", "string", appContext.packageName)
            if (id != 0) appContext.getString(id).trim() else ""
        }
    }

    /** True only when google-services.json is present and a Web client ID is available. */
    val isConfigured: Boolean =
        webClientId.isNotEmpty() && FirebaseApp.getApps(appContext).isNotEmpty()

    /** A fresh sign-in proof for the feedback receiver (it lets the receiver confirm the e-mail); null when signed out or offline. */
    suspend fun idToken(): String? = try {
        if (isConfigured) FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token else null
    } catch (ex: Exception) { null }

    private val _user = MutableStateFlow<AuthUser?>(null)
    val user: StateFlow<AuthUser?> = _user.asStateFlow()

    init {
        if (isConfigured) {
            val auth = FirebaseAuth.getInstance()
            _user.value = auth.currentUser?.toAuthUser()
            auth.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
        }
    }

    suspend fun signIn(activity: Activity): SignInResult {
        if (!isConfigured) return SignInResult.Failed(FailKind.NotConfigured)
        return try {
            val idToken = requestGoogleIdToken(activity)
            FirebaseAuth.getInstance()
                .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            SignInResult.Success
        } catch (ex: Exception) {
            ex.toResult()
        }
    }

    /** Maps exceptions to a result the UI can show. */
    private fun Exception.toResult(): SignInResult = when (this) {
        is GetCredentialCancellationException -> SignInResult.Cancelled
        is NoCredentialException -> SignInResult.NoAccount
        is GetCredentialProviderConfigurationException -> SignInResult.Failed(FailKind.Config)
        is FirebaseNetworkException, is IOException -> SignInResult.Failed(FailKind.Network)
        // A wrong Google account on re-authentication surfaces as ERROR_USER_MISMATCH (invalid credentials).
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> SignInResult.Failed(FailKind.WrongAccount)
        else -> SignInResult.Failed(FailKind.Other)
    }

    suspend fun signOut() {
        if (!isConfigured) return
        FirebaseAuth.getInstance().signOut()
        try {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        } catch (ex: Exception) {
            // Signing out of Firebase already succeeded; ignore credential-state cleanup problems.
        }
    }

    /**
     * Permanently deletes the account: re-authenticates with Google, runs [deleteData] for the uid
     * (history documents), then deletes the Firebase user.
     */
    suspend fun deleteAccount(activity: Activity, deleteData: suspend (String) -> Unit): SignInResult {
        val current = FirebaseAuth.getInstance().currentUser ?: return SignInResult.Failed(FailKind.Other)
        return try {
            val idToken = requestGoogleIdToken(activity)
            current.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
            deleteData(current.uid)
            current.delete().await()
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (ex: Exception) {
                // Ignored: the account itself is already deleted.
            }
            SignInResult.Success
        } catch (ex: Exception) {
            ex.toResult()
        }
    }

    /** Asks the user to confirm with Google again (used to reset the history PIN). */
    suspend fun reauthenticate(activity: Activity): SignInResult {
        val current = FirebaseAuth.getInstance().currentUser ?: return SignInResult.Failed(FailKind.Other)
        return try {
            val idToken = requestGoogleIdToken(activity)
            current.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
            SignInResult.Success
        } catch (ex: Exception) {
            ex.toResult()
        }
    }

    /** Opens the Google account chooser (the standard "Sign in with Google" flow) and returns an ID token. */
    private suspend fun requestGoogleIdToken(activity: Activity): String {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        throw IllegalStateException("Unexpected credential type.")
    }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        uid = uid,
        name = displayName.orEmpty(),
        email = email.orEmpty(),
    )
}
