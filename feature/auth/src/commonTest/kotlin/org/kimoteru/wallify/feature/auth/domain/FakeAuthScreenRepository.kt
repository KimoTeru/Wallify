package org.kimoteru.wallify.feature.auth.domain

import org.kimoteru.wallify.core.common.response.Response

/** The sign-in of the screen in memory: a test sets the answer and counts the calls. */
class FakeAuthScreenRepository : AuthScreenRepository {

    /** Answer of the next sign-in; an immediate success unless a test sets another. */
    var answer: suspend () -> Response<Boolean> = { Response.Success(true) }

    /** How many times the sign-in was started. */
    var signInCalls = 0
        private set

    override suspend fun signIn(): Response<Boolean> {
        signInCalls++

        return answer()
    }
}