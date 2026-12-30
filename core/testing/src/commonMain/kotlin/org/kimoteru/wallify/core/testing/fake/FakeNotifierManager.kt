package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.flow.MutableStateEventFlowWithContent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierDuration
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel

/** Remembers the snackbars it was asked for. */
class FakeNotifierManager : NotifierManager {
    /** The snackbars asked for, in order; a dismissed one stays. */
    val shown = MutableStateFlow<List<NotifierModel>>(emptyList())

    override val snackbarRequests = MutableStateEventFlowWithContent<NotifierModel>()
    override val dismissRequests = MutableStateEventFlowWithContent<NotifierModel>()

    override fun showShort(message: String) {
        shown.update { it + NotifierModel(message, NotifierDuration.Short) }
    }

    override fun showLong(message: String) {
        shown.update { it + NotifierModel(message, NotifierDuration.Long) }
    }

    override fun showDone(message: String, imageUrl: String) {
        shown.update { it + NotifierModel(message, NotifierDuration.Short, imageUrl) }
    }

    override fun showWithAction(
        message: String,
        actionLabel: String,
        imageUrl: String?,
        onAction: () -> Unit
    ): NotifierModel = NotifierModel(message, NotifierDuration.Long, imageUrl, actionLabel, onAction)
        .also { model -> shown.update { it + model } }

    override fun dismiss(model: NotifierModel) = Unit

    /** The first snackbar; its text comes from the resources, which are read on another thread. */
    suspend fun awaitShown(): NotifierModel = shown.first { it.isNotEmpty() }.first()
}