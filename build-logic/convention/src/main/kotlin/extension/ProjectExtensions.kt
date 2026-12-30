package org.kimoteru.wallify.buildlogic.extension

import java.io.StringReader
import java.util.Properties
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.Directory
import org.gradle.kotlin.dsl.getByType
import org.kimoteru.wallify.buildlogic.config.ProjectConfig

/** The version catalog of the project, for the plugins that have no generated accessors. */
internal val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** The id of the plugin that the catalog calls [name]. */
internal fun Project.libsPlugin(name: String): String =
    catalog.findPlugin(name).get().get().pluginId

/** The library that the catalog calls [alias]. */
internal fun Project.library(alias: String): MinimalExternalModuleDependency =
    catalog.findLibrary(alias).get().get()

/** Android namespace from the project path: `:core:design-system` -> `org.kimoteru.wallify.core.designsystem`. */
internal fun Project.androidNamespace(): String =
    path.split(':')
        .filter { it.isNotEmpty() }
        .joinToString(separator = ".", prefix = "${ProjectConfig.APPLICATION_ID}.") { it.replace("-", "") }

/** The folder of the repository. Through `isolated`: a module may not touch the root project itself. */
private val Project.rootDirectory: Directory
    get() = isolated.rootProject.projectDirectory

/** Where `buildRelease` puts the finished builds of both applications. */
internal val Project.releaseDirectory: Directory
    get() = rootDirectory.dir("build/release")

/** A finished build is handed over only when every check has passed; `-PskipTests` hands it over at once. */
internal fun Task.afterChecks() {
    if (!project.providers.gradleProperty("skipTests").isPresent) dependsOn(":checkAll")
}

/**
 * Reads a local value [name] from `local.properties` or, if it is not there, from the environment variable of the same
 * name. Returns [default] when neither is set, so builds still work without credentials.
 * Both sources are read through Gradle providers, so configuration cache sees them as build inputs.
 */
internal fun Project.localSecret(name: String, default: String = ""): String {
    val localProperties = providers
        .fileContents(rootDirectory.file("local.properties"))
        .asText
        .orNull

    val fromFile = localProperties
        ?.let { text -> Properties().apply { load(StringReader(text)) } }
        ?.getProperty(name)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    val fromEnvironment = providers.environmentVariable(name).orNull
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

    return fromFile ?: fromEnvironment ?: default
}