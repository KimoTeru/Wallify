package org.kimoteru.wallify.feature.feed.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.SearchRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.SearchPhotosQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator

internal class FakeAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val unconfined: CoroutineDispatcher = dispatcher
}

internal class FakeIntentNavigator : IntentNavigator {
    override fun openAppSettings() = Unit

    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) = Unit
}

internal class FakeUserSettingsRepository : UserSettingsRepository {
    val settings = MutableStateFlow(UserSettings.Default)

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun get(): Response<UserSettings> = Response.Success(settings.value)

    override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        Response.Success(change(settings.value).also { settings.value = it })
}

internal class FakePhotoRepository : PhotoRepository {
    /** How many times the editorial feed was built. */
    var feedRequests = 0

    override fun getPhotosFlow(): Flow<PagingData<Photo>> {
        feedRequests++
        return flowOf(PagingData.empty())
    }

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> = notUsed()

    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> = notUsed()

    override suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery,
        forceRefresh: Boolean
    ): Response<List<Photo>> = notUsed()

    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> = notUsed()

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> = notUsed()
}

internal class FakeSearchRepository : SearchRepository {
    val queries = mutableListOf<SearchPhotosQuery>()

    override fun searchPhotosFlow(query: SearchPhotosQuery): Flow<PagingData<Photo>> {
        queries += query
        return flowOf(PagingData.empty())
    }

    override fun searchCollectionsFlow(query: String): Flow<PagingData<PhotoCollection>> = notUsed()

    override fun searchUsersFlow(query: String): Flow<PagingData<User>> = notUsed()
}

private fun notUsed(): Nothing = error("Not used by the feed")