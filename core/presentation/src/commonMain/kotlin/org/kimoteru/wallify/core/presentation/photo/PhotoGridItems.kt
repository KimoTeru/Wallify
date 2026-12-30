package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.paging.KnownItems
import org.kimoteru.wallify.core.designsystem.ui.paging.isEmpty
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.photo.EnteringItem
import org.kimoteru.wallify.core.designsystem.ui.photo.PLACEHOLDER_CONTENT_TYPE
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoCardPlaceholder
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.photo.appendStatusItem
import org.kimoteru.wallify.core.presentation.collection.CollectionCard
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi

/** Content type of a photo card: the grid reuses its nodes for another one. */
private const val PHOTO_CONTENT_TYPE = "photo"

/** Content type of a collection card: the grid reuses its nodes for another one. */
private const val COLLECTION_CONTENT_TYPE = "collection"

/** Enough to fill the first screen of a wide window. */
private const val PLACEHOLDER_COUNT = 12

/*
 * Items of a grid that puts its own header above a list (`HeaderPhotoGrid`: a profile, a collection, a topic). A screen
 * with nothing but the list uses `PagingPhotoGrid`, which has all of this inside.
 */

/**
 * Cards of the [photos], equal ones unless [mode] says otherwise. The header of the grid may show the first [skip] of
 * them itself.
 */
fun LazyStaggeredGridScope.photoItems(
    photos: KnownItems<PhotoCardUi>,
    mode: PhotoGridMode = PhotoGridMode.Grid,
    skip: Int = 0,
    onOpen: (photoId: String) -> Unit
) {
    items(
        count = (photos.count - skip).coerceAtLeast(0),
        key = { index -> photos.keyAt(index + skip) },
        // A type per kind of item lets the grid reuse the nodes of a card for another card.
        contentType = { index ->
            if (photos.peek(index + skip) != null) PHOTO_CONTENT_TYPE else PLACEHOLDER_CONTENT_TYPE
        }
    ) { index ->
        val card = photos[index + skip]

        EnteringItem(index = index.takeIf { card != null }) {
            if (card != null) {
                PhotoCard(
                    card = card,
                    mode = mode,
                    onClick = { onOpen(card.id) }
                )
            } else {
                PhotoCardPlaceholder(mode = mode)
            }
        }
    }
}

/** Cards of the [collections]. */
fun LazyStaggeredGridScope.collectionItems(
    collections: KnownItems<CollectionCardUi>,
    onOpen: (collectionId: String) -> Unit
) {
    items(
        count = collections.count,
        key = collections::keyAt,
        contentType = { index ->
            if (collections.peek(index) != null) COLLECTION_CONTENT_TYPE else PLACEHOLDER_CONTENT_TYPE
        }
    ) { index ->
        val appRatio = AppTheme.ratio
        val card = collections[index]

        EnteringItem(index = index.takeIf { card != null }) {
            if (card != null) {
                CollectionCard(
                    card = card,
                    onClick = { onOpen(card.id) }
                )
            } else {
                PhotoCardPlaceholder(
                    mode = PhotoGridMode.Grid,
                    aspectRatio = appRatio.image.landscape
                )
            }
        }
    }
}

/**
 * What stands in place of the cards or after them: placeholders while the first page loads, a loader or a failure with
 * retry for the next one and [emptyText] when the list is empty. With [onRetry] a failed first page is shown too; a
 * screen whose header already shows the failure passes none.
 */
fun LazyStaggeredGridScope.statusItems(
    paging: LazyPagingItems<*>,
    emptyText: String,
    mode: PhotoGridMode = PhotoGridMode.Grid,
    onRetry: (() -> Unit)? = null
) {
    val isFirstPageLoading = paging.isRefreshing && paging.itemCount == 0
    if (isFirstPageLoading) placeholderItems(mode)

    appendStatusItem(paging = paging)

    if (paging.isEmpty) emptyItem(emptyText)

    val refreshError = paging.refreshError
    val isFirstPageFailed = onRetry != null && refreshError != null && paging.itemCount == 0
    if (isFirstPageFailed) {
        item(span = StaggeredGridItemSpan.FullLine) {
            ErrorContentLayout(
                error = refreshError.responseError,
                onRetry = onRetry
            )
        }
    }
}

/** Placeholders of the cards while the first of them load. */
fun LazyStaggeredGridScope.placeholderItems(mode: PhotoGridMode = PhotoGridMode.Grid) {
    items(
        count = PLACEHOLDER_COUNT,
        contentType = { PLACEHOLDER_CONTENT_TYPE }
    ) {
        PhotoCardPlaceholder(mode = mode)
    }
}

/** A message over the whole width of the grid in place of its cards. */
fun LazyStaggeredGridScope.emptyItem(text: String) {
    item(span = StaggeredGridItemSpan.FullLine) {
        val appColor = AppTheme.color
        val appPadding = AppTheme.padding
        val appTypography = AppTheme.typography

        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appPadding.large),
            text = text,
            style = appTypography.h6.regular,
            color = appColor.text.subtitle,
            textAlign = TextAlign.Center
        )
    }
}