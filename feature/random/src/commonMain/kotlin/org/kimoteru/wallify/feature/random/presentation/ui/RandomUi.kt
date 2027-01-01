package org.kimoteru.wallify.feature.random.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconRefresh
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassActionButton
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridShimmer
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.random_shuffle
import org.kimoteru.wallify.feature.random.presentation.components.RandomComponent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState
import org.kimoteru.wallify.feature.random.presentation.ui.utils.RandomBar
import org.kimoteru.wallify.feature.random.presentation.ui.utils.RandomGrid

object RandomContract {

    @Immutable
    data class UiState(
        val photos: List<PhotoCardUi> = emptyList(),
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** `null` takes the photos of every orientation. */
        val orientation: PhotoOrientation? = null,
        val isStrictContent: Boolean = false,
        val isLoading: Boolean = false,
        val error: ResponseError? = null
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Shuffle : UiEvent
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent
        data object ToggleStrictContent : UiEvent
        data class OpenPhoto(val card: PhotoCardUi) : UiEvent
    }
}

@Preview
@Composable
fun PreviewRandomUi() {
    AppTheme {
        RandomUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : RandomComponent {
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun RandomUi(
    modifier: Modifier = Modifier,
    component: RandomComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    // A shuffle brings a new set: it opens at the top, not where the previous one was left.
    val gridState = rememberPhotoGridState(uiState.photos.firstOrNull()?.id)

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { gridState.scrolledPx() },
        isBarPinned = false,
        bar = {
            RandomBar(uiState = uiState, screenPadding = screenPadding, obtainEvent = obtainEvent)
        },
        action = {
            GlassActionButton(
                icon = { IconRefresh() },
                contentDescription = stringResource(Res.string.random_shuffle),
                isBusy = uiState.isLoading,
                onClick = { obtainEvent(UiEvent.Shuffle) }
            )
        }
    ) { topPadding ->
        val isEmpty = uiState.photos.isEmpty()
        val isFirstLoad = uiState.isLoading && isEmpty
        val hasOnlyError = uiState.error != null && isEmpty
        val contentPadding = PaddingValues(
            start = screenPadding.start,
            top = topPadding,
            end = screenPadding.end,
            bottom = screenPadding.bottomUnderAction
        )

        // A set of random photos is shown as a grid of equal cards whatever layout the feed uses.
        when {
            isFirstLoad -> PhotoGridShimmer(
                modifier = Modifier.fillMaxSize(),
                mode = PhotoGridMode.Grid,
                contentPadding = contentPadding
            )

            hasOnlyError -> ErrorContentLayout(
                error = uiState.error,
                onRetry = { obtainEvent(UiEvent.Shuffle) }
            )

            else -> RandomGrid(
                modifier = Modifier.fillMaxSize(),
                uiState = uiState,
                state = gridState,
                contentPadding = contentPadding,
                obtainEvent = obtainEvent
            )
        }
    }
}