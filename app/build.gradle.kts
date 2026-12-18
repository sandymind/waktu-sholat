import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

// Prototipe push FCM: google-services.json hanya ada untuk build debug (app/src/debug/).
// Build rilis tidak memakai Firebase, jadi file yang tidak ada cukup diberi peringatan.
googleServices {
    missingGoogleServicesStrategy = com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.WARN
}

// Kunci upload Play Store dibaca dari keystore.properties (JANGAN di-commit / dibagikan)
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "id.waktusholat.palu"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sandymind.waktusholat"
        minSdk = 26
        targetSdk = 36
        // Naikkan versionCode setiap upload ke Play Store
        versionCode = 14
        versionName = "1.4.8"
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Versi uji (sideload) bisa dipasang berdampingan dengan versi Play Store
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-test"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    bundle {
        // Semua bahasa harus ikut di AAB karena bahasa dipilih di dalam aplikasi, bukan dari setelan HP
        language { enableSplit = false }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // Prototipe push FCM: hanya versi uji (debug), versi rilis tetap tanpa library pihak ketiga
    debugImplementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    debugImplementation("com.google.firebase:firebase-messaging")

    testImplementation("junit:junit:4.13.2")
}
