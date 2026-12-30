package org.kimoteru.wallify.core.platform.managers.files

import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response

class JvmPhotoFileStoreTest {

    private val folder = createTempDirectory("wallify-files").toFile()

    @AfterTest
    fun deleteFolder() {
        folder.deleteRecursively()
    }

    @Test
    fun savedFileIsNeverOverwritten() {
        val names = List(3) {
            folder.freeFile("Jane-lake.jpg").also { file -> file.writeText("picture") }.name
        }

        assertEquals(listOf("Jane-lake.jpg", "Jane-lake (2).jpg", "Jane-lake (3).jpg"), names)
    }

    @Test
    fun savedFileIsFoundByItsNameUntilItIsDeleted() = runBlocking<Unit> {
        val home = System.setProperty("user.home", folder.path)
        try {
            val store = JvmPhotoFileStore(
                desktop = lazy { error("Not opened here") },
                dispatchers = AppDispatchersImpl()
            )
            val picture = File(folder, "cached").apply { writeText("picture") }
            assertNull(store.find("Jane-lake.jpg"))

            val location = assertIs<Response.Success<String>>(store.save(picture.path, "Jane-lake.jpg")).data
            assertEquals(location, store.find("Jane-lake.jpg"))

            File(location).delete()
            assertNull(store.find("Jane-lake.jpg"))
        } finally {
            System.setProperty("user.home", home)
        }
    }

    /** A full disk or a closed app must not leave a file that is later taken for the whole photo. */
    @Test
    fun halfWrittenFileNeverGetsTheName() {
        val target = File(folder, "Jane-lake.jpg")

        assertFailsWith<IOException> {
            target.writeWhole { part ->
                part.writeText("half")
                assertFalse(target.exists())
                throw IOException("No space left")
            }
        }

        assertEquals(emptyList(), folder.list()?.toList())
    }

    @Test
    fun leftoverOfAKilledSaveIsNotAPhotoAndDoesNotBlockANewOne() = runBlocking<Unit> {
        val home = System.setProperty("user.home", folder.path)
        try {
            val store = JvmPhotoFileStore(
                desktop = lazy { error("Not opened here") },
                dispatchers = AppDispatchersImpl()
            )
            val downloads = File(folder, "Downloads/Wallify").apply { mkdirs() }
            File(downloads, "Jane-lake.jpg.part").writeText("half")
            val picture = File(folder, "cached").apply { writeText("picture") }
            assertNull(store.find("Jane-lake.jpg"))

            val location = assertIs<Response.Success<String>>(store.save(picture.path, "Jane-lake.jpg")).data

            assertEquals("picture", File(location).readText())
            assertEquals(listOf("Jane-lake.jpg"), downloads.list()?.toList())
        } finally {
            System.setProperty("user.home", home)
        }
    }

    /** Linux has no command for it, so the folder is opened instead, and here there is nothing to open it with. */
    @Test
    fun folderThatCannotBeOpenedIsAnError() = runBlocking<Unit> {
        val system = System.setProperty("os.name", "Linux")
        try {
            val store = JvmPhotoFileStore(
                desktop = lazy { error("The system has no desktop support") },
                dispatchers = AppDispatchersImpl()
            )

            assertIs<Response.Error>(store.reveal(File(folder, "lake.jpg").path))
        } finally {
            System.setProperty("os.name", system)
        }
    }

    @Test
    fun fileIsShownInItsFolderByTheSystem() {
        val file = File("/tmp/my photos/lake.jpg")

        assertEquals(listOf("open", "-R", file.absolutePath), revealCommand("Mac OS X", file))
        assertEquals(listOf("explorer.exe", "/select,", file.absolutePath), revealCommand("Windows 11", file))
        assertNull(revealCommand("Linux", file))
    }
}