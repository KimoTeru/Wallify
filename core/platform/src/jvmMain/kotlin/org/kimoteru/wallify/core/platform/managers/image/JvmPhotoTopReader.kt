package org.kimoteru.wallify.core.platform.managers.image

import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.toBitmap
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.koin.core.annotation.Singleton

/** Reads the upper strip of a photo from the Skia bitmap the image loader gives. */
@Singleton
class JvmPhotoTopReader(
    private val dispatchers: AppDispatchers
) : PhotoTopReader {
    override suspend fun read(url: String): PhotoTop? = withContext(dispatchers.io) {
        val context = PlatformContext.INSTANCE
        val request = ImageRequest.Builder(context).data(url).size(TOP_READ_SIZE).build()
        val bitmap = SingletonImageLoader.get(context).execute(request).image?.toBitmap() ?: return@withContext null
        val height = (bitmap.height * TOP_SHARE).toInt().coerceAtLeast(1)

        PhotoTop(
            width = bitmap.width,
            pixels = IntArray(bitmap.width * height) { index ->
                bitmap.getColor(index % bitmap.width, index / bitmap.width)
            }
        )
    }
}