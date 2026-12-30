package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassActionButton
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.photo.PagingPhotoGrid
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_new
import org.kimoteru.wallify.core.resources.generated.resources.nav_collections
import org.kimoteru.wallify.core.resources.generated.resources.profile_collections_empty
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState

/** The title of the screen, smaller in a short window. */
@Composable
internal fun CollectionsBar(screenPadding: ScreenPadding) {
    val appTypography = AppTheme.typography

    val isShortWindow = rememberIsShortWindow()

    DefaultTopBar(
        title = stringResource(Res.string.nav_collections),
        titleStyle = if (isShortWindow) appTypography.h5.semiBold else appTypography.h2.bold,
        titleMaxLines = 1,
        paddingValues = screenPadding.startHeader
    )
}

/** The button that opens the form of a new collection. */
@Composable
internal fun NewCollectionButton(obtainEvent: (UiEvent) -> Unit) {
    GlassActionButton(
        icon = AppIcons.Add,
        contentDescription = stringResource(Res.string.collection_new),
        onClick = { obtainEvent(UiEvent.ShowForm) }
    )
}

/** The cards of the collections, loaded page by page. */
@Composable
internal fun CollectionsGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    collections: LazyPagingItems<CollectionCardUi>,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    PagingPhotoGrid(
        modifier = modifier,
        paging = collections,
        itemKey = { card -> card.id },
        emptyText = stringResource(Res.string.profile_collections_empty),
        refreshRetries = uiState.listRetries,
        onRefreshError = { listKey, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(listKey, error, hasItems))
        },
        onRefreshRetried = { listKey -> obtainEvent(UiEvent.ListRefreshRetried(listKey)) },
        mode = PhotoGridMode.Grid,
        state = state,
        contentPadding = contentPadding
    ) { card ->
        CollectionCard(card = card, onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) })
    }
}

/** The form of a new collection while it is open. */
@Composable
internal fun NewCollectionOverlay(uiState: UiState, obtainEvent: (UiEvent) -> Unit) {
    val isSheet = rememberWindowType() == WindowType.Compact

    uiState.form?.let { form ->
        ScreenOverlay {
            CollectionFormOverlay(
                isSheet = isSheet,
                title = stringResource(Res.string.collection_new),
                form = form,
                isSaving = uiState.isSaving,
                onChange = { change -> obtainEvent(UiEvent.UpdateForm(change)) },
                onSave = { obtainEvent(UiEvent.SaveForm) },
                onDismiss = { obtainEvent(UiEvent.HideForm) }
            )
        }
    }
}