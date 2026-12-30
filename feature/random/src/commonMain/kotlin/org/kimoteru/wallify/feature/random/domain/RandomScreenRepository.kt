package org.kimoteru.wallify.feature.random.domain

import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery

interface RandomScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    /** With [forceRefresh] a new set is asked for, else a recently saved one will do. */
    suspend fun getRandomPhotos(query: RandomPhotoQuery, forceRefresh: Boolean): Response<List<Photo>>
}