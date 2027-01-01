package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.progress.DefaultCircularProgressIndicator
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.iconState
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfComposable

/**
 * Look of a [GlassButton]: glass, solid inverted for the main action, ghost for quiet ones, [Danger] for the one that
 * cannot be undone.
 */
enum class GlassButtonStyle {
    Glass,
    Solid,
    Ghost,
    Danger
}

/**
 * A button that goes through several labels (start, running, done) gives its [stage]: the label then changes with an
 * animation. The button itself is not dimmed while [progress] runs, the screen decides what a press on it does.
 *
 * The [icon] comes in the color of the label: `text.reversed` on the full button of a solid [style], else `text.title`.
 */
@Composable
fun GlassButton(
    modifier: Modifier = Modifier,
    text: String,
    style: GlassButtonStyle = GlassButtonStyle.Glass,
    icon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    level: GlassLevel = GlassLevel.Elevated,
    progress: ButtonProgress? = null,
    stage: Any? = null,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val fillColor = if (style == GlassButtonStyle.Danger) appColor.basic.error else appColor.basic.button.primary
    val fill = rememberButtonFill(
        share = (progress as? ButtonProgress.Share)?.value,
        isSolid = style == GlassButtonStyle.Solid || style == GlassButtonStyle.Danger,
        color = fillColor,
        onTrack = if (style == GlassButtonStyle.Ghost) appColor.text.subtitle else appColor.text.title,
        onFill = appColor.text.reversed
    )

    // A capsule at the usual height; with two lines of text the corner stays and still fits the corner of a panel.
    val shape = RoundedCornerShape(appCorner.large)

    Row(
        modifier = modifier
            .alpha(if (enabled) appAlpha.full else appAlpha.medium)
            .heightIn(min = appSize.control.height)
            .clip(shape)
            .applyIf(style) { buttonStyle ->
                buttonSurface(style = buttonStyle, level = level, shape = shape, fillColor = fillColor)
            }
            .buttonFill(fill)
            .applyIfComposable(progress != null) {
                progress?.let { buttonProgress(progress = it, contentColor = fill.contentColor) } ?: this
            }
            .debouncedClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .splitColor(fill)
            .padding(horizontal = appPadding.largeSpecial, vertical = appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ButtonLabel(
            text = text,
            icon = icon,
            progress = progress,
            contentColor = fill.contentColor,
            stage = stage
        )
    }
}

@Composable
private fun Modifier.buttonSurface(
    style: GlassButtonStyle,
    level: GlassLevel,
    shape: RoundedCornerShape,
    fillColor: Color
): Modifier {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appBorderWidth = AppTheme.borderWidth

    return when (style) {
        GlassButtonStyle.Glass -> glassSurface(level, shape)
        GlassButtonStyle.Ghost -> border(appBorderWidth.small, appColor.glass.edge, shape)
        GlassButtonStyle.Solid, GlassButtonStyle.Danger -> background(fillColor.withAlpha(appAlpha.small))
    }
}

@Composable
fun GlassIconButton(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    contentDescription: String,
    level: GlassLevel = GlassLevel.Floating,
    progress: ButtonProgress? = null,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appBorderWidth = AppTheme.borderWidth

    Box(
        modifier = modifier
            .size(appSize.control.iconButton)
            .glassSurface(level = level, shape = CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .iconState(isLooping = progress != null),
        contentAlignment = Alignment.Center
    ) {
        icon()

        when (progress) {
            is ButtonProgress.Share -> ShareRing(progress = progress, color = appColor.text.title)
            is ButtonProgress.Endless -> DefaultCircularProgressIndicator(
                modifier = Modifier.matchParentSize(),
                color = appColor.text.title,
                strokeWidth = appBorderWidth.large
            )
            null -> Unit
        }
    }
}