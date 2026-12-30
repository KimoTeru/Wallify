package org.kimoteru.wallify.feature.profile.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseComponent
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

/** Whose profile the screen shows: the signed-in user's own (the studio tab) or another user's. */
sealed interface ProfileTarget {
    /** The own profile of the signed-in user. */
    data object CurrentUser : ProfileTarget

    /** The profile of the user with this login. */
    data class Username(val username: String) : ProfileTarget
}

/** What the screen of a profile asks of its logic. */
interface ProfileComponent : BaseComponent<UiState, UiEvent> {
    /** Whether the screen was opened over another one and so has a back button. */
    val canNavigateBack: Boolean

    /** The photos of the user. */
    val photos: Flow<PagingData<PhotoCardUi>>

    /** The collections of the user. */
    val collections: Flow<PagingData<CollectionCardUi>>
}

/** Where the screen of a profile asks to go. */
sealed interface ProfileNavigationEvent : BaseNavigationEvent {
    /** The screen of a photo. */
    data class OpenPhoto(val photoId: String) : ProfileNavigationEvent

    /** The screen of a collection. */
    data class OpenCollection(val collectionId: String) : ProfileNavigationEvent
}