package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** Above this brightness a mark on a color is dark. */
private const val BRIGHT_LUMINANCE = 0.45f

/** Choice with a picture over its label, for a few options side by side (`Modifier.weight(1f)`). */
@Composable
fun GlassOption(
    modifier: Modifier = Modifier,
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val shape = RoundedCornerShape(appCorner.medium)
    val contentColor = animateColor(if (selected) appColor.text.reversed else appColor.text.common)

    Column(
        modifier = modifier
            .heightIn(min = appSize.control.optionHeight)
            .applyIf(selected) { isSelected ->
                if (isSelected) {
                    clip(shape).background(appColor.basic.button.primary)
                } else {
                    glassSurface(GlassLevel.Standard, shape)
                }
            }
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = appPadding.smallExtra, vertical = appPadding.mediumSpecial),
        verticalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon = icon, tint = contentColor, size = appSize.icon.largeSpecial)

        Text(
            text = text,
            style = appTypography.h7.semiBold,
            color = contentColor,
            textAlign = TextAlign.Center
        )
    }
}

/** Fills the place with [color], its right half with [secondColor]. */
private fun Modifier.colorSample(
    color: Color,
    secondColor: Color
): Modifier = drawBehind {
    drawRect(color)
    if (secondColor != color) {
        drawRect(secondColor, topLeft = Offset(size.width / 2f, 0f), size = Size(size.width / 2f, size.height))
    }
}

/** Sample of a color as a piece of a mosaic: it opens something in that color. The place gives the size. */
@Composable
fun ColorTile(
    modifier: Modifier = Modifier,
    color: Color,
    secondColor: Color = color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .colorSample(color = color, secondColor = secondColor)
            .semantics { this.contentDescription = contentDescription }
            .debouncedClickable(role = Role.Button, onClick = onClick)
    )
}

/**
 * Round sample of a color, a check mark on the [selected] one. [secondColor] fills its right half. It has no text, so
 * a screen reader names it by [contentDescription].
 */
@Composable
fun ColorSwatch(
    modifier: Modifier = Modifier,
    color: Color,
    secondColor: Color = color,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appBorderWidth = AppTheme.borderWidth

    // The ring of the chosen one goes around the sample with a gap, and the size of the control stays the same.
    val ringColor = animateColor(if (selected) appColor.text.title else appColor.basic.transparent)

    Box(
        modifier = modifier
            .size(appSize.control.iconButton)
            .clip(CircleShape)
            .semantics {
                this.selected = selected
                this.contentDescription = contentDescription
            }
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .border(appBorderWidth.large, ringColor, CircleShape)
            .padding(appPadding.smallExtra)
            .clip(CircleShape)
            .colorSample(color = color, secondColor = secondColor)
            .border(appBorderWidth.small, appColor.glass.edge, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .applyIf(color != secondColor) { isSplit ->
                        if (isSplit) clip(CircleShape).background(appColor.photo.black) else this
                    }
                    .padding(appPadding.smallExtra)
            ) {
                AppIcon(
                    icon = AppIcons.Check,
                    tint = if (color.luminance() > BRIGHT_LUMINANCE) appColor.basic.black else appColor.basic.white,
                    size = appSize.icon.small
                )
            }
        }
    }
}