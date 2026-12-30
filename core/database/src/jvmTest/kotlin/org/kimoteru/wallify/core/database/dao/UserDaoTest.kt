package org.kimoteru.wallify.core.database.dao

import androidx.room.useReaderConnection
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.database.inMemoryDatabase

class UserDaoTest {

    private val database = inMemoryDatabase()

    @AfterTest
    fun closeDatabase() = database.close()

    /** A login is looked up whatever its case, and that must not read the whole table. */
    @Test
    fun `the search by username uses its index`() = runTest {
        val plan = database.useReaderConnection { connection ->
            connection.usePrepared(USERNAME_SEARCH_PLAN) { statement ->
                statement.bindText(1, "jane")
                buildList { while (statement.step()) add(statement.getText(DETAIL_COLUMN)) }
            }
        }

        assertTrue(plan.any { step -> "index_user_username" in step }, "$plan")
    }

    private companion object {
        /** Repeats the query of `UserDao.getByUsername`: change them together. */
        const val USERNAME_SEARCH_PLAN =
            "EXPLAIN QUERY PLAN SELECT * FROM user WHERE username = ? COLLATE NOCASE LIMIT 1"

        const val DETAIL_COLUMN = 3
    }
}