import io.github.sajeyks.greencost.buildlogic.GreenCostBuild
import io.github.sajeyks.greencost.buildlogic.configureKotlinJvmTarget
import io.github.sajeyks.greencost.buildlogic.lib
import io.github.sajeyks.greencost.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Pure Kotlin module: no Android, fast unit tests. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = GreenCostBuild.JAVA_VERSION
            targetCompatibility = GreenCostBuild.JAVA_VERSION
        }
        configureKotlinJvmTarget()
        dependencies {
            add("testImplementation", libs.lib("junit"))
        }
    }
}
