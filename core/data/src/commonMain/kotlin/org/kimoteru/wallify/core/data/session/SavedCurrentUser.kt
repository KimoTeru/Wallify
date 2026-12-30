package org.kimoteru.wallify.core.data.session

import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheTtl
import org.kimoteru.wallify.core.data.cache.ItemKeys
import org.kimoteru.wallify.core.data.cache.ignoringFailure
import org.kimoteru.wallify.core.database.dao.UserDao
import org.kimoteru.wallify.core.database.entity.toDomain
import org.kimoteru.wallify.core.datastore.prefs.DataStorePrefs
import org.kimoteru.wallify.core.model.user.User
import org.koin.core.annotation.Singleton

@Singleton
class SavedCurrentUser(
    private val userDao: UserDao,
    private val preferences: DataStorePrefs,
    private val cache: BackendCache
) {

    val user: Flow<User?> = userDao.observeCurrent().map { entity -> entity?.toDomain() }

    /**
     * The saved user, if it need not be asked for: saved for the session of [authorization] and loaded less than
     * [CacheTtl.Item] ago, or older with no place left in the hourly budget of the background. `null` means "load",
     * and the request is already counted.
     */
    internal suspend fun upToDate(authorization: String): User? = userDao.getCurrent()
        ?.takeIf { preferences.getNullable(sessionKey) == authorization.sessionId() }
        ?.takeUnless { saved ->
            cache.loader.tryTakeLoad(ItemKeys.user(saved.username), CacheTtl.Item, hasSaved = true)
        }
        ?.toDomain()

    /**
     * The answer of `/me` is the full profile, so it also counts as the load of that user: the own profile does not ask
     * for the same user once more.
     */
    internal suspend fun saveLoaded(user: User, authorization: String) {
        update(user)
        cache.loader.markLoaded(ItemKeys.user(user.username))
        ignoringFailure { preferences.save(sessionKey, authorization.sessionId()) }
    }

    internal suspend fun update(user: User) {
        ignoringFailure { cache.store.saveCurrentUser(user) }
    }

    /** A failing write is ignored: the sign-out empties the whole table anyway. */
    internal suspend fun delete() {
        ignoringFailure { userDao.deleteCurrent() }
        ignoringFailure { preferences.remove(sessionKey) }
    }

    /** Only tells sessions apart, so a hash and not the token itself: the token is not kept twice. */
    private fun String.sessionId(): Int = hashCode()

    private companion object {
        val sessionKey = intPreferencesKey("current_user_session")
    }
}