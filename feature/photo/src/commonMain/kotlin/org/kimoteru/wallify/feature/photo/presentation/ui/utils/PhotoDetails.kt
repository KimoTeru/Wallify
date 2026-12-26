package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.extensions.toArgbOrNull
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.common.extensions.toMillionsString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.glass.ButtonProgress
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.presentation.photo.UserAvatar
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.downloads_open_file
import org.kimoteru.wallify.core.resources.generated.resources.downloads_reveal
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_orientation
import org.kimoteru.wallify.core.resources.generated.resources.photo_about
import org.kimoteru.wallify.core.resources.generated.resources.photo_attribution
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_empty
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_title
import org.kimoteru.wallify.core.resources.generated.resources.photo_color
import org.kimoteru.wallify.core.resources.generated.resources.photo_coordinates
import org.kimoteru.wallify.core.resources.generated.resources.photo_date
import org.kimoteru.wallify.core.resources.generated.resources.photo_dimensions
import org.kimoteru.wallify.core.resources.generated.resources.photo_download
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloading
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloading_percent
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloads_count
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit
import org.kimoteru.wallify.core.resources.generated.resources.photo_edit_location
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_aperture
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_aperture_value
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_camera
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_exposure
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_exposure_value
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_focal
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_focal_value
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_iso
import org.kimoteru.wallify.core.resources.generated.resources.photo_exif_title
import org.kimoteru.wallify.core.resources.generated.resources.photo_file
import org.kimoteru.wallify.core.resources.generated.resources.photo_id
import org.kimoteru.wallify.core.resources.generated.resources.photo_license
import org.kimoteru.wallify.core.resources.generated.resources.photo_license_public
import org.kimoteru.wallify.core.resources.generated.resources.photo_license_service
import org.kimoteru.wallify.core.resources.generated.resources.photo_megapixels
import org.kimoteru.wallify.core.resources.generated.resources.photo_megapixels_value
import org.kimoteru.wallify.core.resources.generated.resources.photo_months
import org.kimoteru.wallify.core.resources.generated.resources.photo_open_source
import org.kimoteru.wallify.core.resources.generated.resources.photo_promoted
import org.kimoteru.wallify.core.resources.generated.resources.photo_published
import org.kimoteru.wallify.core.resources.generated.resources.photo_ratio
import org.kimoteru.wallify.core.resources.generated.resources.photo_set_wallpaper
import org.kimoteru.wallify.core.resources.generated.resources.photo_share
import org.kimoteru.wallify.core.resources.generated.resources.photo_size
import org.kimoteru.wallify.core.resources.generated.resources.photo_tags
import org.kimoteru.wallify.core.resources.generated.resources.photo_updated
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_applying
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_done
import org.kimoteru.wallify.core.resources.generated.resources.photo_wallpaper_preparing
import org.kimoteru.wallify.core.resources.generated.resources.photo_weight
import org.kimoteru.wallify.core.resources.generated.resources.photo_weight_value
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

private const val PERCENTS = 100

