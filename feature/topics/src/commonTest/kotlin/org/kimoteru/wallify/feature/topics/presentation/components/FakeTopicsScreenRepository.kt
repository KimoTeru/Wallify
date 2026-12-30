package org.kimoteru.wallify.feature.topics.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.feature.topics.domain.TopicsScreenRepository

/** The data of the topics screen in memory: the test reads which photos were asked for. */
class FakeTopicsScreenRepository : TopicsScreenRepository {

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    override val topics: Flow<PagingData<Topic>> = flowOf(PagingData.empty())

    /** Slugs whose photos were asked for, in order, and the filters of the same requests. */
    val photoRequests = mutableListOf<String>()
    val photoFilters = mutableListOf<Pair<PhotoOrientation?, PhotosOrder>>()

    override fun getTopicPhotosFlow(
        slug: String,
        orientation: PhotoOrientation?,
        order: PhotosOrder
    ): Flow<PagingData<Photo>> {
        photoRequests += slug
        photoFilters += orientation to order
        return flowOf(PagingData.empty())
    }
}