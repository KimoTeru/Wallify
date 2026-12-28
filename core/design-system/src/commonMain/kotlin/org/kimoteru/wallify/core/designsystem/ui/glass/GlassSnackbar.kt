package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage

/**
 * The one snackbar of the app: an opaque glass card with the [message] and, when [actionLabel] and [onAction] are
 * given, a button (a repeat of the failed action). [imageUrl] is the photo of an action that is done. It is drawn over
 * every screen, where nothing blurs under it, so the glass is [GlassLevel.Solid]; on a wide window it is not wider than
 * a dialog.
 */
@Composable
fun GlassSnackbar(
    modifier: Modifier = Modifier,
    message: String,
    imageUrl: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Row(
        modifier = modifier
            .widthIn(max = appSize.panel.dialogMaxWidth)
            .fillMaxWidth()
            .glassSurface(GlassLevel.Solid, RoundedCornerShape(appCorner.panel))
            .padding(horizontal = appPadding.medium, vertical = appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        imageUrl?.let { url -> DoneImage(url = url) }

        Text(
            modifier = Modifier.weight(1f),
            text = message,
            style = appTypography.h6.medium,
            color = appColor.text.title
        )

        if (actionLabel != null && onAction != null) {
            GlassButton(
                text = actionLabel,
                style = GlassButtonStyle.Solid,
                onClick = onAction
            )
        }
    }
}

/** The photo, and a check mark that pops up in its corner after the card has come. */
@Composable
private fun DoneImage(url: String) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appDurationAnim = AppTheme.durationAnim
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val pop = remember(url) { Animatable(if (appDurationAnim.small > 0) 0f else 1f) }

    LaunchedEffect(pop) {
        delay(appDurationAnim.small.milliseconds)
        pop.animateTo(targetValue = 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    Box {
        ProgressiveAsyncImage(
            modifier = Modifier
                .padding(appPadding.smallExtra)
                .size(appSize.avatar.large)
                .clip(RoundedCornerShape(appCorner.small)),
            color = null,
            lowUrl = null,
            highUrl = url
        )

        AppIcon(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .background(appColor.basic.button.primary, CircleShape)
                .padding(appPadding.smallExtra),
            icon = AppIcons.Check,
            tint = appColor.text.reversed,
            size = appSize.icon.smallSpecial
        )
    }
}