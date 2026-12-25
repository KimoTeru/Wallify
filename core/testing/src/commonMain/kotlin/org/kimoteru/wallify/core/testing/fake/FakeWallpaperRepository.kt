package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage

/** A change that stays at its first stage until the test moves [change]. */
class FakeWallpaperRepository : WallpaperRepository {
    override val change = MutableStateFlow<WallpaperChange?>(null)
    override val results = MutableSharedFlow<WallpaperResult>(extraBufferCapacity = 1)

    val requested = mutableListOf<String>()

    override fun set(photo: Photo) {
        requested += photo.id
        change.value = WallpaperChange(photo = photo, stage = WallpaperStage.Preparing)
    }
}