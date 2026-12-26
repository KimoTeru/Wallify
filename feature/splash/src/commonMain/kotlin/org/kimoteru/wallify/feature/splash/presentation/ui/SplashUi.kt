package org.kimoteru.wallify.feature.splash.presentation.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.SPLASH_DURATION_MS
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.SplashMark
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name

sealed interface SplashContract {
    /** After the splash of the system ([hasSystemSplash]) this screen shows nothing and ends at once. */
    @Immutable
    data class UiState(
        val hasSystemSplash: Boolean = false
    ) : BaseContract.UiState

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

@Composable
fun SplashUi(
    modifier: Modifier = Modifier,
    component: SplashComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val appColor = AppTheme.color
    val appDurationAnim = AppTheme.durationAnim
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!uiState.hasSystemSplash) {
            launch { progress.animateTo(1f, tween(appDurationAnim.medium, easing = LinearEasing)) }
            delay(SPLASH_DURATION_MS)
        }
        obtainEvent(UiEvent.EndAnimation)
    }

    // The background of the screens after it: nothing flashes when the feed takes its place.
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.hasSystemSplash) return@Column

        Spacer(modifier = Modifier.weight(1f))

        SplashMark(progress = progress::value)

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