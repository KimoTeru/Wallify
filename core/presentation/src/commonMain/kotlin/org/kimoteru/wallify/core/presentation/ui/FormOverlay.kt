package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOverlay
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_save

/**
 * Form under [title]: a bottom sheet on phones, a dialog on wider windows. The [fields] scroll between the title and
 * the save button, which both stay in view.
 */
@Composable
fun FormOverlay(
    isSheet: Boolean,
    title: String,
    isSaveEnabled: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit
) {
    val appPadding = AppTheme.padding

    GlassOverlay(
        isSheet = isSheet,
        title = title,
        onDismiss = onDismiss,
        footer = {
            GlassButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.common_save),
                style = GlassButtonStyle.Solid,
                enabled = isSaveEnabled,
                onClick = onSave
            )
        }
    ) { close ->
        PlatformBackHandler(onBack = close)

        // The first field stands off the title and the last one off the button, so the form is one block between them.
        Column(
            modifier = Modifier.padding(top = appPadding.small, bottom = appPadding.medium),
            verticalArrangement = Arrangement.spacedBy(appPadding.medium),
            content = fields
        )
    }
}