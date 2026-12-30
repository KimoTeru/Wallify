package org.kimoteru.wallify.core.presentation.photo

import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoUrls

/** A whole screen takes one step larger than a list for the same [quality], or the photo would be stretched. */
fun PhotoUrls.forScreen(quality: ImageQuality): String = when (quality) {
    ImageQuality.Low -> small
    ImageQuality.Medium -> regular
    ImageQuality.High -> large
    ImageQuality.Original -> full
}

/** The address is used as it is: the image loader keys its caches by it. */
fun PhotoUrls.forQuality(quality: ImageQuality): String = when (quality) {
    ImageQuality.Low -> thumb
    ImageQuality.Medium -> small
    ImageQuality.High -> regular
    ImageQuality.Original -> raw
}