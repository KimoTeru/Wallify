package org.kimoteru.wallify.core.designsystem.ui.haptic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AppHapticsTest {

    private val played = mutableListOf<Pair<Haptic, Float>>()
    private val player = HapticPlayer { haptic, strength -> played += haptic to strength }

    @Test
    fun onlyTheKindsLeftOnArePlayedWithTheChosenStrength() {
        val look = HapticLook(strength = 0.4f, isEnabledPresses = false, isEnabledResults = false)
        val haptics = AppHaptics(player, look)

        Haptic.entries.forEach(haptics::play)

        assertEquals(listOf(Haptic.Choice to 0.4f, Haptic.Threshold to 0.4f), played)
    }

    @Test
    fun silenceIsChosenAndAComputerHasNoMotor() {
        val haptics = AppHaptics(player, HapticLook(strength = 0f))
        Haptic.entries.forEach(haptics::play)
        haptics.preview(Haptic.Success)

        assertEquals(emptyList(), played)
        assertFalse(AppHaptics(player = null, look = HapticLook()).isAvailable)
    }

    @Test
    fun aNewStrengthIsFeltBeforeItIsSaved() {
        AppHaptics(player, HapticLook(strength = 0f)).preview(Haptic.Success, strength = 1f)

        assertEquals(listOf(Haptic.Success to 1f), played)
    }
}