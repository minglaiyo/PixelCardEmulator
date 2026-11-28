import java.io.File
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val signingProperties = Properties()
val signingPropertiesFile = rootProject.file("keystore.properties")
if (signingPropertiesFile.isFile) {
    FileInputStream(signingPropertiesFile).use(signingProperties::load)
}

fun signingValue(environmentName: String, propertyName: String): String? =
    System.getenv(environmentName)?.takeIf(String::isNotBlank)
        ?: signingProperties.getProperty(propertyName)?.takeIf(String::isNotBlank)

val releaseStoreFilePath = signingValue("ANDROID_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")
val releaseSigningConfigured = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { it != null }
val releaseTaskRequested = gradle.startParameter.taskNames.any {
    it.substringAfterLast(":").contains("release", ignoreCase = true)
}
// F-Droid builds the release APK unsigned and signs it with its own key, so its recipe passes
// -PallowUnsignedRelease=true.
val allowUnsignedRelease = providers.gradleProperty("allowUnsignedRelease").map(String::toBoolean).getOrElse(false)
if (releaseTaskRequested && !releaseSigningConfigured && !allowUnsignedRelease) {
    error("Release signing is not configured. Create keystore.properties, set the ANDROID_KEYSTORE_* environment variables, or pass -PallowUnsignedRelease=true for an unsigned build.")
}

// Only the APK attached to GitHub releases asks GitHub for newer versions; the release workflow passes
// -PgithubUpdateCheck=true. F-Droid signs its own builds, so the GitHub APK could not be installed over them,
// and debug and local builds have no use for the banner either.
val githubUpdateCheck = providers.gradleProperty("githubUpdateCheck").map(String::toBoolean).getOrElse(false)

android {
    namespace = "io.github.realtvop.pixelcardemulator"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.realtvop.pixelcardemulator"
        // Android 13 through 17; dynamic color needs Android 12, so the theme needs no fallback palette.
        minSdk = 33
        targetSdk = 37
        versionCode = 6
        versionName = "0.2.1"

        // arm64-v8a only: every bundled native library (Conscrypt) is filtered down to the one
        // 64-bit ARM ABI, so nothing else can run the app.
        ndk {
            abiFilters += setOf("arm64-v8a")
        }

        buildConfigField("boolean", "GITHUB_UPDATE_CHECK", githubUpdateCheck.toString())
    }

    if (releaseSigningConfigured) {
        signingConfigs {
            create("release") {
                val storeFilePath = requireNotNull(releaseStoreFilePath)
                storeFile = if (File(storeFilePath).isAbsolute) {
                    file(storeFilePath)
                } else {
                    rootProject.file(storeFilePath)
                }
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        release {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
            // Strip unused Compose/Material/ADB code; the NFC reflection only targets
            // framework classes, so shrinking cannot break it.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        aidl = true
        buildConfig = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
        )
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.conscrypt.android)
    implementation(libs.libadb.android)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
