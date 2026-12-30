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

object AuthContract {

    @Immutable
    data class UiState(
        val isSigningIn: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {

        data object SignIn : UiEvent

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