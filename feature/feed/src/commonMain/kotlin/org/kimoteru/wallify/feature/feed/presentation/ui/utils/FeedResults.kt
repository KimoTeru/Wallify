package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.designsystem.ui.photo.LocalPhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCard
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.UserCard
import org.kimoteru.wallify.core.presentation.photo.UserCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.feed_users_empty
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.Tab
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent

/** Each list is collected only while it is shown, so the other searches cost no requests. */
@Composable
internal fun FeedResults(
    selectedTab: Tab,
    photos: Flow<PagingData<PhotoCardUi>>,
    collections: Flow<PagingData<CollectionCardUi>>,
    users: Flow<PagingData<UserCardUi>>,
    place: ResultsPlace
) {
    when (selectedTab) {
        Tab.Photos -> ResultsGrid(
            paging = photos.collectAsLazyPagingItems(),
            itemKey = { card -> card.id },
            emptyText = Res.string.common_photos_empty,
            mode = LocalPhotoGridMode.current,
            place = place
        ) { card ->
            // The card is built by the logic and captures nothing from the state: typing in the search does not
            // compose the cards again.
            PhotoCard(
                card = card,
                onClick = { place.obtainEvent(UiEvent.OpenPhoto(card)) }
            )
        }

        Tab.Collections -> ResultsGrid(
            paging = collections.collectAsLazyPagingItems(),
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

        Tab.Users -> ResultsGrid(
            paging = users.collectAsLazyPagingItems(),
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
}