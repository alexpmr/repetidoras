import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Versão única do app.
val appVersionName = "0.20.0"
val appVersionCode = 24

android {
    namespace = "com.pt2vhf.repetidoras"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pt2vhf.repetidoras"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        // Item 61: dia em que esta versão foi gerada (horário de Brasília), mostrado ao lado da versão.
        val dataVersao = LocalDate.now(ZoneId.of("America/Sao_Paulo")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        buildConfigField("String", "VERSION_DATE", "\"$dataVersao\"")
    }

    // Assinatura vinda dos segredos do GitHub Actions (nunca do repositório).
    val keystorePath = System.getenv("ANDROID_KEYSTORE_FILE")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isReturnDefaultValues = true }
    // A base fica no repositório (testes, carga do site), mas não vai no APK: o app baixa do site após o login,
    // para não ser possível extrair a base inteira do instalador.
    androidResources {
        ignoreAssetsPattern = "!repetidoras.json:!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    // Aviso de versão nova aprovada na Google Play (In-App Updates).
    implementation("com.google.android.play:app-update-ktx:2.1.0")
    // A biblioteca da Play traz um Fragment antigo; o registerForActivityResult exige 1.3.0 ou mais.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
