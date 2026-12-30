package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.ui.ConfirmOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_description
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete_title
import org.kimoteru.wallify.core.resources.generated.resources.collection_edit
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

/** Under the bar: the failure that takes the whole screen, otherwise the grid of the collection. */
@Composable
internal fun CollectionContent(
    uiState: UiState,
    photos: Flow<PagingData<PhotoCardUi>>,
    state: LazyStaggeredGridState,
    topPadding: Dp,
    obtainEvent: (UiEvent) -> Unit
) {
    val screenPadding = rememberScreenPadding()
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
            photos = photos,
            state = state,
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

/** The form of the collection and the question about its removal, while they are open. */
@Composable
internal fun CollectionOverlays(uiState: UiState, obtainEvent: (UiEvent) -> Unit) {
    val isSheet = rememberWindowType() == WindowType.Compact

    uiState.form?.let { form ->
        ScreenOverlay {
            CollectionFormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_edit),
                form = form,
                isSaving = uiState.isSaving,
                onChange = { change -> obtainEvent(UiEvent.UpdateForm(change)) },
                onSave = { obtainEvent(UiEvent.SaveEdit) },
                onDismiss = { obtainEvent(UiEvent.HideEdit) }
            )
        }
    }

    if (uiState.isVisibleDelete) DeleteCollectionOverlay(isSheet = isSheet, obtainEvent = obtainEvent)
}

/** Asks to confirm the removal of the collection. */
@Composable
private fun DeleteCollectionOverlay(isSheet: Boolean, obtainEvent: (UiEvent) -> Unit) {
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