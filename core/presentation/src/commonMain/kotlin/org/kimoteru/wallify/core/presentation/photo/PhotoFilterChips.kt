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
 * Filters in the header of a list of photos: the orientations, where a second tap clears the choice, and the chips the
 * screen adds after them ([otherChips]: its orders, its content filter). A narrow window keeps them in one row that
 * scrolls from edge to edge of the window (the header around it keeps the margins of the screen, the row takes them
 * inside), so they never take the place of the photos; a large one has room for all of them, and a mouse has no
 * sideways scroll. Under a centered tab switch the chips are centered too ([isCentered]), as long as they fit.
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
                .bleeding(start = screenPadding.start, end = screenPadding.end)
                .horizontalScroll(rememberScrollState())
                .padding(start = screenPadding.start, end = screenPadding.end),
            horizontalArrangement = arrangement
        ) {
            chips()
        }
    }
}

/** Takes the margins of the parent back: the element is drawn over them, and its neighbours do not move. */
private fun Modifier.bleeding(start: Dp, end: Dp): Modifier = layout { measurable, constraints ->
    val margins = start.roundToPx() + end.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = margins))

    layout(width = placeable.width - margins, height = placeable.height) {
        placeable.placeRelative(x = -start.roundToPx(), y = 0)
    }
}