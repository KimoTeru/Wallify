package org.kimoteru.wallify

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.application
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppSizes
import org.kimoteru.wallify.core.domain.repository.WindowStateRepository
import org.kimoteru.wallify.feature.root.presentation.components.DefaultRootGraphComponent
import org.koin.core.annotation.KoinApplication
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin

/**
 * Entry point of the dependency graph: the compiler plugin finds every `@Module @Configuration` among the
 * dependencies of this module and checks the whole graph at build time.
 */
@KoinApplication
class DesktopApp

fun main() {
    startKoin<DesktopApp>()

    val lifecycle = LifecycleRegistry()
    var exitApp: () -> Unit = {}

    val rootComponent = runOnUiThread {
        DefaultRootGraphComponent(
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