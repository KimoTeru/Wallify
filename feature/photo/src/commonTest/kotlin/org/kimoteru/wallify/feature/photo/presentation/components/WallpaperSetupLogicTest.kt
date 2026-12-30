package org.kimoteru.wallify.feature.photo.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.platform.time.DeviceClock
import org.kimoteru.wallify.core.testing.fake.FakeClockFormat
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider
import org.kimoteru.wallify.core.testing.fake.FakeTimeZoneProvider
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi

class WallpaperSetupLogicTest {

    private val logic = WallpaperSetupLogic(DeviceClock(FakeTimeProvider(), FakeTimeZoneProvider(), FakeClockFormat()))

    @Test
    fun choiceIsKeptWhileTheSetupIsOpen() {
        logic.show(LockScreenWallpaper.Own, screenRatio = 0.5f)

        logic.obtainUiEvent(UiEvent.UpdateTarget(WallpaperTargetUi.Lock))
        logic.obtainUiEvent(UiEvent.UpdateIsSameFrame(isSame = false))

        val wallpaper = logic.uiState.value.wallpaper
        assertEquals(WallpaperTargetUi.Lock, wallpaper?.target)
        assertEquals(false, wallpaper?.hasSameFrame)
    }

    @Test
    fun closedSetupStaysClosedWhenALateAnswerComes() {
        logic.show(LockScreenWallpaper.Own, screenRatio = 0.5f)
        logic.obtainUiEvent(UiEvent.Hide)

        logic.updateHasRoomOver(true)

        assertNull(logic.uiState.value.wallpaper)
    }
}