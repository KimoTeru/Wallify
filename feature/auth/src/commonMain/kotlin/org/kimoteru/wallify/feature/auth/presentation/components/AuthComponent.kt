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

/** What the sign-in screen may ask of its component. */
interface AuthComponent : BaseComponent<UiState, UiEvent>

/**
 * Starts the sign-in in the browser and shows that it is waiting. The screen never leaves by itself: once the
 * token is kept, the root graph sees the signed-in user and replaces this screen (`code/navigation.md`).
 */
@Factory
class AuthLogic(
    private val repository: AuthScreenRepository
) : BaseLogic<UiState, UiEvent, AuthNavigationEvent>() {

    /** The sign-in that waits for the browser; kept to cancel it and not to start a second one. */
    private var signInJob: Job? = null

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.SignIn -> signIn()
            is UiEvent.CancelSignIn -> signInJob?.cancel()
        }
    }

    /** Starts the sign-in unless one is already waiting. */
    private fun signIn() {
        val isWaiting = signInJob?.isActive == true
        if (!isWaiting) signInJob = coroutineScope.launch { awaitSignIn() }
    }

    /** Waits for the browser and shows a failure; the waiting state is removed even on a cancel. */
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

    /** Switches the screen between the sign-in button and the waiting for the browser. */
    private fun updateIsSigningIn(isSigningIn: Boolean) {
        uiState.update { it.copy(isSigningIn = isSigningIn) }
    }
}

/** The sign-in screen goes nowhere by itself, so it has no events of its own. */
sealed interface AuthNavigationEvent : BaseNavigationEvent