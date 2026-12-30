package org.kimoteru.wallify.feature.topics.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic

/** Data of the topics screen: the topics of photos, the photos of one topic and the quality of the lists. */
interface TopicsScreenRepository {

    /** The quality of the pictures in lists; a new value comes when the user changes it in the settings. */
    val listImageQuality: Flow<ImageQuality>

    /** The featured topics of photos, without the topics of drawings. */
    val topics: Flow<PagingData<Topic>>

    /** The photos of the topic [slug]; `null` [orientation] takes all of them. */
    fun getTopicPhotosFlow(slug: String, orientation: PhotoOrientation?, order: PhotosOrder): Flow<PagingData<Photo>>
}