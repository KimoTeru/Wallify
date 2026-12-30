package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.ui.compose.LifecycleHandler
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiState

/** Asks the system for the permission of the screen each time the state wants it. */
@Composable
internal fun RequestPermissionEffect(
    uiState: UiState,
    controller: PermissionsController,
    obtainUiEvent: (UiEvent) -> Unit
) {
    LaunchedEffect(uiState.shouldRequestPermission) {
        uiState.permission?.let { permission ->
            val stateBefore = controller.getPermissionState(permission)

            if (uiState.shouldRequestPermission) {
                controller.requestIfMissing(permission, stateBefore, obtainUiEvent)
            }
        }
    }
}

/** Tells the logic at every return to the screen whether [permission] is granted: settings may have changed it. */
@Composable
internal fun CheckPermissionOnStart(
    permission: Permission,
    controller: PermissionsController,
    obtainUiEvent: (UiEvent) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    LifecycleHandler(
        onStart = {
            coroutineScope.launch {
                obtainUiEvent(UiEvent.GrantPermission(controller.isPermissionGranted(permission)))
            }
        }
    )
}

/** A granted permission is told at once, a missing one is asked for. */
private suspend fun PermissionsController.requestIfMissing(
    permission: Permission,
    stateBefore: PermissionState,
    obtainUiEvent: (UiEvent) -> Unit
) {
    if (isPermissionGranted(permission)) {
        obtainUiEvent(UiEvent.GrantPermission(true))
    } else {
        request(permission, stateBefore, obtainUiEvent)
    }
}

/** Shows the system request and tells the logic how it ended. */
private suspend fun PermissionsController.request(
    permission: Permission,
    stateBefore: PermissionState,
    obtainUiEvent: (UiEvent) -> Unit
) {
    try {
        obtainUiEvent(UiEvent.StartPermissionRequest)
        providePermission(permission)
        obtainUiEvent(UiEvent.GrantPermission(isPermissionGranted(permission)))
    } catch (_: RequestCanceledException) {
        obtainUiEvent(UiEvent.ShowDialog)
    } catch (_: DeniedAlwaysException) {
        // Denied just now is a plain refusal; denied before this request, only the settings can change it.
        val isFirstRefusal = stateBefore == PermissionState.Denied
        obtainUiEvent(if (isFirstRefusal) UiEvent.GrantPermission(false) else UiEvent.ShowDialog)
    } catch (_: DeniedException) {
        obtainUiEvent(UiEvent.GrantPermission(false))
    } finally {
        obtainUiEvent(UiEvent.ResetPermissionRequest)
    }
}