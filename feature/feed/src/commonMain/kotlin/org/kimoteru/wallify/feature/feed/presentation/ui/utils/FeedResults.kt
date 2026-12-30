package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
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

/** What the lists of all tabs share: the failures of a refresh and the place on the screen. */
@Immutable
internal data class ResultsPlace(
    /** The lists whose failed refresh is to be repeated. */
    val listRetries: Set<Long>,
    /** The scroll position of the screen. */
    val gridState: LazyStaggeredGridState,
    /** The paddings that keep the list clear of the bars over it. */
    val contentPadding: PaddingValues,
    /** Where the presses and the failures of the list go. */
    val obtainEvent: (UiEvent) -> Unit
)

/** The list of the chosen tab. Each is collected only while it is shown, so the other searches cost no requests. */
@Composable
internal fun FeedResults(
    selectedTab: Tab,
    component: FeedComponent,
    place: ResultsPlace
) {
    when (selectedTab) {
        Tab.Photos -> PhotoResults(component = component, place = place)
        Tab.Collections -> CollectionResults(component = component, place = place)
        Tab.Users -> UserResults(component = component, place = place)
    }
}

/** The found photos, in the layout the user has chosen for photos. */
@Composable
private fun PhotoResults(
    component: FeedComponent,
    place: ResultsPlace
) {
    ResultsGrid(
        paging = component.photos.collectAsLazyPagingItems(),
        itemKey = { card -> card.id },
        emptyText = Res.string.common_photos_empty,
        mode = LocalPhotoGridMode.current,
        place = place
    ) { card ->
        // The card is built by the logic and captures nothing from the state: typing in the search does not compose
        // the cards again.
        PhotoCard(
            card = card,
            onClick = { place.obtainEvent(UiEvent.OpenPhoto(card.id)) }
        )
    }
}

/** The found collections. */
@Composable
private fun CollectionResults(
    component: FeedComponent,
    place: ResultsPlace
) {
    ResultsGrid(
        paging = component.collections.collectAsLazyPagingItems(),
        itemKey = { card -> card.id },
        emptyText = Res.string.profile_collections_empty,
        mode = PhotoGridMode.Grid,
        place = place
    ) { card ->
        CollectionCard(
            card = card,
            onClick = { place.obtainEvent(UiEvent.OpenCollection(card.id)) }
        )
    }
}

/** The found authors, one in a row. */
@Composable
private fun UserResults(
    component: FeedComponent,
    place: ResultsPlace
) {
    ResultsGrid(
        paging = component.users.collectAsLazyPagingItems(),
        itemKey = { card -> card.username },
        emptyText = Res.string.feed_users_empty,
        mode = PhotoGridMode.List,
        place = place,
        isEdgeToEdge = false
    ) { card ->
        UserCard(
            card = card,
            onClick = { place.obtainEvent(UiEvent.OpenUser(card.username)) }
        )
    }
}

/** The grid of one list of results, with what every tab shares taken from [place]. */
@Composable
private fun <T : Any> ResultsGrid(
    paging: LazyPagingItems<T>,
    itemKey: (T) -> Any,
    emptyText: StringResource,
    mode: PhotoGridMode,
    place: ResultsPlace,
    isEdgeToEdge: Boolean = true,
    itemContent: @Composable (T) -> Unit
) {
    PagingPhotoGrid(
        modifier = Modifier.fillMaxSize(),
        paging = paging,
        itemKey = itemKey,
        emptyText = stringResource(emptyText),
        refreshRetries = place.listRetries,
        onRefreshError = { listKey, error, hasItems ->
            place.obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRefreshRetried = { listKey -> place.obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
        mode = mode,
        state = place.gridState,
        contentPadding = place.contentPadding,
        isEdgeToEdge = isEdgeToEdge,
        itemContent = itemContent
    )
}