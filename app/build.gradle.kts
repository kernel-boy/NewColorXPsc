import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val signingProperties = Properties().apply {
    val file = rootProject.file("signing.properties")
    if (file.isFile) {
        file.inputStream().use(::load)
    }
}

fun signingValue(name: String): String? =
    providers.gradleProperty(name).orNull
        ?: System.getenv(name)
        ?: signingProperties.getProperty(name)

val releaseStoreFile = signingValue("RELEASE_STORE_FILE")
val releaseStorePassword = signingValue("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingValue("RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingValue("RELEASE_KEY_PASSWORD")
val releaseSigningValues = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
)
val hasReleaseSigning = releaseSigningValues.all { !it.isNullOrBlank() }
val hasPartialReleaseSigning = releaseSigningValues.any { !it.isNullOrBlank() } && !hasReleaseSigning

check(!hasPartialReleaseSigning) {
    "Incomplete release signing configuration. Set RELEASE_STORE_FILE, " +
        "RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS and RELEASE_KEY_PASSWORD."
}

android {
    namespace = "com.oneplus.newcolorxpsc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.oneplus.newcolorxpsc"
        minSdk = 33
        targetSdk = 36
        versionCode = providers.gradleProperty("buildNumber").orNull?.toInt() ?: 10
        versionName = "1.1.8"
        buildConfigField("String", "LAUNCHER_ICON", "\"base\"")
    }

    flavorDimensions += "launcherIcon"
    productFlavors {
        create("base") {
            dimension = "launcherIcon"
            buildConfigField("String", "LAUNCHER_ICON", "\"base\"")
        }
        create("space") {
            dimension = "launcherIcon"
            buildConfigField("String", "LAUNCHER_ICON", "\"space\"")
        }
        create("insight") {
            dimension = "launcherIcon"
            buildConfigField("String", "LAUNCHER_ICON", "\"insight\"")
        }
        create("green") {
            dimension = "launcherIcon"
            buildConfigField("String", "LAUNCHER_ICON", "\"green\"")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = rootProject.file(releaseStoreFile!!)
                    storePassword = releaseStorePassword
                    keyAlias = releaseKeyAlias
                    keyPassword = releaseKeyPassword
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":coloros17-ui"))
    implementation(libs.androidx.activity.compose)
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
    testImplementation(libs.junit)
}

tasks.configureEach {
    if (name.contains("AarMetadata")) {
        enabled = false
    }
}
