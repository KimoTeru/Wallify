package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen

/** No command of these is run here: a test must not change the desktop of the one who runs it. */
class WallpaperCommandsTest {

    private val picture = File("/tmp/my \"photos\"/lake.jpg")

    @Test
    fun macGetsThePathAsAnArgumentOfItsOwn() {
        val command = wallpaperCommands(osName = "Mac OS X", desktop = "", picture = picture).single()

        assertEquals("osascript", command.first())
        assertEquals(picture.absolutePath, command.last())
        assertTrue(command.dropLast(1).none { part -> "lake" in part })
    }

    @Test
    fun windowsReadsThePathFromTheEnvironment() {
        val command = wallpaperCommands(osName = "Windows 11", desktop = "", picture = picture).single()
        val script = Base64.getDecoder().decode(command.last()).toString(Charsets.UTF_16LE)

        assertEquals("powershell", command.first())
        assertTrue("\$env:$PICTURE_VARIABLE" in script)
        assertTrue("lake" !in script)
    }

    /** The left half of the photo is red, the right one is blue. */
    @Test
    fun onlyTheFramedPartIsWritten() {
        val folder = createTempDirectory("wallify-wallpaper").toFile()
        val photo = BufferedImage(400, 200, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.RED
                fillRect(0, 0, 200, 200)
                color = Color.BLUE
                fillRect(200, 0, 200, 200)
                dispose()
            }
        }
        val source = File(folder, "photo.jpg").also { ImageIO.write(photo, "jpg", it) }
        val target = File(folder, "wallpaper.jpg")

        writePart(source, WallpaperCrop(left = 0.5f, top = 0f, right = 1f, bottom = 0.5f), target)

