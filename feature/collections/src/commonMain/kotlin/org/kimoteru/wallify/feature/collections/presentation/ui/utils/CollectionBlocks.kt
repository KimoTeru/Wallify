package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.photo.HeaderPhotoGrid
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoFilterChips
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.presentation.photo.emptyItem
import org.kimoteru.wallify.core.presentation.photo.photoItems
import org.kimoteru.wallify.core.presentation.photo.placeholderItems
import org.kimoteru.wallify.core.presentation.photo.statusItems
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_delete
import org.kimoteru.wallify.core.resources.generated.resources.collection_edit
import org.kimoteru.wallify.core.resources.generated.resources.collection_private
import org.kimoteru.wallify.core.resources.generated.resources.collection_related_empty
import org.kimoteru.wallify.core.resources.generated.resources.collection_tab_related
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.common_photos_empty
import org.kimoteru.wallify.core.resources.generated.resources.profile_collection_photos
import org.kimoteru.wallify.core.resources.generated.resources.profile_tab_photos
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.Tab
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState

/** Back, the title and, for the user's own collection, its change and removal. */
@Composable
internal fun CollectionBar(
    uiState: UiState,
    screenPadding: ScreenPadding,
    onBack: () -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    // The bar floats over the photos without a background, so each part of it is glass of its own.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(screenPadding.startHeader),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = AppIcons.Back,
            contentDescription = stringResource(Res.string.common_back),
            level = GlassLevel.Floating,
            onClick = onBack
        )

        Box(modifier = Modifier.weight(1f)) {
            uiState.collection?.let { collection ->
                Box(
                    modifier = Modifier
                        .height(appSize.control.iconButton)
                        .glassSurface(GlassLevel.Floating, CircleShape)
                        .padding(horizontal = appPadding.medium),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = collection.title,
                        style = appTypography.h6.semiBold,
                        color = appColor.text.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (uiState.isOwn) {
            GlassIconButton(
                icon = AppIcons.Edit,
                contentDescription = stringResource(Res.string.collection_edit),
                level = GlassLevel.Floating,
                onClick = { obtainEvent(UiEvent.ShowEdit) }
            )

            GlassIconButton(
                icon = AppIcons.Delete,
                contentDescription = stringResource(Res.string.collection_delete),
                level = GlassLevel.Floating,
                onClick = { obtainEvent(UiEvent.ShowDelete) }
            )
        }
    }
}

/** The header and the list of the chosen tab in a single grid of equal cards, like the one of a profile. */
@Composable
internal fun CollectionGrid(
    modifier: Modifier = Modifier,
    uiState: UiState,
    photos: Flow<PagingData<PhotoCardUi>>,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    obtainEvent: (UiEvent) -> Unit
) {
    val photoPaging = if (uiState.selectedTab == Tab.Photos) photos.collectAsLazyPagingItems() else null
    val knownPhotos = photoPaging?.let { paging -> rememberKnownItems(paging) { card -> card.id } }
    val photosEmptyText = stringResource(Res.string.common_photos_empty)
    val relatedEmptyText = stringResource(Res.string.collection_related_empty)

    HeaderPhotoGrid(
        modifier = modifier,
        paging = photoPaging,
        state = state,
        contentPadding = contentPadding,
        refreshRetries = uiState.listRetries,
        onRefreshError = { list, error, hasItems ->
            obtainEvent(UiEvent.ListRefreshError(list, error, hasItems))
        },
        onRefreshRetried = { list -> obtainEvent(UiEvent.ListRefreshRetried(list)) },
        onRefresh = { photoPaging?.refresh() ?: obtainEvent(UiEvent.RetryRelated) },
        header = {
            CollectionHeader(
                uiState = uiState,
                obtainEvent = obtainEvent
            )
        }
    ) {
        if (photoPaging != null && knownPhotos != null) {
            photoItems(photos = knownPhotos, onOpen = { id -> obtainEvent(UiEvent.OpenPhoto(id)) })
            statusItems(
                paging = photoPaging,
                emptyText = photosEmptyText,
                onRetry = { photoPaging.retry() }
            )
        } else {
            relatedItems(uiState = uiState, emptyText = relatedEmptyText, obtainEvent = obtainEvent)
        }
    }
}

private fun LazyStaggeredGridScope.relatedItems(
    uiState: UiState,
    emptyText: String,
    obtainEvent: (UiEvent) -> Unit
) {
    when {
        uiState.related.isNotEmpty() -> items(
            items = uiState.related,
            key = { card -> card.id }
        ) { card ->
            CollectionCard(
                card = card,
                onClick = { obtainEvent(UiEvent.OpenCollection(card.id)) }
            )
        }

        uiState.relatedError != null -> item(span = StaggeredGridItemSpan.FullLine) {
            ErrorContentLayout(
                error = uiState.relatedError,
                onRetry = { obtainEvent(UiEvent.RetryRelated) }
            )
        }

        uiState.isRelatedLoading -> placeholderItems()

        else -> emptyItem(emptyText)
    }
}

/** The author, the description, the number of photos and the choice of what the grid shows. */
@Composable
private fun CollectionHeader(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        uiState.collection?.let { collection ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
                verticalArrangement = Arrangement.spacedBy(appPadding.small),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                uiState.author?.let { author ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .debouncedClickable(
                                role = Role.Button,
                                onClick = { obtainEvent(UiEvent.OpenAuthor) }
                            )
                            .padding(end = appPadding.mediumSpecial),
                        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(avatar = author)

                        Text(
                            text = author.name,
                            style = appTypography.h6.semiBold,
                            color = appColor.text.title
                        )
                    }
                }

                Text(
                    text = stringResource(Res.string.profile_collection_photos, collection.totalPhotos),
                    style = appTypography.h7.medium,
                    color = appColor.text.subtitle
                )

                if (collection.isPrivate) {
                    Text(
                        text = stringResource(Res.string.collection_private),
                        style = appTypography.h7.medium,
                        color = appColor.text.subtitle
                    )
                }
            }

            collection.description?.let { description ->
                Text(
                    modifier = Modifier.widthIn(max = appSize.panel.contentMaxWidth),
                    text = description,
                    style = appTypography.h6.regular,
                    color = appColor.text.common
                )
            }
        }

        GlassSegmentedControl(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = appSize.panel.contentMaxWidth)
                .fillMaxWidth(),
            options = listOf(
                stringResource(Res.string.profile_tab_photos),
                stringResource(Res.string.collection_tab_related)
            ),
            selectedIndex = uiState.selectedTab.ordinal,
            onSelect = { index -> obtainEvent(UiEvent.SelectTab(Tab.entries[index])) }
        )

        if (uiState.selectedTab == Tab.Photos) {
            PhotoFilterChips(
                modifier = Modifier.fillMaxWidth(),
                isCentered = true,
                orientations = uiState.orientations,
                selectedOrientation = uiState.orientation,
                onOrientationClick = { orientation -> obtainEvent(UiEvent.ToggleOrientation(orientation)) }
            )
        }
    }
}