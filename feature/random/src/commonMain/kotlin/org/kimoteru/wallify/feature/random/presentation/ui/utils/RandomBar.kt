package org.kimoteru.wallify.feature.random.presentation.ui.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_content
import org.kimoteru.wallify.core.resources.generated.resources.nav_random
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState

/** The title and under it the filters of the set: they are there while it loads and when it has failed. */
@Composable
internal fun RandomBar(
    uiState: UiState,
    screenPadding: ScreenPadding,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column {
        DefaultTopBar(
            title = stringResource(Res.string.nav_random),
            titleStyle = if (rememberIsShortWindow()) appTypography.h5.semiBold else appTypography.h2.bold,
            paddingValues = screenPadding.startHeader
        )

        PhotoFilterChips(
            modifier = Modifier
                .padding(start = screenPadding.start, top = appPadding.small, end = screenPadding.end)
                .fillMaxWidth(),
            orientations = uiState.orientations,
            selectedOrientation = uiState.orientation,
            onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
        ) {
            GlassChip(
                text = stringResource(Res.string.feed_filter_content),
                selected = uiState.isStrictContent,
                onClick = { obtainEvent(UiEvent.ToggleStrictContent) }
            )
        }
    }
}