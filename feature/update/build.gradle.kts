plugins {
    alias(libs.plugins.greencost.android.feature)
}

dependencies {
    implementation(project(":core:updater"))
}
