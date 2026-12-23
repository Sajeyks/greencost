package io.github.sajeyks.greencost.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** One place for every number the modules must agree on. */
object GreenCostBuild {
    const val BASE_PACKAGE = "io.github.sajeyks.greencost"
    const val COMPILE_SDK = 37
    /** Compose 1.13 needs API 37.1 to compile against. */
    const val COMPILE_SDK_MINOR = 1
    const val TARGET_SDK = 37
    const val MIN_SDK = 26
    val JAVA_VERSION = JavaVersion.VERSION_17
    val JVM_TARGET = JvmTarget.JVM_17
}

val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

/** ":core:model" -> "io.github.sajeyks.greencost.core.model" */
val Project.moduleNamespace: String
    get() = GreenCostBuild.BASE_PACKAGE + path.replace(':', '.').replace('-', '_')

internal fun Project.configureKotlinJvmTarget() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(GreenCostBuild.JVM_TARGET)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }
}
