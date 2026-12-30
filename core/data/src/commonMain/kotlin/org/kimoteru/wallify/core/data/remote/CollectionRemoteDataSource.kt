package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder

interface CollectionRemoteDataSource {

    suspend fun getCollections(page: Int, size: Int): Response<List<PhotoCollection>>

    suspend fun getCollection(id: String): Response<PhotoCollection>

    suspend fun getCollectionPhotos(
        id: String,
        page: Int,
        size: Int,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Response<List<Photo>>

    suspend fun getRelatedCollections(id: String): Response<List<PhotoCollection>>

    suspend fun createCollection(title: String, description: String?, isPrivate: Boolean?): Response<PhotoCollection>

    /** Changes only the fields that are not `null`. */
    suspend fun updateCollection(
        id: String,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection>

    suspend fun deleteCollection(id: String): Response<Unit>

    suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    suspend fun removePhotoFromCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>
}