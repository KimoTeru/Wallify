package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** What the photo screen asks of its component. */
interface PhotoComponent : BaseComponent<UiState, UiEvent> {
    /** The collections of the signed-in user, page by page: the panel puts the photo into them. */
    val collections: Flow<PagingData<PhotoCollection>>
}

/** Where the photo screen leads. */
sealed interface PhotoNavigationEvent : BaseNavigationEvent {
    /** The profile of the author. */
    data class OpenProfile(val username: String) : PhotoNavigationEvent

    /** The search of a tag of the photo. */
    data class OpenSearch(val query: String) : PhotoNavigationEvent

    /** The list of downloads, while this photo is coming. */
    data object OpenDownloads : PhotoNavigationEvent
}