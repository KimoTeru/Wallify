package org.kimoteru.wallify.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.database.entity.UserEntity

/** The saved users, the signed-in one among them. */
@Dao
interface UserDao {
    /** Saves one user over its old row. */
    @Upsert
    suspend fun upsert(user: UserEntity)

    /** Saves the users of a list over their old rows. */
    @Upsert
    suspend fun upsertAll(users: List<UserEntity>)

    /** The saved rows of [ids], to compare a new answer with them. */
    @Query("SELECT * FROM user WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<UserEntity>

    /** The saved profile by its name, in any letter case. */
    @Query("SELECT * FROM user WHERE username = :username COLLATE NOCASE LIMIT 1")
    suspend fun getByUsername(username: String): UserEntity?

    /** The profile for its screen, emitted again on every change. */
    @Query("SELECT * FROM user WHERE username = :username COLLATE NOCASE LIMIT 1")
    fun observeByUsername(username: String): Flow<UserEntity?>

    /** The signed-in user, emitted again on every change; `null` without one. */
    @Query("SELECT * FROM user WHERE isCurrent = 1 LIMIT 1")
    fun observeCurrent(): Flow<UserEntity?>

    /** The signed-in user as saved now. */
    @Query("SELECT * FROM user WHERE isCurrent = 1 LIMIT 1")
    suspend fun getCurrent(): UserEntity?

    /** Called after the new current user is saved, so the flow behind [observeCurrent] never goes empty in between. */
    @Query("UPDATE user SET isCurrent = 0 WHERE id != :id AND isCurrent = 1")
    suspend fun unmarkCurrentExcept(id: String)

    /** Removes the signed-in user on sign-out. */
    @Query("DELETE FROM user WHERE isCurrent = 1")
    suspend fun deleteCurrent()

    /** The list in its order; a user repeated on two pages comes once (`ListDao.countItems`). */
    @Query(
        "SELECT user.* FROM list_entry INNER JOIN user ON user.id = list_entry.itemId " +
            "WHERE list_entry.listKey = :listKey GROUP BY list_entry.itemId ORDER BY MIN(list_entry.position) ASC"
    )
    fun pagingSource(listKey: String): PagingSource<Int, UserEntity>

    /** Drops the users that no saved list holds any more; the signed-in user stays. */
    @Query("DELETE FROM user WHERE isCurrent = 0 AND id NOT IN (SELECT itemId FROM list_entry)")
    suspend fun deleteUnlisted()

    /** Empties the table when the session ends. */
    @Query("DELETE FROM user")
    suspend fun deleteAll()
}