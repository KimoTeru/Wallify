package org.kimoteru.wallify.feature.root.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.ui.haptic.AppHaptics
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.settings.AnimationSpeedUi
import org.kimoteru.wallify.core.presentation.settings.GlassModeUi
import org.kimoteru.wallify.core.presentation.settings.GlassParameterUi
import org.kimoteru.wallify.core.presentation.settings.GraphicsModeUi
import org.kimoteru.wallify.core.presentation.settings.HapticKindUi
import org.kimoteru.wallify.core.presentation.settings.HapticStrengthUi
import org.kimoteru.wallify.core.presentation.settings.MotionUi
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
            ("Auto" to 0) to UiEvent.SelectGraphics(GraphicsModeUi.Auto),
            ("Light" to 0) to UiEvent.SelectGraphics(GraphicsModeUi.Light),
            ("Balanced" to 0) to UiEvent.SelectGraphics(GraphicsModeUi.Balanced),
            ("Full" to 0) to UiEvent.SelectGraphics(GraphicsModeUi.Full),
            ("Off" to 0) to UiEvent.SelectAnimationSpeed(AnimationSpeedUi.Off),
            ("Fast" to 0) to UiEvent.SelectAnimationSpeed(AnimationSpeedUi.Fast),
            ("Normal" to 0) to UiEvent.SelectAnimationSpeed(AnimationSpeedUi.Normal),
            ("Slow" to 0) to UiEvent.SelectAnimationSpeed(AnimationSpeedUi.Slow),
            ("Screen transitions" to 0) to UiEvent.ToggleMotion(MotionUi.Transitions, isOn = false),
            ("Cards coming in" to 0) to UiEvent.ToggleMotion(MotionUi.Entrances, isOn = false),
            ("Reaction to a press" to 0) to UiEvent.ToggleMotion(MotionUi.Presses, isOn = false),
            ("Depth on scroll" to 0) to UiEvent.ToggleMotion(MotionUi.Parallax, isOn = false),
            ("Frosted" to 0) to UiEvent.SelectGlass(GlassModeUi.Frosted),
            ("Liquid Glass" to 0) to UiEvent.SelectGlass(GlassModeUi.Liquid),
            ("English" to 0) to UiEvent.SelectLanguage("en"),
            ("Русский" to 0) to UiEvent.SelectLanguage("ru"),
            ("Auto" to 1) to UiEvent.SelectScreenLayout(ScreenLayout.Auto.toPresentation()),
            ("Compact" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Compact.toPresentation()),
            ("Medium" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Medium.toPresentation()),
            ("Expanded" to 0) to UiEvent.SelectScreenLayout(ScreenLayout.Expanded.toPresentation()),
            ("Masonry" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.Masonry.toPresentation()),
            ("Grid" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.Grid.toPresentation()),
            ("List" to 0) to UiEvent.SelectPhotoLayout(PhotoLayout.List.toPresentation()),
            ("Auto" to 2) to UiEvent.SelectPhotoColumns(PhotoColumnsUi.Auto),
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
    fun everySliderOfTheGlassSendsItsPercent() = screenTest(height = TALL, screen = { Settings(UiState()) }) {
        mapOf(
            "Transparency" to GlassParameterUi.Transparency,
            "Blur" to GlassParameterUi.Blur,
            "Refraction" to GlassParameterUi.Refraction,
            "Highlights" to GlassParameterUi.Highlight
        ).forEach { (name, parameter) ->
            onNode(hasContentDescription(name)).performSemanticsAction(SemanticsActions.SetProgress) { it(80f) }
            waitForIdle()

            events.assertNext(UiEvent.ChangeGlass(parameter, percent = 80))
        }
    }

    @Test
    fun changedGlassIsReset() = screenTest(
        height = TALL,
        screen = { Settings(UiState(glass = GlassSettings(blur = 10), canResetGlass = true)) }
    ) {
        press("Reset glass")

        events.assertNext(UiEvent.ResetGlass)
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
    fun lightGraphicsHaveNoGlassToSetUp() = screenTest(
        height = TALL,
        screen = { Settings(UiState(glassModes = emptyList(), glassMode = null)) }
    ) {
        onNodeWithText("Reset glass").assertDoesNotExist()
    }

    @Test
    fun columnsAreNotOfferedForTheList() = screenTest(
        height = TALL,
        screen = { Settings(UiState(isPhotoColumnsAvailable = false)) }
    ) {
        onNodeWithText("COLUMNS").assertDoesNotExist()
    }

    @Test
    fun kindsOfMotionAreNotOfferedWithTheAnimationsOff() = screenTest(
        height = TALL,
        screen = { Settings(UiState(isMotionAvailable = false)) }
    ) {
        onNodeWithText("Screen transitions").assertDoesNotExist()
    }

    @Test
    fun vibrationIsSetUpAndFeltWhereThereIsAMotor() {
        val played = mutableListOf<Haptic>()
        val look = HapticLook(isEnabledPresses = false)
        val haptics = AppHaptics(player = { haptic, _ -> played += haptic }, look = look)

        screenTest(
            height = TALL,
            screen = { CompositionLocalProvider(LocalHaptics provides haptics) { Settings(UiState()) } }
        ) {
            press("Strong")
            press("Pull gestures")

            events.assertNext(
                UiEvent.SelectHapticStrength(HapticStrengthUi.Strong),
                UiEvent.ToggleHaptic(HapticKindUi.Gestures, isOn = false)
            )
            // The choice itself, the sample of the new strength, and a switch that is turned off gives no sample.
            assertEquals(listOf(Haptic.Success, Haptic.Choice, Haptic.Choice), played.sortedByDescending { it })

            onNode(hasContentDescription("Blur")).performSemanticsAction(SemanticsActions.SetProgress) { it(80f) }
            waitForIdle()
            assertEquals(Haptic.Choice, played.last())
            assertEquals(4, played.size)
        }
    }

    @Test
    fun vibrationIsNotOfferedWithoutAMotor() = screenTest(height = TALL, screen = { Settings(UiState()) }) {
        onNodeWithText("Pull gestures").assertDoesNotExist()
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
        const val TALL = 3600f
    }
}