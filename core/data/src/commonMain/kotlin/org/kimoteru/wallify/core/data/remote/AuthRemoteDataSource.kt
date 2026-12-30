package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.auth.AuthorizationRedirect

interface AuthRemoteDataSource {

    fun getAuthorizationUrl(
        redirectUri: String,
        state: String
    ): String

    /** `null` when [url] is not an answer to the sign-in with this [state]. */
    fun parseRedirect(
        url: String,
        redirectUri: String,
        state: String
    ): AuthorizationRedirect?

    suspend fun requestToken(code: String, redirectUri: String): Response<String>
}