/** The author, who opens their profile, and everything that is done with the photo, the download first. */
@Composable
internal fun PhotoSummary(
    modifier: Modifier = Modifier,
    photo: Photo,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        photo.user?.let { user ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(appCorner.medium))
                    .debouncedClickable(role = Role.Button, onClick = { obtainEvent(UiEvent.OpenAuthor) })
                    .padding(appPadding.small),
                horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
                verticalAlignment = Alignment.CenterVertically
            ) {
                uiState.author?.let { author -> UserAvatar(avatar = author, size = appSize.avatar.large) }

                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.photo_attribution, user.name),
                    style = appTypography.h5.semiBold,
                    color = appColor.text.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                AppIcon(icon = AppIcons.ChevronRight, tint = appColor.text.subtitle, size = appSize.icon.medium)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(appPadding.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DownloadButton(
                modifier = Modifier.weight(1f),
                download = uiState.download,
                canReveal = uiState.canReveal,
                onClick = { obtainEvent(UiEvent.Download) }
            )

            if (photo.htmlUrl != null) {
                GlassIconButton(
                    icon = AppIcons.OpenInNew,
                    contentDescription = stringResource(Res.string.photo_open_source),
                    onClick = { obtainEvent(UiEvent.OpenSource) }
                )
            }

            if (uiState.isOwn) {
                GlassIconButton(
                    icon = AppIcons.Edit,
                    contentDescription = stringResource(Res.string.photo_edit),
                    onClick = { obtainEvent(UiEvent.ShowEdit) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(appPadding.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WallpaperButton(
                modifier = Modifier.weight(1f),
                stage = uiState.wallpaperStage,
                onClick = { obtainEvent(UiEvent.SetWallpaper) }
            )

            GlassIconButton(
                icon = AppIcons.Share,
                contentDescription = stringResource(Res.string.photo_share),
                onClick = { obtainEvent(UiEvent.Share) }
            )
        }
    }
}

/**
 * The button is filled as the photo comes, and after it shows the saved file. From the press on it stands at zero
 * percent: another look for the moment before the first bytes would only blink.
 */
@Composable
private fun DownloadButton(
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

    GlassButton(
        modifier = modifier,
        text = when {
            isDone && canReveal -> stringResource(Res.string.downloads_reveal)
            isDone -> stringResource(Res.string.downloads_open_file)
            isSizeUnknown -> stringResource(Res.string.photo_downloading)
            isActive -> stringResource(Res.string.photo_downloading_percent, (progress * PERCENTS).toInt())
            else -> stringResource(Res.string.photo_download)
        },
        style = GlassButtonStyle.Solid,
        icon = if (isDone) AppIcons.Check else AppIcons.Download,
        progress = when {
            !isActive -> null
            isSizeUnknown -> ButtonProgress.Endless
            else -> ButtonProgress.Share(progress)
        },
        stage = when {
            isDone -> DownloadStatus.Done
            isActive -> DownloadStatus.Running
            else -> DownloadStatus.Waiting
        },
        onClick = onClick
    )
}

/** The user sees each step: the file is asked for, comes, is taken by the system, and the photo is on the desktop. */
@Composable
private fun WallpaperButton(
    modifier: Modifier = Modifier,
    stage: WallpaperStage?,
    onClick: () -> Unit
) {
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
        icon = when (stage) {
            is WallpaperStage.Done -> AppIcons.Check
            is WallpaperStage.Downloading -> AppIcons.Download
            else -> AppIcons.Wallpaper
        },
        progress = when (stage) {
            is WallpaperStage.Downloading -> ButtonProgress.Share(stage.progress)
            is WallpaperStage.Preparing, is WallpaperStage.Applying -> ButtonProgress.Endless
            is WallpaperStage.Done, null -> null
        },
        stage = stage?.let { it::class } ?: WallpaperStage::class,
        onClick = onClick
    )
}

/** Everything else about the photo, a card for each subject. */
@Composable
internal fun PhotoDetails(
    modifier: Modifier = Modifier,
    photo: Photo,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    Column(
        modifier = modifier.enteringBlock(order = 1),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        AboutSection(photo = photo)

        FileSection(photo = photo, originalSizeBytes = uiState.originalSizeBytes)

        CameraSection(photo = photo)

        CollectionsSection(uiState = uiState, obtainEvent = obtainEvent)

        if (photo.tags.isNotEmpty()) {
            ChipSection(title = stringResource(Res.string.photo_tags)) {
                photo.tags.forEach { tag ->
                    GlassChip(
                        text = tag,
                        level = GlassLevel.Elevated,
                        onClick = { obtainEvent(UiEvent.OpenTag(tag)) }
                    )
                }
            }
        }
    }
}

/** The words about the photo, its place, its days and what may be done with it. */
@Composable
private fun AboutSection(photo: Photo) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    DetailSection(title = stringResource(Res.string.photo_about)) {
        photo.description?.let { description ->
            Text(
                text = description,
                style = appTypography.h5.regular,
                color = appColor.text.common
            )
        }

        // Without the words of the author the description is this text already.
        photo.altDescription?.takeIf { it != photo.description }?.let { altDescription ->
            Text(
                text = altDescription,
                style = appTypography.h6.regular,
                color = appColor.text.subtitle
            )
        }

        photo.location?.let { location ->
            PhotoFact(
                icon = AppIcons.Location,
                label = stringResource(Res.string.photo_edit_location),
                value = location
            )
        }

        photo.coordinates?.let { coordinates ->
            DetailRow(label = stringResource(Res.string.photo_coordinates), value = coordinates.toText())
        }

        DateRow(label = stringResource(Res.string.photo_published), date = photo.createdAt)
        DateRow(label = stringResource(Res.string.photo_promoted), date = photo.promotedAt)
        DateRow(label = stringResource(Res.string.photo_updated), date = photo.updatedAt)

        photo.isPublicDomain?.let { isPublicDomain ->
            DetailRow(
                label = stringResource(Res.string.photo_license),
                value = stringResource(
                    if (isPublicDomain) Res.string.photo_license_public else Res.string.photo_license_service
                )
            )
        }
    }
}

/** The numbers of the file. */
@Composable
private fun FileSection(photo: Photo, originalSizeBytes: Long?) {
    DetailSection(title = stringResource(Res.string.photo_file)) {
        val ratio = ratioName(photo.width, photo.height)

        // The backend may leave the size out.
        if (ratio != null) {
            val orientation = orientationOf(photo.width, photo.height)

            PhotoFact(
                icon = orientation.icon,
                label = stringResource(Res.string.photo_size),
                value = stringResource(Res.string.photo_dimensions, photo.width, photo.height)
            )

            DetailRow(
                label = stringResource(Res.string.photo_megapixels),
                value = stringResource(
                    Res.string.photo_megapixels_value,
                    (photo.width.toLong() * photo.height).toMillionsString()
                )
            )

            DetailRow(label = stringResource(Res.string.photo_ratio), value = ratio)

            DetailRow(
                label = stringResource(Res.string.feed_filter_orientation),
                value = stringResource(orientation.label)
            )
        }

        originalSizeBytes?.let { bytes ->
            DetailRow(
                label = stringResource(Res.string.photo_weight),
                value = stringResource(Res.string.photo_weight_value, bytes.toMillionsString())
            )
        }

        photo.color.toArgbOrNull()?.let { argb -> ColorRow(name = photo.color, color = Color(argb)) }

        // The total comes with the whole photo; the statistics by day would cost one more request.
        photo.downloads?.let { downloads ->
            DetailRow(
                label = stringResource(Res.string.photo_downloads_count),
                value = downloads.toLong().toCompactString()
            )
        }

        DetailRow(label = stringResource(Res.string.photo_id), value = photo.id)
    }
}

