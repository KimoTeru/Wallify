package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GlassLookTest {

    private val tone = Color.Black.copy(alpha = 0.4f)

    @Test
    fun middleOfEverySettingIsTheDrawnGlass() {
        val look = GlassLook()

        assertEquals(tone.alpha, look.tone(tone).alpha, absoluteTolerance = 0.01f)
        assertEquals(20.dp, look.blurRadius(20.dp))
        assertEquals(0.6f, look.scaled(0.6f, by = look.refraction), absoluteTolerance = 0.001f)
    }

    @Test
    fun glassHasNoLineOfLightUntilTheUserWantsIt() {
        val look = GlassLook()

        assertEquals(0f, look.scaled(0.6f, by = look.highlight))
    }

    @Test
    fun toneThinsWithTransparencyButNeverGoesAway() {
        val alphas = listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map { GlassLook(transparency = it).tone(tone).alpha }

        assertEquals(alphas.sortedDescending(), alphas)
        assertTrue(alphas.first() > 0.9f)
        assertTrue(alphas.last() > 0f)
    }

    @Test
    fun clearestGlassChangesNoBrightnessOfThePhoto() {
        assertEquals(-0.4f, GlassLook(transparency = 0f).dimming(-0.4f), absoluteTolerance = 0.001f)
        assertEquals(-0.4f, GlassLook().dimming(-0.4f), absoluteTolerance = 0.001f)
        assertEquals(-0.2f, GlassLook(transparency = 0.75f).dimming(-0.4f), absoluteTolerance = 0.001f)
        assertEquals(0f, GlassLook(transparency = 1f).dimming(-0.4f), absoluteTolerance = 0.001f)
    }

    @Test
    fun denseToneIsNotThinnedByTheLeastTransparency() {
        val solid = Color.White

        assertEquals(1f, GlassLook(transparency = 0f).tone(solid).alpha)
    }

    @Test
    fun blurAndStrengthGoFromNothingToTheLimit() {
        assertEquals(0.dp, GlassLook(blur = 0f).blurRadius(20.dp))
        assertEquals(40.dp, GlassLook(blur = 1f).blurRadius(20.dp))
        assertEquals(0f, GlassLook().scaled(0.6f, by = 0f))
        assertEquals(1f, GlassLook().scaled(0.6f, by = 1f))
    }
}