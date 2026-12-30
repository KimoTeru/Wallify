package org.kimoteru.wallify.core.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.user.User

/** Search over the backend, every kind of result page by page. */
interface SearchRepository {

    /** Photos that match the words and the filters of [query]. */
    fun searchPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>>

    /** Collections that match [query]. */
    fun searchCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>>

    /** Users that match [query]. */
    fun searchUsersFlow(query: String): Flow<PagingData<User>>
}