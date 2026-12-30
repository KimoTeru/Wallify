package org.kimoteru.wallify.buildlogic.config

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** Constants shared by all convention plugins. */
internal object ProjectConfig {
    /** The name people see, also in the file names of the release builds. */
    const val APP_NAME = "Wallify"

    /** The identity of the application on every system and the root of the namespaces. */
    const val APPLICATION_ID = "org.kimoteru.wallify"

    /** The number Android tells builds apart by; it grows with every release. */
    const val VERSION_CODE = 1

    /** The version people see. */
    const val VERSION_NAME = "1.0.0"

    /** The Android API the code is compiled against. */
    const val COMPILE_SDK = 37

    /** The minor version of [COMPILE_SDK]. */
    const val COMPILE_SDK_MINOR = 1

    /** The oldest Android the application runs on. */
    const val MIN_SDK = 24

    /** The Android whose behavior the application is tested with. */
    const val TARGET_SDK = 37

    /** The class the desktop application starts from. */
    const val DESKTOP_MAIN_CLASS = "org.kimoteru.wallify.MainKt"

    /** The release build that the `:benchmark` module measures. */
    const val BENCHMARK_BUILD_TYPE = "benchmark"

    /** The same with the names of the classes left as they are: a baseline profile is written from it. */
    const val PROFILE_BUILD_TYPE = "profile"

    /** Sets the measured build apart, so it stands beside the app of the user. */
    const val BENCHMARK_ID_SUFFIX = ".measured"

    /** Frames of an app are told from outside only since Android 10. */
    const val BENCHMARK_MIN_SDK = 29

    /** The Java the sources are written in. */
    val javaVersion: JavaVersion = JavaVersion.VERSION_11

    /** The bytecode Kotlin is compiled to, the same Java. */
    val jvmTarget: JvmTarget = JvmTarget.JVM_11
}

/** Ids of the convention plugins registered in `convention/build.gradle.kts`. */
internal object PluginIds {
    /** The plugin of a multiplatform library. */
    const val KMP_LIBRARY = "wallify.kmp.library"

    /** The plugin of a module with Compose. */
    const val COMPOSE = "wallify.compose"
}