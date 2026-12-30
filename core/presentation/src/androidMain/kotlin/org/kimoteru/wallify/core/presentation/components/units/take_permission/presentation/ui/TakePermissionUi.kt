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

/** State and events of the question about a permission. */
interface TakePermissionContract : BaseContract {
    /** Which permission is asked for and what is on screen about it. */
    data class UiState(
        val isVisibleDialog: Boolean = false,
        val shouldRequestPermission: Boolean = false,
        val permission: Permission? = null
    ) : BaseContract.UiState

    /** Answers of the user and of the system. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** The user has declined the dialog with the reason. */
        data object CloseDialog : UiEvent

        /** A refusal has to be explained: by the own dialog, or without one by the settings at once. */
        data object ShowDialog : UiEvent

        /** The request of the system is being launched, the own dialog goes away. */
        data object StartPermissionRequest : UiEvent

        /** The user agrees in the dialog to allow the permission in the settings. */
        data object RequestAppSettingsPermission : UiEvent

        /** The request of the system is over, so it can be asked for again. */
        data object ResetPermissionRequest : UiEvent

        /** What the system says about the permission now. */
        data class GrantPermission(val isGranted: Boolean) : UiEvent
    }
}

/** Which permission a screen needs; without the own dialog a refusal leads straight to the settings. */
@Serializable
data class TakePermissionArgs(
    val permission: Permission = Permission.REMOTE_NOTIFICATION,
    val isNeedOpenCustomDialog: Boolean = true
)

/** Asks for a permission of the system and, once it is refused, shows why it is needed. */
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