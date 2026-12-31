package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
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

@Composable
internal fun HapticSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val haptics = LocalHaptics.current

    SettingsSection(title = stringResource(Res.string.settings_haptic)) {
        SettingsChoice(
            options = uiState.hapticStrengths,
            selected = uiState.haptics.strength.toPresentation(),
            label = { strength -> stringResource(strength.label) },
            onSelect = { strength ->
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