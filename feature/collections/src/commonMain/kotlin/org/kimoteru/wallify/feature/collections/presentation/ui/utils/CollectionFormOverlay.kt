package org.kimoteru.wallify.feature.collections.presentation.ui.utils

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField
import org.kimoteru.wallify.core.presentation.ui.FormOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.collection_form_description
import org.kimoteru.wallify.core.resources.generated.resources.collection_form_private
import org.kimoteru.wallify.core.resources.generated.resources.collection_form_title
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionForm

/** The height of the empty field of the description. */
private const val DESCRIPTION_MIN_LINES = 3

/** The field of the description scrolls past this height. */
private const val DESCRIPTION_MAX_LINES = 6

/** Form of a collection under [title]: a bottom sheet on phones, a dialog on wider windows. */
@Composable
internal fun CollectionFormOverlay(
    isSheet: Boolean,
    title: String,
    form: CollectionForm,
    isSaving: Boolean,
    onChange: (CollectionForm.Change) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    FormOverlay(
        isSheet = isSheet,
        title = title,
        isSaveEnabled = form.isValid && !isSaving,
        onSave = onSave,
        onDismiss = onDismiss
    ) {
        CollectionFormFields(
            form = form,
            enabled = !isSaving,
            onChange = onChange
        )
    }
}

/** Fields of the column they stand in. */
@Composable
private fun CollectionFormFields(
    form: CollectionForm,
    enabled: Boolean,
    onChange: (CollectionForm.Change) -> Unit
) {
    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.title,
        onValueChange = { value -> onChange(CollectionForm.Change.Title(value)) },
        label = stringResource(Res.string.collection_form_title),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.description,
        onValueChange = { value -> onChange(CollectionForm.Change.Description(value)) },
        label = stringResource(Res.string.collection_form_description),
        enabled = enabled,
        minLines = DESCRIPTION_MIN_LINES,
        maxLines = DESCRIPTION_MAX_LINES
    )

    GlassSwitchRow(
        text = stringResource(Res.string.collection_form_private),
        checked = form.isPrivate,
        enabled = enabled,
        onChange = { isPrivate -> onChange(CollectionForm.Change.Privacy(isPrivate)) }
    )
}