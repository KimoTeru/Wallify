package org.kimoteru.wallify.feature.auth.presentation.ui.utils

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.auth_cancel
import org.kimoteru.wallify.core.resources.generated.resources.auth_sign_in
import org.kimoteru.wallify.core.resources.generated.resources.auth_waiting_for_browser

/** The sign-in button; while the browser is awaited, the note about it and the button that stops waiting. */
@Composable
internal fun ColumnScope.AuthActions(
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onCancelSignIn: () -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    if (isSigningIn) {
        Text(
            text = stringResource(Res.string.auth_waiting_for_browser),
            style = appTypography.h6.medium,
            color = appColor.text.common,
            textAlign = TextAlign.Center
        )

        GlassButton(
            text = stringResource(Res.string.auth_cancel),
            style = GlassButtonStyle.Ghost,
            onClick = onCancelSignIn
        )
    } else {
        GlassButton(
            text = stringResource(Res.string.auth_sign_in),
            style = GlassButtonStyle.Solid,
            onClick = onSignIn
        )
    }
}