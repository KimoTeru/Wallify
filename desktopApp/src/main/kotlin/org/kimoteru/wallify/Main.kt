package org.kimoteru.wallify

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.application
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.designsystem.ui.image.installDesktopImageLoader
import org.kimoteru.wallify.core.domain.repository.WindowStateRepository
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent
import org.koin.core.annotation.KoinApplication
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin

/**
 * Entry point of the dependency graph: the compiler plugin finds every `@Module @Configuration` among the
 * dependencies of this module and checks the whole graph at build time.
 */
@KoinApplication
class DesktopApp

/**
 * Draw every frame together with the new size of the window while its edge is dragged (Metal on macOS, DirectX on
 * Windows). Skiko reads them when the first window is shown; the content has to fill the whole window, and it does.
 */
private val liveResizeProperties = listOf(
    "skiko.rendering.macos.metalSynchronousLiveResize",
    "skiko.rendering.windows.direct3DSynchronousLiveResize"
)

/** macOS names the first menu after it; without it an app started by Gradle is called by its main class, «MainKt». */
private const val MAC_APP_NAME_PROPERTY = "apple.awt.application.name"

/** The name macOS shows for the app. */
private const val APP_NAME = "Wallify"

/** Entry point of the Desktop app: starts the dependency graph and opens the window. */
fun main() {
    // Both are read when the first window is created.
    System.setProperty(MAC_APP_NAME_PROPERTY, APP_NAME)
    liveResizeProperties.forEach { property -> System.setProperty(property, true.toString()) }

    installDesktopImageLoader()

    startKoin<DesktopApp>()

    val lifecycle = LifecycleRegistry()
    var exitApp: () -> Unit = {}

    val rootComponent = runOnUiThread {
        RootGraphDefaultComponent(
            componentContext = DefaultComponentContext(lifecycle),
            finishApp = { exitApp() }
        )
    }

    // Read once before the window exists: the window has to open with its stored size, not be resized afterwards.
    val windowStateRepository = KoinPlatform.getKoin().get<WindowStateRepository>()
    val minSize = AppSizes().window.let { DpSize(it.minWidth, it.minHeight) }
    val geometry = runBlocking { windowStateRepository.get() }.getOrNull().orDefault(minSize)

    application {
        exitApp = ::exitApplication

        AppWindow(
            rootComponent = rootComponent,
            lifecycle = lifecycle,
            geometrySaver = remember { WindowGeometrySaver(geometry, windowStateRepository) },
            geometry = geometry
        )
    }
}