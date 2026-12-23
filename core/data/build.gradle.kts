plugins {
    alias(libs.plugins.greencost.android.library)
    alias(libs.plugins.greencost.hilt)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:insights"))
    implementation(project(":core:parser"))
    implementation(project(":core:database"))
    api(project(":core:datastore"))
    implementation(project(":core:sms"))
    implementation(project(":core:pdf"))
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.turbine)
}
