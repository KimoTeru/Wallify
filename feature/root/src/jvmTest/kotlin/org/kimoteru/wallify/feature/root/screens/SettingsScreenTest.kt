package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.settings.PhotoColumnsUi
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsComponent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.Account
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi

@OptIn(ExperimentalTestApi::class)
class SettingsScreenTest {

    private val events = RecordedEvents()

    @Test
    fun everyChoiceSendsItsValue() = screenTest(height = TALL, screen = { Settings(UiState()) }) {
        // The name of the control and which of the equal names it is, from the top of the screen.
        listOf(
            ("System" to 0) to UiEvent.SelectTheme(ThemeMode.System.toPresentation()),
            ("Night" to 0) to UiEvent.SelectTheme(ThemeMode.Night.toPresentation()),
            ("Day" to 0) to UiEvent.SelectTheme(ThemeMode.Day.toPresentation()),
            ("English" to 0) to UiEvent.SelectLanguage("en"),
            ("Русский" to 0) to UiEvent.SelectLanguage("ru"),
            ("Auto" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Auto.toPresentation()),
            ("Compact" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Compact.toPresentation()),
            ("Medium" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Medium.toPresentation()),
            ("Expanded" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Expanded.toPresentation()),
            ("Masonry" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.Masonry.toPresentation()),
            ("Grid" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.Grid.toPresentation()),
            ("List" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.List.toPresentation()),
            ("Auto" to 1) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.Auto),
            ("1" to 0) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.One),
            ("2" to 0) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.Two),
            ("3" to 0) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.Three),
            ("4" to 0) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.Four),
            ("Low" to 0) to UiEvent.SelectListImageQuality(ImageQuality.Low.toPresentation()),
            ("Medium" to 1) to UiEvent.SelectListImageQuality(ImageQuality.Medium.toPresentation()),
            ("High" to 0) to UiEvent.SelectListImageQuality(ImageQuality.High.toPresentation()),
            ("Low" to 1) to UiEvent.SelectDetailImageQuality(ImageQuality.Low.toPresentation()),
            ("Medium" to 2) to UiEvent.SelectDetailImageQuality(ImageQuality.Medium.toPresentation()),
            ("High" to 1) to UiEvent.SelectDetailImageQuality(ImageQuality.High.toPresentation()),
            ("Low" to 2) to UiEvent.SelectDownloadImageQuality(ImageQuality.Low.toPresentation()),
            ("Medium" to 3) to UiEvent.SelectDownloadImageQuality(ImageQuality.Medium.toPresentation()),
            ("High" to 2) to UiEvent.SelectDownloadImageQuality(ImageQuality.High.toPresentation()),
            ("Original" to 0) to UiEvent.SelectDownloadImageQuality(ImageQuality.Original.toPresentation())
        ).forEach { (control, event) ->
            val (name, index) = control
            press(name, index)

            events.assertNext(event)
        }
    }

    @Test
    fun savedChoicesAreMarked() = screenTest(
        height = TALL,
        screen = {
            Settings(
                UiState(
                    themeMode = ThemeMode.Night.toPresentation(),
                    photoColumns = PhotoColumnsUi.Three
                )
            )
        }
    ) {
        control("Night").assertIsSelected()
        control("3").assertIsSelected()
    }

    @Test
    fun columnsAreNotOfferedForTheList() = screenTest(
        height = TALL,
        screen = { Settings(UiState(isPhotoColumnsAvailable = false)) }
    ) {
        onNodeWithText("COLUMNS").assertDoesNotExist()
    }

    @Test
    fun accountIsSignedOutAndTheStatisticsAreReset() = screenTest(
        height = TALL,
        screen = {
            Settings(
                UiState(
                    account = Account("Jane Example", "@jane", AvatarUi("Jane Example", "J", imageUrl = null)),
                    requestTotal = 5,
                    canResetRequestStats = true
                )
            )
        }
    ) {
        onNodeWithText("Jane Example").assertIsDisplayed()

        press("Sign out")
        press("Reset statistics")

        events.assertNext(UiEvent.SignOut, UiEvent.ResetRequestStats)
    }

    @Test
    fun nothingToResetWithoutRequests() = screenTest(height = TALL, screen = { Settings(UiState()) }) {
        control("Reset statistics").assertIsNotEnabled()
    }

    @Composable
    private fun Settings(state: UiState) {
        SettingsUi(
            component = object : SettingsComponent {
                @Composable
                override fun getUiState(): UiState = state

                override fun obtainUiEvent(event: UiEvent) = events.add(event)
            }
        )
    }

    private companion object {
        /** The whole screen without scrolling. */
        const val TALL = 2800f
    }
}