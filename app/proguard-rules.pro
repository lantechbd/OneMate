# Keep line numbers for readable Play Console crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Credential Manager / Google ID (reflection used by the Play services provider)
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firestore maps are used (no model classes), so no extra keep rules are needed for Firebase.
-dontwarn org.slf4j.**
-keep class com.google.ar.core.** { *; }
