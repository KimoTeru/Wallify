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
 * A change is a request to the backend together with its database write. It runs in the scope of the app, so a closed
 * screen does not leave the database with what the backend no longer has, and the end of the session cancels it
 * ([cancel]), so none writes after the data is wiped.
 */
@Singleton
class AccountChanges(private val scope: CoroutineScope) {

    /** A parent of its own tells the running changes apart from the other work of the app. */
    private val running = SupervisorJob(scope.coroutineContext.job)

    /** A caller that stops waiting does not stop the change; a cancelled change cancels the caller. */
    internal suspend fun <T> await(context: CoroutineContext, change: suspend () -> T): T =
        scope.async(context + running) { change() }.await()

    /** Returns once none of the running changes can write any more. */
    internal suspend fun cancel() {
        running.cancelChildren()
        running.children.toList().joinAll()
    }
}