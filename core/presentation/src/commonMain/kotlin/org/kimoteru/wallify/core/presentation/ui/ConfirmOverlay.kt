package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.auth_cancel

/**
 * Asks before something that cannot be undone: a bottom sheet on phones, a dialog on wider windows. [onConfirm] closes
 * it itself, by its change of the state.
 */
@Composable
fun ConfirmOverlay(
    modifier: Modifier = Modifier,
    isSheet: Boolean,
    title: String,
    description: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    GlassOverlay(
        modifier = modifier,
        isSheet = isSheet,
        title = title,
        onDismiss = onDismiss
    ) { close ->
        PlatformBackHandler(onBack = close)

        // The buttons scroll with the text: a phone on its side with a large font has no room for all of it.
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.small)) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = appPadding.small)
                    .padding(bottom = appPadding.small),
                text = description,
                style = appTypography.h6.regular,
                color = appColor.text.subtitle
            )

            GlassButton(
                modifier = Modifier.fillMaxWidth(),
                text = confirmText,
                style = GlassButtonStyle.Danger,
                onClick = onConfirm
            )

            GlassButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.auth_cancel),
                onClick = close
            )
        }
    }
}