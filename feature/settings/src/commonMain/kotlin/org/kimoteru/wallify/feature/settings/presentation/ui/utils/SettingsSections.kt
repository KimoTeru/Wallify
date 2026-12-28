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
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoLayoutCard
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.auth_sign_out
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.core.resources.generated.resources.settings_about
import org.kimoteru.wallify.core.resources.generated.resources.settings_about_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_account
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation
import org.kimoteru.wallify.core.resources.generated.resources.settings_animation_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_appearance
import org.kimoteru.wallify.core.resources.generated.resources.settings_columns
import org.kimoteru.wallify.core.resources.generated.resources.settings_columns_auto
import org.kimoteru.wallify.core.resources.generated.resources.settings_downloads_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_downloads_open
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics
import org.kimoteru.wallify.core.resources.generated.resources.settings_graphics_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_detail
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_download
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_list
import org.kimoteru.wallify.core.resources.generated.resources.settings_language
import org.kimoteru.wallify.core.resources.generated.resources.settings_language_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_layout
import org.kimoteru.wallify.core.resources.generated.resources.settings_layout_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_empty
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_estimated
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_unknown
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_value
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_reset
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_title
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_top
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_total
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
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    SettingsSection(title = stringResource(Res.string.settings_account)) {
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

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.auth_sign_out),
            icon = AppIcons.Logout,
            onClick = { obtainEvent(UiEvent.SignOut) }
        )
    }
}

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

/** The layout of the feed and its number of columns; the list has only one column, so there it is not offered. */
@Composable
internal fun PhotoLayoutSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    SettingsSection(title = stringResource(Res.string.settings_layout)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(appPadding.small)
        ) {
            uiState.photoLayouts.forEach { photoLayout ->
                PhotoLayoutCard(
                    modifier = Modifier.weight(1f),
                    mode = photoLayout.gridMode,
                    label = stringResource(photoLayout.label),
                    selected = photoLayout == uiState.photoLayout,
                    onClick = { obtainEvent(UiEvent.SelectPhotoLayout(photoLayout)) }
                )
            }
        }

        if (uiState.isPhotoColumnsAvailable) {
            SectionCaption(text = stringResource(Res.string.settings_columns))

            GlassSegmentedControl(
                modifier = Modifier.fillMaxWidth(),
                options = uiState.columnOptions.map { columns ->
                    columns.count?.toString() ?: stringResource(Res.string.settings_columns_auto)
                },
                selectedIndex = uiState.columnOptions.indexOf(uiState.photoColumns),
                onSelect = { index ->
                    obtainEvent(UiEvent.SelectPhotoColumns(uiState.columnOptions[index]))
                }
            )
        }

        SectionNote(text = stringResource(Res.string.settings_layout_description))
    }
}

@Composable
internal fun ImageQualitySection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_image_quality)) {
        ImageQualityChoice(
            title = stringResource(Res.string.settings_image_quality_list),
            qualities = uiState.viewImageQualities,
            selected = uiState.listImageQuality,
            onSelect = { obtainEvent(UiEvent.SelectListImageQuality(it)) }
        )

        ImageQualityChoice(
            title = stringResource(Res.string.settings_image_quality_detail),
            qualities = uiState.viewImageQualities,
            selected = uiState.detailImageQuality,
            onSelect = { obtainEvent(UiEvent.SelectDetailImageQuality(it)) }
        )

        ImageQualityChoice(
            title = stringResource(Res.string.settings_image_quality_download),
            qualities = uiState.downloadImageQualities,
            selected = uiState.downloadImageQuality,
            onSelect = { obtainEvent(UiEvent.SelectDownloadImageQuality(it)) }
        )

        SectionNote(text = stringResource(Res.string.settings_image_quality_description))
    }
}

/** Where the photos are saved and the way to their list. */
@Composable
internal fun DownloadsSection(obtainEvent: (UiEvent) -> Unit) {
    SettingsSection(title = stringResource(Res.string.downloads_title)) {
        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.settings_downloads_open),
            icon = AppIcons.Download,
            onClick = { obtainEvent(UiEvent.OpenDownloads) }
        )

        SectionNote(text = stringResource(Res.string.settings_downloads_description))
    }
}

/** The numbers of the app's requests to the photo service and what is left of its limit. */
@Composable
internal fun RequestsSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_requests_title)) {
        StatsRow(
            firstValue = uiState.requestTotal.toCompactString(),
            firstLabel = stringResource(Res.string.settings_requests_total),
            secondValue = remainingValue(uiState.rateLimit),
            secondLabel = remainingLabel(uiState.rateLimit)
        )

        RequestDays(
            days = uiState.requestDays,
            total = uiState.requestDaysTotal,
            max = uiState.requestDaysMax
        )

        SectionCaption(text = stringResource(Res.string.settings_requests_top))

        TopEndpoints(uiState = uiState)

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.settings_requests_reset),
            icon = AppIcons.Refresh,
            enabled = uiState.canResetRequestStats,
            onClick = { obtainEvent(UiEvent.ResetRequestStats) }
        )

        SectionNote(text = stringResource(Res.string.settings_requests_description))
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
private fun TopEndpoints(uiState: UiState) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    if (uiState.topEndpoints.isEmpty()) {
        Text(
            text = stringResource(Res.string.settings_requests_empty),
            style = appTypography.h6.regular,
            color = appColor.text.common
        )
    } else {
        uiState.topEndpoints.forEach { endpoint ->
            EndpointShare(
                endpoint = endpoint.endpoint,
                count = endpoint.count,
                total = uiState.requestTotal
            )
        }
    }
}

@Composable
private fun remainingValue(rateLimit: RateLimit?): String = if (rateLimit == null) {
    stringResource(Res.string.settings_requests_remaining_unknown)
} else {
    stringResource(
        Res.string.settings_requests_remaining_value,
        rateLimit.remaining.toLong().toCompactString(),
        rateLimit.limit.toLong().toCompactString()
    )
}

@Composable
private fun remainingLabel(rateLimit: RateLimit?): String = stringResource(
    if (rateLimit?.isEstimated == true) {
        Res.string.settings_requests_remaining_estimated
    } else {
        Res.string.settings_requests_remaining
    }
)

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