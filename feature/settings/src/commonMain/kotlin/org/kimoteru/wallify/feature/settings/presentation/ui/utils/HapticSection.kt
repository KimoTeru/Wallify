package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.model.settings.HapticStrength
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic
import org.kimoteru.wallify.core.resources.generated.resources.settings_haptic_description
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

/** How strong the vibration is and what it answers to. Every choice is felt at once. */
@Composable
internal fun HapticSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val haptics = LocalHaptics.current

    SettingsSection(title = stringResource(Res.string.settings_haptic)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.hapticStrengths.map { strength -> stringResource(strength.label) },
            selectedIndex = uiState.hapticStrengths.indexOf(uiState.haptics.strength.toPresentation()),
            onSelect = { index ->
                val strength = uiState.hapticStrengths[index]
                haptics.preview(haptic = Haptic.Success, strength = strength.factor)
                obtainEvent(UiEvent.SelectHapticStrength(strength))
            }
        )

        if (uiState.haptics.strength != HapticStrength.Off) {
            Column {
                uiState.hapticKinds.forEach { kind ->
                    GlassSwitchRow(
                        text = stringResource(kind.label),
                        checked = kind.isOn(uiState.haptics),
                        onChange = { isOn ->
                            if (isOn) haptics.preview(kind.sample)
                            obtainEvent(UiEvent.ToggleHaptic(kind, isOn))
                        }
                    )
                }
            }
        }

        SectionNote(text = stringResource(Res.string.settings_haptic_description))
    }
}