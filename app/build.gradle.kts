import java.util.Properties

plugins {
    alias(libs.plugins.greencost.android.application)
    alias(libs.plugins.greencost.android.compose)
    alias(libs.plugins.greencost.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing comes from keystore.properties (local, git-ignored) or environment variables (CI).
// Without either, release builds are unsigned and debug builds are unaffected.
val keystore = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}
fun signingValue(key: String, env: String): String? = keystore.getProperty(key) ?: System.getenv(env)

android {
    namespace = "io.github.sajeyks.greencost"

    defaultConfig {
        // Permanent once released: updates only install over the same ID and signing key.
        applicationId = "io.github.sajeyks.greencost"
        versionCode = (findProperty("greencost.versionCode") as String).toInt()
        versionName = findProperty("greencost.versionName") as String
        buildConfigField("String", "GITHUB_OWNER", "\"Sajeyks\"")
        buildConfigField("String", "GITHUB_REPO", "\"greencost\"")
        buildConfigField("String", "DOWNLOAD_PAGE", "\"https://sajeyks.github.io/greencost\"")
    }

    buildFeatures { buildConfig = true }

    // github: self-updates from GitHub Releases. play: store builds, where the store updates the app.
    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE", "false")
        }
    }

    val storeFile = signingValue("storeFile", "GREENCOST_KEYSTORE")
    signingConfigs {
        if (storeFile != null) {
            create("release") {
                this.storeFile = rootProject.file(storeFile)
                storePassword = signingValue("storePassword", "GREENCOST_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "GREENCOST_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "GREENCOST_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:notifications"))
    implementation(project(":core:sync"))
    implementation(project(":core:updater"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:insights"))
    implementation(project(":feature:wrapped"))
    implementation(project(":feature:timeline"))
    implementation(project(":feature:transactions"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:update"))
    implementation(project(":feature:unknown"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.serialization.json)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