@Composable
private fun DateRow(label: String, date: String?) {
    val day = date?.toPhotoDate() ?: return
    // The names of the months may not be read yet on the first frame.
    val month = stringArrayResource(Res.array.photo_months).getOrElse(day.month - 1) { String.Empty }

    DetailRow(label = label, value = stringResource(Res.string.photo_date, day.day, month, day.year))
}

@Composable
private fun ColorRow(name: String, color: Color) {
    val appBorderWidth = AppTheme.borderWidth
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    DetailRow(label = stringResource(Res.string.photo_color), value = name.uppercase()) {
        Box(
            modifier = Modifier
                .padding(end = appPadding.small)
                .size(appSize.icon.mediumSpecial)
                .background(color, CircleShape)
                // A dark color would melt into the dark card.
                .border(appBorderWidth.small, appColor.text.subtitle, CircleShape)
        )
    }
}

/** The camera and its settings, one under another like a table; nothing if the author did not share them. */
@Composable
private fun CameraSection(photo: Photo) {
    val exif = photo.exif
    val camera = exif?.cameraName()

    val settings = listOfNotNull(
        exif?.aperture?.let {
            stringResource(Res.string.photo_exif_aperture) to stringResource(Res.string.photo_exif_aperture_value, it)
        },
        exif?.exposureTime?.let {
            stringResource(Res.string.photo_exif_exposure) to stringResource(Res.string.photo_exif_exposure_value, it)
        },
        exif?.iso?.let { stringResource(Res.string.photo_exif_iso) to it.toString() },
        exif?.focalLength?.let {
            stringResource(Res.string.photo_exif_focal) to stringResource(Res.string.photo_exif_focal_value, it)
        }
    )

    if (camera == null && settings.isEmpty()) return

    DetailSection(title = stringResource(Res.string.photo_exif_title)) {
        if (camera != null) {
            PhotoFact(
                icon = AppIcons.Camera,
                label = stringResource(Res.string.photo_exif_camera),
                value = camera
            )
        }

        settings.forEach { (label, value) -> DetailRow(label = label, value = value) }
    }
}

/** A line of a table; [leading] stands before the value. */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    leading: @Composable () -> Unit = {}
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(end = appPadding.medium),
            text = label,
            style = appTypography.h6.regular,
            color = appColor.text.subtitle
        )

        leading()

        Text(text = value, style = appTypography.h6.semiBold, color = appColor.text.title)
    }
}

@Composable
private fun PhotoFact(
    icon: ImageVector,
    label: String,
    value: String
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon = icon, tint = appColor.text.subtitle, size = appSize.icon.medium)

        Column {
            Text(text = value, style = appTypography.h5.semiBold, color = appColor.text.title)
            Text(text = label, style = appTypography.h7.regular, color = appColor.text.subtitle)
        }
    }
}

/** A tap on a collection puts the photo into it or takes it out. */
@Composable
private fun CollectionsSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    ChipSection(title = stringResource(Res.string.photo_collections_title)) {
        if (uiState.collections.isEmpty()) {
            Text(
                text = stringResource(Res.string.photo_collections_empty),
                style = appTypography.h6.regular,
                color = appColor.text.subtitle
            )
        }

        uiState.collections.forEach { collection ->
            val isMember = collection.id in uiState.memberCollectionIds

            GlassChip(
                text = collection.title,
                selected = isMember,
                icon = if (isMember) AppIcons.Check else AppIcons.Add,
                level = GlassLevel.Elevated,
                onClick = {
                    if (collection.id !in uiState.pendingCollectionIds) {
                        obtainEvent(UiEvent.ToggleCollection(collection.id))
                    }
                }
            )
        }
    }
}

@Composable
private fun ChipSection(
    title: String,
    chips: @Composable () -> Unit
) {
    val appPadding = AppTheme.padding

    DetailSection(title = title) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(appPadding.small),
            verticalArrangement = Arrangement.spacedBy(appPadding.small)
        ) {
            chips()
        }
    }
}

/** One card of the panel: a title and what belongs to it. */
@Composable
private fun DetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        paddingValues = PaddingValues(appPadding.medium)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.medium)) {
            Text(text = title, style = appTypography.h5.bold, color = appColor.text.title)

            content()
        }
    }
}