package org.kimoteru.wallify.buildlogic.config

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** Constants shared by all convention plugins. */
internal object ProjectConfig {
    const val APP_NAME = "Wallify"
    const val APPLICATION_ID = "org.kimoteru.wallify"
    const val VERSION_CODE = 1
    const val VERSION_NAME = "1.0.0"
    const val COMPILE_SDK = 37
    const val COMPILE_SDK_MINOR = 1
    const val MIN_SDK = 24
    const val TARGET_SDK = 37
    const val DESKTOP_MAIN_CLASS = "org.kimoteru.wallify.MainKt"

    /** The release build that the `:benchmark` module measures. */
    const val BENCHMARK_BUILD_TYPE = "benchmark"

    /** The same with the names of the classes left as they are: a baseline profile is written from it. */
    const val PROFILE_BUILD_TYPE = "profile"
    const val BENCHMARK_ID_SUFFIX = ".measured"

    /** Frames of an app are told from outside only since Android 10. */
    const val BENCHMARK_MIN_SDK = 29

    val javaVersion: JavaVersion = JavaVersion.VERSION_11
    val jvmTarget: JvmTarget = JvmTarget.JVM_11
}

/** Ids of the convention plugins registered in `convention/build.gradle.kts`. */
internal object PluginIds {
    const val KMP_LIBRARY = "wallify.kmp.library"
    const val COMPOSE = "wallify.compose"
}