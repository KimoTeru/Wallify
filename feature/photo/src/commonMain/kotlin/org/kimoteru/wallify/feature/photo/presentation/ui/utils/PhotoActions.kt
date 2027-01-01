package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.icon.IconDownload
import org.kimoteru.wallify.core.designsystem.theme.icon.IconEdit
import org.kimoteru.wallify.core.designsystem.theme.icon.IconOpenInNew
import org.kimoteru.wallify.core.designsystem.theme.icon.IconShare
import org.kimoteru.wallify.core.designsystem.theme.icon.IconWallpaper
import org.kimoteru.wallify.core.designsystem.ui.glass.ButtonProgress
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_open_file
import org.kimoteru.wallify.core.resources.generated.resources.downloads_reveal
import org.kimoteru.wallify.core.resources.generated.resources.photo_action_edit
import org.kimoteru.wallify.core.resources.generated.resources.photo_action_open
import org.kimoteru.wallify.core.resources.generated.resources.photo_action_share
import org.kimoteru.wallify.core.resources.generated.resources.photo_action_source
import org.kimoteru.wallify.core.resources.generated.resources.photo_download
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloading
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloading_percent
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit
import org.kimoteru.wallify.core.resources.generated.resources.photo_open_source
import org.kimoteru.wallify.core.resources.generated.resources.photo_set_wallpaper
import org.kimoteru.wallify.core.resources.generated.resources.photo_share
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_applying
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_done
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_preparing
import org.kimoteru.wallify.core.resources.generated.resources.settings_percent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

private const val PERCENTS = 100

/**
 * A wallpaper is downloaded first, and that is a part of its own progress: the download button then stays still, or one
 * press would start two animations.
 */
@Composable
internal fun QuietActions(
    photo: Photo,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val isWallpaperRunning = uiState.wallpaperStage?.isRunning == true

    Row(modifier = Modifier.fillMaxWidth()) {
        DownloadAction(
            modifier = Modifier.weight(1f),
            download = uiState.download.takeUnless { download -> download?.isActive == true && isWallpaperRunning },
            canReveal = uiState.canReveal,
            onClick = { obtainEvent(UiEvent.Download) }
        )

        PhotoAction(
            modifier = Modifier.weight(1f),
            icon = { IconShare() },
            label = stringResource(Res.string.photo_action_share),
            contentDescription = stringResource(Res.string.photo_share),
            onClick = { obtainEvent(UiEvent.Share) }
        )

        if (photo.htmlUrl != null) {
            PhotoAction(
                modifier = Modifier.weight(1f),
                icon = { IconOpenInNew() },
                label = stringResource(Res.string.photo_action_source),
                contentDescription = stringResource(Res.string.photo_open_source),
                onClick = { obtainEvent(UiEvent.OpenSource) }
            )
        }

        if (uiState.isOwn) {
            PhotoAction(
                modifier = Modifier.weight(1f),
                icon = { IconEdit() },
                label = stringResource(Res.string.photo_action_edit),
                contentDescription = stringResource(Res.string.photo_edit),
                onClick = { obtainEvent(UiEvent.ShowEdit) }
            )
        }
    }
}

@Composable
private fun DownloadAction(
    modifier: Modifier = Modifier,
    download: PhotoDownload?,
    canReveal: Boolean,
    onClick: () -> Unit
) {
    val isActive = download?.isActive == true
    val isDone = download?.status == DownloadStatus.Done
    // The server may not tell the size of the file; that is known only when the first bytes are here.
    val isSizeUnknown = isActive && download.receivedBytes > 0 && download.progress == null
    val progress = download?.progress ?: 0f
    val percents = (progress * PERCENTS).toInt()

    PhotoAction(
        modifier = modifier,
        icon = { IconDownload(isDone = isDone) },
        label = when {
            isDone -> stringResource(Res.string.photo_action_open)
            isActive && !isSizeUnknown -> stringResource(Res.string.settings_percent, percents)
            else -> stringResource(Res.string.photo_download)
        },
        contentDescription = when {
            isDone && canReveal -> stringResource(Res.string.downloads_reveal)
            isDone -> stringResource(Res.string.downloads_open_file)
            isSizeUnknown -> stringResource(Res.string.photo_downloading)
            isActive -> stringResource(Res.string.photo_downloading_percent, percents)
            else -> stringResource(Res.string.photo_download)
        },
        progress = when {
            !isActive -> null
            isSizeUnknown -> ButtonProgress.Endless
            else -> ButtonProgress.Share(progress)
        },
        onClick = onClick
    )
}

/** A screen reader hears the whole [contentDescription] instead of the short [label]. */
@Composable
private fun PhotoAction(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    label: String,
    contentDescription: String,
    progress: ButtonProgress? = null,
    onClick: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassIconButton(
            icon = icon,
            contentDescription = contentDescription,
            level = GlassLevel.Elevated,
            progress = progress,
            onClick = onClick
        )

        Text(
            modifier = Modifier.clearAndSetSemantics { },
            text = label,
            style = appTypography.h7.medium.tabularNumbers(),
            color = appColor.text.common,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WallpaperButton(
    modifier: Modifier = Modifier,
    stage: WallpaperStage?,
    onClick: () -> Unit
) {
    val appColor = AppTheme.color

    // The button is empty then, and what the fill has reached it repaints itself.
    val isFilling = stage is WallpaperStage.Preparing || stage is WallpaperStage.Downloading

    GlassButton(
        modifier = modifier,
        text = when (stage) {
            null -> stringResource(Res.string.photo_set_wallpaper)
            is WallpaperStage.Preparing -> stringResource(Res.string.photo_wallpaper_preparing)
            is WallpaperStage.Downloading -> {
                stringResource(Res.string.photo_downloading_percent, (stage.progress * PERCENTS).toInt())
            }
            is WallpaperStage.Applying -> stringResource(Res.string.photo_wallpaper_applying)
            is WallpaperStage.Done -> stringResource(Res.string.photo_wallpaper_done)
        },
        style = GlassButtonStyle.Solid,
        icon = {
            IconWallpaper(
                tint = if (isFilling) appColor.text.title else appColor.text.reversed,
                isDone = stage is WallpaperStage.Done
            )
        },
        progress = when (stage) {
            is WallpaperStage.Preparing -> ButtonProgress.Share(0f)
            is WallpaperStage.Downloading -> ButtonProgress.Share(stage.progress)
            is WallpaperStage.Applying -> ButtonProgress.Share(1f)
            is WallpaperStage.Done, null -> null
        },
        stage = stage?.let { it::class } ?: WallpaperStage::class,
        onClick = onClick
    )
}