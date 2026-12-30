package org.kimoteru.wallify.feature.auth.presentation.components

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.errors.AuthApiError
import org.kimoteru.wallify.feature.auth.domain.AuthScreenRepository
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiEvent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiState
import org.koin.core.annotation.Factory

interface AuthComponent : BaseComponent<UiState, UiEvent>

/**
 * The screen never leaves by itself: once the token is kept, the root graph sees the signed-in user and replaces this
 * screen (`code/navigation.md`).
 */
@Factory
class AuthLogic(
    private val repository: AuthScreenRepository
) : BaseLogic<UiState, UiEvent, AuthNavigationEvent>() {

    private var signInJob: Job? = null

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SignIn -> signIn()
            is UiEvent.CancelSignIn -> signInJob?.cancel()
        }
    }

    private fun signIn() {
        val isWaiting = signInJob?.isActive == true
        if (!isWaiting) signInJob = coroutineScope.launch { awaitSignIn() }
    }

    private suspend fun awaitSignIn() {
        updateIsSigningIn(true)

        try {
            // The repeat is a new sign-in with a new browser page: the code of the failed one is already used.
            handleResponse<Boolean, AuthApiError>(
                request = { repository.signIn() },
                onRetry = { signIn() }
            )
        } finally {
            updateIsSigningIn(false)
        }
    }

    private fun updateIsSigningIn(isSigningIn: Boolean) {
        uiState.update { it.copy(isSigningIn = isSigningIn) }
    }
}

/** The sign-in screen goes nowhere by itself, so it has no events of its own. */
sealed interface AuthNavigationEvent : BaseNavigationEvent