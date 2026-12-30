package org.kimoteru.wallify.buildlogic.extension

import org.gradle.api.artifacts.dsl.DependencyHandler

/** `implementation(…)` as a build script writes it: a compiled plugin has no such accessor. */
internal fun DependencyHandler.implementation(dependencyNotation: Any) {
    add("implementation", dependencyNotation)
}