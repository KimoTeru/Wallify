package org.kimoteru.wallify.feature.profile.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.profileSubtitle
import org.kimoteru.wallify.core.presentation.photo.toAvatarUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState

/** Nothing is saved yet: the header waits for the backend, a failure of the last try is over. */
internal fun MutableStateFlow<UiState>.showLoading() {
    update { it.copy(isLoading = true, error = null) }
}

/** Nothing is saved and the backend failed: the failure takes the place of the header. */
internal fun MutableStateFlow<UiState>.showLoadError(error: ResponseError) {
    update { it.copy(isLoading = false, error = error) }
}

/** A loaded [user] also clears an earlier failure and gives the header its avatar and subtitle. */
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