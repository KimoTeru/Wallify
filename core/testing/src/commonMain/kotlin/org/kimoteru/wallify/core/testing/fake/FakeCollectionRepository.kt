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
    /** The collections as they are now, changed by the calls. */
    private val stored = MutableStateFlow(collections)

    /** For the profile of the same user ([FakeUserRepository]): what is made here is seen there. */
    val all: StateFlow<List<PhotoCollection>> = stored

    /** Answers instead of the stored collections: loading, a failure, a collection of the test. */
    val collection = MutableStateFlow<Resource<PhotoCollection>?>(null)

    /** The related collections of the test; `null` until it sets them. */
    val related = MutableStateFlow<Resource<List<PhotoCollection>>?>(null)

    /** Answers a creation or a change instead of the fake. */
    var saveAnswer: (suspend () -> Response<PhotoCollection>)? = null

    /** Answers a removal instead of the fake: a failure, or an answer the test holds back. */
    var deleteAnswer: (suspend () -> Response<Unit>)? = null

    /** Answers adding and removing a photo instead of the fake. */
    var response: (suspend () -> Response<CollectionPhotoChange>)? = null

    /** How many times the related collections were asked for. */
    var relatedRequests = 0

    /** Orientations the photos were asked for, in order. */
    val orientations = mutableListOf<PhotoOrientation?>()

    /** What the forms have sent, in order. */
    val saved = mutableListOf<SavedCollection>()

    /** Ids of the collections asked to be deleted. */
    val deleted = mutableListOf<String>()

    /** Collections a photo was put into, in order. */
    val added = mutableListOf<String>()

    /** Collections a photo was taken out of, in order. */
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

    /** Changes which collections hold the photo and answers like the backend does; unknown ids are not found. */
    private fun change(
        collectionId: String,
        photoId: String,
        membership: (List<String>) -> List<String>
    ): Response<CollectionPhotoChange> {
        val photo = photos.find { it.id == photoId }
        val collection = stored.value.find { it.id == collectionId }

        return if (photo == null || collection == null) {
            Response.Error(NotFound)
        } else {
            val changed = photo.copy(currentUserCollectionIds = membership(photo.currentUserCollectionIds))
            Response.Success(CollectionPhotoChange(photo = changed, collection = collection))
        }
    }
}