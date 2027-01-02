package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.lantechbd.onemate.engine.Features

/**
 * Reads the free / premium setting of the features from Firebase Remote Config and keeps a copy on the phone, so the
 * last known setting is used when there is no network. With nothing known, everything is free.
 */
object FeatureGate {
    private const val PREFS = "feature_gate"
    private const val KEY_ENFORCE = "enforce_premium"
    private const val KEY_CATEGORIES = "premium_categories"

    /** Loads the saved copy at once, then asks Remote Config for a fresh one in the background. */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        Features.config = Features.parse(prefs.getString(KEY_ENFORCE, "false"), prefs.getString(KEY_CATEGORIES, ""))
        try {
            val rc = FirebaseRemoteConfig.getInstance()
            rc.setConfigSettingsAsync(FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(3600).build())
            rc.setDefaultsAsync(mapOf<String, Any>(KEY_ENFORCE to "false", KEY_CATEGORIES to "") + RemoteSettings.defaults + CalendarOnline.defaults)
            rc.fetchAndActivate().addOnCompleteListener {
                val enforce = rc.getString(KEY_ENFORCE)
                val categories = rc.getString(KEY_CATEGORIES)
                Features.config = Features.parse(enforce, categories)
                prefs.edit().putString(KEY_ENFORCE, enforce).putString(KEY_CATEGORIES, categories).apply()
                // v0.1.427: settings the owner sends to every phone (see RemoteSettings)
                RemoteSettings.applyIfNew(context, rc)
                // v0.1.451: a newer holiday list and the Hijri correction of the calendar page
                CalendarOnline.keep(context, rc)
            }
        } catch (e: Exception) {
            // Remote Config is not available (no Google services file, for example): keep the saved copy
        }
        // Premium members carry a "premium" claim on their account (set by the admin, later by the purchase); read it at every sign-in
        try {
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                val user = auth.currentUser
                if (user == null) {
                    Features.premiumUser = false
                } else {
                    user.getIdToken(true).addOnSuccessListener { r -> Features.premiumUser = r.claims["premium"] == true }
                }
            }
        } catch (e: Exception) {
            Features.premiumUser = false
        }
    }
}
