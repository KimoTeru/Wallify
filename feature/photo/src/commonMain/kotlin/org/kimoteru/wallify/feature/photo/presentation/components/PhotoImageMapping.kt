package org.kimoteru.wallify.feature.photo.presentation.components

import org.kimoteru.wallify.core.common.extensions.toArgbOrNull
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.photo.aspectRatioOrNull
import org.kimoteru.wallify.core.presentation.photo.forQuality
import org.kimoteru.wallify.core.presentation.photo.forScreen
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi

/** Proportions of a photo the backend sent no size for. */
private const val SQUARE_RATIO = 1f

internal fun Photo.toImageUi(detailQuality: ImageQuality, listQuality: ImageQuality): PhotoImageUi = PhotoImageUi(
    photoId = id,
    lowUrl = urls.forQuality(ImageQuality.Low),
    highUrl = urls.forScreen(detailQuality),
    fullUrl = urls.full,
    placeholderKey = urls.forQuality(listQuality),
    colorArgb = color.toArgbOrNull(),
    aspectRatio = aspectRatioOrNull() ?: SQUARE_RATIO
)

/** The feed shows the photo of the day in its large version: from the small one it would open blurred. */
internal fun PhotoCardUi.toImageUi(): PhotoImageUi = PhotoImageUi(
    photoId = id,
    lowUrl = lowImageUrl,
    highUrl = largeImageUrl ?: imageUrl,
    fullUrl = largeImageUrl ?: imageUrl,
    placeholderKey = largeImageUrl ?: imageUrl,
    colorArgb = colorArgb,
    aspectRatio = aspectRatio ?: SQUARE_RATIO
)