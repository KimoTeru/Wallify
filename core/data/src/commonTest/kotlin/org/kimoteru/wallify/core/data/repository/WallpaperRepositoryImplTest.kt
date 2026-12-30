package org.kimoteru.wallify.core.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.WallpaperResult
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.managers.image.PhotoTop
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.kimoteru.wallify.core.testing.fake.FakeDownloadRepository
import org.kimoteru.wallify.core.testing.fake.FakePhotoTopReader
import org.kimoteru.wallify.core.testing.fake.FakeWallpaperSetter

@OptIn(ExperimentalCoroutinesApi::class)
class WallpaperRepositoryImplTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val downloads = FakeDownloadRepository()
    private val setter = FakeWallpaperSetter()
    private val tops = FakePhotoTopReader()
    private val results = mutableListOf<WallpaperResult>()

    @Test
    fun screensAreWhatTheSystemSays() = test { repository ->
        assertEquals(setter.lockScreen, repository.lockScreen)
        assertEquals(setter.screenRatio, repository.screenRatio)
        assertEquals(Response.Success(Unit), repository.openLockScreenSettings())
    }

    @Test
    fun everyStageIsShownAndTheEndIsTold() = test { repository ->
        val download = CompletableDeferred<Response<String>>()
        downloads.originalAnswer = { download.await() }
        val applying = CompletableDeferred<Unit>().also { setter.gate = it }

        repository.set(photo("lake"), Placement)
        assertEquals(WallpaperStage.Preparing, repository.change.value?.stage)

        download.complete(Response.Success("/photos/lake"))
        assertEquals(WallpaperStage.Applying, repository.change.value?.stage)

        applying.complete(Unit)
        assertEquals(WallpaperStage.Done, repository.change.value?.stage)
        assertEquals(listOf("/photos/lake"), setter.setFiles)
        assertEquals(listOf<WallpaperResult>(WallpaperResult.Changed(photo("lake"))), results)
    }

    @Test
    fun photoIsPutTheWayTheUserHasFramedIt() = test { repository ->
        repository.set(photo("lake"), Placement)

        assertEquals(listOf(Placement), setter.placements)
    }

    @Test
    fun downloadTellsItsProgress() = test { repository ->
        downloads.originalAnswer = { onProgress ->
            onProgress(0.4f)
            CompletableDeferred<Response<String>>().await()
        }

        repository.set(photo("lake"), Placement)

        assertEquals(WallpaperStage.Downloading(0.4f), repository.change.value?.stage)
    }

    @Test
    fun samePhotoIsNotSetTwiceAtOnceButIsSetAgainLater() = test { repository ->
        val applying = CompletableDeferred<Unit>().also { setter.gate = it }
        repository.set(photo("lake"), Placement)
        repository.set(photo("lake"), Placement)
        applying.complete(Unit)
        assertEquals(1, setter.setFiles.size)

        repository.set(photo("lake"), Placement)

        assertEquals(2, setter.setFiles.size)
    }

    @Test
    fun anotherPhotoTakesThePlaceOfTheRunningOne() = test { repository ->
        val first = CompletableDeferred<Response<String>>()
        downloads.originalAnswer = { first.await() }
        repository.set(photo("lake"), Placement)
        downloads.originalAnswer = null

        repository.set(photo("sea"), Placement)
        first.complete(Response.Success("/photos/lake"))

        assertEquals(listOf("/photos/sea"), setter.setFiles)
        assertEquals("sea", repository.change.value?.photo?.id)
    }

    @Test
    fun failedChangeLeavesNoStageAndTellsWhy() = test { repository ->
        val error = ResponseError(message = "refused")
        setter.failure = error

        repository.set(photo("lake"), Placement)

        assertNull(repository.change.value)
        assertEquals(listOf<WallpaperResult>(WallpaperResult.Failed(photo("lake"), Placement, error)), results)
    }

    @Test
    fun downloadStoppedByTheUserEndsInSilence() = test { repository ->
        downloads.originalAnswer = { null }

        repository.set(photo("lake"), Placement)

        assertNull(repository.change.value)
        assertTrue(results.isEmpty())
        assertTrue(setter.setFiles.isEmpty())
    }

    /** Even, striped, and one that cannot be loaded. */
    @Test
    fun topOfThePhotoIsLookedAt() = test { repository ->
        val photo = photo("lake")
        assertFalse(repository.hasCalmTop(photo))

        tops.tops[photo.urls.small] = PhotoTop(width = 64, pixels = IntArray(640) { 0x808080 })
        assertTrue(repository.hasCalmTop(photo))

        tops.tops[photo.urls.small] = PhotoTop(width = 64, pixels = IntArray(640) { it % 2 * 0xFFFFFF })
        assertFalse(repository.hasCalmTop(photo))
    }

    private fun test(block: suspend TestScope.(WallpaperRepositoryImpl) -> Unit) = runTest(dispatcher) {
        val repository = WallpaperRepositoryImpl(
            downloadRepository = downloads,
            wallpaperSetter = setter,
            photoTopReader = tops,
            dispatchers = FakeAppDispatchers(dispatcher),
            scope = backgroundScope
        )
        backgroundScope.launch { repository.results.collect { result -> results += result } }
        block(repository)
    }

    private companion object {
        val Placement = WallpaperPlacement(
            mapOf(WallpaperScreen.Lock to WallpaperCrop(left = 0.1f, top = 0f, right = 0.6f, bottom = 1f)),
            screenRatio = 0.5f
        )
    }
}