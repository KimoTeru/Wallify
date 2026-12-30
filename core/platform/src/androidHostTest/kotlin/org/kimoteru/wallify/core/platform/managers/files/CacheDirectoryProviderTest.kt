package org.kimoteru.wallify.core.platform.managers.files

import android.app.Application
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CacheDirectoryProviderTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    @Test
    fun cacheHasADirectoryOfItsOwnThatTheSystemMayEmpty() {
        val directory = AndroidCacheDirectoryProvider(context).directory().toFile()

        assertTrue(directory.isDirectory)
        assertEquals(File(context.cacheDir.absoluteFile, "wallify-cache"), directory)
    }

    @Test
    fun directoryTheSystemHasEmptiedIsMadeAnew() {
        val provider = AndroidCacheDirectoryProvider(context)
        val directory: File = provider.directory().toFile()
        directory.deleteRecursively()

        provider.directory()

        assertTrue(directory.isDirectory)
    }
}