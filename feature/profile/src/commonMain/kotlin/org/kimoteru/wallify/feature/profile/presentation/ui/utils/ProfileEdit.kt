package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_bio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_email
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_first_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_instagram
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_last_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_location
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_portfolio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_username
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditForm

private const val BIO_MIN_LINES = 3
private const val BIO_MAX_LINES = 6

@Composable
internal fun ProfileFields(
    form: EditForm,
    enabled: Boolean,
    onChange: (EditField, String) -> Unit
) {
    form.values.forEach { (field, value) ->
        GlassTextField(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = { text -> onChange(field, text) },
            label = stringResource(field.label),
            enabled = enabled,
            minLines = if (field == EditField.Bio) BIO_MIN_LINES else 1,
            maxLines = if (field == EditField.Bio) BIO_MAX_LINES else 1,
            keyboardType = field.keyboardType
        )
    }
}

private val EditField.label: StringResource
    get() = when (this) {
        EditField.Username -> Res.string.profile_edit_username
        EditField.FirstName -> Res.string.profile_edit_first_name
        EditField.LastName -> Res.string.profile_edit_last_name
        EditField.Email -> Res.string.profile_edit_email
        EditField.Portfolio -> Res.string.profile_edit_portfolio
        EditField.Location -> Res.string.profile_edit_location
        EditField.Instagram -> Res.string.profile_edit_instagram
        EditField.Bio -> Res.string.profile_edit_bio
    }

private val EditField.keyboardType: KeyboardType
    get() = when (this) {
        EditField.Email -> KeyboardType.Email
        EditField.Portfolio -> KeyboardType.Uri
        EditField.Username,
        EditField.FirstName,
        EditField.LastName,
        EditField.Location,
        EditField.Instagram,
        EditField.Bio -> KeyboardType.Text
    }