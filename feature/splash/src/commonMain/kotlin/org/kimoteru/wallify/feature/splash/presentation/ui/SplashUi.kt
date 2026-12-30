package org.kimoteru.wallify.feature.splash.presentation.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.SplashPicture
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.WRITING_MILLIS

/** State and events of the splash screen. */
sealed interface SplashContract {

    /** After the splash of the system ([hasSystemSplash]) this screen shows nothing and ends at once. */
    @Immutable
    data class UiState(
        /** The system has already shown its own splash. */
        val hasSystemSplash: Boolean = false
    ) : BaseContract.UiState

    /** What the splash screen reports. */
    sealed interface UiEvent : BaseContract.UiEvent {

        /** The letter is written, the app may go on. */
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

/**
 * Writes the letter to its end and only then lets the app go on: the first screen is heavy, and composed under the
 * letter it would tear its strokes. After it [SplashCover] shows the same picture until the first screen is ready.
 */
@Composable
fun SplashUi(
    modifier: Modifier = Modifier,
    component: SplashComponent
) {
    val appDurationAnim = AppTheme.durationAnim

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!uiState.hasSystemSplash) {
            val duration = if (appDurationAnim.medium > 0) WRITING_MILLIS else 0
            progress.animateTo(1f, tween(duration, easing = LinearEasing))
        }
        obtainEvent(UiEvent.EndAnimation)
    }

    SplashPicture(
        modifier = modifier,
        progress = progress::value,
        nameModifier = Modifier.enteringBlock(),
        isEmpty = uiState.hasSystemSplash
    )
}