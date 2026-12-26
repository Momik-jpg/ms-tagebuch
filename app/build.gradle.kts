plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.ruhepol"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.ruhepol"
        minSdk = 26
        targetSdk = 36
        // In GitHub Actions steigt die Nummer mit jedem Build, damit sich die Testversion
        // einfach über die installierte App aktualisieren lässt.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 3
        versionName = "1.10.0"
    }

    // Release-Signatur wird nur gesetzt, wenn die Schlüssel als Umgebungsvariablen
    // (z. B. GitHub-Secrets) vorhanden sind. Schlüssel gehören NIE ins Repo.
    val keystorePath = System.getenv("RUHEPOL_KEYSTORE")
    // Fester Testschlüssel (nur für die Testversion app.ruhepol.debug), damit neue
    // Testversionen als Update installiert werden statt neu. Kommt aus einem GitHub-Secret.
    val testKeystore = System.getenv("RUHEPOL_TEST_KEYSTORE")?.takeIf { file(it).exists() }
    signingConfigs {
        if (testKeystore != null) {
            create("test") {
                storeFile = file(testKeystore)
                storePassword = System.getenv("RUHEPOL_TEST_KEYSTORE_PASSWORD")
                keyAlias = "ruhepoltest"
                keyPassword = System.getenv("RUHEPOL_TEST_KEYSTORE_PASSWORD")
            }
        }
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RUHEPOL_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RUHEPOL_KEY_ALIAS")
                keyPassword = System.getenv("RUHEPOL_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
            if (testKeystore != null) signingConfig = signingConfigs.getByName("test")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    androidResources { generateLocaleConfig = true }
}

kotlin { jvmToolchain(17) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-process:2.9.2")
    implementation("androidx.navigation:navigation-compose:2.9.3")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.biometric:biometric:1.1.0")

    // Verschlüsselte Datenbank (AES-256), Open Source, keine Netzwerkfunktionen
    implementation("net.zetetic:sqlcipher-android:4.12.0")
    implementation("androidx.sqlite:sqlite-ktx:2.4.0")

    // QR-Code für die Kopplung zweier Geräte (offline, keine Netzwerkfunktionen)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0") { isTransitive = false }

    testImplementation("junit:junit:4.13.2")
}
