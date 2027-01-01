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
import org.kimoteru.wallify.core.datastore.storage.JvmDataStorePathProvider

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
        val preferences = DataStorePrefsImpl(DataStoreModule().preferencesDataStore(JvmDataStorePathProvider()))
        assertEquals("default", preferences.get(Key, defValue = "default"))
        assertNull(preferences.getNullable(Key))

        preferences.save(Key, "saved")

        assertEquals("saved", preferences.get(Key, defValue = "default"))
        assertEquals("saved", preferences.getNullable(Key))
        assertEquals("saved", preferences.getFlow(Key, defValue = "default").first())
        assertEquals("saved", preferences.getNullableFlow(Key).first())
        assertTrue(File(home, ".wallify/wallify.preferences_pb").isFile)

        preferences.remove(Key)
        assertEquals("default", preferences.getFlow(Key, defValue = "default").first())
        assertNull(preferences.getNullableFlow(Key).first())
    }

    private companion object {
        const val HOME = "user.home"
        val Key = stringPreferencesKey("key")
    }
}