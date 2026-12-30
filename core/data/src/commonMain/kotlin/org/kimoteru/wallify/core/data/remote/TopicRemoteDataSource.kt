package org.kimoteru.wallify.core.data.remote

import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder

/** The requests about topics, answered in the models of the app. */
interface TopicRemoteDataSource {

    /** A page of the topics, only those of [ids] when it is not empty. */
    suspend fun getTopics(ids: List<String>, order: TopicsOrder?, page: Int, size: Int): Response<List<Topic>>

    /** One topic. */
    suspend fun getTopic(idOrSlug: String): Response<Topic>

    /** A page of the photos of a topic. */
    suspend fun getTopicPhotos(
        idOrSlug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder?,
        page: Int,
        size: Int
    ): Response<List<Photo>>
}