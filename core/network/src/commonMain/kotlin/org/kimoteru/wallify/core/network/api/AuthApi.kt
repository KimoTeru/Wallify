package org.kimoteru.wallify.core.network.api

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import org.kimoteru.wallify.core.common.extensions.Space
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.auth.AuthorizationRedirect
import org.kimoteru.wallify.core.network.config.ApiCredentials
import org.kimoteru.wallify.core.network.config.OAUTH_BASE_URL
import org.kimoteru.wallify.core.network.model.response.auth.TokenResponse
import org.kimoteru.wallify.core.network.response.executeRequest
import org.koin.core.annotation.Singleton

/**
 * User authorization (OAuth, authorization code flow): the user signs in on a backend page in the browser, the
 * backend redirects to the redirect address with a code, the code is exchanged for a token that never expires.
 * The redirect address belongs to the platform that receives it, so every call takes it as an argument.
 * The secret key goes only into the token request.
 */
@Singleton
class AuthApi(
    private val client: HttpClient,
    private val credentials: ApiCredentials
) {

    /** Address of the page where the user signs in and grants every permission in [OAUTH_SCOPES]. */
    fun getAuthorizationUrl(
        redirectUri: String,
        state: String
    ): String {
        return URLBuilder(OAUTH_BASE_URL + AUTHORIZE_PATH).apply {
            parameters.append(OAuthField.CLIENT_ID, credentials.accessKey)
            parameters.append(OAuthField.REDIRECT_URI, redirectUri)
            parameters.append(OAuthField.RESPONSE_TYPE, RESPONSE_TYPE_CODE)
            parameters.append(OAuthField.SCOPE, OAUTH_SCOPES.joinToString(String.Space))
            parameters.append(OAuthField.STATE, state)
        }.buildString()
    }

    /**
     * Reads the address the browser was redirected to. Returns `null` when it is not [redirectUri] or does not carry
     * the [state] of this sign-in: it is not an answer to it, and anybody could have opened it.
     */
    fun parseRedirect(
        url: String,
        redirectUri: String,
        state: String
    ): AuthorizationRedirect? {
        val isReturnAddress = url.substringBefore('#').substringBefore('?') == redirectUri
        // A broken escape in a foreign link throws; such a link is no answer, so the failure does not matter.
        val parameters = runCatching { Url(url).parameters }.getOrNull()
        val isAnswer = isReturnAddress && parameters?.get(OAuthField.STATE) == state

        return if (isAnswer) parameters.toRedirect() else null
    }

    /** The code of a granted access, otherwise the reason of the refusal. */
    private fun Parameters.toRedirect(): AuthorizationRedirect {
        val code = get(OAuthField.CODE)?.nullIfBlank()
        val reason = get(OAuthField.ERROR_DESCRIPTION)?.nullIfBlank()
            ?: get(OAuthField.ERROR)?.nullIfBlank()
            ?: DEFAULT_DENIED_REASON

        return if (code != null) {
            AuthorizationRedirect.Granted(code = code)
        } else {
            AuthorizationRedirect.Denied(reason = reason)
        }
    }

    /** Exchanges the code of a granted access for a token; the only request that carries the secret key. */
    suspend fun requestToken(code: String, redirectUri: String): Response<TokenResponse> {
        return executeRequest {
            client.post(OAUTH_BASE_URL + TOKEN_PATH) {
                setBody(
                    formContent(
                        OAuthField.CLIENT_ID to credentials.accessKey,
                        OAuthField.CLIENT_SECRET to credentials.secretKey,
                        OAuthField.REDIRECT_URI to redirectUri,
                        OAuthField.CODE to code,
                        OAuthField.GRANT_TYPE to GRANT_TYPE_AUTHORIZATION_CODE
                    )
                )
            }
        }
    }
}

/** Names of the fields of the sign-in, in the address of the pages and in the token request. */
private object OAuthField {
    /** The key that names the app. */
    const val CLIENT_ID = "client_id"

    /** The secret key of the app. */
    const val CLIENT_SECRET = "client_secret"

    /** Where the browser returns with the answer. */
    const val REDIRECT_URI = "redirect_uri"

    /** Which flow of the sign-in is asked. */
    const val RESPONSE_TYPE = "response_type"

    /** The permissions asked from the user. */
    const val SCOPE = "scope"

    /** The one-time code of a granted access. */
    const val CODE = "code"

    /** What is exchanged for the token. */
    const val GRANT_TYPE = "grant_type"

    /** Short name of a refusal. */
    const val ERROR = "error"

    /** Text of a refusal. */
    const val ERROR_DESCRIPTION = "error_description"

    /** The mark of one sign-in: sent to the authorization page and returned by it with the answer. */
    const val STATE = "state"
}

/** The page where the user grants the access, after the OAuth address. */
private const val AUTHORIZE_PATH = "authorize"

/** The endpoint that gives the token, after the OAuth address. */
private const val TOKEN_PATH = "token"

/** Asks to answer the sign-in with a code, not with a token. */
private const val RESPONSE_TYPE_CODE = "code"

/** Says that the token is asked in exchange for a code. */
private const val GRANT_TYPE_AUTHORIZATION_CODE = "authorization_code"

/** The reason of a refusal that came without one. */
private const val DEFAULT_DENIED_REASON = "access_denied"

/**
 * Only the permissions the screens use; the user sees the list on the authorization page. `write_photos` is needed by
 * [PhotosApi.updatePhoto]; a session from before it was asked for has to sign in again to change a photo.
 */
private val OAUTH_SCOPES = listOf(
    "public",
    "read_user",
    "write_user",
    "read_photos",
    "write_photos",
    "read_collections",
    "write_collections"
)