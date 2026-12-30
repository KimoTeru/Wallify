package org.kimoteru.wallify.feature.topics.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic

interface TopicsScreenRepository {

    val listImageQuality: Flow<ImageQuality>

    /** Without the topics of drawings. */
    val topics: Flow<PagingData<Topic>>

    /** A `null` [orientation] takes all photos. */
    fun getTopicPhotosFlow(slug: String, orientation: PhotoOrientation?, order: PhotosOrder): Flow<PagingData<Photo>>
}