package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLogout
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.auth_sign_out
import org.kimoteru.wallify.core.resources.generated.resources.settings_about
import org.kimoteru.wallify.core.resources.generated.resources.settings_about_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_account
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_appearance
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_language
import org.kimoteru.wallify.core.resources.generated.resources.settings_language_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_screen_layout
import org.kimoteru.wallify.core.resources.generated.resources.settings_screen_layout_description
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.Account
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

@Composable
internal fun AccountSection(
    account: Account,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_account)) {
        AccountRow(account = account)

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.auth_sign_out),
            icon = { IconLogout() },
            onClick = { obtainEvent(UiEvent.SignOut) }
        )
    }
}

@Composable
private fun AccountRow(account: Account) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            avatar = account.avatar,
            size = appSize.avatar.large
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = appTypography.h5.semiBold,
                color = appColor.text.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = account.subtitle,
                style = appTypography.h7.medium,
                color = appColor.text.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AppearanceSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_appearance)) {
        SettingsChoice(
            options = uiState.themeModes,
            selected = uiState.themeMode,
            label = { mode -> stringResource(mode.label) },
            onSelect = { mode -> obtainEvent(UiEvent.SelectTheme(mode)) }
        )
    }
}

@Composable
internal fun GraphicsSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_graphics)) {
        SettingsChoice(
            options = uiState.graphicsModes,
            selected = uiState.graphicsMode,
            label = { mode -> stringResource(mode.label) },
            onSelect = { mode -> obtainEvent(UiEvent.SelectGraphics(mode)) }
        )

        SectionNote(
            text = stringResource(
                Res.string.settings_graphics_description,
                stringResource(uiState.deviceGraphics.label)
            )
        )
    }
}

@Composable
internal fun AnimationSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_animation)) {
        SettingsChoice(
            options = uiState.animationSpeeds,
            selected = uiState.animationSpeed,
            label = { speed -> stringResource(speed.label) },
            onSelect = { speed -> obtainEvent(UiEvent.SelectAnimationSpeed(speed)) }
        )

        if (uiState.isMotionAvailable) {
            Column {
                uiState.motions.forEach { motion ->
                    GlassSwitchRow(
                        text = stringResource(motion.label),
                        checked = motion.isOn(uiState.motion),
                        onChange = { isOn -> obtainEvent(UiEvent.ToggleMotion(motion, isOn)) }
                    )
                }
            }
        }

        SectionNote(text = stringResource(Res.string.settings_animation_description))
    }
}

@Composable
internal fun LanguageSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_language)) {
        SettingsChoice(
            options = uiState.languages,
            selected = uiState.languages.find { language -> language.tag == uiState.languageTag },
            label = { language -> language.name },
            onSelect = { language -> obtainEvent(UiEvent.SelectLanguage(language.tag)) }
        )

        SectionNote(text = stringResource(Res.string.settings_language_description))
    }
}

@Composable
internal fun ScreenLayoutSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_screen_layout)) {
        SettingsChoice(
            options = uiState.screenLayouts,
            selected = uiState.screenLayout,
            label = { screenLayout -> stringResource(screenLayout.label) },
            onSelect = { screenLayout -> obtainEvent(UiEvent.SelectScreenLayout(screenLayout)) }
        )

        SectionNote(text = stringResource(Res.string.settings_screen_layout_description))
    }
}

@Composable
internal fun AboutSection() {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    SettingsSection(title = stringResource(Res.string.settings_about)) {
        Text(
            text = stringResource(Res.string.settings_about_description),
            style = appTypography.h6.regular,
            color = appColor.text.common
        )
    }
}

@Composable
internal fun SectionCaption(text: String) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        text = text.uppercase(),
        style = appTypography.caps.semiBold,
        color = appColor.text.subtitle
    )
}

@Composable
internal fun SectionNote(text: String) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        text = text,
        style = appTypography.h7.regular,
        color = appColor.text.subtitle
    )
}