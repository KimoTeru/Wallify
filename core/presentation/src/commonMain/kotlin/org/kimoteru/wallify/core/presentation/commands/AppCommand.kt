package org.kimoteru.wallify.core.presentation.commands

import androidx.compose.ui.input.key.Key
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

/** A menu of the menu bar. */
enum class AppMenu(val label: StringResource) {
    File(Res.string.menu_file),
    View(Res.string.menu_view),
    Go(Res.string.menu_go),
    Window(Res.string.menu_window)
}

/**
 * What the user can do with the keyboard and the menu bar of a computer. The menu bar, the keys and the list of them in
 * the settings are all built from here; what a command does, the screen that has it says ([CommandHandler]).
 *
 * [key] is pressed together with Cmd on macOS and Ctrl elsewhere, with Shift too if [isShift]; [keyName] is its name
 * on screen.
 */
enum class AppCommand(
    val menu: AppMenu,
    val label: StringResource,
    val key: Key,
    val keyName: String,
    val isShift: Boolean = false
) {
    Download(AppMenu.File, Res.string.photo_download, Key.S, "S"),
    SetWallpaper(AppMenu.File, Res.string.photo_set_wallpaper, Key.D, "D"),
    OpenSource(AppMenu.File, Res.string.photo_open_source, Key.O, "O"),
    Share(AppMenu.File, Res.string.photo_share, Key.S, "S", isShift = true),
    CloseWindow(AppMenu.File, Res.string.command_close_window, Key.W, "W"),

    Refresh(AppMenu.View, Res.string.command_refresh, Key.R, "R"),
    ZoomIn(AppMenu.View, Res.string.common_zoom_in, Key.Equals, "+"),
    ZoomOut(AppMenu.View, Res.string.common_zoom_out, Key.Minus, "−"),
    ZoomReset(AppMenu.View, Res.string.command_zoom_reset, Key.Zero, "0"),

    Back(AppMenu.Go, Res.string.common_back, Key.LeftBracket, "["),
    Search(AppMenu.Go, Res.string.command_search, Key.F, "F"),
    Feed(AppMenu.Go, Res.string.nav_feed, Key.One, "1"),
    Topics(AppMenu.Go, Res.string.nav_topics, Key.Two, "2"),
    Collections(AppMenu.Go, Res.string.nav_collections, Key.Three, "3"),
    Random(AppMenu.Go, Res.string.nav_random, Key.Four, "4"),
    Studio(AppMenu.Go, Res.string.nav_studio, Key.Five, "5"),
    Downloads(AppMenu.Go, Res.string.downloads_title, Key.J, "J"),
    Settings(AppMenu.Go, Res.string.nav_settings, Key.Comma, ","),

    Minimize(AppMenu.Window, Res.string.command_minimize, Key.M, "M"),
    FullScreen(AppMenu.Window, Res.string.command_full_screen, Key.F, "F", isShift = true);

    companion object {
        /**
         * The command of [key] pressed with Cmd or Ctrl. A Russian layout may report the letter of its own instead of
         * the key, so [char] is looked up by the place of that letter on the keyboard.
         */
        fun of(key: Key, char: Char?, isShift: Boolean): AppCommand? {
            // «+» is «=» with Shift on most keyboards and a key of its own on the number pad.
            val isZoomInKey = key == Key.Equals || key == Key.Plus || key == Key.NumPadAdd

            return if (isZoomInKey) {
                ZoomIn
            } else {
                entries.find { command -> command.isShift == isShift && command.key == key }
                    ?: RussianLetters[char?.lowercaseChar()]?.let { keyName ->
                        entries.find { command -> command.isShift == isShift && command.keyName == keyName }
                    }
            }
        }
    }
}

/** The Russian letters on the keys the commands use. */
private val RussianLetters: Map<Char, String> = mapOf(
    'ы' to "S",
    'в' to "D",
    'щ' to "O",
    'ц' to "W",
    'к' to "R",
    'а' to "F",
    'ь' to "M",
    'о' to "J",
    'х' to "[",
    'б' to ","
)