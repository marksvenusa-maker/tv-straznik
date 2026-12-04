plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Numer kolejnego budowania na GitHubie. Rośnie z każdym buildem,
// więc każda nowa wersja da się zainstalować jako aktualizacja.
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

// Stały klucz podpisu: plik jest w repozytorium, hasło tylko w sekrecie
// repozytorium KEYSTORE_PASSWORD. Bez hasła powstaje APK z jednorazowym
// kluczem debug, którego nie da się zainstalować jako aktualizacji.
val keystoreFile = rootProject.file("signing/tv-straznik.p12")
val keystorePassword = System.getenv("KEYSTORE_PASSWORD").orEmpty()

android {
    namespace = "pl.tvstraznik"
    compileSdk = 35

    defaultConfig {
        applicationId = "pl.tvstraznik"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.0.$buildNumber"
    }

    signingConfigs {
        create("stable") {
            storeFile = keystoreFile
            storeType = "pkcs12"
            storePassword = keystorePassword
            keyAlias = "tv-straznik"
            keyPassword = keystorePassword
        }
    }

    buildTypes {
        getByName("debug") {
            if (keystoreFile.exists() && keystorePassword.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
