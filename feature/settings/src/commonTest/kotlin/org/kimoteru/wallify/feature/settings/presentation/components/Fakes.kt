package org.kimoteru.wallify.feature.settings.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.AuthRepository
import org.kimoteru.wallify.core.domain.repository.RequestStatsRepository
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel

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
    var error: ResponseError? = null

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun get(): Response<UserSettings> = Response.Success(settings.value)

    override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        error?.let { Response.Error(it) }
            ?: Response.Success(change(settings.value).also { settings.value = it })
}

/** Remembers the snackbars it was asked for. */
internal class FakeNotifierManager : NotifierManager {
    val shown = MutableStateFlow<List<NotifierModel>>(emptyList())

    override val snackbarRequests = MutableStateEventFlowWithContent<NotifierModel>()
    override val dismissRequests = MutableStateEventFlowWithContent<NotifierModel>()

    override fun showShort(message: String) {
        shown.update { it + NotifierModel(message, NotifierDuration.Short) }
    }

    override fun showLong(message: String) {
        shown.update { it + NotifierModel(message, NotifierDuration.Long) }
    }

    override fun showWithAction(message: String, actionLabel: String, onAction: () -> Unit): NotifierModel =
        NotifierModel(message, NotifierDuration.Long, actionLabel, onAction)
            .also { model -> shown.update { it + model } }

    override fun dismiss(model: NotifierModel) = Unit

    /** The first snackbar; its text comes from the resources, which are read on another thread. */
    suspend fun awaitShown(): NotifierModel = shown.first { it.isNotEmpty() }.first()
}

internal class FakeAuthRepository : AuthRepository {
    var signOutCalls = 0

    override val isSignedIn: Flow<Boolean> = flowOf(true)

    override suspend fun signIn(): Response<Boolean> = notUsed()

    override suspend fun signOut() {
        signOutCalls++
    }
}

internal class FakeRequestStatsRepository : RequestStatsRepository {
    override val stats = MutableStateFlow(RequestStats.Empty)
    var days: List<DailyRequests> = emptyList()

    override fun lastDays(stats: RequestStats, days: Int): List<DailyRequests> = this.days

    override suspend fun reset(): Response<Unit> {
        stats.value = RequestStats.Empty
        return Response.Success(Unit)
    }
}

internal class FakeUserRepository : UserRepository {
    override val currentUser = MutableStateFlow<User?>(null)
    override val currentUserLoadError = MutableStateFlow<ResponseError?>(null)
    override val uploadPageUrl: String = "https://example.com/upload"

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

    override fun getUserCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> = notUsed()

    override fun getUserStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> = notUsed()
}

private fun notUsed(): Nothing = error("Not used by the settings")