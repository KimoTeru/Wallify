package org.kimoteru.wallify.buildlogic.plugin

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.kimoteru.wallify.buildlogic.config.ProjectConfig
import org.kimoteru.wallify.buildlogic.extension.androidNamespace
import org.kimoteru.wallify.buildlogic.extension.library
import org.kimoteru.wallify.buildlogic.extension.libsPlugin

/** The task that runs the Android tests of a module on the computer. */
private const val ANDROID_TEST_TASK = "testAndroidHostTest"

/** Makes a module a multiplatform library for Android and the desktop, with its tests and checks. */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libsPlugin("kotlinMultiplatform"))
        pluginManager.apply(libsPlugin("androidMultiplatformLibrary"))
        // Without it a multiplatform module gives Android Lint nothing, and `lintRelease` skips it silently.
        pluginManager.apply("com.android.lint")

        // The report of all modules is put together by the root project.
        if (providers.gradleProperty("coverage").isPresent) pluginManager.apply(libsPlugin("kover"))

        speedUpTests()
        extensions.configure<KotlinMultiplatformExtension> {
            jvm {
                compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)
            }
            configureAndroidTarget(this)
            addTestLibraries(this)
        }
    }

    /** Test classes run in several processes at once. The other half of the processors is for the other modules. */
    private fun Project.speedUpTests() {
        tasks.withType<Test>().configureEach {
            maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
            // A test process lives for seconds: the slow optimizing compiler never pays off.
            jvmArgs("-XX:TieredStopAtLevel=1")
        }
    }

    /** The Android side of the library: namespace, versions and, if there are any, its own tests. */
    private fun Project.configureAndroidTarget(kotlin: KotlinMultiplatformExtension) {
        val targets = (kotlin as ExtensionAware).extensions
        targets.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = androidNamespace()
            compileSdk {
                version = release(ProjectConfig.COMPILE_SDK) {
                    minorApiLevel = ProjectConfig.COMPILE_SDK_MINOR
                }
            }
            minSdk = ProjectConfig.MIN_SDK
            compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)

            if (hasAndroidTests()) {
                // A tree of its own: the common tests have run on the JVM already, a second time gives nothing.
                // Compose looks for the resources of its libraries as soon as it shows anything.
                withHostTestBuilder { sourceSetTreeName = "androidOnly" }
                    .configure { isIncludeAndroidResources = true }
            }
        }
    }

    /** What the common tests and, if there are any, the Android ones are written with. */
    private fun Project.addTestLibraries(kotlin: KotlinMultiplatformExtension) {
        kotlin.sourceSets.named("commonTest").configure {
            dependencies {
                implementation(library("kotlin-test"))
            }
        }
        if (hasAndroidTests()) addAndroidTestLibraries(kotlin)
    }

    /** The libraries of the Android tests and how their task runs. */
    private fun Project.addAndroidTestLibraries(kotlin: KotlinMultiplatformExtension) {
        kotlin.sourceSets.named("androidHostTest").configure {
            dependencies {
                implementation(library("kotlin-testJunit"))
                implementation(library("robolectric"))
            }
        }
        tasks.named("allTests").configure { dependsOn(ANDROID_TEST_TASK) }
        // Every process loads the whole Android anew: one of them is quicker than four, and takes less memory.
        tasks.withType<Test>().configureEach { if (name == ANDROID_TEST_TASK) maxParallelForks = 1 }
    }
}

/** Android code is tested on the computer by Robolectric, in the modules that have such tests. */
private fun Project.hasAndroidTests(): Boolean = file("src/androidHostTest").isDirectory