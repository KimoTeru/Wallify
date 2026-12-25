package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.io.File
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Nothing is run here: a test must not change the desktop of the one who runs it. */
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

    @Test
    fun linuxFollowsItsDesktop() {
        val kde = wallpaperCommands(osName = "Linux", desktop = "KDE", picture = picture)
        val gnome = wallpaperCommands(osName = "Linux", desktop = "ubuntu:GNOME", picture = picture)

        assertEquals(listOf(listOf("plasma-apply-wallpaperimage", picture.absolutePath)), kde)
        assertEquals(listOf("picture-uri", "picture-uri-dark"), gnome.map { command -> command[3] })
        assertTrue(gnome.all { command -> command.last().startsWith("file:///tmp/my%20") })
    }
}