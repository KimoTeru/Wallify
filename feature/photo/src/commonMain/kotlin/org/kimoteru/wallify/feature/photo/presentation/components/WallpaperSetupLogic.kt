package org.kimoteru.wallify.feature.photo.presentation.components

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi
import org.koin.core.annotation.Factory

/** Remembers the choice of a wallpaper while its setup is open. */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class WallpaperSetupLogic(
    private val deviceClock: DeviceClock
) : BaseComponentLogic<UiState, UiEvent, Nothing>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        val wallpaper = uiState.value.wallpaper

        when (event) {
            is UiEvent.Hide -> updateWallpaper(null)
            is UiEvent.UpdateTarget -> updateWallpaper(wallpaper?.copy(target = event.target))
            is UiEvent.UpdateIsSameFrame -> updateWallpaper(wallpaper?.copy(hasSameFrame = event.isSame))
        }
    }

    /** Opens the setup for a screen of [screenRatio] with the time of this moment on it. */
    fun show(lockScreen: LockScreenWallpaper, screenRatio: Float) {
        updateWallpaper(WallpaperUi(lockScreen = lockScreen, screenRatio = screenRatio, time = deviceClock.now()))
    }

    /** Tells the open setup whether a place may be opened over the photo. */
    fun updateHasRoomOver(hasRoomOver: Boolean) {
        updateWallpaper(uiState.value.wallpaper?.copy(hasRoomOver = hasRoomOver))
    }

    /** Keeps the time on the screens real, only while they are seen. Never returns. */
    suspend fun followClock() {
        uiState
            .mapDistinctBy { state -> state.wallpaper != null }
            .flatMapLatest { isOpen -> if (isOpen) deviceClock.minutes() else emptyFlow() }
            .collect { time -> updateTime(time) }
    }

    /** Puts the new minute on the open screens. */
    private fun updateTime(time: DeviceTime) {
        updateWallpaper(uiState.value.wallpaper?.copy(time = time))
    }

    /** The one place the state changes. */
    private fun updateWallpaper(wallpaper: WallpaperUi?) {
        uiState.update { it.copy(wallpaper = wallpaper) }
    }
}