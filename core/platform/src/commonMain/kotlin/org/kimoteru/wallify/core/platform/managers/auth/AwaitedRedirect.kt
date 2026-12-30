package org.kimoteru.wallify.core.platform.managers.auth

import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** The waiting of one sign-in for its redirect, the same on both platforms. */
internal class AwaitedRedirect(
    private val isAnswer: (String) -> Boolean
) {

    /** The accepted redirect address, once it has arrived. */
    private val address = CompletableDeferred<String>()

    /**
     * Takes an address that came to the app. [reply] learns first whether it is the answer of this sign-in,
     * so the sender can be answered before the waiting ends.
     */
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
        /** How long the user has to sign in on the page of the backend. */
        val WAIT_TIMEOUT = 5.minutes
    }
}