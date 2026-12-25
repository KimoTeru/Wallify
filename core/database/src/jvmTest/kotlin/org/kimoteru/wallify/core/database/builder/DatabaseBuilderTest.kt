package org.kimoteru.wallify.core.database.builder

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.database.AppDatabase
import org.kimoteru.wallify.core.database.entity.ListEntryEntity

class DatabaseBuilderTest {

    private val directory: File = createTempDirectory("wallify-database").toFile()
    private val file = directory.resolve(AppDatabase.FILE_NAME)

    @AfterTest
    fun deleteDirectory() {
        directory.deleteRecursively()
    }

    /** The database holds only a copy of the backend's data, so another schema starts it anew. */
    @Test
    fun databaseOfAnotherSchemaIsCreatedAnew() = runTest {
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        connection.execSQL("CREATE TABLE list_entry (old TEXT)")
        connection.execSQL("PRAGMA user_version = 99")
        connection.close()

        val database = open()
        database.listDao().insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "a")))

        assertEquals(1, database.listDao().countEntries("list"))
        database.close()
    }

    /** The version is the same until the release, so the changed tables are told only by their hash. */
    @Test
    fun databaseWithChangedTablesOfTheSameVersionIsCreatedAnew() = runTest {
        val old = open()
        old.listDao().insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "old")))
        old.close()

        val connection = BundledSQLiteDriver().open(file.absolutePath)
        connection.execSQL("ALTER TABLE list_entry RENAME COLUMN itemId TO oldId")
        connection.execSQL("UPDATE room_master_table SET identity_hash = 'old'")
        connection.close()

        val database = open()
        assertEquals(0, database.listDao().countEntries("list"))

        database.listDao().insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "new")))
        assertEquals(1, database.listDao().countEntries("list"))
        database.close()
    }

    @Test
    fun savedDataSurvivesARestart() = runTest {
        val first = open()
        first.listDao().insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "a")))
        first.close()

        val second = open()

        assertEquals(1, second.listDao().countEntries("list"))
        second.close()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.open(): AppDatabase = Room.databaseBuilder<AppDatabase>(name = file.absolutePath)
        .buildDatabase(FakeAppDispatchers(UnconfinedTestDispatcher(testScheduler)))

    private class FakeAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
        override val io: CoroutineDispatcher = dispatcher
        override val main: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val unconfined: CoroutineDispatcher = dispatcher
    }
}