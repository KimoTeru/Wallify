package org.kimoteru.wallify.core.designsystem.ui.scroll

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha

/**
 * Shows at the end edge how much of a list is left. It comes with a scroll, fades after it and is never pressed. It
 * goes before the scroll in the chain and keeps off what floats over the list, the top and the bottom of
 * [contentPadding]. Not for a grid of photos: it grows while it is scrolled, and nobody knows how much of it is left.
 */
@Composable
fun Modifier.scrollIndicator(
    state: ScrollableState,
    contentPadding: PaddingValues = PaddingValues()
): Modifier {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appDurationAnim = AppTheme.durationAnim

    val indicator = state.scrollIndicatorState ?: return this
    val top = contentPadding.calculateTopPadding()
    val bottom = contentPadding.calculateBottomPadding()

    return this
        .padding(top = top, bottom = bottom)
        .nonInteractiveScrollbar(
            state = indicator,
            orientation = Orientation.Vertical,
            thumbColor = appColor.text.title,
            // A photo of any color may be under the thumb.
            trackColor = appColor.basic.background.withAlpha(appAlpha.medium),
            fadeDurationMillis = appDurationAnim.small,
            fadeDelayMillis = appDurationAnim.large,
            crossAxisTrackInset = appPadding.smallExtra
        )
        .overPadding(top = top, bottom = bottom)
}

/** The list takes back the room that only the indicator keeps off. */
private fun Modifier.overPadding(top: Dp, bottom: Dp): Modifier = layout { measurable, constraints ->
    val above = top.roundToPx()
    val both = above + bottom.roundToPx()
    val placeable = measurable.measure(constraints.offset(vertical = both))

    layout(placeable.width, (placeable.height - both).coerceAtLeast(0)) { placeable.place(0, -above) }
}