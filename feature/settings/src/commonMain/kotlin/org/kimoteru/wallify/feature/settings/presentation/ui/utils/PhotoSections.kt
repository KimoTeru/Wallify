package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.photo.PhotoLayoutCard
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_title
import org.kimoteru.wallify.core.resources.generated.resources.settings_columns
import org.kimoteru.wallify.core.resources.generated.resources.settings_columns_auto
import org.kimoteru.wallify.core.resources.generated.resources.settings_downloads_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_downloads_open
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_detail
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_download
import org.kimoteru.wallify.core.resources.generated.resources.settings_image_quality_list
import org.kimoteru.wallify.core.resources.generated.resources.settings_layout
import org.kimoteru.wallify.core.resources.generated.resources.settings_layout_description
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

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
            PhotoColumnsChoice(uiState = uiState, obtainEvent = obtainEvent)
        }

        SectionNote(text = stringResource(Res.string.settings_layout_description))
    }
}

/** The number of columns of the photo lists, `Auto` among them. */
@Composable
private fun PhotoColumnsChoice(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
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

/** The quality of the pictures in lists, on the photo screen and in downloaded files. */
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