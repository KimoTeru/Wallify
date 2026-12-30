package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.PermissionsControllerFactory
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.ui.dialog.DefaultDescriptionDialog
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiState
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils.CheckPermissionOnStart
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils.RequestPermissionEffect
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.permission_allow_access
import org.kimoteru.wallify.core.resources.generated.resources.permission_camera
import org.kimoteru.wallify.core.resources.generated.resources.permission_camera_description
import org.kimoteru.wallify.core.resources.generated.resources.permission_denied_title
import org.kimoteru.wallify.core.resources.generated.resources.permission_notifications
import org.kimoteru.wallify.core.resources.generated.resources.permission_notifications_description

interface TakePermissionContract : BaseContract {
    data class UiState(
        val isVisibleDialog: Boolean = false,
        val shouldRequestPermission: Boolean = false,
        val permission: Permission? = null
    ) : BaseContract.UiState

    sealed interface UiEvent : BaseContract.UiEvent {
        data object CloseDialog : UiEvent

        data object ShowDialog : UiEvent

        data object StartPermissionRequest : UiEvent

        data object RequestAppSettingsPermission : UiEvent

        data object ResetPermissionRequest : UiEvent

        data class GrantPermission(val isGranted: Boolean) : UiEvent
    }
}

/** Without the own dialog a refusal leads straight to the settings. */
@Serializable
data class TakePermissionArgs(
    val permission: Permission = Permission.REMOTE_NOTIFICATION,
    val isNeedOpenCustomDialog: Boolean = true
)

@Composable
fun TakePermissionUi(
    uiState: UiState,
    obtainUiEvent: (UiEvent) -> Unit
) {
    val permissionFactory: PermissionsControllerFactory = rememberPermissionsControllerFactory()
    val permissionController: PermissionsController = remember(permissionFactory) {
        permissionFactory.createPermissionsController()
    }

    BindEffect(permissionController)

    RequestPermissionEffect(uiState = uiState, controller = permissionController, obtainUiEvent = obtainUiEvent)

    uiState.permission?.let { permission ->
        CheckPermissionOnStart(
            permission = permission,
            controller = permissionController,
            obtainUiEvent = obtainUiEvent
        )
    }

    if (uiState.isVisibleDialog) {
        uiState.permission?.let { permission ->
            DefaultDescriptionDialog(
                title = stringResource(
                    Res.string.permission_denied_title,
                    when (permission) {
                        Permission.CAMERA -> stringResource(Res.string.permission_camera)
                        Permission.REMOTE_NOTIFICATION -> stringResource(Res.string.permission_notifications)
                        else -> String.Empty
                    }
                ),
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
    }
}