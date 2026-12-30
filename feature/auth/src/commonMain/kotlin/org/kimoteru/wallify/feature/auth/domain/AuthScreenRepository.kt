package org.kimoteru.wallify.feature.auth.domain

import org.kimoteru.wallify.core.common.response.Response

/** Data of the sign-in screen: the sign-in with the user's account. */
interface AuthScreenRepository {

    /**
     * Opens the authorization page in the browser and waits for the user; cancel the caller to stop waiting.
     * `Success(false)` when the user declined or did not come back in time.
     */
    suspend fun signIn(): Response<Boolean>
}