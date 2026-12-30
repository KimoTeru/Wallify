package org.kimoteru.wallify.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.flatMap
import org.kimoteru.wallify.core.common.response.map
import org.kimoteru.wallify.core.common.response.onSuccess
import org.kimoteru.wallify.core.common.response.responseOf
import org.kimoteru.wallify.core.common.response.toErrorResponse
import org.kimoteru.wallify.core.data.remote.AuthRemoteDataSource
import org.kimoteru.wallify.core.data.session.AuthStateSource
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.SessionRepository
import org.kimoteru.wallify.core.model.auth.AuthorizationRedirect
import org.kimoteru.wallify.core.platform.managers.auth.AuthBrowser
import org.kimoteru.wallify.core.platform.managers.auth.ReturnAddressBusyException
import org.koin.core.annotation.Singleton

/** [AuthRepository] that signs in through the system browser and keeps the token in the session. */
@Singleton
class AuthRepositoryImpl(
    private val authRemoteDataSource: AuthRemoteDataSource,
    private val authBrowser: AuthBrowser,
    private val sessionRepository: SessionRepository,
    private val dispatchers: AppDispatchers,
    private val states: AuthStateSource
) : AuthRepository {

    override val isSignedIn: Flow<Boolean> = sessionRepository.authToken
        .mapDistinctBy { token -> !token.isNullOrBlank() }

    override suspend fun signIn(): Response<Boolean> = withContext(dispatchers.io) {
        val redirectUri = authBrowser.redirectUri
        val state = states.next()
        val authorizationUrl = authRemoteDataSource.getAuthorizationUrl(redirectUri = redirectUri, state = state)
        val parse = { url: String -> authRemoteDataSource.parseRedirect(url, redirectUri, state) }

        awaitRedirect(authorizationUrl) { url -> parse(url) != null }
            .flatMap { redirectedTo ->
                when (val redirect = redirectedTo?.let(parse)) {
                    is AuthorizationRedirect.Granted -> exchangeCode(redirect.code, redirectUri)
                    is AuthorizationRedirect.Denied, null -> Response.Success(false)
                }
            }
    }

    override suspend fun signOut(): Unit = withContext(dispatchers.io) {
        sessionRepository.clear()
    }

    /** The answer from the browser; a taken return address is an error the screen can tell from the others. */
    private suspend fun awaitRedirect(
        authorizationUrl: String,
        isAnswer: (String) -> Boolean
    ): Response<String?> = responseOf {
        try {
            Response.Success(authBrowser.open(authorizationUrl, isAnswer))
        } catch (error: ReturnAddressBusyException) {
            val code = ResponseError.RETURN_ADDRESS_BUSY_CODE
            ResponseError(message = error.message.orEmpty(), code = code).toErrorResponse()
        }
    }.flatMap { it }

    /** Turns the code of a granted access into the token of the new session. */
    private suspend fun exchangeCode(code: String, redirectUri: String): Response<Boolean> {
        return authRemoteDataSource.requestToken(code = code, redirectUri = redirectUri)
            .onSuccess { token -> sessionRepository.updateAuthToken(token) }
            .map { true }
    }
}