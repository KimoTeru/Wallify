package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.model.photo.PhotoOrientation

/**
 * A narrow window keeps the chips in one scrolling row, so they never take the place of the photos; a large one has
 * room for all of them, and a mouse has no sideways scroll.
 */
@Composable
fun PhotoFilterChips(
    modifier: Modifier = Modifier,
    isCentered: Boolean = false,
    orientations: List<PhotoOrientationUi>,
    selectedOrientation: PhotoOrientation?,
    onOrientationClick: (PhotoOrientation) -> Unit,
    otherChips: @Composable () -> Unit = {}
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val arrangement = Arrangement.spacedBy(
        appPadding.small,
        if (isCentered) Alignment.CenterHorizontally else Alignment.Start
    )

    val chips = @Composable {
        orientations.forEach { orientation ->
            val isSelected = orientation.toDomain() == selectedOrientation
            val contentColor = animateColor(if (isSelected) appColor.text.reversed else appColor.text.common)

            GlassChip(
                selected = isSelected,
                onClick = { onOrientationClick(orientation.toDomain()) }
            ) {
                IconOrientation(
                    modifier = Modifier.size(appSize.icon.small),
                    orientation = orientation,
                    tint = contentColor
                )

                Text(
                    text = stringResource(orientation.label),
                    style = appTypography.h7.medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        otherChips()
    }

    if (rememberWindowType() == WindowType.Expanded) {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = arrangement,
            verticalArrangement = Arrangement.spacedBy(appPadding.small)
        ) {
            chips()
        }
    } else {
        val screenPadding = rememberScreenPadding()

        Row(
            modifier = modifier
                .extendIntoMargins(start = screenPadding.start, end = screenPadding.end)
                .horizontalScroll(rememberScrollState())
                .padding(start = screenPadding.start, end = screenPadding.end),
            horizontalArrangement = arrangement
        ) {
            chips()
        }
    }
}

private fun Modifier.extendIntoMargins(start: Dp, end: Dp): Modifier = layout { measurable, constraints ->
    val margins = start.roundToPx() + end.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = margins))

    layout(width = placeable.width - margins, height = placeable.height) {
        placeable.placeRelative(x = -start.roundToPx(), y = 0)
    }
}