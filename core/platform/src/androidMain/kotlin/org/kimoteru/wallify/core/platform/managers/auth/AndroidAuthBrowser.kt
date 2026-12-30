package org.kimoteru.wallify.core.platform.managers.auth

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import org.koin.core.annotation.Singleton

/**
 * Opens the system browser. The redirect comes back as an app link (`wallify://oauth/callback`) that
 * `MainActivity` receives and passes to [AuthRedirectBus].
 */
@Singleton
class AndroidAuthBrowser(
    private val context: Context,
    private val redirectBus: AuthRedirectBus
) : AuthBrowser {

    override val redirectUri: String = REDIRECT_URI

    override suspend fun open(
        authorizationUrl: String,
        isAnswer: (String) -> Boolean
    ): String? {
        val redirect = AwaitedRedirect(isAnswer)
        redirectBus.pending = redirect

        try {
            val intent = Intent(Intent.ACTION_VIEW, authorizationUrl.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)

            return redirect.await()
        } finally {
            redirectBus.release(redirect)
        }
    }

    private companion object {
        /** The app link that `MainActivity` receives, the same as in the redirect URI list on the backend. */
        const val REDIRECT_URI = "wallify://oauth/callback"
    }
}