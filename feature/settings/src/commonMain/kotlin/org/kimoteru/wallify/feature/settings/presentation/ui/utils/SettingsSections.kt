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
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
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

/** Who is signed in and the button to sign out. */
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
            icon = AppIcons.Logout,
            onClick = { obtainEvent(UiEvent.SignOut) }
        )
    }
}

/** The avatar with the name of the account. */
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

/** The choice of the color scheme. */
@Composable
internal fun AppearanceSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_appearance)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.themeModes.map { mode -> stringResource(mode.label) },
            selectedIndex = uiState.themeModes.indexOf(uiState.themeMode),
            onSelect = { index ->
                obtainEvent(UiEvent.SelectTheme(uiState.themeModes[index]))
            }
        )
    }
}

/** How heavy the drawing is; the note tells what the app has chosen by itself. */
@Composable
internal fun GraphicsSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_graphics)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.graphicsModes.map { mode -> stringResource(mode.label) },
            selectedIndex = uiState.graphicsModes.indexOf(uiState.graphicsMode),
            onSelect = { index -> obtainEvent(UiEvent.SelectGraphics(uiState.graphicsModes[index])) }
        )

        SectionNote(
            text = stringResource(
                Res.string.settings_graphics_description,
                stringResource(uiState.deviceGraphics.label)
            )
        )
    }
}

/** How long the animations are and which of them are left on. */
@Composable
internal fun AnimationSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_animation)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.animationSpeeds.map { speed -> stringResource(speed.label) },
            selectedIndex = uiState.animationSpeeds.indexOf(uiState.animationSpeed),
            onSelect = { index ->
                obtainEvent(UiEvent.SelectAnimationSpeed(uiState.animationSpeeds[index]))
            }
        )

        if (uiState.isMotionAvailable) {
            MotionSwitches(uiState = uiState, obtainEvent = obtainEvent)
        }

        SectionNote(text = stringResource(Res.string.settings_animation_description))
    }
}

/** A switch for every kind of motion. */
@Composable
private fun MotionSwitches(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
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

/** The choice of the language of the app. */
@Composable
internal fun LanguageSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_language)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.languages.map { language -> language.name },
            selectedIndex = uiState.languages.indexOfFirst { language ->
                language.tag == uiState.languageTag
            },
            onSelect = { index ->
                obtainEvent(UiEvent.SelectLanguage(uiState.languages[index].tag))
            }
        )

        SectionNote(text = stringResource(Res.string.settings_language_description))
    }
}

/** The choice of how the screens are laid out on a large window. */
@Composable
internal fun ScreenLayoutSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_screen_layout)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.screenLayouts.map { screenLayout -> stringResource(screenLayout.label) },
            selectedIndex = uiState.screenLayouts.indexOf(uiState.screenLayout),
            onSelect = { index ->
                obtainEvent(UiEvent.SelectScreenLayout(uiState.screenLayouts[index]))
            }
        )

        SectionNote(text = stringResource(Res.string.settings_screen_layout_description))
    }
}

/** What the app is and where its photos come from. */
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

/** The caption of a second choice inside a section. */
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

/** The explanation at the end of a section. */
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