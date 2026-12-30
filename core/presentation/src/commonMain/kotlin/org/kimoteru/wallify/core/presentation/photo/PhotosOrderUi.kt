package org.kimoteru.wallify.core.presentation.photo

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.order_latest
import org.kimoteru.wallify.core.resources.generated.resources.order_oldest
import org.kimoteru.wallify.core.resources.generated.resources.order_popular

/** Label of an order of the photos of a topic. */
enum class PhotosOrderUi(
    internal val domain: PhotosOrder,
    val label: StringResource
) {
    Latest(PhotosOrder.Latest, Res.string.order_latest),
    Popular(PhotosOrder.Popular, Res.string.order_popular),
    Oldest(PhotosOrder.Oldest, Res.string.order_oldest)
}

/** The order as a request takes it. */
fun PhotosOrderUi.toDomain(): PhotosOrder = domain

/** The order with its label, for the screen. */
fun PhotosOrder.toPresentation(): PhotosOrderUi = PhotosOrderUi.entries.first { it.domain == this }