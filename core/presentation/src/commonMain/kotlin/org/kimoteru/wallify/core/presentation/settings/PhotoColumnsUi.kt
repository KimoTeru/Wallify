package org.kimoteru.wallify.core.presentation.settings

/** How many columns a photo grid uses. [count] is null when the window width decides. */
enum class PhotoColumnsUi(val count: Int?) {
    Auto(null),
    One(1),
    Two(2),
    Three(3),
    Four(4)
}

/** The number of columns as the settings keep it, for saving a choice. */
fun PhotoColumnsUi.toDomain(): Int? = count

/** The choice of the saved number of columns, for the screen. */
fun Int?.toPhotoColumns(): PhotoColumnsUi = PhotoColumnsUi.entries.first { columns -> columns.count == this }