import com.android.build.api.dsl.LibraryExtension
import io.github.sajeyks.greencost.buildlogic.GreenCostBuild
import io.github.sajeyks.greencost.buildlogic.configureKotlinJvmTarget
import io.github.sajeyks.greencost.buildlogic.lib
import io.github.sajeyks.greencost.buildlogic.libs
import io.github.sajeyks.greencost.buildlogic.moduleNamespace
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> {
            namespace = moduleNamespace
            compileSdk {
                version = release(GreenCostBuild.COMPILE_SDK) { minorApiLevel = GreenCostBuild.COMPILE_SDK_MINOR }
            }
            defaultConfig {
                minSdk = GreenCostBuild.MIN_SDK
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                consumerProguardFiles("consumer-rules.pro")
            }
            compileOptions {
                sourceCompatibility = GreenCostBuild.JAVA_VERSION
                targetCompatibility = GreenCostBuild.JAVA_VERSION
            }
            testOptions.unitTests.isReturnDefaultValues = true
        }
        configureKotlinJvmTarget()
        dependencies {
            add("testImplementation", libs.lib("junit"))
            add("testImplementation", libs.lib("kotlinx-coroutines-test"))
        }
    }
}
