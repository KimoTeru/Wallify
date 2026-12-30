package org.kimoteru.wallify.core.network.model.response.photo

import io.ktor.http.URLBuilder
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoUrls

/** Parameter of the image service: width of the answered picture. */
private const val IMAGE_WIDTH = "w"

/** Parameter of the image service: format of the answered file. */
private const val IMAGE_FORMAT = "fm"

/** The format every platform can set as wallpaper. */
private const val IMAGE_FORMAT_JPG = "jpg"

/** Parameter of the image service: name of the file to save instead of showing it. */
private const val IMAGE_DOWNLOAD = "dl"

/** Width of the `thumb` size. */
private const val THUMB_WIDTH = 200

/** Width of the `small` size. */
private const val SMALL_WIDTH = 400

/** Width of the `regular` size. */
private const val REGULAR_WIDTH = 1080

/** `max` never enlarges a photo that is smaller than asked. */
private const val IMAGE_FIT = "fit"

/** The value of [IMAGE_FIT] that keeps a small photo as it is. */
private const val IMAGE_FIT_MAX = "max"

/** Parameter of the image service: quality of the compression. */
private const val IMAGE_COMPRESSION = "q"

/** Wide enough for the window of a Retina screen; about 0.7 MB instead of the 4–5 MB of the full photo. */
private const val LARGE_WIDTH = 2560

/** Compression of the large size, the loss is not seen on a screen. */
private const val LARGE_COMPRESSION = 85

/**
 * Address of the file of [photoId] in [quality]: the original as the backend answers it, the other levels scaled
 * down by the image service to the widths of the hotlinked sizes. `dl` makes the browser save the file instead of
 * showing it.
 */
fun PhotoDownloadResponse.toFileUrl(photoId: String, quality: ImageQuality): String =
    URLBuilder(url).apply {
        quality.toWidth()?.let { width -> parameters.append(IMAGE_WIDTH, width.toString()) }
        parameters.append(IMAGE_FORMAT, IMAGE_FORMAT_JPG)
        parameters.append(IMAGE_DOWNLOAD, "$photoId.$IMAGE_FORMAT_JPG")
    }.buildString()

/** Widths of `thumb`, `small` and `regular`; the original keeps its own size. */
private fun ImageQuality.toWidth(): Int? = when (this) {
    ImageQuality.Low -> THUMB_WIDTH
    ImageQuality.Medium -> SMALL_WIDTH
    ImageQuality.High -> REGULAR_WIDTH
    ImageQuality.Original -> null
}

/** Sizes the backend left out fall back to [PhotoUrlsResponse.raw], so the UI always has a URL to show. */
fun PhotoUrlsResponse.toDomain(): PhotoUrls = PhotoUrls(
    raw = raw,
    full = full ?: raw,
    large = raw.toLargeUrl(),
    regular = regular ?: raw,
    small = small ?: raw,
    thumb = thumb ?: raw
)

/** The backend has no size between 1080 and the original, so it is asked of the image service. */
private fun String.toLargeUrl(): String =
    URLBuilder(this).apply {
        parameters.append(IMAGE_WIDTH, LARGE_WIDTH.toString())
        parameters.append(IMAGE_FIT, IMAGE_FIT_MAX)
        parameters.append(IMAGE_COMPRESSION, LARGE_COMPRESSION.toString())
        parameters.append(IMAGE_FORMAT, IMAGE_FORMAT_JPG)
    }.buildString()