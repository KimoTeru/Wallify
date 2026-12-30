package org.kimoteru.wallify.feature.auth.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.auth.presentation.components.AuthComponent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiEvent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiState
import org.kimoteru.wallify.feature.auth.presentation.ui.utils.AuthCard

/** State and events of the sign-in screen. */
object AuthContract {

    /** What the sign-in screen shows. */
    @Immutable
    data class UiState(
        /** The browser is open and the answer is awaited. */
        val isSigningIn: Boolean = false
    ) : BaseContract.UiState

    /** What the user can do on the sign-in screen. */
    sealed interface UiEvent : BaseContract.UiEvent {

        /** Opens the sign-in page in the browser. */
        data object SignIn : UiEvent

        /** Stops waiting for the browser. */
        data object CancelSignIn : UiEvent
    }
}

@Preview
@Composable
fun PreviewAuthUi() {
    AppTheme {
        AuthUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : AuthComponent {
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

/** The sign-in screen: offers to sign in with the account and shows that the browser is awaited. */
@Composable
fun AuthUi(
    modifier: Modifier = Modifier,
    component: AuthComponent
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(listOf(appColor.glass.standard, appColor.basic.transparent))
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(appPadding.medium),
        contentAlignment = Alignment.Center
    ) {
        AuthCard(
            isSigningIn = uiState.isSigningIn,
            onSignIn = { obtainEvent(UiEvent.SignIn) },
            onCancelSignIn = { obtainEvent(UiEvent.CancelSignIn) }
        )
    }
}