package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField
import org.kimoteru.wallify.core.presentation.ui.FormOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_bio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_email
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_first_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_instagram
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_last_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_location
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_portfolio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_title
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_username
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditForm
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent

/** The height of the empty field of the text about the user. */
private const val BIO_MIN_LINES = 3

/** The field of the text about the user scrolls past this height. */
private const val BIO_MAX_LINES = 6

/** Form to change the own profile: a bottom sheet on phones, a dialog on wider windows. */
@Composable
internal fun ProfileEditOverlay(
    isSheet: Boolean,
    form: EditForm,
    isSaving: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    FormOverlay(
        isSheet = isSheet,
        title = stringResource(Res.string.profile_edit_title),
        isSaveEnabled = form.isValid && !isSaving,
        onSave = { obtainEvent(UiEvent.SaveEdit) },
        onDismiss = { obtainEvent(UiEvent.HideEdit) }
    ) {
        ProfileEditFields(
            form = form,
            enabled = !isSaving,
            onChange = { field, value -> obtainEvent(UiEvent.UpdateEditField(field, value)) }
        )
    }
}

/** All fields of the form, in the column they stand in. */
@Composable
private fun ColumnScope.ProfileEditFields(
    form: EditForm,
    enabled: Boolean,
    onChange: (EditField, String) -> Unit
) {
    ProfileNameFields(form = form, enabled = enabled, onChange = onChange)
    ProfileAboutFields(form = form, enabled = enabled, onChange = onChange)
}

/** The login, the names and the mail. */
@Composable
private fun ColumnScope.ProfileNameFields(
    form: EditForm,
    enabled: Boolean,
    onChange: (EditField, String) -> Unit
) {
    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.username,
        onValueChange = { value -> onChange(EditField.Username, value) },
        label = stringResource(Res.string.profile_edit_username),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.firstName,
        onValueChange = { value -> onChange(EditField.FirstName, value) },
        label = stringResource(Res.string.profile_edit_first_name),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.lastName,
        onValueChange = { value -> onChange(EditField.LastName, value) },
        label = stringResource(Res.string.profile_edit_last_name),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.email,
        onValueChange = { value -> onChange(EditField.Email, value) },
        label = stringResource(Res.string.profile_edit_email),
        enabled = enabled,
        keyboardType = KeyboardType.Email
    )
}

/** What the user tells about themselves: the links, the place and the text. */
@Composable
private fun ColumnScope.ProfileAboutFields(
    form: EditForm,
    enabled: Boolean,
    onChange: (EditField, String) -> Unit
) {
    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.portfolio,
        onValueChange = { value -> onChange(EditField.Portfolio, value) },
        label = stringResource(Res.string.profile_edit_portfolio),
        enabled = enabled,
        keyboardType = KeyboardType.Uri
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.location,
        onValueChange = { value -> onChange(EditField.Location, value) },
        label = stringResource(Res.string.profile_edit_location),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.instagram,
        onValueChange = { value -> onChange(EditField.Instagram, value) },
        label = stringResource(Res.string.profile_edit_instagram),
        enabled = enabled
    )

    GlassTextField(
        modifier = Modifier.fillMaxWidth(),
        value = form.bio,
        onValueChange = { value -> onChange(EditField.Bio, value) },
        label = stringResource(Res.string.profile_edit_bio),
        enabled = enabled,
        minLines = BIO_MIN_LINES,
        maxLines = BIO_MAX_LINES
    )
}