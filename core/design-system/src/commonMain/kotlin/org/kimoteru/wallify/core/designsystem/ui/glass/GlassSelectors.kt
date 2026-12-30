package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.animation.rememberSlidingDrop
import org.kimoteru.wallify.core.designsystem.ui.animation.slidingDrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/**
 * Pebble chip: glass when idle, solid inverted when [selected]. [leading] is drawn before the text. Over photos pass
 * [GlassLevel.Floating] as [level], so the chip is dense enough to stay readable.
 */
@Composable
fun GlassChip(
    modifier: Modifier = Modifier,
    text: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    level: GlassLevel = GlassLevel.Standard,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val contentColor = animateColor(if (selected) appColor.text.reversed else appColor.text.common)

    Row(
        modifier = modifier
            .height(appSize.control.chipHeight)
            .applyIf(selected) { isSelected ->
                if (isSelected) {
                    clip(CircleShape).background(appColor.basic.button.primary)
                } else {
                    glassSurface(level, CircleShape)
                }
            }
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.invoke()

        icon?.let { AppIcon(icon = it, tint = contentColor, size = appSize.icon.small) }

        Text(
            text = text,
            style = appTypography.h7.medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Capsule with equal segments. The selected fill flows from one segment to the next like a drop. Over photos pass
 * [GlassLevel.Floating] as [level].
 */
@Composable
fun GlassSegmentedControl(
    modifier: Modifier = Modifier,
    options: List<String>,
    selectedIndex: Int,
    level: GlassLevel = GlassLevel.Sub,
    onSelect: (Int) -> Unit
) {
    val appPadding = AppTheme.padding

    if (options.isNotEmpty()) {
        val gap = appPadding.smallExtra
        val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

        BoxWithConstraints(
            modifier = modifier
                .glassSurface(level, CircleShape)
                .padding(gap)
        ) {
            val segmentWidth = (maxWidth - gap * options.lastIndex) / options.size

            SegmentDrop(selectedIndex = safeIndex, width = segmentWidth, gap = gap)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                val transition = updateTransition(safeIndex)

                options.forEachIndexed { index, option ->
                    val color = transition.segmentColor(index, level)

                    Segment(
                        modifier = Modifier.weight(1f),
                        text = option,
                        color = { color.value },
                        selected = index == safeIndex,
                        onClick = { onSelect(index) }
                    )
                }
            }
        }
    }
}

/** The fill of the chosen segment, it flows to the next one as a drop. */
@Composable
private fun SegmentDrop(
    selectedIndex: Int,
    width: Dp,
    gap: Dp
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appBorderWidth = AppTheme.borderWidth

    val drop = rememberSlidingDrop(selectedIndex)

    Box(
        modifier = Modifier
            .slidingDrop(drop = drop, step = width + gap, width = width)
            .height(appSize.control.segmentHeight)
            .clip(CircleShape)
            .background(appColor.basic.button.segment)
            .border(appBorderWidth.small, appColor.glass.edge, CircleShape)
    )
}

/** The color of the text of the segment at [index]: it changes while the drop comes to it or leaves it. */
@Composable
private fun Transition<Int>.segmentColor(index: Int, level: GlassLevel): State<Color> {
    val appColor = AppTheme.color
    val appDurationAnim = AppTheme.durationAnim

    return animateColor(transitionSpec = { tween(appDurationAnim.small) }) { selected ->
        when {
            index == selected -> appColor.text.onSegment
            level == GlassLevel.Floating -> appColor.text.title
            else -> appColor.text.subtitle
        }
    }
}

/** One choice of the control: its text over the drop. */
@Composable
private fun Segment(
    modifier: Modifier = Modifier,
    text: String,
    color: () -> Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Box(
        modifier = modifier
            .height(appSize.control.segmentHeight)
            .clip(CircleShape)
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appPadding.small),
            text = text,
            style = appTypography.h7.semiBold,
            color = color(),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}