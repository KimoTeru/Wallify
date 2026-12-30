package org.kimoteru.wallify.buildlogic.plugin

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.Copy
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import org.kimoteru.wallify.buildlogic.config.ProjectConfig
import org.kimoteru.wallify.buildlogic.extension.afterChecks
import org.kimoteru.wallify.buildlogic.extension.implementation
import org.kimoteru.wallify.buildlogic.extension.library
import org.kimoteru.wallify.buildlogic.extension.libsPlugin
import org.kimoteru.wallify.buildlogic.extension.releaseDirectory
import org.kimoteru.wallify.buildlogic.graph.applyAppGraph

/** Makes a module the Android application: its identity, checks, build types and the copy of the release build. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libsPlugin("androidApplication"))
        pluginManager.apply(libsPlugin("composeCompiler"))
        applyAppGraph()

        extensions.configure<ApplicationExtension> {
            configureIdentity()
            configureLint()
            configureReleaseBuild()
            configureMeasuredBuilds()
            configureProfileSources()
        }
        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions.jvmTarget.set(ProjectConfig.jvmTarget)
        }
        registerReleaseApkCopy()
        addApplicationDependencies()
    }

    /** Who the application is, which Android it runs on and what goes into its package. */
    private fun ApplicationExtension.configureIdentity() {
        namespace = ProjectConfig.APPLICATION_ID
        compileSdk {
            version = release(ProjectConfig.COMPILE_SDK) {
                minorApiLevel = ProjectConfig.COMPILE_SDK_MINOR
            }
        }
        defaultConfig {
            applicationId = ProjectConfig.APPLICATION_ID
            minSdk = ProjectConfig.MIN_SDK
            targetSdk = ProjectConfig.TARGET_SDK
            versionCode = ProjectConfig.VERSION_CODE
            versionName = ProjectConfig.VERSION_NAME
        }
        compileOptions {
            sourceCompatibility = ProjectConfig.javaVersion
            targetCompatibility = ProjectConfig.javaVersion
        }
        buildFeatures.compose = true
        packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    /** What Android Lint checks and fails on. */
    private fun ApplicationExtension.configureLint() {
        lint {
            // The modules are checked through the application: their Android code gets into it.
            checkDependencies = true
            warningsAsErrors = true
            // Versions are raised on purpose (setup/gradle-conventions.md); a release elsewhere is not a failure.
            disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
            // `collectAsEffect` and `collectComponentEvents` are effects named after the flow calls they stand for.
            disable += "ComposableNaming"
        }
    }

    /** The release build: shrunk and optimized. */
    private fun ApplicationExtension.configureReleaseBuild() {
        buildTypes.getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    /** The builds of the `:benchmark` module: one to measure and one to write the baseline profile from. */
    private fun ApplicationExtension.configureMeasuredBuilds() {
        // The release build for the `:benchmark` module. It stands on a phone beside the app of the user.
        buildTypes.create(ProjectConfig.BENCHMARK_BUILD_TYPE) {
            initWith(buildTypes.getByName("release"))
            applicationIdSuffix = ProjectConfig.BENCHMARK_ID_SUFFIX
            isProfileable = true
            matchingFallbacks += "release"
        }
        buildTypes.create(ProjectConfig.PROFILE_BUILD_TYPE) {
            initWith(buildTypes.getByName(ProjectConfig.BENCHMARK_BUILD_TYPE))
            isMinifyEnabled = false
            isShrinkResources = false
            matchingFallbacks += "release"
        }
    }

    /** Which sources the measured builds take. */
    private fun ApplicationExtension.configureProfileSources() {
        // The accepted profile lies in `release`, not in `main`: the build a new one is written from must not know
        // it, or everything in it would be taken for code that has run.
        sourceSets.getByName(ProjectConfig.BENCHMARK_BUILD_TYPE) {
            baselineProfiles.directories += "src/release/baselineProfiles"
        }
        sourceSets.getByName(ProjectConfig.PROFILE_BUILD_TYPE) {
            manifest.srcFile("src/${ProjectConfig.BENCHMARK_BUILD_TYPE}/AndroidManifest.xml")
            kotlin.directories += "src/${ProjectConfig.BENCHMARK_BUILD_TYPE}/kotlin"
            res.directories += "src/${ProjectConfig.BENCHMARK_BUILD_TYPE}/res"
        }
    }

    /** `buildRelease` (root) collects the release builds into `build/release/` as `Wallify-<version>.<ext>`. */
    private fun Project.registerReleaseApkCopy() {
        extensions.configure<ApplicationAndroidComponentsExtension> {
            onVariants(selector().withBuildType("release")) { variant ->
                // The APK artifact carries its producing task, so the copy needs no `dependsOn` and no output path.
                val apkDir = variant.artifacts.get(SingleArtifact.APK)
                tasks.register("copyReleaseApk", Copy::class.java) {
                    afterChecks()
                    from(apkDir) { include("*.apk") }
                    into(releaseDirectory)
                    rename { "${ProjectConfig.APP_NAME}-${ProjectConfig.VERSION_NAME}.apk" }
                }
            }
        }
    }

    /** The libraries only the application itself needs. */
    private fun Project.addApplicationDependencies() {
        dependencies {
            implementation(library("androidx-activity-compose"))
            implementation(library("compose-uiToolingPreview"))
            add("debugImplementation", library("compose-uiTooling"))
        }
    }
}