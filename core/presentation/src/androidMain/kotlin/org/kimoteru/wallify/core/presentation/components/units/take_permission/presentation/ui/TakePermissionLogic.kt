package org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui

import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.flow.awaitUntil
import org.kimoteru.wallify.core.common.flow.mapDistinctBy
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.core.presentation.components.units.take_permission.domain.TakePermissionRepository
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** A new logic of the permission of [args] for the screen that asks for it. */
fun KoinComponent.getTakePermissionLogic(
    args: TakePermissionArgs,
    coroutineScope: CoroutineScope,
    onDenyPermission: () -> Unit = {}
): TakePermissionLogic {
    return get {
        parametersOf(
            args,
            coroutineScope,
            onDenyPermission
        )
    }
}

/** Keeps whether one permission is granted and decides when to explain why it is needed. */
@Factory
class TakePermissionLogic(
    @InjectedParam private val args: TakePermissionArgs,
    @InjectedParam private val coroutineScope: CoroutineScope,
    @InjectedParam private val onDenyPermission: () -> Unit,
    private val repository: TakePermissionRepository,
    private val intentNavigator: IntentNavigator
) : BaseComponentLogic<UiState, UiEvent, Nothing>() {

    /** Whether the permission is granted now, for the screen that needs it. */
    val isPermissionGranted: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState(permission = args.permission))

    /** Set once the system request was started; nothing reads it yet. */
    private var hasRequestedPermission = false

    /** The first answer about the permission, `null` until the Ui has told it. */
    private val isInitialPermissionGranted = MutableStateFlow<Boolean?>(null)

    init {
        coroutineScope.launch {
            uiState.mapDistinctBy { it.shouldRequestPermission }.collectLatest { }
        }
    }

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.GrantPermission -> grantPermission(event.isGranted)
            is UiEvent.CloseDialog -> {
                updateIsVisibleDialog(false)
                onDenyPermission()
            }
            is UiEvent.ShowDialog -> {
                if (args.isNeedOpenCustomDialog) {
                    updateIsVisibleDialog(true)
                } else {
                    navigateSettings()
                }
            }
            is UiEvent.StartPermissionRequest -> {
                hasRequestedPermission = true
                updateIsVisibleDialog(false)
            }
            is UiEvent.RequestAppSettingsPermission -> navigateSettings()
            is UiEvent.ResetPermissionRequest -> updateShouldRequestPermission(false)
        }
    }

    /** Waits for the first answer about the permission and returns it. */
    suspend fun isGrantedInitialPermission(): Boolean {
        isInitialPermissionGranted.awaitUntil { it != null }
        return isInitialPermissionGranted.value ?: false
    }

    /** Opens the page of the system settings where this permission is allowed. */
    fun navigateSettings() {
        when (args.permission) {
            Permission.REMOTE_NOTIFICATION -> intentNavigator.openNotificationSettings()
            else -> intentNavigator.openAppSettings()
        }
    }

    /** Asks the Ui to show the system request. */
    fun requestPermission() {
        updateShouldRequestPermission(true)
    }

    /** Takes what the system or the settings say about the permission now. */
    private fun grantPermission(isGranted: Boolean) {
        val isNotificationsGranted = isGranted && args.permission == Permission.REMOTE_NOTIFICATION
        if (isNotificationsGranted) enablePushNotifications()

        val isFirstAnswer = isInitialPermissionGranted.value == null
        val isCameraDenied = !isGranted && args.permission == Permission.CAMERA

        when {
            isFirstAnswer -> saveInitialAnswer(isGranted)
            isCameraDenied -> updateIsVisibleDialog(true)
            else -> applyAnswer(isGranted)
        }
    }

    /** Subscribes to push notifications once the user has allowed them. */
    private fun enablePushNotifications() {
        coroutineScope.launch {
            repository.tryEnablePushNotify()
        }
    }

    /** Keeps what the permission was before the user was asked. */
    private fun saveInitialAnswer(isGranted: Boolean) {
        isPermissionGranted.value = isGranted
        isInitialPermissionGranted.value = isGranted
    }

    /** Closes the dialog with the answer of the user; a refusal is told to the screen. */
    private fun applyAnswer(isGranted: Boolean) {
        updateIsVisibleDialog(false)
        isPermissionGranted.value = isGranted
        if (!isGranted) onDenyPermission()
    }

    /** Shows or hides the dialog with the reason. */
    private fun updateIsVisibleDialog(isVisible: Boolean) {
        uiState.update { it.copy(isVisibleDialog = isVisible) }
    }

    /** Tells the Ui whether the system request is wanted. */
    private fun updateShouldRequestPermission(isRequest: Boolean) {
        uiState.update { it.copy(shouldRequestPermission = isRequest) }
    }
}