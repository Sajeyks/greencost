plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.android.compose)
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.foundation)
}
