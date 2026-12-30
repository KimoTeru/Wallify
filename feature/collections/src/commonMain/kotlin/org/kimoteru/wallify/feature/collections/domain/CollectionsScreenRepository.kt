package org.kimoteru.wallify.feature.collections.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality

/** Data of the collections screen: the collections of the photo service and the creation of a new one. */
interface CollectionsScreenRepository {

    /** The picture quality the user has chosen for lists. */
    val listImageQuality: Flow<ImageQuality>

    /** The collections of the photo service, loaded page by page. */
    val collections: Flow<PagingData<PhotoCollection>>

    /** Creates a collection of the signed-in user; a `null` [description] leaves it empty. */
    suspend fun createCollection(title: String, description: String?, isPrivate: Boolean): Response<PhotoCollection>
}