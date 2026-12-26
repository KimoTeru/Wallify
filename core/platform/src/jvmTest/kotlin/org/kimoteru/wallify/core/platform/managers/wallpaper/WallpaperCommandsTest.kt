package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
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

    /** Only the middle third of the wallpaper is the sharp photo, over and under it there is its blurred copy. */
    @Test
    fun photoSmallerThanTheScreenIsSurroundedByItsBlurredCopy() {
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
        assertTrue(Color(written.getRGB(300, 60)).run { red in 60..200 && blue in 60..200 })
        assertTrue(Color(written.getRGB(5, 60)).run { red > 200 })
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
            crops = mapOf(WallpaperScreen.Home to WallpaperCrop(left = 0f, top = 0f, right = 1f, bottom = 1f))
        )
    }
}