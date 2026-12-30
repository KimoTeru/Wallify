package org.kimoteru.wallify.feature.collections.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality

interface CollectionsScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    val collections: Flow<PagingData<PhotoCollection>>

    /** A `null` [description] leaves it empty. */
    suspend fun createCollection(title: String, description: String?, isPrivate: Boolean): Response<PhotoCollection>
}