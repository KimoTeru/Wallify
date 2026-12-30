package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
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
    val appPadding = AppTheme.padding

    val alignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start
    val arrangement = Arrangement.spacedBy(appPadding.small, alignment)

    val chips = @Composable {
        orientations.forEach { orientation ->
            GlassChip(
                text = stringResource(orientation.label),
                icon = orientation.icon,
                selected = orientation.toDomain() == selectedOrientation,
                onClick = { onOrientationClick(orientation.toDomain()) }
            )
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