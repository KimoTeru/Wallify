package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange
import org.kimoteru.wallify.core.designsystem.ui.layout.ContentMessageLayout
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.designsystem.ui.paging.KnownItems
import org.kimoteru.wallify.core.designsystem.ui.paging.RefreshErrorEffect
import org.kimoteru.wallify.core.designsystem.ui.paging.isEmpty
import org.kimoteru.wallify.core.designsystem.ui.paging.isRefreshing
import org.kimoteru.wallify.core.designsystem.ui.paging.refreshError
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.RefreshIndicator
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.refreshIndicatorItem
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.rememberRefreshIndicator
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox

/** Content type of a loaded card of [PagingPhotoGrid]. */
private const val ITEM_CONTENT_TYPE = "item"

/** Content type of a placeholder in a lazy grid, so the grid reuses the nodes of one for another. */
const val PLACEHOLDER_CONTENT_TYPE = "placeholder"

/**
 * Scroll state of a grid that shows one list at a time. It survives a rotation and the screen leaving the stack, and
 * starts again at the top when any of [keys] changes: the list is another one (a topic, a search, a tab, a new set),
 * and the position in the old one means nothing there. Without the keys a new list opens already scrolled.
 */
@Composable
fun rememberPhotoGridState(vararg keys: Any?): LazyStaggeredGridState =
    rememberSaveable(*keys, saver = LazyStaggeredGridState.Saver) { LazyStaggeredGridState() }

/**
 * Mosaic of photo cards: columns by window width and by [mode], a hairline between the cards. [mode] is the
 * user's choice from the root by default; a screen that always shows equal cards passes [PhotoGridMode.Grid].
 * The photos reach the edges of the window, under the floating navigation too, so only the top and the bottom of
 * [contentPadding] are taken; a header in the grid keeps its text off the edges itself. Cards of text pass
 * [isEdgeToEdge] `false`. [refreshIndicator] makes the grid pull to refresh: it is the first item of the grid, and
 * [refreshTopInset] is the height of a bar that lies over a photo at the very top. Cards
 * wrapped in [EnteringItem] come in a cascade when the list is shown for the first time.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGridLayout(
    modifier: Modifier = Modifier,
    mode: PhotoGridMode = LocalPhotoGridMode.current,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(),
    isEdgeToEdge: Boolean = true,
    refreshIndicator: RefreshIndicator? = null,
    refreshTopInset: Dp = 0.dp,
    content: LazyStaggeredGridScope.() -> Unit
) {
    val appSize = AppTheme.size

    val layoutDirection = LocalLayoutDirection.current

    // The zero-high indicator item still brings the grid spacing after it, and a lazy item cannot have a negative size,
    // so the top padding gives that spacing back: the cards stay where they were without the indicator.
    val indicatorSpacing = if (refreshIndicator != null) appSize.photoGrid.spacing else 0.dp
    val padding = PaddingValues(
        start = if (isEdgeToEdge) 0.dp else contentPadding.calculateStartPadding(layoutDirection),
        top = (contentPadding.calculateTopPadding() - indicatorSpacing).coerceAtLeast(0.dp),
        end = if (isEdgeToEdge) 0.dp else contentPadding.calculateEndPadding(layoutDirection),
        bottom = contentPadding.calculateBottomPadding()
    )
    val columns = rememberPhotoColumns(mode)

    // The grid is no blur source of its own: the screen marks the content around it (`FloatingBarScreen`), one
    // source per screen.
    val bringIntoView = rememberKeyboardBringIntoView()

    CompositionLocalProvider(
        LocalEntranceTracker provides rememberEntranceTracker(state),
        LocalBringIntoViewSpec provides bringIntoView
    ) {
        LazyVerticalStaggeredGrid(
            modifier = modifier
                .applyIfNotNull { bringIntoView.modifier }
                .applyIfNotNull { refreshIndicator?.modifier }
                .fadeOnChange(columns),
            state = state,
            columns = StaggeredGridCells.Fixed(columns),
            contentPadding = padding,
            horizontalArrangement = Arrangement.spacedBy(appSize.photoGrid.spacing),
            verticalItemSpacing = appSize.photoGrid.spacing
        ) {
            refreshIndicator?.let { refreshIndicatorItem(indicator = it, topInset = refreshTopInset) }
            content()
        }
    }
}

/** Placeholder grid shown while the first page loads. */
@Composable
fun PhotoGridShimmer(
    modifier: Modifier = Modifier,
    mode: PhotoGridMode = LocalPhotoGridMode.current,
    contentPadding: PaddingValues = PaddingValues(),
    isEdgeToEdge: Boolean = true
) {
    val appRatio = AppTheme.ratio

    val ratios = listOf(
        appRatio.image.portrait,
        appRatio.image.square,
        appRatio.image.landscape,
        appRatio.image.portrait,
        appRatio.image.landscape,
        appRatio.image.square
    )

    PhotoGridLayout(
        modifier = modifier,
        mode = mode,
        contentPadding = contentPadding,
        isEdgeToEdge = isEdgeToEdge
    ) {
        items(count = ratios.size * 2) { index ->
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratios[index % ratios.size]),
                shape = RectangleShape
            )
        }
    }
}

