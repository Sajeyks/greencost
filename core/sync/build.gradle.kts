plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.hilt)
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:notifications"))
    implementation(project(":core:ui"))
    api(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.coroutines.android)
}
