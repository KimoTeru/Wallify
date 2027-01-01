package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.utils

import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent

internal suspend fun PermissionsController.requestIfMissing(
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