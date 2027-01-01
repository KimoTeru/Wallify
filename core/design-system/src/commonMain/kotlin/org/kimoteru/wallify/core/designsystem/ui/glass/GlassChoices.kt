package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCheck
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** Above this brightness a mark on a color is dark. */
private const val BRIGHT_LUMINANCE = 0.45f

/** The [content] is a picture over a label, `text.reversed` when [selected], else `text.common`. */
@Composable
fun GlassOption(
    modifier: Modifier = Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val shape = RoundedCornerShape(appCorner.medium)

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
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

private fun Modifier.colorSample(
    color: Color,
    secondColor: Color
): Modifier = drawBehind {
    drawRect(color)
    if (secondColor != color) {
        drawRect(secondColor, topLeft = Offset(size.width / 2f, 0f), size = Size(size.width / 2f, size.height))
    }
}

/** The place gives the size. */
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
                IconCheck(
                    modifier = Modifier.size(appSize.icon.small),
                    tint = if (color.luminance() > BRIGHT_LUMINANCE) appColor.basic.black else appColor.basic.white
                )
            }
        }
    }
}