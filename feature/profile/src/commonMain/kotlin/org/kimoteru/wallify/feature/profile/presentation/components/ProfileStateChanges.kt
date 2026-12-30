package org.kimoteru.wallify.feature.profile.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.profileSubtitle
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

internal fun MutableStateFlow<UiState>.showLoading() {
    update { it.copy(isLoading = true, error = null) }
}

internal fun MutableStateFlow<UiState>.showLoadError(error: ResponseError) {
    update { it.copy(isLoading = false, error = error) }
}

internal fun MutableStateFlow<UiState>.showUser(user: User, isOwn: Boolean) {
    update {
        it.copy(
            user = user,
            avatar = user.toAvatarUi(imageUrl = user.profileImage?.large),
            userSubtitle = user.profileSubtitle(),
            isOwn = isOwn,
            isLoading = false,
            error = null
        )
    }
}