package org.kimoteru.wallify.core.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.onSuccess
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.remote.UserRemoteDataSource
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.koin.core.annotation.Singleton

/**
 * The signed-in user, kept in step with the session ([CurrentUserSync]) from the moment this is created: its state,
 * the failure of its load, the change of the profile and the sign-out.
 */
@Singleton
class SignedInUser(
    private val userRemoteDataSource: UserRemoteDataSource,
    private val saved: SavedCurrentUser,
    private val cache: BackendCache,
    private val changes: AccountChanges,
    private val scope: CoroutineScope,
    signals: SessionSignals
) {

    /** The signed-in user comes from the database, so the app opens with the user it saw last, even offline. */
    val currentUser: StateFlow<User?> =
        saved.user.stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = null)

    /** Loads the user for every new token and erases it after a sign-out. */
    private val sync = CurrentUserSync(signals = signals, refresh = ::refresh, clear = ::clear).also { it.start(scope) }

    /** Why the last load of the user failed, `null` while there is no failure. */
    val loadError: StateFlow<ResponseError?> = sync.loadError

    /** Repeats a failed load. */
    fun retryLoad() = sync.retry()

    /** Erases the signed-in user; the caller does not wait. */
    fun clear() {
        scope.launch { saved.delete() }
    }

    /** Changes the profile on the backend and saves the answer. */
    suspend fun update(params: UpdateUserParams): Response<User> = changes.await(cache.dispatchers.io) {
        userRemoteDataSource.updateCurrentUser(params = params).onSuccess { user -> saved.update(user) }
    }

    /**
     * Writes the answer into the database; [currentUser] follows from there. A saved user that is up to date for
     * [authorization] is not asked again, so a start of the app costs no request. A user saved for another session
     * (a sign-in, maybe into another account) is always loaded anew.
     */
    private suspend fun refresh(authorization: String): Response<User> = withContext(cache.dispatchers.io) {
        val shownUser = saved.upToDate(authorization)

        if (shownUser != null) Response.Success(shownUser) else load(authorization)
    }

    /** Asks the backend for the user of [authorization] and saves the answer. */
    private suspend fun load(authorization: String): Response<User> = userRemoteDataSource.getCurrentUser()
        .onSuccess { user -> saved.saveLoaded(user, authorization) }
}