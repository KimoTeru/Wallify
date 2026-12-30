package org.kimoteru.wallify.buildlogic.plugin

import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import org.kimoteru.wallify.buildlogic.config.ProjectConfig
import org.kimoteru.wallify.buildlogic.extension.androidNamespace
import org.kimoteru.wallify.buildlogic.extension.implementation
import org.kimoteru.wallify.buildlogic.extension.library

/**
 * A module that drives the application on a phone from outside and measures it (Macrobenchmark). It installs the
 * `benchmark` build of the application: the release one, open to a profiler, under a name of its own.
 */
class AndroidBenchmarkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.test")

        extensions.configure<TestExtension> {
            configureSdk(androidNamespace())
            configureTestedBuilds()
        }
        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)
        }
        addBenchmarkDependencies()
    }

    /** The name of the module and the Android it is built for. */
    private fun TestExtension.configureSdk(moduleNamespace: String) {
        namespace = moduleNamespace
        compileSdk {
            version = release(ProjectConfig.COMPILE_SDK) {
                minorApiLevel = ProjectConfig.COMPILE_SDK_MINOR
            }
        }
        defaultConfig {
            minSdk = ProjectConfig.BENCHMARK_MIN_SDK
            targetSdk = ProjectConfig.TARGET_SDK
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        compileOptions {
            sourceCompatibility = ProjectConfig.javaVersion
            targetCompatibility = ProjectConfig.javaVersion
        }
    }

    /** Which application is driven and which builds of it are installed. */
    private fun TestExtension.configureTestedBuilds() {
        listOf(ProjectConfig.BENCHMARK_BUILD_TYPE, ProjectConfig.PROFILE_BUILD_TYPE).forEach { buildType ->
            buildTypes.create(buildType) {
                isDebuggable = true
                signingConfig = signingConfigs.getByName("debug")
                matchingFallbacks += "release"
            }
        }
        targetProjectPath = ":androidApp"
        experimentalProperties["android.experimental.self-instrumenting"] = true
    }

    /** The libraries the measurements are written with. */
    private fun Project.addBenchmarkDependencies() {
        dependencies {
            implementation(library("androidx-benchmark-macro"))
            implementation(library("androidx-testExt-junit"))
            implementation(library("androidx-testRunner"))
            implementation(library("androidx-uiautomator"))
        }
    }
}