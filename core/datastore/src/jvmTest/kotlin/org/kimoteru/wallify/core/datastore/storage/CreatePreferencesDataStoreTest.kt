package org.kimoteru.wallify.core.datastore.storage

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class CreatePreferencesDataStoreTest {

    private val directory: File = createTempDirectory("wallify-datastore").toFile()

    @AfterTest
    fun deleteDirectory() {
        directory.deleteRecursively()
    }

    @Test
    fun corruptedFileReadsAsEmptyAndAcceptsNewValues() = runTest {
        val file = directory.resolve(PREFERENCES_FILE_NAME)
        file.writeBytes(ByteArray(64) { 0xFF.toByte() })
        val key = stringPreferencesKey("key")
        val dataStore = createPreferencesDataStore(file.absolutePath)

        assertEquals(emptyPreferences(), dataStore.data.first())

        dataStore.edit { preferences -> preferences[key] = "value" }

        assertEquals("value", dataStore.data.first()[key])
    }
}