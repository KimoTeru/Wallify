package org.kimoteru.wallify.core.model.wallpaper

import kotlin.test.Test
import kotlin.test.assertEquals

class WallpaperStageTest {

    @Test
    fun wallpaperIsBeingSetAtEveryStageButTheLast() {
        val stages = listOf(
            WallpaperStage.Preparing,
            WallpaperStage.Downloading(0f),
            WallpaperStage.Downloading(1f),
            WallpaperStage.Applying,
            WallpaperStage.Done
        )

        assertEquals(listOf(true, true, true, true, false), stages.map { stage -> stage.isRunning })
    }
}