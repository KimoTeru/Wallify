plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.koinCompiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.kotlinxBenchmark) apply false
    alias(libs.plugins.roborazzi) apply false
}

// Static analysis of the whole repository as one task: it reads the sources without compiling them, so it takes
// seconds and does not care about targets and source sets.
detekt {
    buildUponDefaultConfig = true
    parallel = true
    basePath = layout.projectDirectory
    config.setFrom("config/detekt/detekt.yml")
    // Findings from before detekt was connected; new ones fail the task.
    baseline = file("config/detekt/baseline.xml")
    source.setFrom(
        fileTree(layout.projectDirectory) {
            include("androidApp/src/**/*.kt", "desktopApp/src/**/*.kt", "build-logic/convention/src/**/*.kt")
            include("core/*/src/**/*.kt", "feature/*/src/**/*.kt")
        }
    )
}

dependencies {
    detektPlugins(libs.detekt.composeRules)
    detektPlugins(libs.detekt.ktlint)
}

// Only the paths: with isolated projects the root may not look into the modules (docs/setup/gradle-conventions.md).
val libraryModules = subprojects.map { it.path }.filter { it.startsWith(":core:") || it.startsWith(":feature:") }

// Coverage of all modules in one report: ./gradlew koverHtmlReport -Pcoverage. Only on demand, it slows the tests down.
if (providers.gradleProperty("coverage").isPresent) {
    apply(plugin = libs.plugins.kover.get().pluginId)

    dependencies {
        libraryModules.forEach { "kover"(project(it)) }
    }

    configure<kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension> {
        reports {
            filters {
                excludes {
                    // Written by the compiler and the plugins, not by us.
                    classes("*.generated.resources.*", "*.ApiBuildConfig", "*_Impl", "*_Impl$*", "*ComposableSingletons$*")
                    // Not in the app: the sample data of the tests and the measurements.
                    classes("org.kimoteru.wallify.core.testing.*", "org.kimoteru.wallify.feature.root.benchmark.*")
                    annotatedBy("androidx.compose.ui.tooling.preview.Preview")
                }
            }
        }
    }
}

tasks.register("allTests") {
    group = "verification"
    description = "Runs Kotlin tests in every module that defines them."
    // The Android app has no tests of its own, and its `check` would only build the debug variant for Lint.
    dependsOn(libraryModules.map { "$it:allTests" }, ":desktopApp:check")
}

tasks.register("checkAll") {
    group = "wallify"
    description = "Style, Android Lint, every test and the pictures of the screens."
    // Lint reads the build that is given to the user: the debug one is only for the work in Android Studio.
    dependsOn("detekt", ":androidApp:lintRelease", "allTests")
    // The accepted pictures are not in git, so a fresh copy of the project has nothing to compare with.
    if (file("feature/root/src/jvmTest/screenshots").exists()) {
        dependsOn(":feature:root:verifyRoborazziJvm")
    } else {
        doFirst { logger.warn("No accepted pictures of the screens, not compared: docs/code/testing.md.") }
    }
}

// The files get into build/release only after `checkAll` has passed (the `copy…` tasks wait for it). `-PskipTests` builds
// without the checks.
tasks.register("buildRelease") {
    group = "wallify"
    description = "Checks everything and builds the release APK and the desktop installer for the current OS into " +
        "build/release."
    dependsOn(":androidApp:copyReleaseApk", ":desktopApp:copyReleaseInstaller")
}