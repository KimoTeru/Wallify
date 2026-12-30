package org.kimoteru.wallify.core.platform.managers.auth

import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

internal class AwaitedRedirect(
    private val isAnswer: (String) -> Boolean
) {

    private val address = CompletableDeferred<String>()

    /** [reply] learns first whether [url] is the answer, so the sender can be answered before the waiting ends. */
    fun offer(
        url: String,
        reply: (isAccepted: Boolean) -> Unit = {}
    ) {
        val isAccepted = isAnswer(url)
        reply(isAccepted)
        if (isAccepted) address.complete(url)
    }

    /** The accepted address, or `null` when the user did not come back in time. */
    suspend fun await(): String? = withTimeoutOrNull(WAIT_TIMEOUT) { address.await() }

    private companion object {
        val WAIT_TIMEOUT = 5.minutes
    }
}