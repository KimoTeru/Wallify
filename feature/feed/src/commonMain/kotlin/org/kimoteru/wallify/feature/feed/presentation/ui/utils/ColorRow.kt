package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.presentation.photo.PhotoColorTile
import org.kimoteru.wallify.core.presentation.photo.PhotoColorUi
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** A strip of all the colors: they share a wide window, on a phone the strip scrolls. */
@Composable
internal fun ColorRow(
    colors: List<PhotoColorUi>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size

    val spacing = Arrangement.spacedBy(appSize.photoGrid.spacing)

    if (rememberWindowType() == WindowType.Compact) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = spacing
        ) {
            items(items = colors, key = { color -> color.name }) { color ->
                PhotoColorTile(
                    modifier = Modifier.size(appSize.showcase.color),
                    color = color,
                    onClick = { obtainEvent(UiEvent.OpenColor(color.toDomain())) }
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(appSize.showcase.color),
            horizontalArrangement = spacing
        ) {
            colors.forEach { color ->
                PhotoColorTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = color,
                    onClick = { obtainEvent(UiEvent.OpenColor(color.toDomain())) }
                )
            }
        }
    }
}