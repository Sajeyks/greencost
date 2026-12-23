plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.hilt)
}

dependencies {
    api(project(":core:model"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
}
