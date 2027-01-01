package org.kimoteru.wallify.core.presentation.components.units.take_permission

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionContract
import org.kimoteru.wallify.core.presentation.components.units.take_permission.presentation.ui.TakePermissionUi
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class TakePermissionUiTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val events = mutableListOf<TakePermissionContract.UiEvent>()
    private var uiState by mutableStateOf(TakePermissionContract.UiState(permission = Permission.CAMERA))

    @Test
    fun screenAsksTheSystemWhatIsAllowedAlready() {
        shadowOf(context).grantPermissions(Manifest.permission.CAMERA)

        onScreen {
            waitForIdle()

            assertEquals(listOf<Any>(TakePermissionContract.UiEvent.GrantPermission(isGranted = true)), events)
        }
    }

    @Test
    fun allowedPermissionIsNotAskedForAgain() {
        shadowOf(context).grantPermissions(Manifest.permission.CAMERA)

        onScreen {
            waitForIdle()
            events.clear()

            uiState = uiState.copy(shouldRequestPermission = true)
            waitForIdle()

            assertEquals(listOf<Any>(TakePermissionContract.UiEvent.GrantPermission(isGranted = true)), events)
        }
    }

    @Test
    fun missingPermissionIsAskedForFromTheSystem() = onScreen {
        uiState = uiState.copy(shouldRequestPermission = true)
        waitForIdle()

        assertTrue(TakePermissionContract.UiEvent.StartPermissionRequest in events)
        val asked = shadowOf(checkNotNull(activity)).lastRequestedPermission
        assertEquals(listOf(Manifest.permission.CAMERA), asked.requestedPermissions.toList())
    }

    @Test
    fun answerOfTheUserComesBackToTheScreen() = onScreen {
        answer(isAllowed = true)

        assertEquals(TakePermissionContract.UiEvent.GrantPermission(isGranted = true), answers().last())
    }

    /** The system lets the app ask once more, so the refusal is taken as it is. */
    @Test
    fun firstRefusalIsTakenAsItIs() {
        shadowOf(context.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.CAMERA, true)

        onScreen {
            answer(isAllowed = false)

            assertEquals(TakePermissionContract.UiEvent.GrantPermission(isGranted = false), answers().last())
        }
    }

    /** The system does not ask any more: only its settings are left, and the dialog leads there. */
    @Test
    fun finalRefusalShowsTheDialog() = onScreen {
        answer(isAllowed = false)

        assertEquals(TakePermissionContract.UiEvent.ShowDialog, answers().last())
    }

    @Test
    fun dialogLeadsToTheSettings() = onScreen {
        uiState = uiState.copy(isVisibleDialog = true)

        onNodeWithText("Allow access").performClick()
        waitForIdle()

        assertTrue(TakePermissionContract.UiEvent.RequestAppSettingsPermission in events)
    }

    @Test
    fun dialogNamesWhatItAsksFor() = onScreen {
        uiState = uiState.copy(isVisibleDialog = true)
        onNodeWithText("camera", substring = true, ignoreCase = true).assertExists()

        uiState = uiState.copy(permission = Permission.REMOTE_NOTIFICATION)
        onNodeWithText("notifications", substring = true, ignoreCase = true).assertExists()
    }

    /** The request is over when the screen has reset it; what matters is said before that. */
    private fun answers() = events - TakePermissionContract.UiEvent.ResetPermissionRequest

    private fun AndroidComposeUiTest<ComponentActivity>.answer(isAllowed: Boolean) {
        uiState = uiState.copy(shouldRequestPermission = true)
        waitForIdle()

        val asked = shadowOf(checkNotNull(activity)).lastRequestedPermission
        if (isAllowed) shadowOf(context).grantPermissions(Manifest.permission.CAMERA)
        val result = if (isAllowed) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        val answer = Intent()
            .putExtra(RequestMultiplePermissions.EXTRA_PERMISSIONS, asked.requestedPermissions)
            .putExtra(RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS, intArrayOf(result))
        runOnUiThread {
            activity?.activityResultRegistry?.dispatchResult(asked.requestCode, Activity.RESULT_OK, answer)
        }
        waitForIdle()

        assertTrue(TakePermissionContract.UiEvent.ResetPermissionRequest in events)
    }

    private fun onScreen(check: AndroidComposeUiTest<ComponentActivity>.() -> Unit) {
        // The activity of a test is not in the manifest of a library.
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName(context, ComponentActivity::class.java))

        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                AppTheme(isDarkTheme = false) {
                    TakePermissionUi(uiState = uiState, obtainUiEvent = { event -> events += event })
                }
            }
            check()
        }
    }
}