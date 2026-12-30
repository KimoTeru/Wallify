package org.kimoteru.wallify.feature.random.domain

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery

/** Data of the random screen: a set of photos and the quality the user has chosen for the lists. */
interface RandomScreenRepository {

    /** The quality of the pictures in lists; a new value comes when the user changes it in the settings. */
    val listImageQuality: Flow<ImageQuality>

    /** A set of photos for [query]; with [forceRefresh] a new one is asked for, else a recently saved one will do. */
    suspend fun getRandomPhotos(query: RandomPhotoQuery, forceRefresh: Boolean): Response<List<Photo>>
}