package org.kimoteru.wallify.feature.collections.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionBar
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionContent
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionOverlays

/** State and events of the screen of one collection. */
object CollectionContract {
    /** The lists under the header of the collection. */
    enum class Tab { Photos, Related }

    /** What the screen of a collection shows. */
    @Immutable
    data class UiState(
        /** The shown collection, `null` until it is loaded. */
        val collection: PhotoCollection? = null,
        /** The avatar of the author of [collection]. */
        val author: AvatarUi? = null,
        /** Who is signed in, `null` while nobody is. */
        val currentUserId: String? = null,
        /** The list under the header. */
        val selectedTab: Tab = Tab.Photos,
        /** The orientation chips. */
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the shown photos; `null` shows all of them. */
        val orientation: PhotoOrientation? = null,
        /** The collection is being loaded. */
        val isLoading: Boolean = true,
        /** Failure of the collection load; the screen picks its text by the type and shows the code. */
        val error: ResponseError? = null,
        /** The cards of the similar collections. */
        val related: List<CollectionCardUi> = emptyList(),
        /** The similar collections are being loaded. */
        val isRelatedLoading: Boolean = true,
        /** Failure of the load of the similar collections. */
        val relatedError: ResponseError? = null,
        /** The form of the collection while it is open, `null` while it is closed. */
        val form: CollectionForm? = null,
        /** The change of the collection is on its way. */
        val isSaving: Boolean = false,
        /** The question about the removal is open. */
        val isVisibleDelete: Boolean = false,
        /** The removal is on its way. */
        val isDeleting: Boolean = false,
        /** The picture quality of the cards. */
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState {

        /** The collection belongs to the signed-in user, who may change and delete it. */
        val isOwn: Boolean
            get() = collection?.user?.id?.let { authorId -> authorId == currentUserId } == true
    }

    /** What the user does on the screen of a collection. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Loads the collection again after a failure. */
        data object Retry : UiEvent

        /** Loads the similar collections again after a failure. */
        data object RetryRelated : UiEvent

        /** Shows another list under the header. */
        data class SelectTab(val tab: Tab) : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        /** A tap on a photo. */
        data class OpenPhoto(val photoId: String) : UiEvent

        /** A tap on a similar collection. */
        data class OpenCollection(val collectionId: String) : UiEvent

        /** A tap on the author. */
        data object OpenAuthor : UiEvent

        /** Opens the form of the collection. */
        data object ShowEdit : UiEvent

        /** Closes the form without saving. */
        data object HideEdit : UiEvent

        /** A change of one field of the form. */
        data class UpdateForm(val change: CollectionForm.Change) : UiEvent

        /** Saves the form. */
        data object SaveEdit : UiEvent

        /** Asks whether to remove the collection. */
        data object ShowDelete : UiEvent

        /** Closes the question about the removal. */
        data object HideDelete : UiEvent

        /** Removes the collection. */
        data object Delete : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
        data class ListRefreshRetried(val listKey: Long) : UiEvent
    }
}

@Preview
@Composable
fun PreviewCollectionUi() {
    AppTheme {
        CollectionUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : CollectionComponent {
                override val photos = flowOf(PagingData.empty<PhotoCardUi>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

/** One collection: its header, its photos or similar ones and, for the user's own, its change and removal. */
@Composable
fun CollectionUi(
    modifier: Modifier = Modifier,
    component: CollectionComponent
) {
    val appColor = AppTheme.color

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val screenPadding = rememberScreenPadding()
    // Another tab or orientation is another list: it opens at the top.
    val gridState = rememberPhotoGridState(uiState.selectedTab, uiState.orientation)

    FloatingBarScreen(
        modifier = modifier.background(appColor.basic.background),
        scrolledPx = { gridState.scrolledPx() },
        isBarPinned = true,
        bar = {
            CollectionBar(
                uiState = uiState,
                screenPadding = screenPadding,
                onBack = { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) },
                obtainEvent = obtainEvent
            )
        }
    ) { topPadding ->
        CollectionContent(
            uiState = uiState,
            photos = component.photos,
            state = gridState,
            topPadding = topPadding,
            obtainEvent = obtainEvent
        )
    }

    CollectionOverlays(uiState = uiState, obtainEvent = obtainEvent)
}