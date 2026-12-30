package org.kimoteru.wallify.buildlogic.plugin

import java.util.UUID
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.RelativePath
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.JavaExec
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.jvm.toolchain.JvmVendorSpec
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.JvmApplication
import org.jetbrains.compose.desktop.application.dsl.JvmApplicationDistributions
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractCheckNativeDistributionRuntime
import org.jetbrains.compose.desktop.application.tasks.AbstractJvmToolOperationTask
import org.jetbrains.compose.desktop.application.tasks.AbstractProguardTask
import org.jetbrains.compose.desktop.application.tasks.AbstractSuggestModulesTask
import org.kimoteru.wallify.buildlogic.config.PluginIds
import org.kimoteru.wallify.buildlogic.config.ProjectConfig
import org.kimoteru.wallify.buildlogic.extension.afterChecks
import org.kimoteru.wallify.buildlogic.extension.implementation
import org.kimoteru.wallify.buildlogic.extension.library
import org.kimoteru.wallify.buildlogic.extension.libsPlugin
import org.kimoteru.wallify.buildlogic.extension.releaseDirectory
import org.kimoteru.wallify.buildlogic.graph.applyAppGraph

/** Makes a module the desktop application: its installers, the JDK that builds them and the copy of the release one. */
class DesktopApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libsPlugin("kotlinJvm"))
        pluginManager.apply(PluginIds.COMPOSE)
        applyAppGraph()

        extensions.configure<ComposeExtension>("compose") {
            (this as ExtensionAware).extensions.configure<DesktopExtension>("desktop") {
                application { configureApplication(this) }
            }
        }
        usePackagingJdk()
        markRunsAsDebug()
        keepDistributableClean()
        registerReleaseInstallerCopy()
        addDesktopDependencies()
    }

    /** How the application is started, shrunk and packaged. */
    private fun Project.configureApplication(application: JvmApplication) {
        application.mainClass = ProjectConfig.DESKTOP_MAIN_CLASS
        // The `…Release…` tasks (`packageReleaseDmg`, `runRelease`) shrink and optimize with ProGuard.
        // Names stay unobfuscated (the default): Ktor and Koin look types up by them.
        application.buildTypes.release.proguard {
            configurationFiles.from(layout.projectDirectory.file("proguard-rules.pro"))
        }
        // A packaged app writes an archive of its loaded classes when it is closed for the first time,
        // and the next launches start faster. `AotPrebuild` is faster still, but it launches the app
        // while packaging.
        application.buildTypes.release.aot { mode = AotMode.AppCdsAuto }
        application.nativeDistributions { configureInstallers(this) }
    }

    /** What the installers of the three systems contain and are called. */
    private fun Project.configureInstallers(distributions: JvmApplicationDistributions) {
        distributions.targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
        // Not in the trimmed runtime of a packaged app by default: the local HTTP server that catches the sign-in
        // redirect (`JvmAuthBrowser`) and `sun.misc.Unsafe`, without which DataStore cannot read its file and the app
        // stays on the splash.
        distributions.modules("jdk.httpserver", "jdk.unsupported")
        // Shown as the app name in Applications / Start menu; the id stays in `bundleID`.
        distributions.packageName = ProjectConfig.APP_NAME
        distributions.packageVersion = ProjectConfig.VERSION_NAME
        configureMacAndLinux(distributions)
        configureWindows(distributions)
    }

    /** The identity and the icons of the macOS and Linux installers. */
    private fun Project.configureMacAndLinux(distributions: JvmApplicationDistributions) {
        distributions.macOS {
            bundleID = ProjectConfig.APPLICATION_ID
            iconFile.set(layout.projectDirectory.file("src/main/resources/icons/icon.icns"))
        }
        distributions.linux {
            iconFile.set(layout.projectDirectory.file("src/main/resources/icons/icon.png"))
            // Adds the app to the applications' menu.
            shortcut = true
        }
    }

    /** The icon, the menu entry and the update identity of the Windows installer. */
    private fun Project.configureWindows(distributions: JvmApplicationDistributions) {
        distributions.windows {
            iconFile.set(layout.projectDirectory.file("src/main/resources/icons/icon.ico"))
            // Without it the installer adds no Start menu entry.
            menu = true
            // Windows recognizes a newer MSI as an update of the app by it, so it is derived from the application id
            // and stays the same across versions.
            upgradeUuid = UUID.nameUUIDFromBytes(ProjectConfig.APPLICATION_ID.toByteArray()).toString()
        }
    }

    /**
     * Gradle runs on the Java of Android Studio, which has no `jpackage` and no `jmods`. A full JDK is found or
     * downloaded only when an installer is built. Compose sets its own Java in `afterEvaluate`: ours goes after it.
     */
    private fun Project.usePackagingJdk() {
        val packagingJdk = extensions.getByType(JavaToolchainService::class.java).launcherFor {
            languageVersion.set(JavaLanguageVersion.of(25))
            vendor.set(JvmVendorSpec.AZUL)
        }.map { it.metadata.installationPath.asFile.absolutePath }

        afterEvaluate {
            tasks.withType(AbstractJvmToolOperationTask::class.java).configureEach { javaHome.set(packagingJdk) }
            tasks.withType(AbstractSuggestModulesTask::class.java).configureEach { javaHome.set(packagingJdk) }
            tasks.withType(AbstractProguardTask::class.java).configureEach { javaHome.set(packagingJdk) }
            tasks.withType(AbstractCheckNativeDistributionRuntime::class.java).configureEach {
                jdkHome.set(packagingJdk)
            }
        }
    }

    /** Desktop has no build types: only the run tasks (`run`, `hotRun`) are debug, a packaged app is release. */
    private fun Project.markRunsAsDebug() {
        // The argument is added right before the start, so the task setup of the Compose plugin cannot drop it.
        tasks.withType(JavaExec::class.java).configureEach {
            doFirst { jvmArgs("-Dwallify.debug=true") }
        }
    }

    /**
     * A started app writes its class archive (56 MB) into its own folder, and Gradle does not notice it: an installer
     * built after `runReleaseDistributable` would carry the archive along. So the folder is made anew.
     */
    private fun Project.keepDistributableClean() {
        tasks.matching { it.name.startsWith("createReleaseDistributable") }.configureEach {
            outputs.upToDateWhen { false }
        }
    }

    /**
     * `buildRelease` (root) collects the release builds into `build/release/` as `Wallify-<version>.<ext>`. Only the
     * current version is taken: installers of older versions may still lie in the same folder.
     */
    private fun Project.registerReleaseInstallerCopy() {
        tasks.register("copyReleaseInstaller", Copy::class.java) {
            afterChecks()
            dependsOn("packageReleaseDistributionForCurrentOS")
            val version = ProjectConfig.VERSION_NAME
            from(layout.buildDirectory.dir("compose/binaries/main-release")) {
                include("**/*$version*.dmg", "**/*$version*.msi", "**/*$version*.deb")
            }
            into(releaseDirectory)
            includeEmptyDirs = false
            eachFile {
                relativePath = RelativePath(true, "${ProjectConfig.APP_NAME}-$version.${file.extension}")
            }
        }
    }

    /** The libraries only the application itself needs. */
    private fun Project.addDesktopDependencies() {
        val composeDependencies = extensions.getByType(ComposeExtension::class.java).dependencies
        dependencies {
            implementation(composeDependencies.desktop.currentOs)
            implementation(library("kotlinx-coroutinesSwing"))
        }
    }
}