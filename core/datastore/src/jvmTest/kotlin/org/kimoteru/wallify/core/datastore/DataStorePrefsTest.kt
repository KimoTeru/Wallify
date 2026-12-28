package org.kimoteru.wallify.core.datastore

import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefsImpl
import org.kimoteru.wallify.core.datastore.storage.DataStorePathProvider

/** The real file in a home of its own: what is written is there after a restart of the app. */
class DataStorePrefsTest {

    private val realHome: String = System.getProperty(HOME)
    private val home: File = createTempDirectory("wallify-home").toFile().also { home ->
        System.setProperty(HOME, home.absolutePath)
    }

    @AfterTest
    fun returnHome() {
        System.setProperty(HOME, realHome)
        home.deleteRecursively()
    }

    @Test
    fun valueIsKeptInTheDirectoryOfTheAppUntilItIsRemoved() = runTest {
        val prefs = DataStorePrefsImpl(DataStoreModule().preferencesDataStore(DataStorePathProvider()))
        assertEquals("default", prefs.get(Key, defValue = "default"))
        assertNull(prefs.getNullable(Key))

        prefs.save(Key, "saved")

        assertEquals("saved", prefs.get(Key, defValue = "default"))
        assertEquals("saved", prefs.getNullable(Key))
        assertEquals("saved", prefs.getFlow(Key, defValue = "default").first())
        assertEquals("saved", prefs.getNullableFlow(Key).first())
        assertTrue(File(home, ".wallify/wallify.preferences_pb").isFile)

        prefs.remove(Key)
        assertEquals("default", prefs.getFlow(Key, defValue = "default").first())
        assertNull(prefs.getNullableFlow(Key).first())
    }

    private companion object {
        const val HOME = "user.home"
        val Key = stringPreferencesKey("key")
    }
}