package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.LinearGradientPaint
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.TexturePaint
import java.awt.geom.Point2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Base64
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
import org.kimoteru.wallify.core.model.wallpaper.WALLPAPER_FADE_CURVE
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperFade
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.fades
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
    private val dispatchers: AppDispatchers,
    private val commands: SystemCommands
) : WallpaperSetter {

    /** The name of the system, which decides how the wallpaper is set. */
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
            ).forEach { command -> commands.run(command, picture) }
        }
    }

    override suspend fun openLockScreenSettings(): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            check(lockScreen == LockScreenWallpaper.InSettings) { "$osName has no page for the lock screen" }
            commands.run(command = LockScreenSettings, picture = null)
        }
    }

    private companion object {
        /** Folder of the app for its copies of the pictures. */
        const val DIRECTORY = "wallpapers"

        /** 16:10, taken when the system does not tell the size of its screen. */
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

/** On a screen nobody tells it from the original. */
private const val PICTURE_QUALITY = 0.95f

/** A picture with a surround is as large as the photo in it, but not larger than the best screens. */
private const val MAX_SURROUNDED_SIDE = 5_120f

/** The settings schema of GNOME that holds the wallpaper. */
private const val GNOME_BACKGROUND = "org.gnome.desktop.background"

/** Reads only [area] of the first picture of the file, keeping every [sample]-th pixel. */
private fun ImageReader.read(area: PixelArea, sample: Int = 1): BufferedImage = read(
    0,
    defaultReadParam.apply {
        sourceRegion = Rectangle(area.left, area.top, area.width, area.height)
        setSourceSubsampling(sample, sample, 0, 0)
    }
)

/** The [part] of the photo on its place in its own pixels, fading into the colors of its edge ([WallpaperLayer]). */
private fun ImageReader.fillAroundPart(part: BufferedImage, crop: WallpaperCrop): BufferedImage {
    val size = surroundedSize(crop)

    return picture(size.width, size.height, BufferedImage.TYPE_INT_RGB) {
        drawSurroundLayers(this@fillAroundPart, crop, size)
        drawGrain(size)
        drawPart(part, crop, size)
    }
}

/** The size of the picture that holds the whole [crop], the part past the edges of the photo too. */
private fun ImageReader.surroundedSize(crop: WallpaperCrop): Dimension {
    val fullWidth = (crop.right - crop.left) * getWidth(0)
    val fullHeight = (crop.bottom - crop.top) * getHeight(0)
    val scale = (MAX_SURROUNDED_SIDE / maxOf(fullWidth, fullHeight)).coerceAtMost(1f)

    return Dimension(
        (fullWidth * scale).roundToInt().coerceAtLeast(SURROUND_SHRINK),
        (fullHeight * scale).roundToInt().coerceAtLeast(SURROUND_SHRINK)
    )
}

/** Draws the colors that go on past the photo of [reader], counted on a small copy of it and stretched to [size]. */
private fun Graphics2D.drawSurroundLayers(reader: ImageReader, crop: WallpaperCrop, size: Dimension) {
    val smallWidth = size.width / SURROUND_SHRINK
    val smallHeight = size.height / SURROUND_SHRINK
    val photo = PixelArea(left = 0, top = 0, width = reader.getWidth(0), height = reader.getHeight(0))
    val whole = reader.read(photo, sample = crop.sampleOfWhole(photo, smallWidth, smallHeight))
    val pixels = whole.getRGB(0, 0, whole.width, whole.height, null, 0, whole.width)

    listOf(WallpaperLayer.Fill, WallpaperLayer.Extension).forEach { layer ->
        val blurred = BufferedImage(smallWidth, smallHeight, BufferedImage.TYPE_INT_RGB)
        val colors = pixels.layer(layer, whole.width, crop, smallWidth, smallHeight)
        blurred.setRGB(0, 0, smallWidth, smallHeight, colors, 0, smallWidth)
        val fades = crop.fades(layer, screenRatio = smallWidth / smallHeight.toFloat())
        val faded = fadedPicture(smallWidth, smallHeight, fades) { drawImage(blurred, 0, 0, null) }
        drawImage(faded, 0, 0, size.width, size.height, null)
    }
}

/** Lays grain over the stretched colors, so that they do not look flat beside the photo. */
private fun Graphics2D.drawGrain(size: Dimension) {
    val specks = BufferedImage(GRAIN_SIDE, GRAIN_SIDE, BufferedImage.TYPE_INT_ARGB)
    specks.setRGB(0, 0, GRAIN_SIDE, GRAIN_SIDE, grain(), 0, GRAIN_SIDE)
    paint = TexturePaint(specks, Rectangle(GRAIN_SIDE, GRAIN_SIDE))
    fillRect(0, 0, size.width, size.height)
}

/** Draws the framed [part] of the photo on its place over the colors, with its edges faded into them. */
private fun Graphics2D.drawPart(part: BufferedImage, crop: WallpaperCrop, size: Dimension) {
    val place = crop.photoPlace(size.width, size.height)
    val fades = crop.fades(WallpaperLayer.Photo, screenRatio = size.width / size.height.toFloat())
    val faded = fadedPicture(size.width, size.height, fades) {
        drawImage(part, place.left, place.top, place.width, place.height, null)
    }
    drawImage(faded, 0, 0, null)
}

/** A picture of its own for one layer: the [fades] take away only it and not what is under it. */
private fun fadedPicture(
    width: Int,
    height: Int,
    fades: List<WallpaperFade>,
    draw: Graphics2D.() -> Unit
): BufferedImage = picture(width, height, BufferedImage.TYPE_INT_ARGB) {
    draw()
    composite = AlphaComposite.DstIn
    fades.forEach { fade ->
        paint = fade.gradient(width, height)
        fillRect(0, 0, width, height)
    }
}

/** The paint that keeps a layer where this fade leaves it and takes it away where the fade ends. */
private fun WallpaperFade.gradient(width: Int, height: Int): LinearGradientPaint {
    val steps = WALLPAPER_FADE_CURVE.lastIndex.toFloat()

    return LinearGradientPaint(
        if (isVertical) Point2D.Float(0f, from * height) else Point2D.Float(from * width, 0f),
        if (isVertical) Point2D.Float(0f, to * height) else Point2D.Float(to * width, 0f),
        FloatArray(WALLPAPER_FADE_CURVE.size) { index -> index / steps },
        WALLPAPER_FADE_CURVE.map { alpha -> Color(0f, 0f, 0f, alpha) }.toTypedArray()
    )
}

/** A new picture filled by [draw], which scales what it draws smoothly. */
private fun picture(width: Int, height: Int, type: Int, draw: Graphics2D.() -> Unit): BufferedImage =
    BufferedImage(width, height, type).apply {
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
            if (crop.isPastEdge) reader.fillAroundPart(part, crop) else part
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