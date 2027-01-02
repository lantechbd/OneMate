import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Build switches (gradle.properties). A part that is off is not compiled and its libraries and files are left out of the app.
fun featureOn(name: String): Boolean = (project.findProperty(name) as String?)?.trim()?.lowercase() != "false"
val measureOn = featureOn("onemate.measure")
val drawOn = featureOn("onemate.draw")
val fontsOn = featureOn("onemate.fonts")
val banglaReadOn = featureOn("onemate.banglaread")

android {
    namespace = "com.lantechbd.onemate"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lantechbd.onemate"
        minSdk = 26
        targetSdk = 36
        versionCode = 653
        versionName = "0.1.458"
        buildConfigField("boolean", "FEATURE_MEASURE", measureOn.toString())
        buildConfigField("boolean", "FEATURE_DRAW", drawOn.toString())
        // v0.1.457: where the donations go (donate.properties in the project root; it stays out of GitHub)
        val donateFile = rootProject.file("donate.properties")
        val donate = Properties().apply { if (donateFile.exists()) donateFile.inputStream().use { load(it) } }
        for (name in listOf("bkash", "nagad", "rocket", "link", "linkAbroad")) {
            val value = (donate.getProperty(name) ?: "").trim().replace("\\", "").replace("\"", "")
            buildConfigField("String", "DONATE_" + name.uppercase(), "\"" + value + "\"")
        }
    }

    // Release signing: create keystore.properties in the project root (see PLAY-STORE-GUIDE-BN.md).
    val keystoreFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // Allows libraries built with a slightly newer Kotlin metadata version.
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }
    // Play requires native-library alignment for 16 KB pages; the libraries below are ready for it (the reader of Bangla since 4.8.0).
    packaging {
        jniLibs { useLegacyPackaging = false }
    }
    bundle {
        language { enableSplit = false }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets["main"].java.srcDir("src/main/kotlin")
    // v0.1.284: the camera and precise-location permissions belong to Measure only, so a build without Measure does not list them
    if (measureOn) sourceSets["main"].manifest.srcFile("src/measureOn/AndroidManifest.xml")
    sourceSets["main"].java.srcDir(if (measureOn) "src/measureOn/kotlin" else "src/measureOff/kotlin")
    sourceSets["main"].java.srcDir(if (drawOn) "src/drawOn/kotlin" else "src/drawOff/kotlin")
    sourceSets["main"].java.srcDir(if (fontsOn) "src/fontsOn/kotlin" else "src/fontsOff/kotlin")
    if (fontsOn) sourceSets["main"].res.srcDir("src/fontsOn/res")
    // v0.1.454: the reader of Bangla text with its library and its file of letters
    sourceSets["main"].java.srcDir(if (banglaReadOn) "src/banglaReadOn/kotlin" else "src/banglaReadOff/kotlin")
    if (banglaReadOn) sourceSets["main"].assets.srcDir("src/banglaReadOn/assets")
    sourceSets["test"].java.srcDir("src/test/kotlin")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Google sign-in and synced history (optional at build time: needs app/google-services.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    // Free / premium settings of the features, changed from the Firebase Console without an app update
    implementation(libs.firebase.config)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.coroutines.play.services)

    // Scan a photo (text recognition, supplied by Google Play services so the APK holds no native library for it)
    // and read handwriting (ink recognition, version 19 or newer is 16 KB page-size ready)
    implementation(libs.mlkit.text)
    // v0.1.454: the paper scanner and the code scanner are pages of Google Play services, so the app asks for no camera permission for them
    implementation(libs.mlkit.document.scanner)
    implementation(libs.code.scanner)
    // Codes in a picture from the gallery
    implementation(libs.mlkit.barcode)
    // v0.1.454: reads Bangla text on the phone (Tesseract with its own small file of Bangla)
    if (banglaReadOn) implementation(libs.tesseract4android)
    // v0.1.454: the place for the prayer times, the weather and the emergency message, only when the user asks for it
    implementation(libs.play.services.location)
    if (drawOn) implementation(libs.mlkit.ink)
    // Newer releases of two AndroidX libraries whose older native libraries are not 16 KB aligned
    implementation(libs.androidx.graphics.path)
    implementation(libs.androidx.datastore.core)
    // Camera measuring (Measure > Camera)
    if (measureOn) implementation(libs.arcore)
    // The rating card of Google Play, shown inside the app
    implementation(libs.play.review)
    // Reads SVG pictures (QR middle picture); pure Java, no native code
    implementation("com.caverock:androidsvg-aar:1.4")

    testImplementation(libs.junit)
}

// The Google services plugin fails the build when google-services.json is missing, so it is applied
// only when the file exists. Without it the app still builds; sign-in is then hidden ("not available").
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
