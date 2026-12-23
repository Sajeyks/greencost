import com.android.build.api.dsl.ApplicationExtension
import io.github.sajeyks.greencost.buildlogic.GreenCostBuild
import io.github.sajeyks.greencost.buildlogic.configureKotlinJvmTarget
import io.github.sajeyks.greencost.buildlogic.lib
import io.github.sajeyks.greencost.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> {
            compileSdk {
                version = release(GreenCostBuild.COMPILE_SDK) { minorApiLevel = GreenCostBuild.COMPILE_SDK_MINOR }
            }
            defaultConfig {
                minSdk = GreenCostBuild.MIN_SDK
                targetSdk = GreenCostBuild.TARGET_SDK
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = GreenCostBuild.JAVA_VERSION
                targetCompatibility = GreenCostBuild.JAVA_VERSION
            }
        }
        configureKotlinJvmTarget()
        dependencies {
            add("testImplementation", libs.lib("junit"))
        }
    }
}
