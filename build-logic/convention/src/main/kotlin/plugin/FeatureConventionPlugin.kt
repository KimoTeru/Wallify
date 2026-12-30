package org.kimoteru.wallify.buildlogic.plugin

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.kimoteru.wallify.buildlogic.config.PluginIds
import org.kimoteru.wallify.buildlogic.extension.library
import org.kimoteru.wallify.buildlogic.extension.libsPlugin

/** The modules of the project every feature sees. */
private val featureProjects = listOf(
    ":core:common",
    ":core:model",
    ":core:domain",
    ":core:design-system",
    ":core:resources",
    ":core:presentation"
)

/** The libraries every screen is built with. */
private val featureLibraries = listOf(
    "decompose",
    "decompose-compose",
    "essenty-lifecycle",
    "essenty-lifecycle-coroutines",
    "koin-core",
    "koin-annotations",
    "kotlinx-serialization"
)

/** Makes a module a feature: a multiplatform library with Compose, Koin and the dependencies of a screen. */
class FeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(PluginIds.KMP_LIBRARY)
        pluginManager.apply(PluginIds.COMPOSE)
        pluginManager.apply(libsPlugin("kotlinSerialization"))
        pluginManager.apply(libsPlugin("koinCompiler"))

        val composeDesktop = extensions.getByType<ComposeExtension>().dependencies.desktop

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.named("commonMain").configure {
                dependencies {
                    featureProjects.forEach { implementation(project(it)) }
                    featureLibraries.forEach { implementation(library(it)) }
                }
            }
            sourceSets.named("commonTest").configure {
                dependencies {
                    implementation(project(":core:testing"))
                    implementation(library("kotlinx-coroutines-test"))
                }
            }
            // The text of an error comes from the resources, and Compose reads them only with its native library.
            sourceSets.named("jvmTest").configure {
                dependencies {
                    implementation(composeDesktop.currentOs)
                }
            }
        }
    }
}