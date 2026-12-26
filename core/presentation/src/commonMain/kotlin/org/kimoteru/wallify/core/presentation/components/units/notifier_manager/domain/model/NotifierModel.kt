package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model

/**
 * One snackbar of the root. With [actionLabel] and [onAction] it has a button: pressing it closes the snackbar and
 * runs [onAction] (a repeat of the failed action, started in the scope of the screen that asked for it).
 */
data class NotifierModel(
    val message: String,
    val duration: NotifierDuration,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/** How long a snackbar stays; [Indefinite] stays until it is dismissed. */
enum class NotifierDuration {
    Short,
    Long,
    Indefinite,
}