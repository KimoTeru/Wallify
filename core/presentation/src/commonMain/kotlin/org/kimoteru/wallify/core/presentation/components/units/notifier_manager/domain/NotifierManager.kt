package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain

import org.kimoteru.wallify.core.common.flow.StateEventFlowWithContent
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model.NotifierModel

/** The root draws the snackbars, a screen only asks. */
interface NotifierManager {
    val snackbarRequests: StateEventFlowWithContent<NotifierModel>

    /** Close a snackbar before its time, for example because the screen that asked for it closed. */
    val dismissRequests: StateEventFlowWithContent<NotifierModel>

    fun showShort(message: String)

    fun showLong(message: String)

    fun showDone(message: String, imageUrl: String)

    /** Returns the shown snackbar for [dismiss], or `null` when [message] is blank and nothing is shown. */
    fun showWithAction(
        message: String,
        actionLabel: String,
        imageUrl: String? = null,
        onAction: () -> Unit
    ): NotifierModel?

    /** Another snackbar shown after [model] stays. */
    fun dismiss(model: NotifierModel)
}