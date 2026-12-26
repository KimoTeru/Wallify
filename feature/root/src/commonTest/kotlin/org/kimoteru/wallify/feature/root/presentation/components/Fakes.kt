package org.kimoteru.wallify.feature.root.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.ConnectivityRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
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

internal class FakeUserRepository : UserRepository {
    override val currentUser = MutableStateFlow<User?>(null)
    override val currentUserLoadError = MutableStateFlow<ResponseError?>(null)
    override val uploadPageUrl: String = "https://example.com/upload"

    var retries = 0

    override fun retryCurrentUserLoad() {
        retries++
    }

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

    override fun getUserCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> = notUsed()

    override fun getUserStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> = notUsed()
}

internal class FakeAuthRepository : AuthRepository {
    /** Emits what the session tells, repeats included. */
    val session = MutableSharedFlow<Boolean>(replay = 1)

    override val isSignedIn: Flow<Boolean> = session

    override suspend fun signIn(): Response<Boolean> = notUsed()

    override suspend fun signOut() = notUsed()
}

internal class FakeConnectivityRepository : ConnectivityRepository {
    override val isOnline = MutableStateFlow(true)
    var isStarted = false

    override fun start() {
        isStarted = true
    }

    override fun stop() {
        isStarted = false
    }
}

private fun notUsed(): Nothing = error("Not used by the root")