package org.kimoteru.wallify.feature.random.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.feature.random.domain.RandomScreenRepository

class FakeRandomScreenRepository : RandomScreenRepository {

    override val listImageQuality = MutableStateFlow(UserSettings.Default.listImageQuality)

    var answer: suspend () -> Response<List<Photo>> = { Response.Success(emptyList()) }

    /** `forceRefresh` of every request, in order. */
    val requests = mutableListOf<Boolean>()
    val queries = mutableListOf<RandomPhotoQuery>()

    override suspend fun getRandomPhotos(query: RandomPhotoQuery, forceRefresh: Boolean): Response<List<Photo>> {
        requests += forceRefresh
        queries += query
        return answer()
    }
}