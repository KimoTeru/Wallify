package org.kimoteru.wallify.core.presentation.photo

import org.jetbrains.compose.resources.StringResource
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.order_downloads
import org.kimoteru.wallify.core.resources.generated.resources.order_latest
import org.kimoteru.wallify.core.resources.generated.resources.order_oldest
import org.kimoteru.wallify.core.resources.generated.resources.order_popular
import org.kimoteru.wallify.core.resources.generated.resources.order_views

/** Label of an order of the photos of a user. */
enum class UserPhotosOrderUi(
    internal val domain: UserPhotosOrder,
    val label: StringResource
) {
    Latest(UserPhotosOrder.Latest, Res.string.order_latest),
    Popular(UserPhotosOrder.Popular, Res.string.order_popular),
    Views(UserPhotosOrder.Views, Res.string.order_views),
    Downloads(UserPhotosOrder.Downloads, Res.string.order_downloads),
    Oldest(UserPhotosOrder.Oldest, Res.string.order_oldest)
}

/** The order as a request takes it. */
fun UserPhotosOrderUi.toDomain(): UserPhotosOrder = domain

/** The order with its label, for the screen. */
fun UserPhotosOrder.toPresentation(): UserPhotosOrderUi = UserPhotosOrderUi.entries.first { it.domain == this }