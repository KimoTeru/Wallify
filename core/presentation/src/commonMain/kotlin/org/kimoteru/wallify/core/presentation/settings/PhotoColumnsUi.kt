package org.kimoteru.wallify.core.presentation.settings

/** A `null` [count] leaves it to the window width. */
enum class PhotoColumnsUi(val count: Int?) {
    Auto(null),
    One(1),
    Two(2),
    Three(3),
    Four(4)
}

fun PhotoColumnsUi.toDomain(): Int? = count

fun Int?.toPhotoColumns(): PhotoColumnsUi = PhotoColumnsUi.entries.first { columns -> columns.count == this }