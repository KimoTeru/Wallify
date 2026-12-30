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
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.scrolledPx
import org.kimoteru.wallify.core.designsystem.ui.photo.rememberPhotoGridState
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionsBar
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.CollectionsGrid
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.NewCollectionButton
import org.kimoteru.wallify.feature.collections.presentation.ui.utils.NewCollectionOverlay

/** State and events of the screen of the collections. */
object CollectionsContract {
    /** What the screen of the collections shows. */
    @Immutable
    data class UiState(
        /** The form of a new collection while it is open, `null` while it is closed. */
        val form: CollectionForm? = null,
        /** The creation is on its way. */
        val isSaving: Boolean = false,
        /** The picture quality of the cards. */
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality,
        /** Lists with a pressed "Try again" on a failed refresh, until they repeat ([UiEvent.ListRefreshError]). */
        val listRetries: Set<Long> = emptySet()
    ) : BaseContract.UiState

    /** What the user does on the screen of the collections. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** A tap on a card. */
        data class OpenCollection(val collectionId: String) : UiEvent

        /** Opens the form of a new collection. */
        data object ShowForm : UiEvent

        /** Closes the form without creating anything. */
        data object HideForm : UiEvent

        /** A change of one field of the form. */
        data class UpdateForm(val change: CollectionForm.Change) : UiEvent

        /** Creates the collection of the form. */
        data object SaveForm : UiEvent

        /** The refresh of a list on screen failed over shown items, or its failure is over (`null`). */
        data class ListRefreshError(val listKey: Long, val error: ResponseError?, val hasItems: Boolean) : UiEvent

        /** The failed list repeated itself after "Try again". */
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

/** The collections of the photo service as a grid, with the button of a new one. */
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
        action = { NewCollectionButton(obtainEvent) }
    ) { topPadding ->
        CollectionsGrid(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            collections = collections,
            state = gridState,
            contentPadding = PaddingValues(
                start = screenPadding.start,
                top = topPadding,
                end = screenPadding.end,
                bottom = screenPadding.bottomUnderAction
            ),
            obtainEvent = obtainEvent
        )
    }

    NewCollectionOverlay(uiState = uiState, obtainEvent = obtainEvent)
}