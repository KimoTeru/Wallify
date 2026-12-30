package org.kimoteru.wallify.feature.photo.presentation.components

import androidx.compose.runtime.Immutable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditField
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditForm

object PhotoEditContract {

    @Immutable
    data class UiState(
        /** `null` while the form is closed. */
        val form: EditForm? = null,
        val isSaving: Boolean = false
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Hide : UiEvent

        data class UpdateField(val field: EditField, val value: String) : UiEvent
    }
}