package org.kimoteru.wallify.core.platform.managers.image

interface ImageCacheManager {
    /** Empties the memory and disk cache of the images, so nothing of a signed-out user stays. */
    suspend fun clear()
}