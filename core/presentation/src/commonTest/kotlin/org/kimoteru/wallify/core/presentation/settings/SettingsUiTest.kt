package org.kimoteru.wallify.core.presentation.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.GlassMode
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.GraphicsMode
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.HapticStrength
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier

/**
 * Every domain value has its own screen value and back. The mappers find the value by `domain` instead of a `when`,
 * so a value missing in `XxxUi` fails here, not on the screen.
 */
class SettingsUiTest {

    @Test
    fun everyThemeModeMapsBothWays() {
        ThemeMode.entries.forEach { mode -> assertEquals(mode, mode.toPresentation().toDomain()) }
        ThemeModeUi.entries.forEach { mode -> assertEquals(mode, mode.toDomain().toPresentation()) }
    }

    @Test
    fun everyGlassModeMapsBothWays() {
        GlassMode.entries.forEach { mode -> assertEquals(mode, mode.toPresentation().toDomain()) }
        GlassModeUi.entries.forEach { mode -> assertEquals(mode, mode.toDomain().toPresentation()) }
    }

    @Test
    fun everyAnimationSpeedMapsBothWays() {
        AnimationSpeed.entries.forEach { speed -> assertEquals(speed, speed.toPresentation().toDomain()) }
        AnimationSpeedUi.entries.forEach { speed -> assertEquals(speed, speed.toDomain().toPresentation()) }
    }

    @Test
    fun everyStrengthOfTheGlassHasItsOwnField() {
        GlassParameterUi.entries.forEach { parameter ->
            val changed = parameter.change(GlassSettings(), percent = 85)

            assertEquals(85, parameter.percentOf(changed))
            (GlassParameterUi.entries - parameter).forEach { other ->
                assertEquals(other.percentOf(GlassSettings()), other.percentOf(changed))
            }
        }
    }

    @Test
    fun everyKindOfMotionHasItsOwnField() {
        MotionUi.entries.forEach { motion ->
            val changed = motion.change(MotionSettings(), isOn = false)

            assertEquals(listOf(motion), MotionUi.entries.filterNot { it.isOn(changed) })
        }
    }

    @Test
    fun motionReachesTheDesignSystem() {
        mapOf(
            MotionSettings() to AppMotion(),
            MotionSettings(isEnabledTransitions = false) to AppMotion(isEnabledTransitions = false),
            MotionSettings(isEnabledEntrances = false) to AppMotion(isEnabledEntrances = false),
            MotionSettings(isEnabledPresses = false) to AppMotion(isEnabledPresses = false),
            MotionSettings(isEnabledParallax = false) to AppMotion(isEnabledParallax = false)
        ).forEach { (settings, motion) ->
            assertEquals(motion, UserSettings(motion = settings).toAppMotion(DeviceTier.High))
        }
    }

    @Test
    fun noMotionIsLeftWithTheAnimationsOff() {
        val motionless = AppMotion(
            isEnabledTransitions = false,
            isEnabledEntrances = false,
            isEnabledPresses = false,
            isEnabledParallax = false
        )

        assertEquals(motionless, UserSettings(animationSpeed = AnimationSpeed.Off).toAppMotion(DeviceTier.High))
    }

    @Test
    fun everyKindOfVibrationHasItsOwnFieldAndReachesTheDesignSystem() {
        HapticKindUi.entries.forEach { kind ->
            val changed = kind.change(HapticSettings(), isOn = false)

            assertEquals(listOf(kind), HapticKindUi.entries.filterNot { it.isOn(changed) })
        }

        assertEquals(HapticLook(), HapticSettings().toHapticLook())
        assertEquals(HapticLook(isEnabledPresses = false), HapticSettings(isEnabledPresses = false).toHapticLook())
        assertEquals(HapticLook(isEnabledChoices = false), HapticSettings(isEnabledChoices = false).toHapticLook())
        assertEquals(HapticLook(isEnabledGestures = false), HapticSettings(isEnabledGestures = false).toHapticLook())
        assertEquals(HapticLook(isEnabledResults = false), HapticSettings(isEnabledResults = false).toHapticLook())
    }

    @Test
    fun everyHapticStrengthMapsBothWays() {
        HapticStrength.entries.forEach { strength -> assertEquals(strength, strength.toPresentation().toDomain()) }
    }

    @Test
    fun defaultSettingsGiveTheDrawnGlass() {
        assertEquals(GlassLook(), UserSettings.Default.toGlassLook(DeviceTier.High))
    }

    @Test
    fun everyImageQualityMapsBothWays() {
        ImageQuality.entries.forEach { quality -> assertEquals(quality, quality.toPresentation().toDomain()) }
        ImageQualityUi.entries.forEach { quality -> assertEquals(quality, quality.toDomain().toPresentation()) }
    }

    @Test
    fun everyPhotoLayoutMapsBothWays() {
        PhotoLayout.entries.forEach { layout -> assertEquals(layout, layout.toPresentation().toDomain()) }
        PhotoLayoutUi.entries.forEach { layout -> assertEquals(layout, layout.toDomain().toPresentation()) }
    }

    @Test
    fun everyScreenLayoutMapsBothWays() {
        ScreenLayout.entries.forEach { layout -> assertEquals(layout, layout.toPresentation().toDomain()) }
        ScreenLayoutUi.entries.forEach { layout -> assertEquals(layout, layout.toDomain().toPresentation()) }
    }

    @Test
    fun everyGraphicsModeMapsBothWays() {
        GraphicsMode.entries.forEach { mode -> assertEquals(mode, mode.toPresentation().toDomain()) }
        GraphicsModeUi.entries.forEach { mode -> assertEquals(mode, mode.toDomain().toPresentation()) }
    }

    @Test
    fun automaticGraphicsFollowTheDeviceAndAChoiceDoesNot() {
        DeviceTier.entries.forEach { device ->
            assertEquals(device, UserSettings().drawnTier(device))
            assertEquals(DeviceTier.Low, UserSettings(graphicsMode = GraphicsMode.Light).drawnTier(device))
            assertEquals(DeviceTier.Mid, UserSettings(graphicsMode = GraphicsMode.Balanced).drawnTier(device))
            assertEquals(DeviceTier.High, UserSettings(graphicsMode = GraphicsMode.Full).drawnTier(device))
        }
    }

    @Test
    fun slowerDeviceGetsCheaperGlass() {
        val settings = UserSettings(glassMode = GlassMode.Liquid)

        assertEquals(GlassMaterial.Plain, settings.toGlassLook(DeviceTier.Low).material)
        assertEquals(GlassMaterial.Frosted, settings.toGlassLook(DeviceTier.Mid).material)
        assertEquals(GlassMaterial.Liquid, settings.toGlassLook(DeviceTier.High).material)
    }

    @Test
    fun slowDeviceHasNoHeavyMotion() {
        val light = AppMotion(isEnabledEntrances = false, isEnabledParallax = false)

        assertEquals(light, UserSettings().toAppMotion(DeviceTier.Low))
        assertEquals(AppMotion(), UserSettings().toAppMotion(DeviceTier.Mid))
    }
}