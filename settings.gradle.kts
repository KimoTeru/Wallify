rootProject.name = "Wallify"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":desktopApp")
include(":benchmark")

include(":core:common")
include(":core:platform")
include(":core:presentation")
include(":core:model")
include(":core:domain")
include(":core:data")
include(":core:network")
include(":core:design-system")
include(":core:resources")
include(":core:database")
include(":core:datastore")
include(":core:storage")
include(":core:testing")

include(":feature:root")
include(":feature:main")
include(":feature:splash")
include(":feature:auth")
include(":feature:feed")
include(":feature:topics")
include(":feature:collections")
include(":feature:random")
include(":feature:photo")
include(":feature:downloads")
include(":feature:profile")
include(":feature:settings")