package org.kimoteru.wallify.feature.collections.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassActionButton
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_new
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionsBar
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.NewCollectionOverlay

object CollectionsContract {
    @Immutable
    data class UiState(
        /** `null` while the form of a new collection is closed. */
        val form: CollectionForm? = null,
        val isSaving: Boolean = false,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data class OpenCollection(val collectionId: String) : UiEvent

        data object ShowForm : UiEvent

        data object HideForm : UiEvent

        data class UpdateForm(val change: CollectionForm.Change) : UiEvent

        data object SaveForm : UiEvent

        /** A `null` [error] means the failure of the refresh is over. */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        data class ListRefreshRetried(val listKey: Long) : UiEvent
    }
}

@Preview
@Composable
fun PreviewCollectionsUi() {
    AppTheme {
        CollectionsUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : CollectionsComponent {
                override val collections = flowOf(PagingData.empty<CollectionCardUi>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun CollectionsUi(
    modifier: Modifier = Modifier,
    component: CollectionsComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val collections = component.collections.collectAsLazyPagingItems()
    val screenPadding = rememberScreenPadding()
    val gridState = rememberPhotoGridState()

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { gridState.scrolledPx() },
        isBarPinned = false,
        bar = { CollectionsBar(screenPadding) },
        action = {
            GlassActionButton(
                icon = AppIcons.Add,
                contentDescription = stringResource(Res.string.collection_new),
                onClick = { obtainEvent(UiEvent.ShowForm) }
            )
        }
    ) { topPadding ->
        PagingPhotoGrid(
            modifier = Modifier.fillMaxSize(),
            paging = collections,
            itemKey = { card -> card.id },
            emptyText = stringResource(Res.string.profile_collections_empty),
            refreshRetries = uiState.listRetries,
            onRefreshError = { listKey, error, hasItems ->
                obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
            },
            onRefreshRetried = { listKey -> obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
            mode = PhotoGridMode.Grid,
            state = gridState,
            contentPadding = PaddingValues(
                start = screenPadding.start,
                top = topPadding,
                end = screenPadding.end,
                bottom = screenPadding.bottomUnderAction
            )
        ) { card ->
            CollectionCard(card = card, onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) })
        }
    }

    NewCollectionOverlay(uiState = uiState, obtainEvent = obtainEvent)
}