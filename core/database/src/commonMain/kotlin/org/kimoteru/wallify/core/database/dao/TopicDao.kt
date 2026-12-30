package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.database.entity.TopicEntity

/** The saved topics; their order in a list is kept by [ListDao]. */
@Dao
interface TopicDao {
    /** Saves one topic over its old row. */
    @Upsert
    suspend fun upsert(topic: TopicEntity)

    /** Saves the topics of a list over their old rows. */
    @Upsert
    suspend fun upsertAll(topics: List<TopicEntity>)

    /** The saved rows of [ids], to compare a new answer with them. */
    @Query("SELECT * FROM topic WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<TopicEntity>

    /** A topic is addressed by its id or its slug, the repository passes whichever the caller has. */
    @Query("SELECT * FROM topic WHERE id = :idOrSlug OR slug = :idOrSlug LIMIT 1")
    fun observeByIdOrSlug(idOrSlug: String): Flow<TopicEntity?>

    /** The list in its order; a topic repeated on two pages comes once (`ListDao.countItems`). */
    @Query(
        "SELECT topic.* FROM list_entry INNER JOIN topic ON topic.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC"
    )
    fun pagingSource(listKey: String): PagingSource<Int, TopicEntity>

    /** Drops the topics that no saved list holds any more (their lists were pruned). */
    @Query("DELETE FROM topic WHERE id NOT IN (SELECT itemId FROM list_entry)")
    suspend fun deleteUnlisted()

    /** Empties the table when the session ends. */
    @Query("DELETE FROM topic")
    suspend fun deleteAll()
}