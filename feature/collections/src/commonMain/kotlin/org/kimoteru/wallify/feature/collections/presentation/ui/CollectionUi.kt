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
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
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
import org.kimoteru.wallify.core.presentation.ui.ConfirmOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_description
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_title
import org.kimoteru.wallify.core.resources.generated.resources.collection_edit
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionBar
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionFormOverlay
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionGrid

object CollectionContract {
    enum class Tab { Photos, Related }

    @Immutable
    data class UiState(
        val collection: PhotoCollection? = null,
        /** The avatar of the author of [collection]. */
        val author: AvatarUi? = null,
        val currentUserId: String? = null,
        val selectedTab: Tab = Tab.Photos,
        val orientations: List<PhotoOrientationUi> = PhotoOrientationUi.entries,
        /** Orientation of the shown photos; `null` shows all of them. */
        val orientation: PhotoOrientation? = null,
        val isLoading: Boolean = true,
        /** Failure of the collection load; the screen picks its text by the type and shows the code. */
        val error: ResponseError? = null,
        val related: List<CollectionCardUi> = emptyList(),
        val isRelatedLoading: Boolean = true,
        val relatedError: ResponseError? = null,

        /** The form of the collection while it is open, `null` while it is closed. */
        val form: CollectionForm? = null,
        val isSaving: Boolean = false,
        val isDeleteVisible: Boolean = false,
        val isDeleting: Boolean = false,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed «Повторить» on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState {

        /** The collection belongs to the signed-in user, who may change and delete it. */
        val isOwn: Boolean
            get() = collection?.user?.id?.let { authorId -> authorId == currentUserId } == true
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Retry : UiEvent
        data object RetryRelated : UiEvent
        data class SelectTab(val tab: Tab) : UiEvent

        /** A tap on an orientation chip: chooses it, or clears the choice when it is the chosen one. */
        data class ToggleOrientation(val orientation: PhotoOrientation) : UiEvent

        data class OpenPhoto(val photoId: String) : UiEvent
        data class OpenCollection(val collectionId: String) : UiEvent
        data object OpenAuthor : UiEvent
        data object ShowEdit : UiEvent
        data object HideEdit : UiEvent
        data class ChangeForm(val change: CollectionForm.Change) : UiEvent
        data object SaveEdit : UiEvent
        data object ShowDelete : UiEvent
        data object HideDelete : UiEvent
        data object Delete : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val list: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after «Повторить». */
        data class ListRefreshRetried(val list: Long) : UiEvent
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
    val isSheet = rememberWindowType() == WindowType.Compact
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
        if (uiState.collection == null && uiState.error != null && !uiState.isLoading) {
            ErrorContentLayout(
                error = uiState.error,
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

    uiState.form?.let { form ->
        ScreenOverlay {
            CollectionFormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_edit),
                form = form,
                isSaving = uiState.isSaving,
                onChange = { change -> obtainEvent(UiEvent.ChangeForm(change)) },
                onSave = { obtainEvent(UiEvent.SaveEdit) },
                onDismiss = { obtainEvent(UiEvent.HideEdit) }
            )
        }
    }

    if (uiState.isDeleteVisible) {
        ScreenOverlay {
            ConfirmOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_delete_title),
                description = stringResource(Res.string.collection_delete_description),
                confirmText = stringResource(Res.string.collection_delete),
                onConfirm = { obtainEvent(UiEvent.Delete) },
                onDismiss = { obtainEvent(UiEvent.HideDelete) }
            )
        }
    }
}