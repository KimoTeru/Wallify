package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.ItemSnapshotList
import androidx.paging.compose.LazyPagingItems

@Composable
fun <T : Any> rememberKnownItems(paging: LazyPagingItems<T>, id: (T) -> Any): KnownItems<T> =
    remember(paging) { KnownItems(paging = paging, id = id) }

/**
 * A list from Room is read anew after every write to its tables, and only the items around the user come back at once:
 * the rest turn into placeholders of another height, and a mosaic jumps on the way back up.
 */
class KnownItems<T : Any>(
    private val paging: LazyPagingItems<T>,
    private val id: (T) -> Any
) {
    private val memory = IndexedMemory<T>(id)

    private var remembered: ItemSnapshotList<T>? = null

    val count: Int
        get() = paging.itemCount

    /** `null` when the item has never been loaded. */
    fun peek(index: Int): T? {
        rememberSnapshot()
        return memory[index]
    }

    /** Unlike [peek], asks the list to load the item. */
    operator fun get(index: Int): T? {
        paging[index]
        return peek(index)
    }

    fun keyAt(index: Int): Any = peek(index)?.let(id) ?: "placeholder:$index"

    private fun rememberSnapshot() {
        val snapshot = paging.itemSnapshotList

        if (snapshot !== remembered) {
            remembered = snapshot
            memory.update(offset = snapshot.placeholdersBefore, items = snapshot.items, size = snapshot.size)
        }
    }
}

/**
 * A given item that differs from the remembered one means another list (a new search, new photos at the top). No item
 * is ever at two places: a lazy list fails on equal keys.
 */
internal class IndexedMemory<T : Any>(private val id: (T) -> Any) {

    private val items = mutableMapOf<Int, T>()

    operator fun get(index: Int): T? = items[index]

    fun update(offset: Int, items: List<T>, size: Int) {
        val given = items.withIndex().associate { (index, item) -> id(item) to offset + index }
        val isAnotherList = items.withIndex().any { (index, item) ->
            this.items[offset + index]?.let { known -> id(known) != id(item) } == true
        }

        if (isAnotherList) this.items.clear()
        this.items.entries.removeAll { (index, item) -> index >= size || given.getOrElse(id(item)) { index } != index }
        items.forEachIndexed { index, item -> this.items[offset + index] = item }
    }
}