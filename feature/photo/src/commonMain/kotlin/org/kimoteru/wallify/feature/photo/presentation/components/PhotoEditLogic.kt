package org.kimoteru.wallify.feature.photo.presentation.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditForm
import org.koin.core.annotation.Factory

/** Remembers the form of an own photo while it is open. */
@Factory
class PhotoEditLogic : BaseComponentLogic<UiState, UiEvent, Nothing>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        val form = uiState.value.form

        when (event) {
            is UiEvent.Hide -> hide()
            is UiEvent.UpdateField -> updateForm(form?.with(event.field, event.value))
        }
    }

    /** Opens the form filled with what [photo] has now. */
    fun show(photo: Photo) {
        updateForm(EditForm.of(photo))
    }

    /** Closes the form. */
    fun hide() {
        updateForm(null)
    }

    /** Marks the changes as being sent, so that a second press sends nothing. */
    fun updateIsSaving(isSaving: Boolean) {
        uiState.update { it.copy(isSaving = isSaving) }
    }

    /**
     * What has to be sent to make [photo] match the form, `null` if nothing can or has to be. A form without changes
     * closes and so costs no request.
     */
    fun submit(photo: Photo): UpdatePhotoParams? {
        val state = uiState.value
        val form = state.form?.takeIf { form -> !state.isSaving && form.isValid }
        val changes = form?.changesTo(photo)
        val isUnchanged = changes == UpdatePhotoParams()

        if (isUnchanged) hide()

        return changes.takeUnless { isUnchanged }
    }

    /** The one place the form changes. */
    private fun updateForm(form: EditForm?) {
        uiState.update { it.copy(form = form) }
    }
}