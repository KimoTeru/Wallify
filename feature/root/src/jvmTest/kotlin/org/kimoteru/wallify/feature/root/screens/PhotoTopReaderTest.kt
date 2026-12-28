package org.kimoteru.wallify.feature.root.screens

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import java.awt.Color
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.platform.managers.image.JvmPhotoTopReader

/** Here and not in `core:platform`: images are decoded by the native library of Compose, and only screens have it. */
class PhotoTopReaderTest {

    /** The upper tenth of the photo is red, and the rest of it is blue. */
    @OptIn(DelicateCoilApi::class)
    @Test
    fun onlyTheTopOfAPhotoIsRead() = runBlocking {
        val file = createTempFile("photo", ".png").toFile()
        val photo = BufferedImage(512, 256, BufferedImage.TYPE_INT_RGB).apply {
            createGraphics().run {
                color = Color.BLUE
                fillRect(0, 0, 512, 256)
                color = Color.RED
                fillRect(0, 0, 512, 26)
                dispose()
            }
        }
        ImageIO.write(photo, "png", file)
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build())
        try {
            val reader = JvmPhotoTopReader(AppDispatchersImpl())

            val top = assertNotNull(reader.read("file://${file.path}"))
            assertEquals(256, top.width)
            assertTrue(top.pixels.isNotEmpty() && top.pixels.all { pixel -> pixel == Color.RED.rgb })
            assertNull(reader.read("file:///no/such/photo.png"))
        } finally {
            SingletonImageLoader.reset()
            file.delete()
        }
    }
}