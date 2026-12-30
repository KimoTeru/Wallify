package org.kimoteru.wallify.core.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.SessionRepository

/**
 * It follows the stored token, so every way out is covered at once: signing out, an expired session (401) and a token
 * removed by anything else. It also runs at the start of an app that has no session, which is cheap and finishes a
 * wipe that an earlier run was stopped in.
 *
 * The changes still on their way are stopped first ([AccountChanges]): an answer that arrives later is not written.
 */
class SessionDataCleaner(
    private val session: SessionRepository,
    private val savedData: SavedUserData,
    private val changes: AccountChanges,
    private val scope: CoroutineScope
) {

    private var job: Job? = null

    fun start() {
        if (job?.isActive != true) {
            job = scope.launch { followSession() }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    suspend fun clearAll() {
        changes.cancel()
        savedData.wipe()
    }

    private suspend fun followSession() {
        savedData.pruneStale()
        session.authToken
            .mapDistinctBy { token -> !token.isNullOrBlank() }
            .collect { isSignedIn ->
                if (!isSignedIn) clearAll()
            }
    }
}