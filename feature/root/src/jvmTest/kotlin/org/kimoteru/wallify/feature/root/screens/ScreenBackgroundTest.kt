package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook

/**
 * While two screens replace each other, both are drawn. A screen that leaves a gap without a background shows the old
 * one through itself, and a picture of a resting screen does not tell it: the root has the same background.
 */
@OptIn(ExperimentalTestApi::class)
class ScreenBackgroundTest {

    @Test
    fun feedCoversTheScreenUnderIt() = covers { SampleScreens.Feed() }

    @Test
    fun topicsCoverTheScreenUnderThem() = covers { SampleScreens.Topics() }

    @Test
    fun collectionsCoverTheScreenUnderThem() = covers { SampleScreens.Collections() }

    @Test
    fun collectionCoversTheScreenUnderIt() = covers { SampleScreens.Collection() }

    @Test
    fun randomPhotosCoverTheScreenUnderThem() = covers { SampleScreens.Random() }

    @Test
    fun profileCoversTheScreenUnderIt() = covers { SampleScreens.Profile() }

    @Test
    fun settingsCoverTheScreenUnderThem() = covers { SampleScreens.Settings() }

    @Test
    fun photoCoversTheScreenUnderIt() = covers { SampleScreens.Photo() }

    /** Without photos nothing but the background hides the old screen. */
    @Test
    fun emptyScreensCoverTheScreenUnderThem() {
        covers { SampleScreens.Feed(cards = emptyList()) }
        covers { SampleScreens.Topics(cards = emptyList()) }
        covers { SampleScreens.Collections(cards = emptyList()) }
        covers { SampleScreens.Collection(cards = emptyList()) }
        covers { SampleScreens.Random(cards = emptyList()) }
        covers { SampleScreens.Profile(cards = emptyList()) }
    }

    /** The glass decides what is drawn under the content, so each has its turn. */
    private fun covers(screen: @Composable () -> Unit) = GlassMaterial.entries.forEach { material ->
        screenTest(
            screen = {
                CompositionLocalProvider(LocalGlassLook provides GlassLook(material = material)) {
                    Box(modifier = Modifier.fillMaxSize().background(OldScreen)) {
                        BlurHost { screen() }
                    }
                }
            }
        ) {
            waitForIdle()
            val pixels = onRoot().captureToImage().toPixelMap()

            val seen = (0 until pixels.height).sumOf { y ->
                (0 until pixels.width).count { x -> pixels[x, y] == OldScreen }
            }
            assertEquals(0, seen, "pixels of the old screen are seen with $material")
        }
    }

    private companion object {
        /** Nothing in the app has this color. */
        val OldScreen = Color(red = 18, green = 254, blue = 52)
    }
}