package org.kimoteru.wallify.core.designsystem.ui.paging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.ItemSnapshotList
import androidx.paging.compose.LazyPagingItems

/** [KnownItems] of [paging] for as long as the list is on the screen. [id] tells one item from another. */
@Composable
fun <T : Any> rememberKnownItems(paging: LazyPagingItems<T>, id: (T) -> Any): KnownItems<T> =
    remember(paging) { KnownItems(paging = paging, id = id) }

/**
 * Items of [paging] that were loaded at least once. A list from Room is read anew after every write to its tables (the
 * next page, an opened photo), and only the items around the place of the user come back at once; the others turn into
 * placeholders of another height, and a mosaic jumps on the way back up. Here they stay what they were until they are
 * read again.
 */
class KnownItems<T : Any>(
    private val paging: LazyPagingItems<T>,
    private val id: (T) -> Any
) {
    /** The items seen so far, by their places. */
    private val memory = IndexedMemory<T>(id)

    /** The snapshot of the list that [memory] already holds. */
    private var remembered: ItemSnapshotList<T>? = null

    /** Places in the list, the size a grid is laid out by. */
    val count: Int
        get() = paging.itemCount

    /** The item without a request for it to be loaded; `null` when it has never been. */
    fun peek(index: Int): T? {
        rememberSnapshot()
        return memory[index]
    }

    /** The item and a request to load it, if it is not in the list now. */
    operator fun get(index: Int): T? {
        paging[index]
        return peek(index)
    }

    /** Key for a lazy list ([LazyPagingItems.keyAt]). */
    fun keyAt(index: Int): Any = peek(index)?.let(id) ?: "placeholder:$index"

    /** Takes into [memory] what the list holds now, once per snapshot. */
    private fun rememberSnapshot() {
        val snapshot = paging.itemSnapshotList

        if (snapshot !== remembered) {
            remembered = snapshot
            memory.update(offset = snapshot.placeholdersBefore, items = snapshot.items, size = snapshot.size)
        }
    }
}

/**
 * Items by their places in a list of which only a part is given at a time. A given item that differs from the one
 * remembered at its place means another list (a new search, new photos at the top), and the memory of the old one goes.
 * No item is ever at two places: a lazy list fails on equal keys.
 */
internal class IndexedMemory<T : Any>(private val id: (T) -> Any) {

    /** The remembered items by their places. */
    private val items = mutableMapOf<Int, T>()

    /** The item remembered at [index]. */
    operator fun get(index: Int): T? = items[index]

    /** Takes a given part of the list that starts at [offset]; the list has [size] places now. */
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