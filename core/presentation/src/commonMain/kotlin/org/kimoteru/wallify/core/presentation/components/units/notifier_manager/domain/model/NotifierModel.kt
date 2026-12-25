package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model

/**
 * One snackbar of the root. With [actionLabel] and [onAction] it has a button: pressing it closes the snackbar and
 * runs [onAction] (a repeat of the failed action, started in the scope of the screen that asked for it). [imageUrl] is
 * the photo a finished action was about: the snackbar shows it with a check mark.
 */
data class NotifierModel(
    val message: String,
    val duration: NotifierDuration,
    val imageUrl: String? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/** How long a snackbar stays; [Indefinite] stays until it is dismissed. */
enum class NotifierDuration {
    Short,
    Long,
    Indefinite
}