package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.ImageWriteParam
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.files.appDirectory
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.koin.core.annotation.Singleton

/**
 * The system reads the picture from its file again (after a restart, on another desktop), so the wallpaper has its own
 * copy, and only the framed part of the photo: the user may delete the one in the downloads. A picture has its own
 * file name, another part of the same photo too: with the same one macOS keeps showing the old picture.
 *
 * shortcut: the pictures set before stay in the folder, another desktop may still show them; clean it when it grows.
 */
@Singleton
class JvmWallpaperSetter(
    private val dispatchers: AppDispatchers
) : WallpaperSetter {

    private val osName: String = System.getProperty("os.name")

    override val lockScreen: LockScreenWallpaper = lockScreenOf(osName)

    override val screenRatio: Float
        get() = runCatching {
            GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.displayMode
                .run { width.toFloat() / height }
        }.getOrDefault(USUAL_SCREEN_RATIO)

    /** The lock screen is never asked for apart here ([lockScreen]). */
    override suspend fun set(
        location: String,
        name: String,
        placement: WallpaperPlacement
    ): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            // The name comes from the backend: nothing in it may lead out of the folder.
            val fileName = name.filter { char -> char.isLetterOrDigit() || char == '-' || char == '_' }
            val crop = placement.crops.getValue(WallpaperScreen.Home)
            val folder = File(appDirectory(), DIRECTORY).apply { mkdirs() }
            val picture = File(folder, "$fileName-${crop.hashCode()}.jpg")
            writePart(source = File(location), crop = crop, target = picture)

            wallpaperCommands(
                osName = osName,
                desktop = System.getenv("XDG_CURRENT_DESKTOP").orEmpty(),
                picture = picture
            ).forEach { command -> runCommand(command, picture) }
        }
    }

    override suspend fun openLockScreenSettings(): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            check(lockScreen == LockScreenWallpaper.InSettings) { "$osName has no page for the lock screen" }
            runCommand(LockScreenSettings)
        }
    }

    private companion object {
        const val DIRECTORY = "wallpapers"
        const val USUAL_SCREEN_RATIO = 1.6f

        /** The empty name is the title of the window `start` would open. */
        val LockScreenSettings = listOf("cmd", "/c", "start", "", "ms-settings:lockscreen")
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

private const val TIMEOUT_SECONDS = 20L

/** On a screen nobody tells it from the original. */
private const val PICTURE_QUALITY = 0.95f

/** A picture with a surround is as large as the photo in it, but not larger than the best screens. */
private const val MAX_SURROUNDED_SIDE = 5_120f

private const val GNOME_BACKGROUND = "org.gnome.desktop.background"

private fun ImageReader.read(area: PixelArea, sample: Int = 1): BufferedImage = read(
    0,
    defaultReadParam.apply {
        sourceRegion = Rectangle(area.left, area.top, area.width, area.height)
        setSourceSubsampling(sample, sample, 0, 0)
    }
)

/** The [part] of the photo on its place in its own pixels, and the same photo, blurred, on the rest of the picture. */
private fun ImageReader.surround(part: BufferedImage, crop: WallpaperCrop): BufferedImage {
    val photoWidth = getWidth(0)
    val photoHeight = getHeight(0)
    val fullWidth = (crop.right - crop.left) * photoWidth
    val fullHeight = (crop.bottom - crop.top) * photoHeight
    val scale = (MAX_SURROUNDED_SIDE / maxOf(fullWidth, fullHeight)).coerceAtMost(1f)
    val width = (fullWidth * scale).roundToInt().coerceAtLeast(SURROUND_SHRINK)
    val height = (fullHeight * scale).roundToInt().coerceAtLeast(SURROUND_SHRINK)

    val smallWidth = width / SURROUND_SHRINK
    val smallHeight = height / SURROUND_SHRINK
    val covered = coveringPart(photoWidth, photoHeight, smallWidth, smallHeight)
    val covering = read(covered, sample = covered.sampleFor(smallWidth, smallHeight))
    val around = picture(smallWidth, smallHeight) { drawImage(covering, 0, 0, smallWidth, smallHeight, null) }
    val pixels = around.getRGB(0, 0, smallWidth, smallHeight, null, 0, smallWidth)
    pixels.blurSurround(smallWidth)
    around.setRGB(0, 0, smallWidth, smallHeight, pixels, 0, smallWidth)

    return picture(width, height) {
        val place = crop.photoPlace(width, height)
        drawImage(around, 0, 0, width, height, null)
        drawImage(part, place.left, place.top, place.width, place.height, null)
    }
}

private fun picture(width: Int, height: Int, draw: Graphics2D.() -> Unit): BufferedImage =
    BufferedImage(width, height, BufferedImage.TYPE_INT_RGB).apply {
        createGraphics().run {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            draw()
            dispose()
        }
    }

/** Reads only the [crop] of [source]: the whole original may take hundreds of megabytes in memory. */
internal fun writePart(source: File, crop: WallpaperCrop, target: File) {
    val part = checkNotNull(ImageIO.createImageInputStream(source)) { "The photo cannot be read" }.use { input ->
        val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: error("The photo cannot be read")
        try {
            reader.input = input
            val part = reader.read(crop.toPixels(reader.getWidth(0), reader.getHeight(0)))
            if (crop.isPastEdge) reader.surround(part, crop) else part
        } finally {
            reader.dispose()
        }
    }

    val writer = ImageIO.getImageWritersByFormatName("jpg").next()
    try {
        // An older and longer file would keep its tail.
        target.delete()
        ImageIO.createImageOutputStream(target).use { output ->
            writer.output = output
            val param = writer.defaultWriteParam.apply {
                compressionMode = ImageWriteParam.MODE_EXPLICIT
                compressionQuality = PICTURE_QUALITY
            }
            writer.write(null, IIOImage(part, null, null), param)
        }
    } finally {
        writer.dispose()
    }
}

/** Waits for [command] and throws what it has said when it fails. */
internal fun runCommand(command: List<String>, picture: File? = null) {
    val process = ProcessBuilder(command)
        .redirectErrorStream(true)
        .apply { picture?.let { environment()[PICTURE_VARIABLE] = it.absolutePath } }
        .start()
    process.outputStream.close()

    if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        error("${command.first()} did not finish in time")
    }

    val output = process.inputStream.bufferedReader().readText()
    check(process.exitValue() == 0) { "${command.first()} failed: $output" }
}

/** macOS shows the picture of the desktop on its lock screen; Windows has one of its own that the user chooses. */
internal fun lockScreenOf(osName: String): LockScreenWallpaper = when {
    osName.startsWith("Mac") -> LockScreenWallpaper.SameAsHome
    osName.startsWith("Windows") -> LockScreenWallpaper.InSettings
    else -> LockScreenWallpaper.Unknown
}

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