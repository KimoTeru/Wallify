package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler

/**
 * There is no back button on Desktop: the Compose window sends the Esc key as "back", and the menu bar and its keys
 * have a command for it.
 */
@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = enabled,
        onBackCompleted = onBack
    )

    // Added anew when it becomes enabled: a sheet that has just been shown goes before what was opened earlier.
    if (enabled) CommandHandler { on(AppCommand.Back, onBack) }
}