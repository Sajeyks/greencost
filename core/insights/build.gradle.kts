plugins {
    alias(libs.plugins.greencost.jvm.library)
}

dependencies {
    api(project(":core:model"))
}
