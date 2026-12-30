package org.kimoteru.wallify.core.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.SessionRepository

/**
 * Wipes [SavedUserData] when the session ends.
 *
 * It follows the stored token, so every way out is covered at once: signing out, an expired session (401) and a token
 * removed by anything else. It also runs at the start of an app that has no session, which is cheap and finishes a
 * wipe that an earlier run was stopped in. At the start it also drops the data that is too old.
 *
 * The changes still on their way are stopped first ([AccountChanges]): an answer that arrives later is not written.
 */
class SessionDataCleaner(
    private val session: SessionRepository,
    private val savedData: SavedUserData,
    private val changes: AccountChanges,
    private val scope: CoroutineScope
) {

    /** Watches the session while the cleaner is started. */
    private var job: Job? = null

    /** Starts to follow the session; a second call does nothing. */
    fun start() {
        if (job?.isActive != true) {
            job = scope.launch { followSession() }
        }
    }

    /** Stops following the session. */
    fun stop() {
        job?.cancel()
        job = null
    }

    /** Stops the running changes and erases everything saved about the user. */
    suspend fun clearAll() {
        changes.cancel()
        savedData.wipe()
    }

    /** Drops the old data once, then wipes every time there is no session. */
    private suspend fun followSession() {
        savedData.pruneStale()
        session.authToken
            .mapDistinctBy { token -> !token.isNullOrBlank() }
            .collect { isSignedIn ->
                if (!isSignedIn) clearAll()
            }
    }
}