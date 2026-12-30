package org.kimoteru.wallify.feature.collections.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation

/** Data of the screen of one collection: the collection, its photos, similar ones, its change and removal. */
interface CollectionScreenRepository {

    /** The picture quality the user has chosen for lists. */
    val listImageQuality: Flow<ImageQuality>

    /** Who is signed in, to tell their own collection; `null` while nobody is. */
    val currentUserId: Flow<String?>

    /** The collection [id]: the saved one first, then the answer of the backend. */
    fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>>

    /** The photos of the collection [id]; of every orientation while [orientation] is `null`. */
    fun getPhotosFlow(id: String, orientation: PhotoOrientation?): Flow<PagingData<Photo>>

    /** The collections similar to the collection [id]. */
    fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>>

    /** Changes the title, the description and the visibility of the collection [id]. */
    suspend fun updateCollection(
        id: String,
        title: String,
        description: String,
        isPrivate: Boolean
    ): Response<PhotoCollection>

    /** Removes the collection [id]; its photos stay. */
    suspend fun deleteCollection(id: String): Response<Unit>
}