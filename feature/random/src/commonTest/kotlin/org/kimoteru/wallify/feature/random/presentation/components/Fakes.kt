package org.kimoteru.wallify.feature.random.presentation.components

import androidx.paging.PagingData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.domain.repository.UserSettingsRepository
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.settings.UserSettings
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

    override fun observe(): Flow<UserSettings> = settings

    override suspend fun get(): Response<UserSettings> = Response.Success(settings.value)

    override suspend fun update(change: (UserSettings) -> UserSettings): Response<UserSettings> =
        Response.Success(change(settings.value).also { settings.value = it })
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

internal class FakePhotoRepository : PhotoRepository {
    /** `forceRefresh` of every request, in order. */
    val requests = mutableListOf<Boolean>()
    var answer: suspend () -> Response<List<Photo>> = { Response.Success(emptyList()) }

    override suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery,
        forceRefresh: Boolean
    ): Response<List<Photo>> {
        requests += forceRefresh
        return answer()
    }

    override fun getPhotosFlow(): Flow<PagingData<Photo>> = notUsed()

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> = notUsed()

    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> = notUsed()

    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> = notUsed()

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> = notUsed()
}

private fun notUsed(): Nothing = error("Not used by the random photos")