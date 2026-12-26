package org.kimoteru.wallify.core.database

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.database.builder.DatabaseBuilder
import org.kimoteru.wallify.core.database.entity.ListEntryEntity

/** The database of the app itself, only in a home of its own. */
class DatabaseModuleTest {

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
    fun everyDaoWorksWithTheFileOfTheApp() = runTest {
        val module = DatabaseModule()
        val database = module.appDatabase(DatabaseBuilder(), AppDispatchersImpl())

        module.listDao(database).insertEntries(listOf(ListEntryEntity(listKey = "list", position = 0, itemId = "a")))

        assertEquals(1, module.listDao(database).countEntries("list"))
        assertNull(module.photoDao(database).get("p1"))
        assertNull(module.userDao(database).getCurrent())
        assertNull(module.collectionDao(database).observe("c1").first())
        assertEquals(database.topicDao(), module.topicDao(database))
        assertEquals(database.statsDao(), module.statsDao(database))
        assertTrue(File(home, ".wallify/${AppDatabase.FILE_NAME}").isFile)
        database.close()
    }

    private companion object {
        const val HOME = "user.home"
    }
}