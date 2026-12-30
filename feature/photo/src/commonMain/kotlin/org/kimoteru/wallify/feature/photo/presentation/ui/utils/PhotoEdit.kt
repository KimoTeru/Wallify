package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField
import org.kimoteru.wallify.core.presentation.ui.FormOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit_description
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit_location
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit_make
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit_model
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_aperture
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_exposure
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_focal
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_iso
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiEvent as FormEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditField
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditForm
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent

/** How many lines of the description are seen at once. */
private const val DESCRIPTION_MAX_LINES = 6

/** Form to change an own photo: a bottom sheet on phones, a dialog on wider windows. */
@Composable
internal fun PhotoEditOverlay(
    isSheet: Boolean,
    form: EditForm,
    isSaving: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    FormOverlay(
        isSheet = isSheet,
        title = stringResource(Res.string.photo_edit),
        isSaveEnabled = form.isValid && !isSaving,
        onSave = { obtainEvent(UiEvent.SaveEdit) },
        onDismiss = { obtainEvent(UiEvent.Edit(FormEvent.Hide)) }
    ) {
        form.values.forEach { (field, value) ->
            GlassTextField(
                modifier = Modifier.fillMaxWidth(),
                value = value,
                onValueChange = { text -> obtainEvent(UiEvent.Edit(FormEvent.UpdateField(field, text))) },
                label = stringResource(field.label),
                enabled = !isSaving,
                maxLines = if (field == EditField.Description) DESCRIPTION_MAX_LINES else 1,
                keyboardType = if (field == EditField.Iso) KeyboardType.Number else KeyboardType.Text
            )
        }
    }
}

/** The name of the field over its text. */
private val EditField.label: StringResource
    get() = when (this) {
        EditField.Description -> Res.string.photo_edit_description
        EditField.Location -> Res.string.photo_edit_location
        EditField.Make -> Res.string.photo_edit_make
        EditField.Model -> Res.string.photo_edit_model
        EditField.Exposure -> Res.string.photo_exif_exposure
        EditField.Aperture -> Res.string.photo_exif_aperture
        EditField.FocalLength -> Res.string.photo_exif_focal
        EditField.Iso -> Res.string.photo_exif_iso
    }