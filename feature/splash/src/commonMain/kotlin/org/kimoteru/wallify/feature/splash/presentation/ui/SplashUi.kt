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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.ui.CONTENT_WAIT_MILLIS
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.app_name
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiEvent
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.SplashMark
import org.kimoteru.wallify.feature.splash.presentation.ui.utils.WRITING_MILLIS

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

/**
 * Writes the letter to its end and only then lets the app go on: the first screen is heavy, and composed under the
 * letter it would tear its strokes. After it [SplashCover] shows the same picture until the first screen is ready.
 */
@Composable
fun SplashUi(
    modifier: Modifier = Modifier,
    component: SplashComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    val appDurationAnim = AppTheme.durationAnim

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

/**
 * The written splash over the first screen. It leaves when the screen has its content ([isContentShown]), or after
 * [waitMillis] if a request hangs.
 */
@Composable
fun SplashCover(
    modifier: Modifier = Modifier,
    isContentShown: Boolean,
    waitMillis: Long = CONTENT_WAIT_MILLIS
) {
    val appDurationAnim = AppTheme.durationAnim

    var isGone by rememberSaveable { mutableStateOf(false) }
    if (isGone) return

    val currentIsShown by rememberUpdatedState(isContentShown)
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        withTimeoutOrNull(waitMillis) { snapshotFlow { currentIsShown }.first { it } }
        alpha.animateTo(0f, tween(appDurationAnim.small))
        isGone = true
    }

    SplashPicture(
        modifier = modifier.graphicsLayer { this.alpha = alpha.value },
        progress = { 1f }
    )
}

/** The letter in the middle and the name under it, on the background of the screens after it. */
@Composable
private fun SplashPicture(
    modifier: Modifier = Modifier,
    progress: () -> Float,
    nameModifier: Modifier = Modifier,
    isEmpty: Boolean = false
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appColor.basic.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isEmpty) {
            Spacer(modifier = Modifier.weight(1f))

            SplashMark(progress = progress)

            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = appPadding.largeSpecial)
                    .applyIfNotNull { nameModifier },
                text = stringResource(Res.string.app_name),
                style = appTypography.h3.semiBold,
                color = appColor.text.title
            )
        }
    }
}