        val written = ImageIO.read(target)
        folder.deleteRecursively()
        assertEquals(200 to 100, written.width to written.height)
        assertTrue(Color(written.getRGB(100, 50)).run { blue > 200 && red < 50 })
    }

    /** Only the middle third of the wallpaper is the photo, half red and half blue. */
    @Test
    fun photoSmallerThanTheScreenIsSurroundedByTheColorsOfItsEdge() {
        val folder = createTempDirectory("wallify-wallpaper").toFile()
        val photo = BufferedImage(600, 200, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.RED
                fillRect(0, 0, 300, 200)
                color = Color.BLUE
                fillRect(300, 0, 300, 200)
                dispose()
            }
        }
        val source = File(folder, "photo.jpg").also { ImageIO.write(photo, "jpg", it) }
        val target = File(folder, "wallpaper.jpg")

        writePart(source, WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f), target)

        val written = ImageIO.read(target)
        folder.deleteRecursively()
        assertEquals(600 to 600, written.width to written.height)
        assertTrue(Color(written.getRGB(280, 300)).run { red > 200 && blue < 60 })
        // At the photo its own colors go on, far from it even such different ones come together.
        val (near, far) = listOf(190, 5).map { y ->
            Color(written.getRGB(5, y)).red - Color(written.getRGB(595, y)).red
        }
        assertTrue(near > 180 && far < near * 2 / 3, "Between the sides: $near at the photo, $far far from it")
        assertTrue(Color(written.getRGB(300, 5)).run { red in 60..200 && blue in 60..200 })
    }

    /** Only the left third of the photo is white: over it the wallpaper is white too, though the photo is black. */
    @Test
    fun photoGoesOnPastItsEdgeWithoutASeam() {
        val folder = createTempDirectory("wallify-wallpaper").toFile()
        val photo = BufferedImage(600, 200, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.WHITE
                fillRect(0, 0, 200, 200)
                dispose()
            }
        }
        val source = File(folder, "photo.jpg").also { ImageIO.write(photo, "jpg", it) }
        val target = File(folder, "wallpaper.jpg")

        writePart(source, WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f), target)

        val written = ImageIO.read(target)
        folder.deleteRecursively()
        val aroundTheEdge = (150..250).map { y -> Color(written.getRGB(60, y)).red }
        val steps = aroundTheEdge.zipWithNext { upper, lower -> abs(lower - upper) }
        assertTrue(steps.max() < 12, "The edge is seen: $aroundTheEdge")
        assertTrue(aroundTheEdge[50] > 200, "The colors of the edge do not go on: $aroundTheEdge")
    }

    /** A black islet touches the upper edge of the white photo: it must not hang over it as a dark spot. */
    @Test
    fun smallThingAtTheEdgeLeavesNoSpotOverThePhoto() {
        val folder = createTempDirectory("wallify-wallpaper").toFile()
        val photo = BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.WHITE
                fillRect(0, 0, 600, 400)
                color = Color.BLACK
                fillRect(280, 0, 40, 20)
                dispose()
            }
        }
        val source = File(folder, "photo.jpg").also { ImageIO.write(photo, "jpg", it) }
        val target = File(folder, "wallpaper.jpg")

        writePart(source, WallpaperCrop(left = 0f, top = -2f, right = 1f, bottom = 1f), target)

        val written = ImageIO.read(target)
        folder.deleteRecursively()
        val contrast = Color(written.getRGB(80, 740)).red - Color(written.getRGB(300, 740)).red
        assertTrue(contrast < 35, "The spot is seen: $contrast")
    }

    /** A black stripe crosses the white photo not far from its upper edge: over the photo there is only white. */
    @Test
    fun nothingOfThePhotoIsRepeatedPastItsEdge() {
        val folder = createTempDirectory("wallify-wallpaper").toFile()
        val photo = BufferedImage(600, 200, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.WHITE
                fillRect(0, 0, 600, 200)
                color = Color.BLACK
                fillRect(0, 100, 600, 40)
                dispose()
            }
        }
        val source = File(folder, "photo.jpg").also { ImageIO.write(photo, "jpg", it) }
        val target = File(folder, "wallpaper.jpg")

        writePart(source, WallpaperCrop(left = 0f, top = -2f, right = 1f, bottom = 1f), target)

        val written = ImageIO.read(target)
        folder.deleteRecursively()
        val over = (0..390 step 10).map { y -> Color(written.getRGB(300, y)).red }
        assertTrue(over.min() > 230, "The stripe is seen over the photo: $over")
    }

    @Test
    fun everySystemHasItsOwnLockScreen() {
        assertEquals(LockScreenWallpaper.SameAsHome, lockScreenOf("Mac OS X"))
        assertEquals(LockScreenWallpaper.InSettings, lockScreenOf("Windows 11"))
        assertEquals(LockScreenWallpaper.Unknown, lockScreenOf("Linux"))
    }

    @Test
    fun linuxFollowsItsDesktop() {
        val kde = wallpaperCommands(osName = "Linux", desktop = "KDE", picture = picture)
        val gnome = wallpaperCommands(osName = "Linux", desktop = "ubuntu:GNOME", picture = picture)

        assertEquals(listOf(listOf("plasma-apply-wallpaperimage", picture.absolutePath)), kde)
        assertEquals(listOf("picture-uri", "picture-uri-dark"), gnome.map { command -> command[3] })
        assertTrue(gnome.all { command -> command.last().startsWith("file:///tmp/my%20") })
    }

    /** Java itself stands for a command of the system: it is there wherever the tests run. */
    @Test
    fun failedCommandTellsWhatItHasSaid() {
        val java = File(System.getProperty("java.home"), "bin/java").path

        val commands = ProcessSystemCommands()

        commands.run(listOf(java, "-version"), picture)
        val failure = assertFailsWith<IllegalStateException> {
            commands.run(listOf(java, "-there-is-no-such-option"), picture = null)
        }

        assertTrue("there-is-no-such-option" in failure.message.orEmpty())
    }

    /** The name comes from the backend and must not lead out of the folder of the app. */
    @Test
    fun systemGetsItsOwnCopyOfThePhoto() = withHome { home ->
        val source = File(home, "photo.jpg")
        ImageIO.write(BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB), "jpg", source)
        val given = mutableListOf<File?>()
        val setter = setter(osName = "Mac OS X") { _, picture -> given += picture }

        assertIs<Response.Success<Unit>>(setter.set(source.path, "../../la ke", WholePhoto))

        val copy = checkNotNull(given.single())
        assertTrue(copy.name.startsWith("lake-"))
        assertEquals(40, ImageIO.read(copy).width)
        assertTrue(copy.canonicalPath.startsWith(home.canonicalPath))
    }

    @Test
    fun refusalOfTheSystemIsAnError() = withHome { home ->
        val source = File(home, "photo.jpg")
        ImageIO.write(BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB), "jpg", source)
        val setter = setter(osName = "Mac OS X") { _, _ -> error("The system refused") }

        assertIs<Response.Error>(setter.set(source.path, "lake", WholePhoto))
    }

    @Test
    fun missingPhotoIsAnErrorAndNotAWallpaper() = withHome {
        val setter = setter(osName = "Mac OS X") { _, _ -> error("The system must not be asked") }

        val answer = assertIs<Response.Error>(setter.set("there is no such file.jpg", "lake", WholePhoto))

        assertTrue("must not be asked" !in "$answer")
        assertTrue(setter.screenRatio > 0f)
    }

    @Test
    fun onlyWindowsHasAPageForTheLockScreen() = withHome {
        val asked = mutableListOf<String>()

        val windows = setter(osName = "Windows 11") { command, _ -> asked += command.last() }
        assertIs<Response.Success<Unit>>(windows.openLockScreenSettings())
        val mac = setter(osName = "Mac OS X") { command, _ -> asked += command.last() }
        assertIs<Response.Error>(mac.openLockScreenSettings())

        assertEquals(listOf("ms-settings:lockscreen"), asked)
    }

    private fun setter(osName: String, commands: SystemCommands): JvmWallpaperSetter {
        val system = System.setProperty("os.name", osName)
        try {
            return JvmWallpaperSetter(AppDispatchersImpl(), commands)
        } finally {
            System.setProperty("os.name", system)
        }
    }

    private fun withHome(check: suspend (home: File) -> Unit) = runBlocking {
        val home = createTempDirectory("wallify-wallpaper").toFile()
        val usual = System.setProperty("user.home", home.path)
        try {
            check(home)
        } finally {
            System.setProperty("user.home", usual)
            home.deleteRecursively()
        }
    }

    private companion object {
        val WholePhoto = WallpaperPlacement(
            crops = mapOf(WallpaperScreen.Home to WallpaperCrop(left = 0f, top = 0f, right = 1f, bottom = 1f)),
            screenRatio = 1.6f
        )
    }
}