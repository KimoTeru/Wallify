package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

/** State and events of the choice of a wallpaper ([WallpaperSetupLogic]). */
object WallpaperSetupContract {

    /** What the open choice holds. */
    @Immutable
    data class UiState(
        /** The photo being framed for the screens, `null` while the setup is closed. */
        val wallpaper: WallpaperUi? = null
    ) : BaseContract.UiState

    /** What the user does inside the open setup. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Closes the setup. */
        data object Hide : UiEvent

        /** Chooses the screens the photo goes to. */
        data class UpdateTarget(val target: WallpaperTargetUi) : UiEvent

        /** Frames both screens together or each by itself. */
        data class UpdateIsSameFrame(val isSame: Boolean) : UiEvent
    }
}