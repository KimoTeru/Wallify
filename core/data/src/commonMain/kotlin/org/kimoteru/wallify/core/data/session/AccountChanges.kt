package org.kimoteru.wallify.core.data.session

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import org.koin.core.annotation.Singleton

/**
 * The changes of the signed-in account that are on their way: a request to the backend together with its database
 * write. They run in the scope of the app, so a closed screen does not leave the database with what the backend no
 * longer has, and the end of the session cancels them ([cancel]), so none writes after the data is wiped.
 */
@Singleton
class AccountChanges(private val scope: CoroutineScope) {

    /** The parent of the running changes: it tells them apart from the other work of the app. */
    private val running = SupervisorJob(scope.coroutineContext.job)

    /**
     * Runs [change] on [context] and waits for it. A caller that stops waiting does not stop it; a cancelled change
     * cancels the caller.
     */
    internal suspend fun <T> await(context: CoroutineContext, change: suspend () -> T): T =
        scope.async(context + running) { change() }.await()

    /** Stops the running changes and returns once none of them can write any more. */
    internal suspend fun cancel() {
        running.cancelChildren()
        running.children.toList().joinAll()
    }
}