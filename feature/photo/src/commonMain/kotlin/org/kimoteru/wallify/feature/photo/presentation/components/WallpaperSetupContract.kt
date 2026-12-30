package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

object WallpaperSetupContract {

    @Immutable
    data class UiState(
        /** `null` while the setup is closed. */
        val wallpaper: WallpaperUi? = null
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Hide : UiEvent

        data class UpdateTarget(val target: WallpaperTargetUi) : UiEvent

        data class UpdateIsSameFrame(val isSame: Boolean) : UiEvent
    }
}