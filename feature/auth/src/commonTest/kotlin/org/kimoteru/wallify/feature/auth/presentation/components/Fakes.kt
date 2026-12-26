package org.kimoteru.wallify.feature.auth.presentation.components

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.AuthRepository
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
    override fun openAppSettings() = Unit

    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) = Unit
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
    var signInCalls = 0
    var answer: suspend () -> Response<Boolean> = { Response.Success(true) }

    override val isSignedIn: Flow<Boolean> = flowOf(false)

    override suspend fun signIn(): Response<Boolean> {
        signInCalls++
        return answer()
    }

    override suspend fun signOut() = Unit
}