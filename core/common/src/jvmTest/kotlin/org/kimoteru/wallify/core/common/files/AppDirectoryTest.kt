package org.kimoteru.wallify.core.common.files

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppDirectoryTest {

    private val home: File = createTempDirectory("wallify-home").toFile()

    @AfterTest
    fun deleteHome() {
        home.deleteRecursively()
    }

    @Test
    fun newDirectoryIsOpenOnlyToItsOwner() {
        val directory = appDirectory(home)

        assertTrue(directory.isDirectory)
        assertOwnerOnly(directory)
    }

    @Test
    fun directoryOfAnOlderVersionIsClosedAndKeepsItsFiles() {
        val old = File(home, ".wallify").apply { mkdirs() }
        val file = File(old, "wallify.db").apply { writeText("data") }
        permissions(old)?.setPermissions(PosixFilePermissions.fromString("rwxr-xr-x"))

        val directory = appDirectory(home)

        assertEquals(old, directory)
        assertOwnerOnly(directory)
        assertEquals("data", file.readText())
    }

    /** Windows has no POSIX permissions, there is nothing to check there. */
    private fun assertOwnerOnly(directory: File) {
        val view = permissions(directory) ?: return

        assertEquals("rwx------", PosixFilePermissions.toString(view.readAttributes().permissions()))
    }

    private fun permissions(directory: File): PosixFileAttributeView? =
        Files.getFileAttributeView(directory.toPath(), PosixFileAttributeView::class.java)
}