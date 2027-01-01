package org.kimoteru.wallify.core.common.extensions

data class DiffListResult<T>(
    val added: List<T>,
    val updated: List<T>,
    val removed: List<T>
)

fun <T> List<T>.diffById(
    newList: List<T>,
    getId: (T) -> Long
): DiffListResult<T> {
    val oldMap = associateBy(getId)

    val added = newList.filter { getId(it) !in oldMap }
    val updated = newList.filter { item ->
        val existing = oldMap[getId(item)]
        existing != null && existing != item
    }
    val removed = (oldMap.keys - newList.associateBy(getId).keys)
        .mapNotNull { oldMap[it] }

    return DiffListResult(added, updated, removed)
}

/** The order does not matter; two missing lists are equal. */
fun <T> List<T>?.listsEqualById(
    listsEqual: List<T>?, idSelector: (T) -> Any
): Boolean = if (this == null || listsEqual == null) {
    this == null && listsEqual == null
} else {
    size == listsEqual.size && map(idSelector).toSet() == listsEqual.map(idSelector).toSet()
}