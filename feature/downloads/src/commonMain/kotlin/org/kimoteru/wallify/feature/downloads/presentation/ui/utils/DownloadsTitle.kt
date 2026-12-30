package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title

/** The large name of the screen, which scrolls away with the list. */
@Composable
internal fun DownloadsTitle(modifier: Modifier = Modifier) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = modifier,
        text = stringResource(Res.string.downloads_title),
        style = appTypography.h2.bold,
        color = appColor.text.title
    )
}