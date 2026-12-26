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
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridShimmer
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_random
import org.kimoteru.wallify.core.resources.generated.resources.random_shuffle
import org.kimoteru.wallify.feature.random.presentation.components.RandomComponent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState
import org.kimoteru.wallify.feature.random.presentation.ui.utils.RandomGrid

object RandomContract {
    @Immutable
    data class UiState(
        /** Cards of the set, ready for the quality of the lists. */
        val photos: List<PhotoCardUi> = emptyList(),
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the photos of a set; `null` takes all of them. */
        val orientation: PhotoOrientation? = null,
        /** The set has no photos that may be unsuitable for younger audiences. */
        val isStrictContent: Boolean = false,
        val isLoading: Boolean = false,
        /** Failure of the last load; the screen picks its text by the type and shows the code. */
        val error: ResponseError? = null
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Shuffle : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        data object ToggleStrictContent : UiEvent
        data class OpenPhoto(val photoId: String) : UiEvent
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
    val appTypography = AppTheme.typography
    val isShortWindow = rememberIsShortWindow()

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
            DefaultTopBar(
                title = stringResource(Res.string.nav_random),
                titleStyle = if (isShortWindow) appTypography.h5.semiBold else appTypography.h2.bold,
                paddingValues = screenPadding.startHeader,
                actions = {
                    GlassButton(
                        text = stringResource(Res.string.random_shuffle),
                        icon = AppIcons.Refresh,
                        enabled = !uiState.isLoading,
                        onClick = { obtainEvent(UiEvent.Shuffle) }
                    )
                }
            )
        }
    ) { topPadding ->
        val listPadding = PaddingValues(
            start = screenPadding.start,
            top = topPadding,
            end = screenPadding.end,
            bottom = screenPadding.bottom
        )

        // A set of random photos is shown as a grid of equal cards whatever layout the feed uses.
        when {
            uiState.isLoading && uiState.photos.isEmpty() -> PhotoGridShimmer(
                modifier = Modifier.fillMaxSize(),
                mode = PhotoGridMode.Grid,
                contentPadding = listPadding
            )

            uiState.error != null && uiState.photos.isEmpty() -> ErrorContentLayout(
                error = uiState.error,
                onRetry = { obtainEvent(UiEvent.Shuffle) }
            )

            else -> RandomGrid(
                modifier = Modifier.fillMaxSize(),
                uiState = uiState,
                state = gridState,
                contentPadding = listPadding,
                obtainEvent = obtainEvent
            )
        }
    }
}