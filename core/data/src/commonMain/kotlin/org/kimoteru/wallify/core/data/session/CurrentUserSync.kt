package org.kimoteru.wallify.core.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.user.User

/**
 * The loading of the signed-in user that [SignedInUser] owns: a separate class only so it is tested without the
 * database. [refresh] loads the user into the database, [clear] removes it.
 *
 * It follows the `Authorization` of [SessionSignals.headersCollector], not the stored token: the user is requested only
 * once the HTTP client really sends the new token, otherwise the request would go out with the old one and fail.
 * A new token loads the user, a missing token clears it once the storage has none either (a sign-out).
 * Any other failure goes to [loadError] and the load is repeated when the connection returns after a drop or the user
 * asks for it ([retry]). A 401 is not a failure here: `SessionExpiryHandler` ends the session.
 */
internal class CurrentUserSync(
    private val signals: SessionSignals,
    private val refresh: suspend (authorization: String) -> Response<User>,
    private val clear: () -> Unit
) {

    /** Why the last load failed, `null` while there is no failure. */
    val loadError: StateFlow<ResponseError?>
        field = MutableStateFlow<ResponseError?>(null)

    /** Repeats the user asked for; conflated: several presses while the load waits are one more load. */
    private val retryRequests = Channel<Unit>(Channel.CONFLATED)

    /** Follows the token in [scope] for as long as that lives. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            signals.headersCollector.headersFlow
                .mapDistinctBy { headers -> headers.authorization }
                .collectLatest { authorization ->
                    loadError.value = null
                    if (authorization == null) {
                        clearUserIfSignedOut()
                    } else {
                        loadUser(authorization)
                    }
                }
        }
    }

    /** Repeats a failed load; does nothing without one. */
    fun retry() {
        if (loadError.value != null) retryRequests.trySend(Unit)
    }

    /**
     * The client starts without a token and gets it from the storage a moment later, so "no token" alone does not
     * mean a sign-out. Only when the storage holds no token either is the session over; otherwise the saved user stays,
     * and the app opens with it even without a connection.
     */
    private suspend fun clearUserIfSignedOut() {
        if (signals.session.authToken.first().isNullOrBlank()) clear()
    }

    /** Loads the user of [authorization], again after every failure once there is a reason to. */
    private suspend fun loadUser(authorization: String) {
        var isFailed = isLoadFailedAfterAttempt(authorization)
        while (isFailed) {
            awaitReasonToRepeat()
            isFailed = isLoadFailedAfterAttempt(authorization)
        }
    }

    /** One attempt to load the user; `true` when it has failed in a way worth repeating, shown in [loadError]. */
    private suspend fun isLoadFailedAfterAttempt(authorization: String): Boolean {
        loadError.value = null

        return when (val response = refresh(authorization)) {
            is Response.Success -> false

            is Response.Error -> {
                // The client has already reported the rejected token, and the session is ending: nothing to show.
                val isWorthRepeating = !response.errorData.isUnauthorized
                if (isWorthRepeating) loadError.value = response.errorData
                isWorthRepeating
            }
        }
    }

    /** Holds the next attempt until the connection returns after a drop or the user asks for a repeat. */
    private suspend fun awaitReasonToRepeat() {
        // A repeat asked for before this failure is not an answer to it.
        retryRequests.tryReceive()

        // Waits for the next return of the connection (an offline start and a failure while online both end
        // there) or for the user's repeat.
        merge(
            signals.connectivityRepository.isOnline
                .dropWhile { isOnline -> isOnline }
                .filter { isOnline -> isOnline }
                .map { },
            retryRequests.receiveAsFlow()
        ).first()
    }
}