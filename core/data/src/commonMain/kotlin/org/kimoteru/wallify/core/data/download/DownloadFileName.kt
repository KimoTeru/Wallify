package org.kimoteru.wallify.core.data.download

import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality

/** What a file name keeps besides letters and digits. */
private const val ALLOWED_IN_NAME = " -_"

/** Longest name of a file without the quality and the extension: file systems limit it. */
private const val NAME_LENGTH = 100

/**
 * The name of the saved file: `Jane Example-lake.jpg` for the original and `Jane Example-lake-high.jpg` for a smaller
 * one, without what a file system does not allow in a name. The original is found by its name, so a smaller one never
 * takes it.
 */
internal fun PhotoDownload.fileName(): String {
    val suffix = if (quality == ImageQuality.Original) "" else "-${quality.name.lowercase()}"
    val name = listOf(author, photoId).filter { it.isNotBlank() }.joinToString("-")
    val safe = name.map { char -> if (char.isLetterOrDigit() || char in ALLOWED_IN_NAME) char else '_' }

    return safe.joinToString("").take(NAME_LENGTH) + suffix + ".jpg"
}