import java.util.Properties
import java.io.File

plugins {
    id("com.google.gms.google-services")
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp") version "2.3.10"
}

val firma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
fun valorFirma(nombre: String): String? = System.getenv("RECORDATORIOS_" + nombre.uppercase()) ?: firma.getProperty(nombre)
val firmaCompleta = listOf("storeFile", "storePassword", "keyAlias", "keyPassword").all { !valorFirma(it).isNullOrBlank() }

android {
    namespace = "com.example.recordatorios"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.recordatorios"
        minSdk = 24
        targetSdk = 37
        versionCode = 4
        versionName = "4.0-rc1"

        buildConfigField("String", "API_BASE_URL", "\"${providers.gradleProperty("apiBaseUrl").getOrElse("http://localhost/")}\"")
        buildConfigField("boolean", "API_SIMULADA", "false")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (firmaCompleta) create("candidata") {
            storeFile = rootProject.file(requireNotNull(valorFirma("storeFile")))
            storePassword = valorFirma("storePassword")
            keyAlias = valorFirma("keyAlias")
            keyPassword = valorFirma("keyPassword")
        }
    }
    buildTypes {
        debug {
            versionNameSuffix = "-debug"
            buildConfigField("String", "AMBIENTE", "\"Desarrollo\"")
        }
        release {
            isDebuggable = false
            buildConfigField("String", "AMBIENTE", "\"Candidata\"")
            if (firmaCompleta) signingConfig = signingConfigs.getByName("candidata")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
}

dependencies {
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

abstract class ValidarFirmaRelease : DefaultTask() {
    @get:Input abstract val configurada: Property<Boolean>
    @get:Input abstract val ruta: Property<String>
    @TaskAction fun validar() {
        check(configurada.get()) { "Configurá keystore.properties o las variables RECORDATORIOS_* para firmar release. Ver FIRMA_RELEASE.md." }
        check(File(ruta.get()).isFile)
    }
}
val validarFirmaRelease = tasks.register<ValidarFirmaRelease>("validarFirmaRelease") {
    configurada.set(firmaCompleta)
    ruta.set(valorFirma("storeFile")?.let { rootProject.file(it).absolutePath } ?: "")
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(validarFirmaRelease) }

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:34.4.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
}
