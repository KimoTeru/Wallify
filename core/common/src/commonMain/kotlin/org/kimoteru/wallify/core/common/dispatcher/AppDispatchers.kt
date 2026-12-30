package org.kimoteru.wallify.core.common.dispatcher

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Injectable dispatchers, so code stays testable. */
interface AppDispatchers {
    /** For blocking work with files and the network. */
    val io: CoroutineDispatcher

    /** For the thread that draws the screen. */
    val main: CoroutineDispatcher

    /** For calculations. */
    val default: CoroutineDispatcher

    /** Runs where it is called, without a switch of threads. */
    val unconfined: CoroutineDispatcher
}

/** The dispatchers of the coroutine library, what the running app uses. */
class AppDispatchersImpl : AppDispatchers {
    override val io: CoroutineDispatcher get() = Dispatchers.IO
    override val main: CoroutineDispatcher get() = Dispatchers.Main
    override val default: CoroutineDispatcher get() = Dispatchers.Default
    override val unconfined: CoroutineDispatcher get() = Dispatchers.Unconfined
}