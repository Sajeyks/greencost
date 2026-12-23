pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GreenCost"

include(":app")

// Core: shared units. Pure-Kotlin ones have no Android dependency.
include(":core:model")
include(":core:parser")
include(":core:insights")
include(":core:database")
include(":core:datastore")
include(":core:sms")
include(":core:data")
include(":core:designsystem")
include(":core:ui")

// Features: depend on core only, never on each other.
include(":feature:onboarding")
include(":feature:insights")
include(":feature:timeline")
include(":feature:transactions")
include(":feature:settings")
include(":feature:update")
include(":feature:unknown")
include(":core:share")
include(":feature:wrapped")
include(":core:pdf")
include(":core:notifications")
include(":core:sync")
include(":core:updater")
