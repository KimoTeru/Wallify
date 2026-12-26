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

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libsPlugin("kotlinMultiplatform"))
        pluginManager.apply(libsPlugin("androidMultiplatformLibrary"))
        // Without it a multiplatform module gives Android Lint nothing, and `:androidApp:lintDebug` skips it silently.
        pluginManager.apply("com.android.lint")

        // The report of all modules is put together by the root project.
        if (providers.gradleProperty("coverage").isPresent) pluginManager.apply(libsPlugin("kover"))

        // Test classes run in several processes at once. The other half of the processors is for the other modules.
        tasks.withType<Test>().configureEach {
            maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
            // A test process lives for seconds: the slow optimizing compiler never pays off.
            jvmArgs("-XX:TieredStopAtLevel=1")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            jvm {
                compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)
            }
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                namespace = androidNamespace()
                compileSdk {
                    version = release(ProjectConfig.COMPILE_SDK) {
                        minorApiLevel = ProjectConfig.COMPILE_SDK_MINOR
                    }
                }
                minSdk = ProjectConfig.MIN_SDK
                compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)
            }
            sourceSets.named("commonTest").configure {
                dependencies {
                    implementation(library("kotlin-test"))
                }
            }
        }
    }
}