package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.PermissionsControllerFactory
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiState
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils.CheckPermissionOnStart
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils.PermissionDeniedDialog
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils.RequestPermissionEffect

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
            PermissionDeniedDialog(permission = permission, obtainUiEvent = obtainUiEvent)
        }
    }
}