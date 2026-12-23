import io.github.sajeyks.greencost.buildlogic.lib
import io.github.sajeyks.greencost.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature = one screen area. It may depend on core modules only, never on another feature;
 * the app module is the only place features meet (navigation).
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("greencost.android.library")
        pluginManager.apply("greencost.android.compose")
        pluginManager.apply("greencost.hilt")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        dependencies {
            add("implementation", project(":core:model"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))
            add("implementation", project(":core:data"))
            add("implementation", libs.lib("androidx-hilt-navigation-compose"))
            add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-navigation-compose"))
            add("implementation", libs.lib("kotlinx-serialization-json"))
            add("testImplementation", libs.lib("turbine"))
        }
        // Guard: features never depend on each other.
        afterEvaluate {
            configurations.forEach { cfg ->
                cfg.dependencies.withType(org.gradle.api.artifacts.ProjectDependency::class.java).forEach { dep ->
                    check(dep.path == path || !dep.path.startsWith(":feature:")) {
                        "$path depends on ${dep.path}. Features must not depend on other features; share it through a core module."
                    }
                }
            }
        }
    }
}
