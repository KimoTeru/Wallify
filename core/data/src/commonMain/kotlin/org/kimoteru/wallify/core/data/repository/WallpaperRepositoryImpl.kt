package org.kimoteru.wallify.core.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.flatMap
import org.kimoteru.wallify.core.domain.repository.DownloadRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperRepository
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperChange
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.managers.image.PhotoTopReader
import org.kimoteru.wallify.core.platform.managers.image.isCalm
import org.kimoteru.wallify.core.platform.managers.wallpaper.WallpaperSetter
import org.koin.core.annotation.Singleton

/**
 * Takes the original from the downloads of the user and downloads it there first if it is missing, so a photo is never
 * downloaded twice. Works in the scope of the app: a closed screen does not stop it, the user is told of its end on
 * any screen.
 */
@Singleton
class WallpaperRepositoryImpl(
    private val downloadRepository: DownloadRepository,
    private val wallpaperSetter: WallpaperSetter,
    private val photoTopReader: PhotoTopReader,
    private val dispatchers: AppDispatchers,
    private val scope: CoroutineScope
) : WallpaperRepository {

    override val lockScreen: LockScreenWallpaper
        get() = wallpaperSetter.lockScreen

    override val screenRatio: Float
        get() = wallpaperSetter.screenRatio

    override val change: StateFlow<WallpaperChange?>
        field = MutableStateFlow(null)

    override val results: SharedFlow<WallpaperResult>
        field = MutableSharedFlow(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** The wallpaper being set, so a new choice can stop it. */
    private var job: Job? = null

    // The small image is in the cache already: the user has seen it in a list or on the screen of the photo.
    override suspend fun hasCalmTop(photo: Photo): Boolean =
        photoTopReader.read(photo.urls.small)?.isCalm() ?: false

    override fun set(photo: Photo, placement: WallpaperPlacement) {
        val current = change.value
        val isSettingThisPhoto = current != null && current.photo.id == photo.id && current.stage.isRunning

        if (!isSettingThisPhoto) {
            job?.cancel()
            change.value = WallpaperChange(photo = photo, stage = WallpaperStage.Preparing)
            job = scope.launch(dispatchers.io) { run(photo, placement) }
        }
    }

    override suspend fun openLockScreenSettings(): Response<Unit> = wallpaperSetter.openLockScreenSettings()

    /** Gets the original and sets it, telling the stages and then the result. */
    private suspend fun run(photo: Photo, placement: WallpaperPlacement) {
        val original = downloadRepository
            .getOriginal(photo) { progress -> show(photo, WallpaperStage.Downloading(progress)) }
        val answer = original?.flatMap { location ->
            show(photo, WallpaperStage.Applying)
            wallpaperSetter.set(location = location, name = photo.id, placement = placement)
        }

        when (answer) {
            is Response.Success -> {
                show(photo, WallpaperStage.Done)
                results.emit(WallpaperResult.Changed(photo))
            }
            is Response.Error -> {
                forget(photo)
                results.emit(WallpaperResult.Failed(photo, placement, answer.errorData))
            }
            // The user has stopped the download himself: there is nothing to tell.
            null -> forget(photo)
        }
    }

    /** Removes the change of [photo] from the screen, unless another photo has taken its place. */
    private fun forget(photo: Photo) {
        change.update { current -> current.takeIf { it?.photo?.id != photo.id } }
    }

    /** The last words of a cancelled change are not shown over the new one. */
    private fun show(photo: Photo, stage: WallpaperStage) {
        change.update { current -> if (current?.photo?.id == photo.id) current.copy(stage = stage) else current }
    }
}