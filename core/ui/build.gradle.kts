plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.android.compose)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:designsystem"))
}
