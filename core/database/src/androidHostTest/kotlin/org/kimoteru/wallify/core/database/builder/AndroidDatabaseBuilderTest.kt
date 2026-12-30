package org.kimoteru.wallify.core.database.builder

import android.app.Application
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.database.AppDatabase
import org.kimoteru.wallify.core.database.entity.ListEntryEntity
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AndroidDatabaseBuilderTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    /** A fresh phone has no directory for databases yet. */
    @Test
    fun databaseIsMadeWhereAndroidKeepsDatabases() = runBlocking {
        val file = context.getDatabasePath(AppDatabase.FILE_NAME)
        assertFalse(file.exists())

        val database = AndroidDatabaseBuilder(context).builder().setDriver(AndroidSQLiteDriver()).build()
        try {
            database.listDao().insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "a")))
        } finally {
            database.close()
        }

        assertTrue(file.exists())
    }
}