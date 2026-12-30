package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.downloads_clear

/** The floating buttons of the screen: back, and clearing the list when something in it has ended. */
@Composable
internal fun DownloadsTopBar(
    paddingValues: PaddingValues,
    isVisibleClear: Boolean,
    onBackClick: () -> Unit,
    onClearClick: () -> Unit
) {
    DefaultTopBar(
        paddingValues = paddingValues,
        actionsLeft = {
            GlassIconButton(
                icon = AppIcons.Back,
                contentDescription = stringResource(Res.string.common_back),
                level = GlassLevel.Floating,
                onClick = onBackClick
            )
        },
        actionsRight = {
            if (isVisibleClear) {
                GlassIconButton(
                    icon = AppIcons.Delete,
                    contentDescription = stringResource(Res.string.downloads_clear),
                    level = GlassLevel.Floating,
                    onClick = onClearClick
                )
            }
        }
    )
}