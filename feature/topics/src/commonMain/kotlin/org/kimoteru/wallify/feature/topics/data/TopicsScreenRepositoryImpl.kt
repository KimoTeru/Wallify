package org.kimoteru.wallify.feature.topics.data

import androidx.paging.PagingData
import androidx.paging.filter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.domain.repository.TopicRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.topic.TopicsOrder
import org.kimoteru.wallify.feature.topics.domain.TopicsScreenRepository
import org.koin.core.annotation.Factory

/** Takes the topics, their photos and the settings of the topics screen from the shared repositories. */
@Factory
internal class TopicsScreenRepositoryImpl(
    private val topicRepository: TopicRepository,
    settingsRepository: UserSettingsRepository
) : TopicsScreenRepository {

    override val listImageQuality: Flow<ImageQuality> = settingsRepository.observe()
        .mapDistinctBy { settings -> settings.listImageQuality }

    override val topics: Flow<PagingData<Topic>> = topicRepository
        .getTopicsFlow(order = TopicsOrder.Featured)
        .map { paging -> paging.filter { topic -> !topic.isIllustration } }

    override fun getTopicPhotosFlow(
        slug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder
    ): Flow<PagingData<Photo>> =
        topicRepository.getTopicPhotosFlow(idOrSlug = slug, orientation = orientation, order = order)
}