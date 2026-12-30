package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import kotlin.math.abs
import kotlin.math.roundToLong
import org.kimoteru.wallify.core.common.extensions.CommaSpace
import org.kimoteru.wallify.core.common.extensions.Space
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.presentation.photo.PhotoOrientationUi

/** Keeps four digits after the point of a coordinate. */
private const val COORDINATE_DIGITS = 10_000.0

/** Keeps two digits after the point of an unusual ratio. */
private const val HUNDREDTHS = 100.0

/** A crop differs from the ratio of its camera by a few pixels, and nobody calls that another ratio. */
private const val RATIO_TOLERANCE = 0.01f

/** The ratios that have a name of their own, the longer side first. */
private val NamedRatios = listOf(1 to 1, 5 to 4, 4 to 3, 3 to 2, 16 to 10, 16 to 9, 2 to 1, 21 to 9, 3 to 1)

/** A day of the calendar; [month] is 1..12. */
internal data class PhotoDate(val year: Int, val month: Int, val day: Int)

/** `3:2` for a usual ratio, `1.46:1` for any other; an upright photo has the smaller side first. */
internal fun ratioName(width: Int, height: Int): String? {
    val hasSize = width > 0 && height > 0

    return if (hasSize) sizedRatioName(width, height) else null
}

/** [ratioName] of a photo whose sides are known. */
private fun sizedRatioName(width: Int, height: Int): String {
    val ratio = maxOf(width, height) / minOf(width, height).toFloat()
    val (long, short) = NamedRatios
        .find { (long, short) -> abs(ratio / (long / short.toFloat()) - 1f) < RATIO_TOLERANCE }
        ?.let { (long, short) -> long.toString() to short.toString() }
        ?: ((ratio * HUNDREDTHS).roundToLong() / HUNDREDTHS).toString().to("1")

    return if (width >= height) "$long:$short" else "$short:$long"
}

/** Which way the photo stands, by its sides. */
internal fun orientationOf(width: Int, height: Int): PhotoOrientationUi = when {
    width > height -> PhotoOrientationUi.Landscape
    width < height -> PhotoOrientationUi.Portrait
    else -> PhotoOrientationUi.Squarish
}

/** The day of an ISO 8601 date as the author had it; `null` if it is not a date. */
internal fun String.toPhotoDate(): PhotoDate? {
    val texts = substringBefore('T').split('-')
    val parts = texts.mapNotNull { part -> part.toIntOrNull() }
    val isDate = texts.size == 3 && parts.size == 3 && parts[1] in 1..12

    return if (isDate) PhotoDate(year = parts[0], month = parts[1], day = parts[2]) else null
}

/** The place as latitude and longitude in degrees. */
internal fun PhotoCoordinates.toText(): String =
    listOf(latitude, longitude).joinToString(String.CommaSpace) { degrees ->
        ((degrees * COORDINATE_DIGITS).roundToLong() / COORDINATE_DIGITS).toString()
    }

/** The maker and the model; most makers are already named in the model («Canon Canon EOS 40D»). */
internal fun PhotoExif.cameraName(): String? {
    val maker = make.orEmpty()
    val camera = model.orEmpty()
    val name = if (camera.startsWith(maker, ignoreCase = true)) camera else maker + String.Space + camera

    return name.trim().ifEmpty { null }
}