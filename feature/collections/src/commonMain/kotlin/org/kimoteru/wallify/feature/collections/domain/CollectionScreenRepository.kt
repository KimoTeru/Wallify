package org.kimoteru.wallify.feature.collections.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation

interface CollectionScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    /** `null` while nobody is signed in. */
    val currentUserId: Flow<String?>

    /** The saved one first, then the answer of the backend. */
    fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>>

    /** Photos of every orientation while [orientation] is `null`. */
    fun getPhotosFlow(id: String, orientation: PhotoOrientation?): Flow<PagingData<Photo>>

    fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>>

    suspend fun updateCollection(
        id: String,
        title: String,
        description: String,
        isPrivate: Boolean
    ): Response<PhotoCollection>

    /** The photos of the removed collection stay. */
    suspend fun deleteCollection(id: String): Response<Unit>
}