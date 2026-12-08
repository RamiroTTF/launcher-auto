plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.launcherauto.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.launcherauto.app"
        minSdk = 26
        targetSdk = 35
        // Cada versión nueva: subir versionCode en 1 y cambiar versionName.
        // El tag del Release en GitHub tiene que ser "v" + versionName (ej. v0.1.0).
        versionCode = 6
        versionName = "0.5.0"
    }

    // Firma fija: GitHub la arma con los secretos FIRMA_ARCHIVO_B64 y FIRMA_CLAVE.
    // Así cada APK nuevo se instala encima del anterior sin desinstalar.
    val archivoFirma = System.getenv("FIRMA_ARCHIVO")
    signingConfigs {
        create("fija") {
            if (archivoFirma != null) {
                storeFile = file(archivoFirma)
                storeType = "pkcs12"
                storePassword = System.getenv("FIRMA_CLAVE")
                keyAlias = "launcher"
                keyPassword = System.getenv("FIRMA_CLAVE")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            if (archivoFirma != null) signingConfig = signingConfigs.getByName("fija")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.car.app:app:1.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
