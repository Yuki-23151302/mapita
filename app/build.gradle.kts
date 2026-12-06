import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

android {
    namespace = "mx.edu.ita.mapita"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "mx.edu.ita.mapita"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Contraseñas personales (cuentas.properties, fuera de git): al APK solo llega
        // «sal:hash» con el mismo esquema que PasswordHasher. Sin el archivo se usa la
        // contraseña común de prueba.
        val cuentas = Properties().apply {
            rootProject.file("cuentas.properties").takeIf { it.exists() }?.reader(Charsets.UTF_8)?.use { load(it) }
        }
        fun sha256(texto: String) = MessageDigest.getInstance("SHA-256")
            .digest(texto.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        listOf("elvia", "natalia", "maestro", "admin").forEach { cuenta ->
            val password = cuentas.getProperty("cuenta.$cuenta").orEmpty().trim()
            val credencial = if (password.isEmpty()) "" else {
                val sal = sha256("mapita:$cuenta:$password").take(32)
                "$sal:${sha256(sal + password)}"
            }
            buildConfigField("String", "CUENTA_${cuenta.uppercase()}", "\"$credencial\"")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
            // Solo para la presentación del proyecto: el APK de release se firma con la
            // llave de depuración para poder instalarlo. Antes de publicar en Play Store
            // se debe crear una llave propia (Build › Generate Signed App Bundle).
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources {
        // Genera locales_config.xml (español, inglés y francés) para el selector de
        // idioma por app de Android 13+ y de AppCompatDelegate.
        generateLocaleConfig = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    // Exporta el esquema de Room para versionar migraciones.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // AndroidX base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    // Idioma por app (AppCompatDelegate.setApplicationLocales) e inicio con huella (BiometricPrompt)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.biometric)

    // Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // MVVM + navegación
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Persistencia offline-first
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.work.runtime.ktx)

    // Firebase (plan Spark): Authentication (correo/contraseña y anónimo) y Cloud Firestore
    // (base NoSQL en la nube, documentos JSON, CRUD y escucha en tiempo real).
    // Messaging (avisos remotos) es opcional: si no se configura, la app sigue funcionando.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    // Utilidades
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)
    implementation(libs.play.services.code.scanner)
    implementation(libs.maplibre.android.sdk)
    implementation(libs.kotlinx.serialization.json)

    // Pruebas
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
