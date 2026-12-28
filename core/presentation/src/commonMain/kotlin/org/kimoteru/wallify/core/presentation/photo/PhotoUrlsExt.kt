package org.kimoteru.wallify.core.presentation.photo

import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoUrls

/**
 * The address for a photo that takes a whole screen: one step larger than in a list for the same [quality], or it would
 * be stretched.
 */
fun PhotoUrls.forScreen(quality: ImageQuality): String = when (quality) {
    ImageQuality.Low -> small
    ImageQuality.Medium -> regular
    ImageQuality.High -> large
    ImageQuality.Original -> full
}

/**
 * The address for a card of a list. It and [forScreen] are the one place that maps a quality to an image address the
 * screens show. The address is used as it is, so the image loader keys its caches by it.
 */
fun PhotoUrls.forQuality(quality: ImageQuality): String = when (quality) {
    ImageQuality.Low -> thumb
    ImageQuality.Medium -> small
    ImageQuality.High -> regular
    ImageQuality.Original -> raw
}