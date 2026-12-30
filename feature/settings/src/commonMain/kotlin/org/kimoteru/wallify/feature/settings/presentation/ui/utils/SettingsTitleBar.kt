package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.nav_settings

/** The title of the screen, as wide as the columns and centered like them, so it starts over the first card. */
@Composable
internal fun SettingsTitleBar(screenPadding: ScreenPadding) {
    val appTypography = AppTheme.typography

    val isShortWindow = rememberIsShortWindow()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = screenPadding.start,
                top = screenPadding.underButtonsTop,
                end = screenPadding.end
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        DefaultTopBar(
            modifier = Modifier.widthIn(max = rememberSettingsMaxWidth()),
            title = stringResource(Res.string.nav_settings),
            titleStyle = if (isShortWindow) appTypography.h5.semiBold else appTypography.h2.bold,
            paddingValues = PaddingValues()
        )
    }
}