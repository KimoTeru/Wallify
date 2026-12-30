package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.paging.compose.collectAsLazyPagingItems
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.photo.PhotoCard
import org.kimoteru.wallify.core.presentation.photo.UserCard
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.feed_users_empty
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

@Composable
internal fun FeedContent(
    uiState: UiState,
    component: FeedComponent,
    gridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val isResultsShown = uiState.isSearching || component.canNavigateBack

    if (isResultsShown) {
        val place = ResultsPlace(uiState.listRetries, gridState, contentPadding, obtainEvent)

        // Each list is collected only while it is shown, so the other searches cost no requests.
        when (uiState.selectedTab) {
            Tab.Photos -> ResultsGrid(
                paging = component.photos.collectAsLazyPagingItems(),
                itemKey = { card -> card.id },
                emptyText = Res.string.common_photos_empty,
                mode = LocalPhotoGridMode.current,
                place = place
            ) { card ->
                // The card is built by the logic and captures nothing from the state: typing in the search does not
                // compose the cards again.
                PhotoCard(
                    card = card,
                    onClick = { obtainEvent(UiEvent.OpenPhoto(card)) }
                )
            }
            Tab.Collections -> ResultsGrid(
                paging = component.collections.collectAsLazyPagingItems(),
                itemKey = { card -> card.id },
                emptyText = Res.string.profile_collections_empty,
                mode = PhotoGridMode.Grid,
                place = place
            ) { card ->
                CollectionCard(
                    card = card,
                    onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
                )
            }
            Tab.Users -> ResultsGrid(
                paging = component.users.collectAsLazyPagingItems(),
                itemKey = { card -> card.username },
                emptyText = Res.string.feed_users_empty,
                mode = PhotoGridMode.List,
                place = place,
                isEdgeToEdge = false
            ) { card ->
                UserCard(
                    card = card,
                    onClick = { obtainEvent(UiEvent.OpenUser(card.username)) }
                )
            }
        }
    } else {
        FeedHome(
            uiState = uiState,
            component = component,
            state = gridState,
            contentPadding = contentPadding,
            obtainEvent = obtainEvent
        )
    }
}

/** `null` in the feed itself, where there is no back button. */
internal fun feedBackAction(
    component: FeedComponent,
    isSearching: Boolean,
    closeSearch: () -> Unit
): (() -> Unit)? = when {
    component.canNavigateBack -> {
        { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
    }
    isSearching -> closeSearch
    else -> null
}