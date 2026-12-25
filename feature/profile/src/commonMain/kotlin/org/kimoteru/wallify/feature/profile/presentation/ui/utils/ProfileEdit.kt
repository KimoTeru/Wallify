package org.kimoteru.wallify.feature.profile.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassTextField
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.presentation.ui.PlatformBackHandler
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_bio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_email
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_first_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_instagram
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_last_name
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_location
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_portfolio
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_save
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_title
import org.kimoteru.wallify.core.resources.generated.resources.profile_edit_username
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditForm
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent

private const val BIO_MIN_LINES = 3
private const val BIO_MAX_LINES = 6

/** Form to change the own profile: a bottom sheet on phones, a dialog on wider windows. */
@Composable
internal fun ProfileEditOverlay(
    isSheet: Boolean,
    form: EditForm,
    isSaving: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    GlassOverlay(
        isSheet = isSheet,
        onDismiss = { obtainEvent(UiEvent.HideEdit) }
    ) { close ->
        PlatformBackHandler(onBack = close)

        ProfileEditContent(
            form = form,
            isSaving = isSaving,
            obtainEvent = obtainEvent,
            close = close
        )
    }
}

@Composable
private fun ColumnScope.ProfileEditContent(
    form: EditForm,
    isSaving: Boolean,
    obtainEvent: (UiEvent) -> Unit,
    close: () -> Unit
) {
    val appPadding = AppTheme.padding

    ProfileEditTitle(close = close)

    ProfileEditFields(
        modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        form = form,
        enabled = !isSaving,
        onChange = { field, value -> obtainEvent(UiEvent.ChangeEditField(field, value)) }
    )

    GlassButton(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = appPadding.medium),
        text = stringResource(Res.string.profile_edit_save),
        style = GlassButtonStyle.Solid,
        enabled = form.isValid && !isSaving,
        onClick = { obtainEvent(UiEvent.SaveEdit) }
    )
}

@Composable
private fun ProfileEditTitle(close: () -> Unit) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = appPadding.medium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.profile_edit_title),
            style = appTypography.h4.semiBold,
            color = appColor.text.title
        )

        GlassIconButton(
            icon = AppIcons.Close,
            contentDescription = stringResource(Res.string.common_close),
            onClick = close
        )
    }
}

@Composable
private fun ProfileEditFields(
    modifier: Modifier = Modifier,
    form: EditForm,
    enabled: Boolean,
    onChange: (EditField, String) -> Unit
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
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
}