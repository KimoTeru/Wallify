package org.kimoteru.wallify.core.platform.managers.files

import android.app.Application
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The directory of downloaded files on Android: where it is and that it comes back. */
@RunWith(RobolectricTestRunner::class)
class CacheDirectoryProviderTest {

    /** The app of the test, its cache directory is the parent of the checked one. */
    private val context: Application = RuntimeEnvironment.getApplication()

    @Test
    fun cacheHasADirectoryOfItsOwnThatTheSystemMayEmpty() {
        val directory = CacheDirectoryProvider(context).directory().toFile()

        assertTrue(directory.isDirectory)
        assertEquals(File(context.cacheDir.absoluteFile, "wallify-cache"), directory)
    }

    @Test
    fun directoryTheSystemHasEmptiedIsMadeAnew() {
        val provider = CacheDirectoryProvider(context)
        val directory: File = provider.directory().toFile()
        directory.deleteRecursively()

        provider.directory()

        assertTrue(directory.isDirectory)
    }
}