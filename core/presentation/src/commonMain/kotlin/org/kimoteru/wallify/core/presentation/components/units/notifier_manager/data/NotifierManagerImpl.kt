package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.data

import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel
import org.koin.core.annotation.Singleton

/** Passes the requests of the screens to the root, which draws the snackbar. */
@Singleton
class NotifierManagerImpl : NotifierManager {

    override val snackbarRequests: StateEventFlowWithContent<NotifierModel>
        field = MutableStateEventFlowWithContent<NotifierModel>()

    override val dismissRequests: StateEventFlowWithContent<NotifierModel>
        field = MutableStateEventFlowWithContent<NotifierModel>()

    override fun showShort(message: String) {
        emit(NotifierModel(message = message, duration = NotifierDuration.Short))
    }

    override fun showLong(message: String) {
        emit(NotifierModel(message = message, duration = NotifierDuration.Long))
    }

    override fun showDone(message: String, imageUrl: String) {
        emit(NotifierModel(message = message, duration = NotifierDuration.Short, imageUrl = imageUrl))
    }

    override fun showWithAction(
        message: String,
        actionLabel: String,
        imageUrl: String?,
        onAction: () -> Unit
    ): NotifierModel? {
        val model = NotifierModel(
            message = message,
            duration = NotifierDuration.Long,
            imageUrl = imageUrl,
            actionLabel = actionLabel,
            onAction = onAction
        )

        return if (emit(model)) model else null
    }

    override fun dismiss(model: NotifierModel) = dismissRequests.trigger(model)

    /** Sends a snackbar with a text; tells whether there was one to send. */
    private fun emit(model: NotifierModel): Boolean {
        val hasMessage = model.message.isNotBlank()
        if (hasMessage) snackbarRequests.trigger(model)

        return hasMessage
    }
}