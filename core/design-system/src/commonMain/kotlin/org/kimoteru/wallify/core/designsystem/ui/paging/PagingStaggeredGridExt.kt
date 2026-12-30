package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.paging.compose.LazyPagingItems

/** An extra item (banner, ad, header) shown at [globalIndex] inside a paged staggered grid. */
@Immutable
data class PagingStaggeredInsert(
    val globalIndex: Int,
    val key: Any = -1,
    val span: StaggeredGridItemSpan,
    val content: @Composable LazyStaggeredGridItemScope.() -> Unit
)

/**
 * Adds all [paging] items to a `LazyVerticalStaggeredGrid`, with an optional [insert] placed at its index.
 * [itemKey] must return a stable unique key for the paging item at the given index, see [keyAt].
 */
fun <T : Any> LazyStaggeredGridScope.pagingItemsWithInsert(
    paging: LazyPagingItems<T>,
    insert: PagingStaggeredInsert? = null,
    itemKey: (index: Int) -> Any,
    itemSpan: (index: Int) -> StaggeredGridItemSpan = { StaggeredGridItemSpan.SingleLane },
    itemContent: @Composable LazyStaggeredGridItemScope.(index: Int) -> Unit
) {
    val insertAt = insert?.globalIndex?.coerceIn(0, paging.itemCount) ?: paging.itemCount

    pagingRange(0 until insertAt, itemKey, itemSpan, itemContent)

    if (insert != null) {
        item(
            key = insert.key,
            span = insert.span
        ) {
            insert.content(this)
        }

        pagingRange(insertAt until paging.itemCount, itemKey, itemSpan, itemContent)
    }
}

/** The paged items of [range], each under its own index in the list. */
private fun LazyStaggeredGridScope.pagingRange(
    range: IntRange,
    itemKey: (index: Int) -> Any,
    itemSpan: (index: Int) -> StaggeredGridItemSpan,
    itemContent: @Composable LazyStaggeredGridItemScope.(index: Int) -> Unit
) {
    items(
        count = range.count(),
        key = { offset -> itemKey(range.first + offset) },
        span = { offset -> itemSpan(range.first + offset) }
    ) { offset ->
        itemContent(range.first + offset)
    }
}