/**
 * Photo masonry over a paged list with every state: shimmer while loading, an error with retry on the whole content
 * while there are no photos, an empty message, a loader or a failure with retry under the list for the next page and
 * pull to refresh, which asks the backend whatever the age of the list. A failed refresh over shown photos goes to
 * [onRefreshError] and is repeated when its key gets into [refreshRetries] ([RefreshErrorEffect], answered with
 * [onRefreshRetried]). [itemContent] draws one item,
 * usually a [PhotoCard] with the same [mode]; an item that is not loaded yet is a [PhotoCardPlaceholder].
 * [isEdgeToEdge] is the one of [PhotoGridLayout].
 */
@Composable
fun <T : Any> PagingPhotoGrid(
    modifier: Modifier = Modifier,
    paging: LazyPagingItems<T>,
    itemKey: (T) -> Any,
    emptyText: String,
    refreshRetries: Set<Long>,
    onRefreshError: (listKey: Long, error: ResponseError?, hasItems: Boolean) -> Unit,
    onRefreshRetried: (listKey: Long) -> Unit,
    mode: PhotoGridMode = LocalPhotoGridMode.current,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(),
    isEdgeToEdge: Boolean = true,
    itemContent: @Composable (T) -> Unit
) {
    RefreshErrorEffect(
        paging = paging,
        retryLists = refreshRetries,
        onChange = onRefreshError,
        onRetried = onRefreshRetried
    )

    val knownItems = rememberKnownItems(paging = paging, id = itemKey)

    // The placeholders give way to the cards (or to a message) with a fade, not a jump.
    val contentModifier = modifier.fadeOnChange(paging.itemCount == 0 && paging.isRefreshing)

    when {
        paging.itemCount == 0 && paging.isRefreshing -> PhotoGridShimmer(
            modifier = contentModifier,
            mode = mode,
            contentPadding = contentPadding,
            isEdgeToEdge = isEdgeToEdge
        )

        paging.itemCount == 0 && paging.refreshError != null -> ErrorContentLayout(
            modifier = contentModifier,
            error = paging.refreshError?.responseError,
            onRetry = { paging.retry() }
        )

        paging.isEmpty -> ContentMessageLayout(
            modifier = contentModifier,
            title = emptyText
        )

        else -> PhotoGridLayout(
            modifier = contentModifier,
            mode = mode,
            state = state,
            contentPadding = contentPadding,
            isEdgeToEdge = isEdgeToEdge,
            refreshIndicator = rememberRefreshIndicator(
                isRefreshing = paging.isRefreshing,
                onRefresh = { paging.refresh() }
            )
        ) {
            cardItems(knownItems, mode, itemContent)
            appendStatusItem(paging = paging)
        }
    }
}

/** The cards of [knownItems]; a place whose item is not loaded holds a placeholder. */
private fun <T : Any> LazyStaggeredGridScope.cardItems(
    knownItems: KnownItems<T>,
    mode: PhotoGridMode,
    itemContent: @Composable (T) -> Unit
) {
    // A type per kind of item lets the grid reuse the nodes of a card for another card, not a placeholder.
    items(
        count = knownItems.count,
        key = knownItems::keyAt,
        contentType = { index ->
            if (knownItems.peek(index) != null) ITEM_CONTENT_TYPE else PLACEHOLDER_CONTENT_TYPE
        }
    ) { index ->
        val item = knownItems[index]

        EnteringItem(index = index.takeIf { item != null }) {
            if (item != null) itemContent(item) else PhotoCardPlaceholder(mode = mode)
        }
    }
}