package org.kimoteru.wallify.feature.root.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.RollingNumber
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.haptic.AppHaptics
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.HapticLook
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics

@OptIn(ExperimentalTestApi::class)
class TouchResponseTest {

    private val played = mutableListOf<Haptic>()
    private val haptics = AppHaptics(player = { haptic, _ -> played += haptic }, look = HapticLook())

    private var chosen by mutableIntStateOf(0)
    private var isOn by mutableStateOf(false)

    @Test
    fun aButtonAndAChoiceAreFeltOnceAndDifferently() = screenTest(
        screen = {
            CompositionLocalProvider(LocalHaptics provides haptics) {
                Column {
                    GlassButton(text = "Save", onClick = {})
                    GlassSegmentedControl(
                        options = listOf("Day", "Night", "Auto"),
                        selectedIndex = chosen,
                        onSelect = { chosen = it }
                    )
                    GlassSwitchRow(text = "Sound", checked = isOn, onChange = { isOn = it })
                }
            }
        }
    ) {
        press("Save")
        press("Auto")
        press("Sound")
        waitForIdle()

        assertEquals(listOf(Haptic.Press, Haptic.Choice, Haptic.Choice), played)
        control("Auto").assertIsSelected()
        control("Sound").assertIsOn()
    }

    @Test
    fun aRollingNumberIsReadAsAWhole() = screenTest(
        screen = {
            RollingNumber(
                text = "$chosen%",
                value = chosen.toLong(),
                style = AppTheme.typography.h6.medium,
                color = AppTheme.color.text.title
            )
        }
    ) {
        listOf(9, 10, 100, 7).forEach { number ->
            chosen = number
            waitForIdle()

            onNodeWithContentDescription("$number%").assertExists()
        }
    }
}