package org.kimoteru.wallify.core.domain.repository

import kotlinx.coroutines.flow.Flow

/** Stores the signed-in user's OAuth access token. Null means the app acts as an anonymous client. */
interface SessionRepository {
    /** The token of the current session, follows sign-in and sign-out. */
    val authToken: Flow<String?>

    /** Saves the token after a sign-in. */
    suspend fun updateAuthToken(token: String?)

    /** Forgets the session. */
    suspend fun clear()
}