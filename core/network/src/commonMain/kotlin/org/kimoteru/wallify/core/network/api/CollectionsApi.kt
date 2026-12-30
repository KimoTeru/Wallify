package org.kimoteru.wallify.core.network.api

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.network.model.request.collection.CollectionRequest
import org.kimoteru.wallify.core.network.model.response.collection.CollectionPhotoChangeResponse
import org.kimoteru.wallify.core.network.model.response.collection.CollectionResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoResponse
import org.kimoteru.wallify.core.network.response.executeRequest
import org.koin.core.annotation.Singleton

/** Endpoints under `collections`. Create, update, delete, add and remove need the user token with the write scope. */
@Singleton
class CollectionsApi(
    private val client: HttpClient
) {

    /** One page of the public collections. */
    suspend fun getCollections(page: Int, perPage: Int): Response<List<CollectionResponse>> {
        return executeRequest {
            client.get("collections") { pagination(page, perPage) }
        }
    }

    /** One collection by its id. */
    suspend fun getCollection(id: String): Response<CollectionResponse> {
        return executeRequest {
            client.get("collections/$id")
        }
    }

    /** One page of the photos of a collection. */
    suspend fun getCollectionPhotos(
        id: String,
        page: Int,
        perPage: Int,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Response<List<PhotoResponse>> {
        return executeRequest {
            client.get("collections/$id/photos") {
                pagination(page, perPage)
                parameter(QueryParam.ORIENTATION, orientation?.toQuery())
                parameter(QueryParam.ORDER_BY, order?.toQuery())
            }
        }
    }

    /** Collections the backend finds similar to this one. */
    suspend fun getRelatedCollections(id: String): Response<List<CollectionResponse>> {
        return executeRequest {
            client.get("collections/$id/related")
        }
    }

    /** Creates a collection of the signed-in user. */
    suspend fun createCollection(request: CollectionRequest): Response<CollectionResponse> {
        return executeRequest {
            client.post("collections") { setBody(request.toForm()) }
        }
    }

    /** Changes the fields of the user's collection that [request] carries. */
    suspend fun updateCollection(id: String, request: CollectionRequest): Response<CollectionResponse> {
        return executeRequest {
            client.put("collections/$id") { setBody(request.toForm()) }
        }
    }

    /** The backend answers 204 with an empty body. */
    suspend fun deleteCollection(id: String): Response<Unit> {
        return executeRequest {
            client.delete("collections/$id")
        }
    }

    /** Adding a photo that is already in the collection has no effect. */
    suspend fun addPhoto(collectionId: String, photoId: String): Response<CollectionPhotoChangeResponse> {
        return executeRequest {
            client.post("collections/$collectionId/add") {
                setBody(formContent(QueryParam.PHOTO_ID to photoId))
            }
        }
    }

    /** Takes a photo out of the user's collection. */
    suspend fun removePhoto(collectionId: String, photoId: String): Response<CollectionPhotoChangeResponse> {
        return executeRequest {
            client.delete("collections/$collectionId/remove") {
                parameter(QueryParam.PHOTO_ID, photoId)
            }
        }
    }

    /** Form fields of the collection, the ones left `null` are not sent. */
    private fun CollectionRequest.toForm() = formContent(
        "title" to title,
        "description" to description,
        "private" to isPrivate
    )
}