package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.rememberZoomSteps
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** What the menu bar and the keys do with the open photo: the same as its buttons. */
@Composable
internal fun PhotoCommands(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val photo = uiState.photo

    CommandHandler(AppCommand.Download, isEnabled = photo != null) {
        obtainEvent(UiEvent.Download)
    }
    CommandHandler(AppCommand.SetWallpaper, isEnabled = photo != null) {
        obtainEvent(UiEvent.ShowWallpaper)
    }
    CommandHandler(AppCommand.Share, isEnabled = photo != null) {
        obtainEvent(UiEvent.Share)
    }
    CommandHandler(AppCommand.OpenSource, isEnabled = photo?.htmlUrl != null) {
        obtainEvent(UiEvent.OpenSource)
    }
}

/** The zoom of [state] from the menu bar and the keys. */
@Composable
internal fun ZoomCommands(state: ZoomState) {
    val steps = rememberZoomSteps(state)

    CommandHandler(AppCommand.ZoomIn, onRun = steps::zoomIn)
    CommandHandler(AppCommand.ZoomOut, onRun = steps::zoomOut)
    CommandHandler(AppCommand.ZoomReset, onRun = steps::reset)
}