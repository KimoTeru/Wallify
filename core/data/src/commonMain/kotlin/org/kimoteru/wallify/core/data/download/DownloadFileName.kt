package org.kimoteru.wallify.core.data.download

import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality

private const val ALLOWED_IN_NAME = " -_"

/** Without the quality and the extension: file systems limit the length of a name. */
private const val NAME_LENGTH = 100

/** The original is found by its name, so a smaller one gets a suffix and never takes it. */
internal fun PhotoDownload.fileName(): String {
    val suffix = if (quality == ImageQuality.Original) "" else "-${quality.name.lowercase()}"
    val name = listOf(author, photoId).filter { it.isNotBlank() }.joinToString("-")
    val safe = name.map { char -> if (char.isLetterOrDigit() || char in ALLOWED_IN_NAME) char else '_' }

    return safe.joinToString("").take(NAME_LENGTH) + suffix + ".jpg"
}