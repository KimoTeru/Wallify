package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.toArgbOrNull
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.common.extensions.toMillionsString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCamera
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLocation
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.enteringBlock
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassChip
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.presentation.photo.IconOrientation
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_orientation
import org.kimoteru.wallify.core.resources.generated.resources.photo_about
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_empty
import org.kimoteru.wallify.core.resources.generated.resources.photo_collections_title
import org.kimoteru.wallify.core.resources.generated.resources.photo_coordinates
import org.kimoteru.wallify.core.resources.generated.resources.photo_dimensions
import org.kimoteru.wallify.core.resources.generated.resources.photo_downloads_count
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
import org.kimoteru.wallify.core.resources.generated.resources.photo_promoted
import org.kimoteru.wallify.core.resources.generated.resources.photo_published
import org.kimoteru.wallify.core.resources.generated.resources.photo_ratio
import org.kimoteru.wallify.core.resources.generated.resources.photo_size
import org.kimoteru.wallify.core.resources.generated.resources.photo_tags
import org.kimoteru.wallify.core.resources.generated.resources.photo_updated
import org.kimoteru.wallify.core.resources.generated.resources.photo_weight
import org.kimoteru.wallify.core.resources.generated.resources.photo_weight_value
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

@Composable
internal fun PhotoDetails(
    modifier: Modifier = Modifier,
    photo: Photo,
    uiState: UiState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = modifier.enteringBlock(order = 1),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        AboutSection(photo = photo)

        FileSection(photo = photo, originalSizeBytes = uiState.originalSizeBytes)

        val camera = photo.exif?.cameraName()
        val exifSettings = cameraSettings(photo.exif)
        val isCameraShared = camera != null || exifSettings.isNotEmpty()

        if (isCameraShared) {
            DetailSection(title = stringResource(Res.string.photo_exif_title)) {
                if (camera != null) {
                    PhotoFact(
                        icon = { IconCamera(tint = appColor.text.subtitle) },
                        label = stringResource(Res.string.photo_exif_camera),
                        value = camera
                    )
                }

                exifSettings.forEach { (label, value) -> DetailRow(label = label, value = value) }
            }
        }

        val paging = collections.collectAsLazyPagingItems()

        DetailSection(title = stringResource(Res.string.photo_collections_title)) {
            if (paging.itemCount == 0) {
                Text(
                    text = stringResource(Res.string.photo_collections_empty),
                    style = appTypography.h6.regular,
                    color = appColor.text.subtitle
                )
            } else {
                CollectionChips(paging = paging, uiState = uiState, obtainEvent = obtainEvent)
            }
        }

        if (photo.tags.isNotEmpty()) {
            DetailSection(title = stringResource(Res.string.photo_tags)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(appPadding.small),
                    verticalArrangement = Arrangement.spacedBy(appPadding.small)
                ) {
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
}

@Composable
private fun AboutSection(photo: Photo) {
    val appColor = AppTheme.color

    DetailSection(title = stringResource(Res.string.photo_about)) {
        Description(photo = photo)

        photo.location?.let { location ->
            PhotoFact(
                icon = { IconLocation(tint = appColor.text.subtitle) },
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

@Composable
private fun ColumnScope.Description(photo: Photo) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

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
}

@Composable
private fun FileSection(photo: Photo, originalSizeBytes: Long?) {
    DetailSection(title = stringResource(Res.string.photo_file)) {
        SizeRows(width = photo.width, height = photo.height)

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

/** Nothing if the backend left the size out. */
@Composable
private fun SizeRows(width: Int, height: Int) {
    val appColor = AppTheme.color

    val ratio = ratioName(width, height)

    if (ratio != null) {
        val orientation = orientationOf(width, height)

        PhotoFact(
            icon = { IconOrientation(orientation = orientation, tint = appColor.text.subtitle) },
            label = stringResource(Res.string.photo_size),
            value = stringResource(Res.string.photo_dimensions, width, height)
        )

        DetailRow(
            label = stringResource(Res.string.photo_megapixels),
            value = stringResource(Res.string.photo_megapixels_value, (width.toLong() * height).toMillionsString())
        )

        DetailRow(label = stringResource(Res.string.photo_ratio), value = ratio)

        DetailRow(
            label = stringResource(Res.string.feed_filter_orientation),
            value = stringResource(orientation.label)
        )
    }
}

@Composable
private fun cameraSettings(exif: PhotoExif?): List<Pair<String, String>> = listOfNotNull(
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