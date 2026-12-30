package org.kimoteru.wallify.core.presentation.components.units.take_permission

import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.take_permission.domain.TakePermissionRepository
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionArgs
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionLogic
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.getTakePermissionLogic
import org.koin.core.Koin
import org.koin.core.component.KoinComponent
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class TakePermissionLogicTest {

    private val settings = OpenedSettings()
    private val notifications = EnabledNotifications()
    private var denials = 0

    @Test
    fun firstAnswerOfTheSystemIsOnlyRemembered() = runTest {
        val logic = logic(Permission.CAMERA)
        val initial = async(start = CoroutineStart.UNDISPATCHED) { logic.isGrantedInitialPermission() }

        logic.obtainUiEvent(UiEvent.GrantPermission(isGranted = false))

        assertFalse(initial.await())
        assertFalse(logic.uiState.value.isVisibleDialog)
        assertEquals(0, denials)
    }

    @Test
    fun allowedPermissionClosesTheDialog() = runTest {
        val logic = logic(Permission.CAMERA).apply { obtainUiEvent(UiEvent.GrantPermission(isGranted = false)) }
        logic.obtainUiEvent(UiEvent.ShowDialog)

        logic.obtainUiEvent(UiEvent.GrantPermission(isGranted = true))

        assertTrue(logic.isPermissionGranted.value)
        assertFalse(logic.uiState.value.isVisibleDialog)
    }

    @Test
    fun deniedCameraIsExplainedInADialog() = runTest {
        val logic = logic(Permission.CAMERA).apply { obtainUiEvent(UiEvent.GrantPermission(isGranted = false)) }

        logic.obtainUiEvent(UiEvent.GrantPermission(isGranted = false))

        assertTrue(logic.uiState.value.isVisibleDialog)
        assertEquals(0, denials)
    }

    @Test
    fun deniedNotificationsAreLeftAlone() = runTest {
        val logic = logic(Permission.REMOTE_NOTIFICATION).apply {
            obtainUiEvent(UiEvent.GrantPermission(isGranted = false))
        }

        logic.obtainUiEvent(UiEvent.GrantPermission(isGranted = false))

        assertFalse(logic.uiState.value.isVisibleDialog)
        assertEquals(1, denials)
    }

    @Test
    fun onlyAllowedNotificationsAreTurnedOn() = runTest {
        logic(Permission.CAMERA).obtainUiEvent(UiEvent.GrantPermission(isGranted = true))
        logic(Permission.REMOTE_NOTIFICATION).obtainUiEvent(UiEvent.GrantPermission(isGranted = false))
        assertEquals(0, notifications.times)

        logic(Permission.REMOTE_NOTIFICATION).obtainUiEvent(UiEvent.GrantPermission(isGranted = true))
        assertEquals(1, notifications.times)
    }

    @Test
    fun systemIsAskedOnceForEveryRequest() = runTest {
        val logic = logic(Permission.CAMERA)

        logic.requestPermission()
        assertTrue(logic.uiState.value.shouldRequestPermission)

        logic.obtainUiEvent(UiEvent.ResetPermissionRequest)
        assertFalse(logic.uiState.value.shouldRequestPermission)
    }

    @Test
    fun dialogMakesWayForTheOneOfTheSystem() = runTest {
        val logic = logic(Permission.CAMERA).apply { obtainUiEvent(UiEvent.ShowDialog) }

        logic.obtainUiEvent(UiEvent.StartPermissionRequest)

        assertFalse(logic.uiState.value.isVisibleDialog)
    }

    @Test
    fun closedDialogIsADenial() = runTest {
        val logic = logic(Permission.CAMERA).apply { obtainUiEvent(UiEvent.ShowDialog) }

        logic.obtainUiEvent(UiEvent.CloseDialog)

        assertFalse(logic.uiState.value.isVisibleDialog)
        assertEquals(1, denials)
    }

    @Test
    fun screenWithoutADialogOpensTheSettingsAtOnce() = runTest {
        val logic = logic(Permission.CAMERA, isNeedOpenCustomDialog = false)

        logic.obtainUiEvent(UiEvent.ShowDialog)

        assertFalse(logic.uiState.value.isVisibleDialog)
        assertEquals(listOf("app"), settings.opened)
    }

    @Test
    fun notificationsHaveSettingsOfTheirOwn() = runTest {
        logic(Permission.CAMERA).obtainUiEvent(UiEvent.RequestAppSettingsPermission)
        logic(Permission.REMOTE_NOTIFICATION).obtainUiEvent(UiEvent.RequestAppSettingsPermission)

        assertEquals(listOf("app", "notifications"), settings.opened)
    }

    private fun TestScope.logic(permission: Permission, isNeedOpenCustomDialog: Boolean = true): TakePermissionLogic {
        val application = koinApplication {
            modules(
                module {
                    factory { params ->
                        TakePermissionLogic(params[0], params[1], params[2], notifications, settings)
                    }
                }
            )
        }
        val component = object : KoinComponent {
            override fun getKoin(): Koin = application.koin
        }

        return component.getTakePermissionLogic(
            args = TakePermissionArgs(permission, isNeedOpenCustomDialog),
            coroutineScope = CoroutineScope(backgroundScope.coroutineContext + AppDispatchersImpl().unconfined),
            onDenyPermission = { denials++ }
        )
    }

    private class OpenedSettings : IntentNavigator {
        val opened = mutableListOf<String>()

        override fun openAppSettings() {
            opened += "app"
        }

        override fun openNotificationSettings() {
            opened += "notifications"
        }

        override fun openUrl(url: String) = Unit
    }

    private class EnabledNotifications : TakePermissionRepository {
        var times = 0

        override suspend fun tryEnablePushNotify() {
            times++
        }
    }
}