package org.kimoteru.wallify.core.presentation.collection

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.photo.forQuality

/** A collection card ready to draw: the logic of the screen picks the address of the cover for its quality. */
@Immutable
data class CollectionCardUi(
    val id: String,
    val title: String,
    val totalPhotos: Int,
    val coverUrl: String?
)

/** The card of the collection with the cover of [quality]. */
fun PhotoCollection.toCardUi(quality: ImageQuality): CollectionCardUi = CollectionCardUi(
    id = id,
    title = title,
    totalPhotos = totalPhotos,
    coverUrl = coverPhoto?.urls?.forQuality(quality)
)