package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.KeyEvent
import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.command_close_window
import org.kimoteru.wallify.core.resources.generated.resources.command_full_screen
import org.kimoteru.wallify.core.resources.generated.resources.command_minimize
import org.kimoteru.wallify.core.resources.generated.resources.command_refresh
import org.kimoteru.wallify.core.resources.generated.resources.command_search
import org.kimoteru.wallify.core.resources.generated.resources.command_zoom_reset
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.common_zoom_in
import org.kimoteru.wallify.core.resources.generated.resources.common_zoom_out
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.core.resources.generated.resources.menu_file
import org.kimoteru.wallify.core.resources.generated.resources.menu_go
import org.kimoteru.wallify.core.resources.generated.resources.menu_view
import org.kimoteru.wallify.core.resources.generated.resources.menu_window
import org.kimoteru.wallify.core.resources.generated.resources.nav_collections
import org.kimoteru.wallify.core.resources.generated.resources.nav_feed
import org.kimoteru.wallify.core.resources.generated.resources.nav_random
import org.kimoteru.wallify.core.resources.generated.resources.nav_settings
import org.kimoteru.wallify.core.resources.generated.resources.nav_studio
import org.kimoteru.wallify.core.resources.generated.resources.nav_topics
import org.kimoteru.wallify.core.resources.generated.resources.photo_download
import org.kimoteru.wallify.core.resources.generated.resources.photo_open_source
import org.kimoteru.wallify.core.resources.generated.resources.photo_set_wallpaper
import org.kimoteru.wallify.core.resources.generated.resources.photo_share

enum class AppMenu(val label: StringResource) {
    File(Res.string.menu_file),
    View(Res.string.menu_view),
    Go(Res.string.menu_go),
    Window(Res.string.menu_window)
}

/** The keys are apart, in the table of each system: [MacKeyMapping], [WindowsKeyMapping]. */
enum class AppCommand(
    val menu: AppMenu,
    val label: StringResource
) {
    Download(AppMenu.File, Res.string.photo_download),
    SetWallpaper(AppMenu.File, Res.string.photo_set_wallpaper),
    OpenSource(AppMenu.File, Res.string.photo_open_source),
    Share(AppMenu.File, Res.string.photo_share),
    CloseWindow(AppMenu.File, Res.string.command_close_window),

    Refresh(AppMenu.View, Res.string.command_refresh),
    ZoomIn(AppMenu.View, Res.string.common_zoom_in),
    ZoomOut(AppMenu.View, Res.string.common_zoom_out),
    ZoomReset(AppMenu.View, Res.string.command_zoom_reset),

    Back(AppMenu.Go, Res.string.common_back),
    Search(AppMenu.Go, Res.string.command_search),
    Feed(AppMenu.Go, Res.string.nav_feed),
    Topics(AppMenu.Go, Res.string.nav_topics),
    Collections(AppMenu.Go, Res.string.nav_collections),
    Random(AppMenu.Go, Res.string.nav_random),
    Studio(AppMenu.Go, Res.string.nav_studio),
    Downloads(AppMenu.Go, Res.string.downloads_title),
    Settings(AppMenu.Go, Res.string.nav_settings),

    Minimize(AppMenu.Window, Res.string.command_minimize),
    FullScreen(AppMenu.Window, Res.string.command_full_screen)
}

/**
 * A screen adds its own commands while it is shown, so the menu bar and the keys need not know which screen is open.
 */
@Stable
class AppCommands(val keyMapping: KeyMapping) {

    private val handlers = mutableStateListOf<State<Map<AppCommand, () -> Unit>>>()

    private var awaited: AppCommand? = null

    fun isAvailable(command: AppCommand): Boolean = handlers.any { handler -> command in handler.value }

    /** `false` if nothing on screen has [command]. */
    fun run(command: AppCommand): Boolean {
        val onRun = handlers.lastOrNull { handler -> command in handler.value }?.value?.get(command)
        onRun?.invoke()

        return onRun != null
    }

    /** `false` leaves the key to the focused element. */
    fun run(event: KeyEvent): Boolean = keyMapping.commandOf(event)?.let { command -> run(command) } == true

    fun runWhenOpened(command: AppCommand) {
        awaited = command
    }

    internal fun add(handler: State<Map<AppCommand, () -> Unit>>) {
        handlers += handler

        val onRun = awaited?.let { command -> handler.value[command] }
        if (onRun != null) {
            awaited = null
            onRun()
        }
    }

    internal fun remove(handler: State<Map<AppCommand, () -> Unit>>) {
        handlers -= handler
    }
}

/** `null` where there is neither a menu bar nor keys (Android, a test of a screen). */
val LocalAppCommands = staticCompositionLocalOf<AppCommands?> { null }

class CommandScope internal constructor() {

    internal val commands = mutableMapOf<AppCommand, () -> Unit>()

    fun on(command: AppCommand, onRun: () -> Unit) {
        commands[command] = onRun
    }
}

/**
 * All the commands of a screen in one call. The last opened screen that has a command runs it: a dialog goes before the
 * screen under it, a screen before the app. A change of [commands] does not move the screen in this order.
 */
@Composable
fun CommandHandler(commands: CommandScope.() -> Unit) {
    val appCommands = LocalAppCommands.current ?: return
    val handler = rememberUpdatedState<Map<AppCommand, () -> Unit>>(CommandScope().apply(commands).commands)

    DisposableEffect(appCommands, handler) {
        appCommands.add(handler)

        onDispose { appCommands.remove(handler) }
    }
}