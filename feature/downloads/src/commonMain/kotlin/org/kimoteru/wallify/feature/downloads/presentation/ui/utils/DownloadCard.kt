package org.kimoteru.wallify.feature.downloads.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Bullet
import org.kimoteru.wallify.core.common.extensions.Space
import org.kimoteru.wallify.core.common.extensions.toMillionsString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.ui.chart.ShareBar
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.presentation.settings.toPresentation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_retry
import org.kimoteru.wallify.core.resources.generated.resources.downloads_cancel
import org.kimoteru.wallify.core.resources.generated.resources.downloads_failed
import org.kimoteru.wallify.core.resources.generated.resources.downloads_open_photo
import org.kimoteru.wallify.core.resources.generated.resources.downloads_progress
import org.kimoteru.wallify.core.resources.generated.resources.downloads_remove
import org.kimoteru.wallify.core.resources.generated.resources.downloads_reveal
import org.kimoteru.wallify.core.resources.generated.resources.downloads_waiting
import org.kimoteru.wallify.core.resources.generated.resources.photo_weight_value
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent

/** One photo of the list: a press on the card opens the saved file, a press on the picture opens the photo. */
@Composable
internal fun DownloadCard(
    modifier: Modifier = Modifier,
    download: PhotoDownload,
    canReveal: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    GlassCard(
        modifier = modifier,
        paddingValues = PaddingValues(appPadding.mediumSpecial),
        onClick = { obtainEvent(UiEvent.OpenFile(download.id)) }.takeIf { download.status == DownloadStatus.Done }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DownloadPreview(
                    url = download.previewUrl,
                    onClick = { obtainEvent(UiEvent.OpenPhoto(download.photoId)) }
                )

                DownloadLabels(modifier = Modifier.weight(1f), download = download)

                DownloadActions(download = download, canReveal = canReveal, obtainEvent = obtainEvent)
            }

            if (download.isActive) ShareBar(fraction = download.progress ?: 0f)
        }
    }
}

/** The picture of the download; a press on it opens the photo. */
@Composable
private fun DownloadPreview(url: String, onClick: () -> Unit) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner

    val name = stringResource(Res.string.downloads_open_photo)

    ProgressiveAsyncImage(
        modifier = Modifier
            .size(appSize.avatar.large)
            .clip(RoundedCornerShape(appCorner.small))
            .semantics { contentDescription = name }
            .debouncedClickable(role = Role.Button, onClick = onClick),
        color = null,
        lowUrl = null,
        highUrl = url
    )
}

/** The author of the photo, the chosen quality and how the download goes. */
@Composable
private fun DownloadLabels(modifier: Modifier = Modifier, download: PhotoDownload) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val quality = stringResource(download.quality.toPresentation().label)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)
    ) {
        Text(
            text = download.author.ifBlank { download.photoId },
            style = appTypography.h5.semiBold,
            color = appColor.text.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = listOf(quality, download.stateText()).joinToString(String.Space + String.Bullet + String.Space),
            style = appTypography.h7.medium.tabularNumbers(),
            color = if (download.status == DownloadStatus.Failed) appColor.basic.error else appColor.text.subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The state of the download in words, with the received and the total size while they are known. */
@Composable
private fun PhotoDownload.stateText(): String {
    val received = receivedBytes.toMillionsString()
    val total = totalBytes?.toMillionsString()

    return when (status) {
        DownloadStatus.Waiting -> stringResource(Res.string.downloads_waiting)
        DownloadStatus.Failed -> stringResource(Res.string.downloads_failed)
        DownloadStatus.Running -> if (total == null) {
            stringResource(Res.string.photo_weight_value, received)
        } else {
            stringResource(Res.string.downloads_progress, received, total)
        }
        DownloadStatus.Done -> stringResource(Res.string.photo_weight_value, received)
    }
}

/** The buttons of the card: retry, show in the folder and cancel or remove, by the state of the download. */
@Composable
private fun DownloadActions(
    download: PhotoDownload,
    canReveal: Boolean,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    Row(horizontalArrangement = Arrangement.spacedBy(appPadding.small)) {
        if (download.status == DownloadStatus.Failed) {
            GlassIconButton(
                icon = AppIcons.Refresh,
                contentDescription = stringResource(Res.string.common_retry),
                onClick = { obtainEvent(UiEvent.Retry(download.id)) }
            )
        }

        if (download.status == DownloadStatus.Done && canReveal) {
            GlassIconButton(
                icon = AppIcons.Folder,
                contentDescription = stringResource(Res.string.downloads_reveal),
                onClick = { obtainEvent(UiEvent.RevealFile(download.id)) }
            )
        }

        GlassIconButton(
            icon = AppIcons.Close,
            contentDescription = stringResource(
                if (download.isActive) Res.string.downloads_cancel else Res.string.downloads_remove
            ),
            onClick = { obtainEvent(UiEvent.Remove(download.id)) }
        )
    }
}