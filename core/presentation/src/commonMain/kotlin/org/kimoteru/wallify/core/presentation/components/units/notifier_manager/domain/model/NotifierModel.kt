package org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.model

/** [onAction] runs in the scope of the screen that asked for the snackbar. */
data class NotifierModel(
    val message: String,
    val duration: NotifierDuration,
    val imageUrl: String? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

enum class NotifierDuration {
    Short,
    Long,
    Indefinite
}