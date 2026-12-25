package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import kotlin.test.Test
import org.kimoteru.wallify.feature.auth.presentation.components.AuthComponent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiEvent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiState
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthUi

@OptIn(ExperimentalTestApi::class)
class AuthScreenTest {

    private val events = RecordedEvents()

    @Test
    fun signInStarts() = screenTest(screen = { AuthUi(component = component(UiState())) }) {
        press("Sign in with Unsplash")

        events.assertNext(UiEvent.SignIn)
    }

    @Test
    fun waitingForTheBrowserCanBeCancelled() = screenTest(
        screen = { AuthUi(component = component(UiState(isSigningIn = true))) }
    ) {
        onNodeWithText("Finish signing in in your browser").assertIsDisplayed()

        press("Cancel")

        events.assertNext(UiEvent.CancelSignIn)
    }

    @Test
    fun buttonIsReachedInAShortWindowWithALargeFont() = screenTest(
        window = TestWindow.Short,
        fontScale = 2f,
        screen = { AuthUi(component = component(UiState())) }
    ) {
        control("Sign in with Unsplash").performScrollTo().assertIsDisplayed()
        press("Sign in with Unsplash")

        events.assertNext(UiEvent.SignIn)
    }

    private fun component(state: UiState) = object : AuthComponent {
        @Composable
        override fun getUiState(): UiState = state

        override fun obtainUiEvent(event: UiEvent) = events.add(event)
    }
}