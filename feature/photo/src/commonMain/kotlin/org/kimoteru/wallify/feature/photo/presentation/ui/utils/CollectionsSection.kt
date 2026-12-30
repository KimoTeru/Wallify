package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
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
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_retry
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_empty
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_title
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** The user's collections in one row; scrolling to its end brings the next page of them. */
@Composable
internal fun CollectionsSection(
    collections: Flow<PagingData<PhotoCollection>>,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    val paging = collections.collectAsLazyPagingItems()

    DetailSection(title = stringResource(Res.string.photo_collections_title)) {
        if (paging.itemCount == 0) {
            Text(
                text = stringResource(Res.string.photo_collections_empty),
                style = appTypography.h6.regular,
                color = appColor.text.subtitle
            )
        } else {
            CollectionChips(paging = paging, uiState = uiState, obtainEvent = obtainEvent)
        }
    }
}

/** A chip per collection and, after a page that did not load, the way to ask for it again. */
@Composable
private fun CollectionChips(
    paging: LazyPagingItems<PhotoCollection>,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    val state = rememberLazyListState()

    LazyRow(
        modifier = Modifier.scrolledByWheel(state),
        state = state,
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        items(count = paging.itemCount, key = paging.itemKey { collection -> collection.id }) { index ->
            CollectionChip(collection = paging[index], uiState = uiState, obtainEvent = obtainEvent)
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

/** A tap on a collection puts the photo into it or takes it out. */
@Composable
private fun CollectionChip(
    collection: PhotoCollection?,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    // A row not read from the database yet keeps its width: a chip of no size would ask for all the pages at once.
    if (collection == null) {
        GlassChip(text = String.Empty, level = GlassLevel.Elevated, onClick = {})
    } else {
        val isMember = collection.id in uiState.memberCollectionIds

        GlassChip(
            text = collection.title,
            selected = isMember,
            icon = if (isMember) AppIcons.Check else AppIcons.Add,
            level = GlassLevel.Elevated,
            onClick = {
                if (collection.id !in uiState.pendingCollectionIds) {
                    obtainEvent(UiEvent.ToggleCollection(collection.id))
                }
            }
        )
    }
}