package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils

import androidx.compose.runtime.Composable
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.ui.dialog.DefaultDescriptionDialog
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.permission_allow_access
import org.kimoteru.wallify.core.resources.generated.resources.permission_camera
import org.kimoteru.wallify.core.resources.generated.resources.permission_camera_description
import org.kimoteru.wallify.core.resources.generated.resources.permission_denied_title
import org.kimoteru.wallify.core.resources.generated.resources.permission_notifications
import org.kimoteru.wallify.core.resources.generated.resources.permission_notifications_description

/** Says why [permission] is needed and leads to the settings where it can be allowed. */
@Composable
internal fun PermissionDeniedDialog(
    permission: Permission,
    obtainUiEvent: (UiEvent) -> Unit
) {
    val permissionLabel = when (permission) {
        Permission.CAMERA -> stringResource(Res.string.permission_camera)
        Permission.REMOTE_NOTIFICATION -> stringResource(Res.string.permission_notifications)
        else -> String.Empty
    }

    DefaultDescriptionDialog(
        title = stringResource(Res.string.permission_denied_title, permissionLabel),
        description = when (permission) {
            Permission.CAMERA -> stringResource(Res.string.permission_camera_description)
            Permission.REMOTE_NOTIFICATION -> stringResource(Res.string.permission_notifications_description)
            else -> String.Empty
        },
        primaryButtonText = stringResource(Res.string.permission_allow_access),
        onPrimaryClick = { obtainUiEvent(UiEvent.RequestAppSettingsPermission) },
        onDismiss = { obtainUiEvent(UiEvent.CloseDialog) }
    )
}