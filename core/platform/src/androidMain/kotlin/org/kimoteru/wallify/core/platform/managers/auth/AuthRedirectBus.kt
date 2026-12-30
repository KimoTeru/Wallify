package org.kimoteru.wallify.core.platform.managers.auth

import org.koin.core.annotation.Singleton

/**
 * Hands the address of the sign-in redirect from the activity (which the system opens through the app link)
 * to [AndroidAuthBrowser], which waits for it. An address that nobody waits for is dropped, nothing is kept.
 */
@Singleton
class AuthRedirectBus {

    /** The waiting of the current sign-in, `null` while there is none. */
    @Volatile
    internal var pending: AwaitedRedirect? = null

    /** Offers [url] to the current sign-in, which takes only its own answer. */
    fun publish(url: String) {
        pending?.offer(url)
    }

    /** Ends the waiting of [redirect]; a sign-in that has replaced it in the meantime goes on. */
    internal fun release(redirect: AwaitedRedirect) {
        if (pending === redirect) pending = null
    }
}