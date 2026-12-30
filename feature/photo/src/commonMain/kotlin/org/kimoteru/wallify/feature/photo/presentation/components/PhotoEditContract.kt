package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditField
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditForm

/** State and events of the form of an own photo ([PhotoEditLogic]). */
object PhotoEditContract {

    /** The form and whether it is being sent. */
    @Immutable
    data class UiState(
        /** The form of the photo while it is open, `null` while it is closed. */
        val form: EditForm? = null,
        /** The changes are on their way to the backend. */
        val isSaving: Boolean = false
    ) : BaseContract.UiState

    /** What the user does inside the open form. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Closes the form. */
        data object Hide : UiEvent

        /** Takes what was typed into a field. */
        data class UpdateField(val field: EditField, val value: String) : UiEvent
    }
}