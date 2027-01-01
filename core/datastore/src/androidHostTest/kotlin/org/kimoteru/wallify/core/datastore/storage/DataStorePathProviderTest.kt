package org.kimoteru.wallify.core.datastore.storage

import android.app.Application
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DataStorePathProviderTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    /** The system empties the cache directory when it likes, and the session of the user would go with it. */
    @Test
    fun settingsLieAmongTheFilesOfTheAppAndNotInItsCache() {
        val file = File(AndroidDataStorePathProvider(context).producePath())

        assertEquals(context.filesDir.absoluteFile, file.parentFile)
        assertEquals(PREFERENCES_FILE_NAME, file.name)
    }
}