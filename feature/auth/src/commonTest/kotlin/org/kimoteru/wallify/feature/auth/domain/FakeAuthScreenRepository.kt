package org.kimoteru.wallify.feature.auth.domain

import org.kimoteru.wallify.core.common.response.Response

class FakeAuthScreenRepository : AuthScreenRepository {

    var answer: suspend () -> Response<Boolean> = { Response.Success(true) }

    var signInCalls = 0
        private set

    override suspend fun signIn(): Response<Boolean> {
        signInCalls++

        return answer()
    }
}