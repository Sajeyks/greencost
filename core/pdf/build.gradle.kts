plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.hilt)
}

dependencies {
    implementation(libs.pdfbox.android)
    implementation(libs.kotlinx.coroutines.android)
}
