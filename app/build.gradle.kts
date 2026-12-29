import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
}

// Версия — дата сборки ГГММДД по Москве (в CI её передаёт workflow, чтобы совпадала с названием релиза).
val appVersionName: String = System.getenv("APP_VERSION")?.takeIf { it.isNotBlank() }
    ?: LocalDate.now(ZoneId.of("Europe/Moscow")).format(DateTimeFormatter.ofPattern("yyMMdd"))

// Внутренний номер для Android должен только расти — берём номер сборки GitHub Actions.
val appVersionCode: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "dev.timezone.widget"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.timezone.widget"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }

    // Фиксированный ключ: APK из любой сборки ставится поверх предыдущего без удаления.
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
