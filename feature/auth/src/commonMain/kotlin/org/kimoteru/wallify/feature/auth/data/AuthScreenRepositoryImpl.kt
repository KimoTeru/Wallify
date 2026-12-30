package org.kimoteru.wallify.feature.auth.data

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.feature.auth.domain.AuthScreenRepository
import org.koin.core.annotation.Factory

@Factory
internal class AuthScreenRepositoryImpl(
    private val authRepository: AuthRepository
) : AuthScreenRepository {

    override suspend fun signIn(): Response<Boolean> = authRepository.signIn()
}