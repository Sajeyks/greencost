plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.android.compose)
    alias(libs.plugins.greencost.hilt)
}

// Share cards and the share sheet: one renderer for every card, so each carries the app link.
dependencies {
    api(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(libs.zxing.core)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
}
