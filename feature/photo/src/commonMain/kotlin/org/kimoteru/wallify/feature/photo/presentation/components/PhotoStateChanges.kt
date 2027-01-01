package org.kimoteru.wallify.feature.photo.presentation.components

import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

internal fun UiState.withPhoto(photo: Photo): UiState = copy(
    photo = photo,
    image = photo.toImageUi(detailQuality = detailImageQuality, listQuality = listImageQuality),
    author = photo.user?.let { user -> user.toAvatarUi(imageUrl = user.profileImage?.medium) },
    isLoading = false,
    error = null,
    memberCollectionIds = photo.currentUserCollectionIds.toSet()
)

internal fun UiState.withImageQualities(detailQuality: ImageQuality, listQuality: ImageQuality): UiState = copy(
    detailImageQuality = detailQuality,
    listImageQuality = listQuality,
    image = photo?.toImageUi(detailQuality = detailQuality, listQuality = listQuality) ?: image
)