package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.icon.IconBack
import org.kimoteru.wallify.core.designsystem.theme.icon.IconDelete
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.downloads_clear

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
                icon = { IconBack() },
                contentDescription = stringResource(Res.string.common_back),
                onClick = onBackClick
            )
        },
        actionsRight = {
            if (isVisibleClear) {
                GlassIconButton(
                    icon = { IconDelete() },
                    contentDescription = stringResource(Res.string.downloads_clear),
                    onClick = onClearClick
                )
            }
        }
    )
}