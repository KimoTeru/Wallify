package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.io.File
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.files.appDirectory
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/**
 * The system reads the picture from its file again (after a restart, on another desktop), so the wallpaper has its own
 * copy: the user may delete the one in the downloads. A picture has its own file name: with the same one macOS keeps
 * showing the old picture.
 *
 * shortcut: the pictures set before stay in the folder, another desktop may still show them; clean it when it grows.
 */
@Singleton
class JvmWallpaperSetter(
    private val dispatchers: AppDispatchers
) : WallpaperSetter {

    override suspend fun set(location: String, name: String): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            // The name comes from the backend: nothing in it may lead out of the folder.
            val fileName = name.filter { char -> char.isLetterOrDigit() || char == '-' || char == '_' }
            val picture = File(File(appDirectory(), DIRECTORY).apply { mkdirs() }, "$fileName.jpg")
            File(location).copyTo(picture, overwrite = true)

            wallpaperCommands(
                osName = System.getProperty("os.name"),
                desktop = System.getenv("XDG_CURRENT_DESKTOP").orEmpty(),
                picture = picture
            ).forEach { command -> run(command, picture) }
        }
    }

    private fun run(command: List<String>, picture: File) {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .apply { environment()[PICTURE_VARIABLE] = picture.absolutePath }
            .start()
        process.outputStream.close()

        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("${command.first()} did not finish in time")
        }

        val output = process.inputStream.bufferedReader().readText()
        check(process.exitValue() == 0) { "${command.first()} failed: $output" }
    }

    private companion object {
        const val DIRECTORY = "wallpapers"
        const val TIMEOUT_SECONDS = 20L
    }
}

/**
 * AppKit itself, not a script for the Finder: that one makes macOS ask whether the app may control another app. A
 * refusal is thrown, so the command ends with an error.
 */
private const val MAC_SCRIPT = """
ObjC.import('AppKit');
function run(argv) {
    const url = $.NSURL.fileURLWithPath(argv[0]);
    const screens = $.NSScreen.screens;
    for (let i = 0; i < screens.count; i++) {
        const error = $();
        const isSet = $.NSWorkspace.sharedWorkspace
            .setDesktopImageURLForScreenOptionsError(url, screens.objectAtIndex(i), $({}), error);
        if (!isSet) throw new Error(error.localizedDescription.js);
    }
}
"""

/** PowerShell joins its arguments into the script, so there the path comes through the environment. */
internal const val PICTURE_VARIABLE = "WALLIFY_PICTURE"

/** 20 is SPI_SETDESKWALLPAPER, 3 saves the choice and tells the other apps. */
private const val WINDOWS_SCRIPT = """
${'$'}code = '[DllImport("user32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
public static extern bool SystemParametersInfo(int action, int param, string path, int flags);'
${'$'}user32 = Add-Type -MemberDefinition ${'$'}code -Name Wallpaper -Namespace Wallify -PassThru
if (-not ${'$'}user32::SystemParametersInfo(20, 0, ${'$'}env:$PICTURE_VARIABLE, 3)) { exit 1 }
"""

private const val GNOME_BACKGROUND = "org.gnome.desktop.background"

/** What to run to put [picture] on the desktop. Its path is never a part of a script. */
internal fun wallpaperCommands(osName: String, desktop: String, picture: File): List<List<String>> = when {
    osName.startsWith("Mac") -> listOf(
        listOf("osascript", "-l", "JavaScript", "-e", MAC_SCRIPT, picture.absolutePath)
    )

    osName.startsWith("Windows") -> listOf(
        listOf("powershell", "-NoProfile", "-NonInteractive", "-EncodedCommand", WINDOWS_SCRIPT.encoded())
    )

    "KDE" in desktop -> listOf(listOf("plasma-apply-wallpaperimage", picture.absolutePath))

    // GNOME keeps a picture for the light and the dark scheme apart.
    else -> listOf("picture-uri", "picture-uri-dark").map { key ->
        listOf("gsettings", "set", GNOME_BACKGROUND, key, picture.toPath().toUri().toString())
    }
}

/** The form PowerShell takes a script in whole, whatever quotes it has. */
private fun String.encoded(): String = Base64.getEncoder().encodeToString(toByteArray(Charsets.UTF_16LE))