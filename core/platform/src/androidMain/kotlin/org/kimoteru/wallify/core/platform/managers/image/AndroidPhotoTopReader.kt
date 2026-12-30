package org.kimoteru.wallify.core.platform.managers.image

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.koin.core.annotation.Singleton

/** Reads the upper strip of a photo from the Android bitmap the image loader gives. */
@Singleton
class AndroidPhotoTopReader(
    private val context: Context,
    private val dispatchers: AppDispatchers
) : PhotoTopReader {
    override suspend fun read(url: String): PhotoTop? = withContext(dispatchers.io) {
        // The pixels of a bitmap in the memory of the graphics card cannot be read.
        val request = ImageRequest.Builder(context).data(url).size(TOP_READ_SIZE).allowHardware(false).build()
        val bitmap = SingletonImageLoader.get(context).execute(request).image?.toBitmap() ?: return@withContext null
        val height = (bitmap.height * TOP_SHARE).toInt().coerceAtLeast(1)
        val pixels = IntArray(bitmap.width * height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, height)

        PhotoTop(width = bitmap.width, pixels = pixels)
    }
}