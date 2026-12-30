package org.kimoteru.wallify.core.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder

/** Create, update, delete, add and remove need the user token with the collections write scope. */
interface CollectionRepository {

    /** The public collections of the backend, page by page. */
    fun getCollectionsFlow(): Flow<PagingData<PhotoCollection>>

    /** Behaves like `PhotoRepository.getPhotoFlow`: the database first, refreshed from the backend. */
    fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>>

    /** Photos of one collection, page by page; a `null` filter leaves the order of the backend. */
    fun getCollectionPhotosFlow(
        id: String,
        orientation: PhotoOrientation? = null,
        order: PhotosOrder? = null
    ): Flow<PagingData<Photo>>

    /** Behaves like [getCollectionFlow]. */
    fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>>

    /** Creates a collection of the signed-in user. */
    suspend fun createCollection(
        title: String,
        description: String? = null,
        isPrivate: Boolean? = null
    ): Response<PhotoCollection>

    /** `null` arguments leave the field as it is. */
    suspend fun updateCollection(
        id: String,
        title: String? = null,
        description: String? = null,
        isPrivate: Boolean? = null
    ): Response<PhotoCollection>

    /** Deletes the collection of the user; the photos in it stay. */
    suspend fun deleteCollection(id: String): Response<Unit>

    /** Adding a photo that is already in the collection has no effect. */
    suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    /** Takes the photo out of the user's collection; the photo itself stays. */
    suspend fun removePhotoFromCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>
}