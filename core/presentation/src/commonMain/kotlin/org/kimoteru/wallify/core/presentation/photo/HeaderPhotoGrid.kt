package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.paging.RefreshErrorEffect
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridLayout
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoGridMode
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshIndicator

/** Key of the header in the grid, so it is not taken for a photo. */
private const val HEADER_KEY = "header"

/**
 * Grid of equal cards with a [header] over them. The header stays the same item while the list under it loads, fails,
 * is empty or is replaced by another one, so its filters can always be changed back. [paging] is the list on screen
 * (`null` when it is not a paged one): a pull refreshes it, its failed refresh goes to [onRefreshError] like in
 * `PagingPhotoGrid`. [items] adds the cards: [photoItems], [collectionItems], [statusItems].
 *
 * The photos reach the edges of the window, the text of the header does not: it gets the sides of [contentPadding] and
 * a gap under it. A header of photos ([isHeaderEdgeToEdge]) starts at the very top, under the bar of the screen, and
 * reaches the edges too, so it pads its own text; the top of [contentPadding] is then only the height of that bar.
 */
@Composable
fun HeaderPhotoGrid(
    modifier: Modifier = Modifier,
    paging: LazyPagingItems<*>?,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    refreshRetries: Set<Long>,
    onRefreshError: (listKey: Long, error: ResponseError?, hasItems: Boolean) -> Unit,
    onRefreshRetried: (listKey: Long) -> Unit,
    onRefresh: () -> Unit = { paging?.refresh() },
    mode: PhotoGridMode = PhotoGridMode.Grid,
    isHeaderEdgeToEdge: Boolean = false,
    header: @Composable () -> Unit,
    items: LazyStaggeredGridScope.() -> Unit
) {
    paging?.let {
        RefreshErrorEffect(
            paging = it,
            retryLists = refreshRetries,
            onChange = onRefreshError,
            onRetried = onRefreshRetried
        )
    }

    PhotoGridLayout(
        modifier = modifier,
        mode = mode,
        state = state,
        contentPadding = if (isHeaderEdgeToEdge) {
            PaddingValues(bottom = contentPadding.calculateBottomPadding())
        } else {
            contentPadding
        },
        refreshIndicator = rememberRefreshIndicator(
            isRefreshing = paging?.let { it.isRefreshing && it.itemCount > 0 } == true,
            onRefresh = onRefresh
        ),
        refreshTopInset = if (isHeaderEdgeToEdge) contentPadding.calculateTopPadding() else 0.dp
    ) {
        item(key = HEADER_KEY, span = StaggeredGridItemSpan.FullLine) {
            val appSize = AppTheme.size

            Box(
                modifier = if (isHeaderEdgeToEdge) {
                    Modifier.raised(appSize.photoGrid.spacing)
                } else {
                    Modifier.mosaicHeaderPadding(contentPadding)
                }
            ) {
                header()
            }
        }

        items()
    }
}

/** Takes back the hairline the grid puts after its refresh line, so no strip is left over a photo at the very top. */
private fun Modifier.raised(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = by.roundToPx().coerceAtMost(placeable.height)

    layout(placeable.width, placeable.height - shift) { placeable.place(0, -shift) }
}

/** Keeps the text of a header off the edges of the mosaic and off the first photos under it. */
@Composable
fun Modifier.mosaicHeaderPadding(contentPadding: PaddingValues): Modifier {
    val appPadding = AppTheme.padding
    val layoutDirection = LocalLayoutDirection.current

    return padding(
        start = contentPadding.calculateStartPadding(layoutDirection),
        end = contentPadding.calculateEndPadding(layoutDirection),
        bottom = appPadding.mediumSpecial
    )
}