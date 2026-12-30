package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder

/** The requests about collections, answered in the models of the app. */
interface CollectionRemoteDataSource {

    /** A page of the collections of the backend. */
    suspend fun getCollections(page: Int, size: Int): Response<List<PhotoCollection>>

    /** One collection. */
    suspend fun getCollection(id: String): Response<PhotoCollection>

    /** A page of the photos of the collection [id]. */
    suspend fun getCollectionPhotos(
        id: String,
        page: Int,
        size: Int,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Response<List<Photo>>

    /** The collections the backend finds similar to [id]. */
    suspend fun getRelatedCollections(id: String): Response<List<PhotoCollection>>

    /** Creates a collection of the signed-in user. */
    suspend fun createCollection(title: String, description: String?, isPrivate: Boolean?): Response<PhotoCollection>

    /** Changes the fields that are not `null`. */
    suspend fun updateCollection(
        id: String,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection>

    /** Deletes a collection of the signed-in user. */
    suspend fun deleteCollection(id: String): Response<Unit>

    /** Puts a photo into a collection; the answer holds both as they became. */
    suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>

    /** Takes a photo out of a collection; the answer holds both as they became. */
    suspend fun removePhotoFromCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange>
}