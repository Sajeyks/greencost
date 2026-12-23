plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.hilt)
}

dependencies {
    api(project(":core:model"))
    implementation(libs.androidx.core.ktx)
}
