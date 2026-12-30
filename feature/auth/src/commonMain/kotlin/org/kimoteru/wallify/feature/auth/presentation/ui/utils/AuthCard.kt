package org.kimoteru.wallify.feature.auth.presentation.ui.utils

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.auth_description
import org.kimoteru.wallify.core.resources.generated.resources.auth_title

/** The card of the sign-in screen: what the account is for and the button that starts or cancels the sign-in. */
@Composable
internal fun AuthCard(
    modifier: Modifier = Modifier,
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onCancelSignIn: () -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appDurationAnim = AppTheme.durationAnim

    GlassCard(
        modifier = modifier
            .enteringBlock()
            .widthIn(max = appSize.panel.dialogWidth)
            .animateContentSize(tween(appDurationAnim.small)),
        level = GlassLevel.Standard,
        corners = appCorner.panel
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(appPadding.medium)
        ) {
            AuthHeading()

            AuthActions(isSigningIn = isSigningIn, onSignIn = onSignIn, onCancelSignIn = onCancelSignIn)
        }
    }
}

/** The title of the sign-in and what the account is needed for. */
@Composable
private fun ColumnScope.AuthHeading() {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        text = stringResource(Res.string.auth_title),
        style = appTypography.h2.bold,
        color = appColor.text.title,
        textAlign = TextAlign.Center
    )

    Text(
        text = stringResource(Res.string.auth_description),
        style = appTypography.h5.regular,
        color = appColor.text.subtitle,
        textAlign = TextAlign.Center
    )
}