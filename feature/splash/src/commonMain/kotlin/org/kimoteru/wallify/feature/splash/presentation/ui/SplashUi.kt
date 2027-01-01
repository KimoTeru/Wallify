package org.kimoteru.wallify.feature.splash.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.SplashMark

sealed interface SplashContract {

    @Immutable
    class UiState : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object EndAnimation : UiEvent
    }
}

@Preview
@Composable
fun PreviewSplashUi() {
    AppTheme {
        SplashUi(
            component = object : SplashComponent {
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

/** Goes on from the splash of the system: the same mark in the same place, in the middle of the window. */
@Composable
fun SplashUi(
    modifier: Modifier = Modifier,
    component: SplashComponent
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val obtainEvent = component::obtainUiEvent

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        SplashMark(
            onEndAnimation = {
                obtainEvent(UiEvent.EndAnimation)
            }
        )

        Text(
            modifier = Modifier
                .weight(1f)
                .padding(top = appPadding.largeSpecial)
                .enteringBlock(),
            text = stringResource(Res.string.app_name),
            style = appTypography.h3.semiBold,
            color = appColor.text.title
        )
    }
}