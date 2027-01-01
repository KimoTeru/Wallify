package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.runtime.Composable
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.rememberZoomSteps
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler

@Composable
internal fun ZoomCommands(state: ZoomState) {
    val steps = rememberZoomSteps(state)

    CommandHandler {
        on(AppCommand.ZoomIn, steps::zoomIn)
        on(AppCommand.ZoomOut, steps::zoomOut)
        on(AppCommand.ZoomReset, steps::reset)
    }
}