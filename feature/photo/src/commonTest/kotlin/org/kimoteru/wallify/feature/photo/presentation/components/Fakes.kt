package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.CollectionPhotoChange
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator

internal class FakeAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val unconfined: CoroutineDispatcher = dispatcher
}

internal class FakeIntentNavigator : IntentNavigator {
    val openedUrls = mutableListOf<String>()

    override fun openAppSettings() = Unit

    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) {
        openedUrls += url
    }
}

internal class FakeUserSettingsRepository : UserSettingsRepository {
    val settings = MutableStateFlow(UserSettings.Default)

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun get(): Response<UserSettings> = Response.Success(settings.value)

    override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        Response.Success(change(settings.value).also { settings.value = it })
}

internal class FakePhotoRepository : PhotoRepository {
    val photo = MutableStateFlow<Resource<Photo>>(Resource.Loading)

    /** How many times the photo was asked for. */
    var photoRequests = 0
    var downloadQuality: ImageQuality? = null

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> {
        photoRequests++
        return photo
    }

    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> {
        downloadQuality = quality
        return Response.Success("https://example.com/$photoId")
    }

    override fun getPhotosFlow(): Flow<PagingData<Photo>> = notUsed()

    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> = notUsed()

    override suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery,
        forceRefresh: Boolean
    ): Response<List<Photo>> = notUsed()

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> = notUsed()
}

internal class FakeUserRepository : UserRepository {
    override val currentUser = MutableStateFlow<User?>(null)
    override val currentUserLoadError = MutableStateFlow<ResponseError?>(null)
    override val uploadPageUrl: String = "https://example.com/upload"

    val collections = MutableStateFlow<Resource<List<PhotoCollection>>>(Resource.Loading)

    override fun getUserCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> = collections

    override fun retryCurrentUserLoad() = notUsed()

    override fun clearCurrentUser() = notUsed()

    override suspend fun updateCurrentUser(params: UpdateUserParams): Response<User> = notUsed()

    override fun getUserFlow(username: String): Flow<Resource<User>> = notUsed()

    override fun getUserPhotosFlow(
        username: String,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> = notUsed()

    override suspend fun invalidateUserPhotos(username: String) = notUsed()

    override fun getUserCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> = notUsed()

    override fun getUserStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> = notUsed()
}

/** Remembers the changes and answers each with [response]. */
internal class FakeCollectionRepository : CollectionRepository {
    val added = mutableListOf<Int>()
    val removed = mutableListOf<Int>()
    var response: suspend () -> Response<CollectionPhotoChange> = {
        Response.Success(CollectionPhotoChange(photo = photo(), collection = collection(id = 1)))
    }

    override suspend fun addPhotoToCollection(collectionId: Int, photoId: String): Response<CollectionPhotoChange> {
        added += collectionId
        return response()
    }

    override suspend fun removePhotoFromCollection(
        collectionId: Int,
        photoId: String
    ): Response<CollectionPhotoChange> {
        removed += collectionId
        return response()
    }

    override fun getCollectionsFlow(): Flow<PagingData<PhotoCollection>> = notUsed()

    override fun getCollectionFlow(id: Int): Flow<Resource<PhotoCollection>> = notUsed()

    override fun getCollectionPhotosFlow(
        id: Int,
        orientation: PhotoOrientation?,
        order: PhotosOrder?
    ): Flow<PagingData<Photo>> = notUsed()

    override fun getRelatedCollectionsFlow(id: Int): Flow<Resource<List<PhotoCollection>>> = notUsed()

    override suspend fun createCollection(
        title: String,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = notUsed()

    override suspend fun updateCollection(
        id: Int,
        title: String?,
        description: String?,
        isPrivate: Boolean?
    ): Response<PhotoCollection> = notUsed()

    override suspend fun deleteCollection(id: Int): Response<Unit> = notUsed()
}

private fun notUsed(): Nothing = error("Not used by the photo screen")