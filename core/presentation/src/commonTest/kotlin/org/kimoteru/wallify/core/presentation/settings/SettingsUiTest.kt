package org.kimoteru.wallify.core.presentation.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.compositions.AppMotion
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.settings.AnimationMode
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
import org.kimoteru.wallify.core.testing.fake.FakeSystemFeatures

/** The mappers find the value by `domain` instead of a `when`, so only a test catches a value missing in `XxxUi`. */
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
    fun everyAnimationModeMapsBothWays() {
        AnimationMode.entries.forEach { mode -> assertEquals(mode, mode.toPresentation().toDomain()) }
        AnimationModeUi.entries.forEach { mode -> assertEquals(mode, mode.toDomain().toPresentation()) }
    }

    @Test
    fun animationsFollowTheSystemUntilTheUserChooses() {
        mapOf(
            FakeSystemFeatures(deviceTier = DeviceTier.Low) to AnimationModeUi.Off,
            FakeSystemFeatures(deviceTier = DeviceTier.Mid) to AnimationModeUi.On,
            FakeSystemFeatures(deviceTier = DeviceTier.High) to AnimationModeUi.On,
            FakeSystemFeatures(deviceTier = DeviceTier.High, hasAnimations = false) to AnimationModeUi.Off
        ).forEach { (system, default) ->
            assertEquals(default, UserSettings().animationModeOn(system))

            AnimationMode.entries.forEach { mode ->
                assertEquals(mode.toPresentation(), UserSettings(animationMode = mode).animationModeOn(system))
            }
        }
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
            assertEquals(
                listOf(motion),
                MotionUi.entries.filterNot { it.isOn(motion.change(MotionSettings(), isOn = false)) }
            )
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
            assertEquals(motion, UserSettings(motion = settings).toAppMotion(FakeSystemFeatures()))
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

        assertEquals(motionless, UserSettings(animationMode = AnimationMode.Off).toAppMotion(FakeSystemFeatures()))
        assertEquals(motionless, UserSettings().toAppMotion(FakeSystemFeatures(deviceTier = DeviceTier.Low)))
    }

    @Test
    fun everyKindOfVibrationHasItsOwnFieldAndReachesTheDesignSystem() {
        HapticKindUi.entries.forEach { kind ->
            assertEquals(
                listOf(kind),
                HapticKindUi.entries.filterNot { it.isOn(kind.change(HapticSettings(), isOn = false)) }
            )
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
        val settings = UserSettings(animationMode = AnimationMode.On)
        val light = AppMotion(isEnabledEntrances = false, isEnabledParallax = false)

        val slow = FakeSystemFeatures(deviceTier = DeviceTier.Low)
        val fast = FakeSystemFeatures(deviceTier = DeviceTier.High)

        assertEquals(light, settings.toAppMotion(slow))
        assertEquals(light, settings.copy(graphicsMode = GraphicsMode.Light).toAppMotion(fast))
        assertEquals(AppMotion(), settings.copy(graphicsMode = GraphicsMode.Full).toAppMotion(slow))
        assertEquals(AppMotion(), settings.toAppMotion(FakeSystemFeatures(deviceTier = DeviceTier.Mid)))
    }
}