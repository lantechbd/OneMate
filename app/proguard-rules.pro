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

# v0.1.454: the native code of Tesseract and Leptonica looks for fields and methods of these classes by their names
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
