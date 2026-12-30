package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage

/** A change that stays at its first stage until the test moves [change]. */
class FakeWallpaperRepository(
    override val lockScreen: LockScreenWallpaper = LockScreenWallpaper.Own
) : WallpaperRepository {
    override val screenRatio: Float = 0.5f
    override val change = MutableStateFlow<WallpaperChange?>(null)
    override val results = MutableSharedFlow<WallpaperResult>(extraBufferCapacity = 1)

    /** Ids of the photos asked to become the wallpaper, in order. */
    val requested = mutableListOf<String>()

    /** Where each of [requested] was to be put. */
    val placements = mutableListOf<WallpaperPlacement>()

    /** How many times the page of the lock screen was opened. */
    var settingsOpened = 0

    /** Answer of the settings instead of a success. */
    var settingsFailure: ResponseError? = null

    /** Whether every photo has an even top. */
    var isCalmTop = true

    override suspend fun hasCalmTop(photo: Photo): Boolean = isCalmTop

    override fun set(photo: Photo, placement: WallpaperPlacement) {
        requested += photo.id
        placements += placement
        change.value = WallpaperChange(photo = photo, stage = WallpaperStage.Preparing)
    }

    override suspend fun openLockScreenSettings(): Response<Unit> {
        settingsOpened++
        return settingsFailure?.let { Response.Error(it) } ?: Response.Success(Unit)
    }
}