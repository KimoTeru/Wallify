package org.kimoteru.wallify.core.testing.fake

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.testing.data.NotFound
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.asResource
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.pagingOf
import org.kimoteru.wallify.core.testing.data.with

/** What the form of a collection has sent. */
data class SavedCollection(
    val title: String?,
    val description: String?,
    val isPrivate: Boolean?
)

/** Collections in memory: a created, changed or deleted one is seen by every flow. */
class FakeCollectionRepository(
    collections: List<PhotoCollection> = SampleData.collections,
    private val photos: List<Photo> = SampleData.photos
) : CollectionRepository {
    private val stored = MutableStateFlow(collections)

    /** For the profile of the same user ([FakeUserRepository]): what is made here is seen there. */
    val all: StateFlow<List<PhotoCollection>> = stored

    /** Answers instead of the stored collections: loading, a failure, a collection of the test. */
    val collection = MutableStateFlow<Resource<PhotoCollection>?>(null)
    val related = MutableStateFlow<Resource<List<PhotoCollection>>?>(null)
    var saveAnswer: (suspend () -> Response<PhotoCollection>)? = null

    /** Answers a removal instead of the fake: a failure, or an answer the test holds back. */
    var deleteAnswer: (suspend () -> Response<Unit>)? = null
    var response: (suspend () -> Response<CollectionPhotoChange>)? = null

    var relatedRequests = 0

    /** Orientations the photos were asked for, in order. */
    val orientations = mutableListOf<PhotoOrientation?>()
    val saved = mutableListOf<SavedCollection>()
    val deleted = mutableListOf<String>()

    /** Collections a photo was put into and taken out of, in order. */
    val added = mutableListOf<String>()
    val removed = mutableListOf<String>()

    override fun getCollectionsFlow(): Flow<PagingData<PhotoCollection>> = flowOf(pagingOf(stored.value))

    override fun getCollectionFlow(id: String): Flow<Resource<PhotoCollection>> =
        combine(collection, stored) { answer, collections -> answer ?: collections.find { it.id == id }.asResource() }

    override fun getCollectionPhotosFlow(
        id: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Flow<PagingData<Photo>> {
        orientations += orientation
        return flowOf(pagingOf(photos.with(orientation)))
    }

    override fun getRelatedCollectionsFlow(id: String): Flow<Resource<List<PhotoCollection>>> {
        relatedRequests++
        return combine(related, stored) { answer, collections ->
            answer ?: Resource.Success(collections.filter { it.id != id })
        }
    }

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> {
        saved += SavedCollection(title, description, isPrivate)
        saveAnswer?.let { return it() }

        val created = collection(
            id = "new${stored.value.size}",
            title = title,
            description = description,
            isPrivate = isPrivate == true,
            user = SampleData.currentUser
        )
        // The newest is the first, like at the backend.
        stored.update { collections -> listOf(created) + collections }

        return Response.Success(created)
    }

    override suspend fun updateCollection(
        id: String,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> {
        saved += SavedCollection(title, description, isPrivate)
        saveAnswer?.let { return it() }

        val old = stored.value.find { it.id == id } ?: return Response.Error(NotFound)
        val changed = old.copy(
            title = title ?: old.title,
            description = description ?: old.description,
            isPrivate = isPrivate ?: old.isPrivate
        )
        stored.update { collections -> collections.map { if (it.id == id) changed else it } }

        return Response.Success(changed)
    }

    override suspend fun deleteCollection(id: String): Response<Unit> {
        deleted += id
        deleteAnswer?.let { return it() }

        stored.update { collections -> collections.filter { it.id != id } }
        return Response.Success(Unit)
    }

    override suspend fun addPhotoToCollection(collectionId: String, photoId: String): Response<CollectionPhotoChange> {
        added += collectionId
        return response?.invoke() ?: change(collectionId, photoId) { ids -> ids + collectionId }
    }

    override suspend fun removePhotoFromCollection(
        collectionId: String,
        photoId: String
    ): Response<CollectionPhotoChange> {
        removed += collectionId
        return response?.invoke() ?: change(collectionId, photoId) { ids -> ids - collectionId }
    }

    private fun change(
        collectionId: String,
        photoId: String,
        membership: (List<String>) -> List<String>
    ): Response<CollectionPhotoChange> {
        val photo = photos.find { it.id == photoId }
        val collection = stored.value.find { it.id == collectionId }
        if (photo == null || collection == null) return Response.Error(NotFound)

        val changed = photo.copy(currentUserCollectionIds = membership(photo.currentUserCollectionIds))
        return Response.Success(CollectionPhotoChange(photo = changed, collection = collection))
    }
}