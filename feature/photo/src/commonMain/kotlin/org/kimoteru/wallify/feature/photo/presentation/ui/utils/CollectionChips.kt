package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconAdd
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_retry
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

@Composable
internal fun CollectionChips(
    paging: LazyPagingItems<PhotoCollection>,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val state = rememberLazyListState()

    LazyRow(
        modifier = Modifier.scrolledByWheel(state),
        state = state,
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        items(count = paging.itemCount, key = paging.itemKey { collection -> collection.id }) { index ->
            val collection = paging[index]

            // A row not read from the database yet keeps its width: a chip of no size would ask for all the pages
            // at once.
            if (collection == null) {
                GlassChip(text = String.Empty, level = GlassLevel.Elevated, onClick = {})
            } else {
                val isMember = collection.id in uiState.memberCollectionIds
                val contentColor = animateColor(if (isMember) appColor.text.reversed else appColor.text.common)

                GlassChip(
                    selected = isMember,
                    level = GlassLevel.Elevated,
                    onClick = {
                        if (collection.id !in uiState.pendingCollectionIds) {
                            obtainEvent(UiEvent.ToggleCollection(collection.id))
                        }
                    }
                ) {
                    IconAdd(
                        modifier = Modifier.size(appSize.icon.small),
                        tint = contentColor,
                        isAdded = isMember
                    )

                    Text(
                        text = collection.title,
                        style = appTypography.h7.medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (paging.loadState.append is LoadState.Error) {
            item {
                GlassChip(
                    text = stringResource(Res.string.common_retry),
                    level = GlassLevel.Elevated,
                    onClick = paging::retry
                )
            }
        }
    }
}

/** Lets a plain mouse wheel move the row, so that the far chips are reached without Shift or a trackpad. */
@Composable
private fun Modifier.scrolledByWheel(state: LazyListState): Modifier {
    val appSize = AppTheme.size

    val notchPx = with(LocalDensity.current) { appSize.control.height.toPx() }

    return pointerInput(state, notchPx) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent().scrollRow(state, notchPx)
            }
        }
    }
}

/** Moves the row by the wheel of this event; at an end of the row the event is left to the panel around it. */
private fun PointerEvent.scrollRow(state: LazyListState, notchPx: Float) {
    val change = changes.first()
    val isFreeScroll = type == PointerEventType.Scroll && !change.isConsumed

    if (isFreeScroll) {
        val movedPx = state.dispatchRawDelta(change.scrollDelta.y * notchPx)
        if (movedPx != 0f) change.consume()
    }
}