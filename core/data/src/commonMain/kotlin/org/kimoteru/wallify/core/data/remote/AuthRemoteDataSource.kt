package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.auth.AuthorizationRedirect

/** The sign-in requests of the backend, what the sign-in repository needs from `AuthApi`. */
interface AuthRemoteDataSource {

    /** The page the user signs in on; the answer comes to [redirectUri] with the same [state]. */
    fun getAuthorizationUrl(
        redirectUri: String,
        state: String
    ): String

    /** The answer in [url], or `null` when it is not an answer to the sign-in with this [state]. */
    fun parseRedirect(
        url: String,
        redirectUri: String,
        state: String
    ): AuthorizationRedirect?

    /** Exchanges the authorization code for the access token. */
    suspend fun requestToken(code: String, redirectUri: String): Response<String>
}