package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.common.extensions.At
import org.kimoteru.wallify.core.common.extensions.Bullet
import org.kimoteru.wallify.core.common.extensions.Space
import org.kimoteru.wallify.core.common.extensions.initials
import org.kimoteru.wallify.core.common.extensions.toArgbOrNull
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.user.User

/**
 * The logic picks the addresses, parses the color and counts the proportions, so nothing is computed while a list
 * scrolls.
 */
@Immutable
@Serializable
data class PhotoCardUi(
    val id: String,
    val imageUrl: String,
    val lowImageUrl: String,
    /** Width / height, `null` when the size is unknown. */
    val aspectRatio: Float?,
    /** The dominant color as `0xFFRRGGBB`, `null` when the backend sent none. */
    val colorArgb: Long?,
    val author: AvatarUi? = null,
    /** For the one photo a screen shows much larger than a card; `null` where there is none. */
    val largeImageUrl: String? = null
)

@Immutable
@Serializable
data class AvatarUi(
    val name: String,
    val initials: String,
    val imageUrl: String? = null
)

/** Without [withAuthor] the card shows no author: the photos of a profile are all the same author. */
fun Photo.toCardUi(
    quality: ImageQuality,
    largeImageUrl: String? = null,
    withAuthor: Boolean = true
): PhotoCardUi = PhotoCardUi(
    id = id,
    imageUrl = urls.forQuality(quality),
    lowImageUrl = urls.forQuality(ImageQuality.Low),
    aspectRatio = aspectRatioOrNull(),
    colorArgb = color.toArgbOrNull(),
    author = user?.takeIf { withAuthor }?.let { author -> author.toAvatarUi(imageUrl = author.profileImage?.small) },
    largeImageUrl = largeImageUrl
)

fun User.toAvatarUi(imageUrl: String?): AvatarUi = AvatarUi(
    name = name,
    initials = name.initials(),
    imageUrl = imageUrl
)

fun User.handle(): String = String.At + username

fun User.profileSubtitle(): String =
    listOfNotNull(handle(), location).joinToString(String.Space + String.Bullet + String.Space)

fun Photo.aspectRatioOrNull(): Float? {
    val hasSize = width > 0 && height > 0

    return if (hasSize) width / height.toFloat() else null
}