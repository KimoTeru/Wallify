package org.kimoteru.wallify.core.designsystem.ui.modifier

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.extensions.maxOf

/** The heights of the items of a grid of [columns], so that a row can take the height of its tallest item. */
@Stable
class EqualRowHeightsState(private val columns: Int) {

    /** The measured height of an item by its index. */
    private val itemHeights = mutableStateMapOf<Int, Dp>()

    /** Which item was measured at an index. */
    private val itemKeys = mutableMapOf<Int, Any?>()

    /** The height of the tallest item in the row of [index]; `null` until the whole row is measured. */
    fun getRowMaxHeight(index: Int): Dp? {
        val rowStart = (index / columns) * columns
        return (1 until columns).fold(itemHeights[rowStart]) { acc, offset ->
            maxOf(acc, itemHeights[rowStart + offset])
        }
    }

    /** The own height of the item at [index], if it is measured. */
    fun getTrackedHeight(index: Int): Dp? = itemHeights[index]

    /** Remembers the measured height of the item at [index]. */
    fun setHeight(index: Int, height: Dp) {
        itemHeights[index] = height
    }

    /** Forgets the height, so the item is measured anew. */
    fun clearHeight(index: Int) {
        itemHeights.remove(index)
    }

    /** Forgets the height when another item has come to [index]. */
    fun invalidateIfKeyChanged(index: Int, itemKey: Any?) {
        if (itemKeys[index] != itemKey) {
            itemKeys[index] = itemKey
            clearHeight(index)
        }
    }
}

/** The heights of one grid, kept while it is shown. */
@Composable
fun rememberEqualRowHeights(columns: Int = 2): EqualRowHeightsState {
    return remember { EqualRowHeightsState(columns) }
}

/** Makes the item at [index] as tall as the tallest one in its row. */
fun Modifier.equalRowHeight(
    index: Int,
    state: EqualRowHeightsState,
    density: Density,
    itemKey: Any? = index
): Modifier = composed {
    LaunchedEffect(index, itemKey) {
        state.invalidateIfKeyChanged(index, itemKey)
    }

    this
        .applyIfNotNull { state.getRowMaxHeight(index)?.let { heightIn(min = it) } }
        .applyIfNull(state.getTrackedHeight(index)) {
            onSizeChanged { size ->
                state.setHeight(index, with(density) { size.height.toDp() })
            }
        }
}