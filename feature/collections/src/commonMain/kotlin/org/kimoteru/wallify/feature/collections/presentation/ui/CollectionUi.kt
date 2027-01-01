package org.kimoteru.wallify.feature.collections.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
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
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionBar
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionGrid
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionOverlays

@Serializable
data class CollectionArgs(val collectionId: String)

object CollectionContract {
    enum class Tab { Photos, Related }

    @Immutable
    data class UiState(
        /** `null` until it is loaded. */
        val collection: PhotoCollection? = null,
        val author: AvatarUi? = null,
        /** `null` while nobody is signed in. */
        val currentUserId: String? = null,
        val selectedTab: Tab = Tab.Photos,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** `null` shows the photos of every orientation. */
        val orientation: PhotoOrientation? = null,
        val isLoading: Boolean = true,
        val error: ResponseError? = null,
        val related: List<CollectionCardUi> = emptyList(),
        val isRelatedLoading: Boolean = true,
        val relatedError: ResponseError? = null,
        /** `null` while the form of the collection is closed. */
        val form: CollectionForm? = null,
        val isSaving: Boolean = false,
        val isVisibleDelete: Boolean = false,
        val isDeleting: Boolean = false,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality
    ) : BaseContract.UiState {

        val isOwn: Boolean
            get() = collection?.user?.id?.let { authorId -> authorId == currentUserId } == true
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Retry : UiEvent
        data object RetryRelated : UiEvent
        data class SelectTab(val tab: Tab) : UiEvent
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent
        data class OpenPhoto(val card: PhotoCardUi) : UiEvent
        data class OpenCollection(val collectionId: String) : UiEvent
        data object OpenAuthor : UiEvent
        data object ShowEdit : UiEvent
        data object HideEdit : UiEvent
        data class UpdateForm(val change: CollectionForm.Change) : UiEvent
        data object SaveEdit : UiEvent
        data object ShowDelete : UiEvent
        data object HideDelete : UiEvent
        data object Delete : UiEvent

        /** The list keeps its old items; [onRetry] repeats the refresh. */
        data class RefreshFailed(val error: ResponseError, val onRetry: () -> Unit) : UiEvent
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
        val error = uiState.error.takeIf { uiState.collection == null && !uiState.isLoading }

        if (error != null) {
            ErrorContentLayout(
                error = error,
                onRetry = { obtainEvent(UiEvent.Retry) }
            )
        } else {
            CollectionGrid(
                modifier = Modifier.fillMaxSize(),
                uiState = uiState,
                photos = component.photos,
                state = gridState,
                contentPadding = PaddingValues(
                    start = screenPadding.start,
                    top = topPadding,
                    end = screenPadding.end,
                    bottom = screenPadding.bottom
                ),
                obtainEvent = obtainEvent
            )
        }
    }

    CollectionOverlays(uiState = uiState, obtainEvent = obtainEvent)
}