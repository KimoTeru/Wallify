package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.paging.PagingData
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover
import org.kimoteru.wallify.core.designsystem.ui.blur.softened
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.image.EnlargedAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.shimmer.ShimmerBox
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomControls
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomContent
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomGestures
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.presentation.photo.aroundPhotoFlight
import org.kimoteru.wallify.core.presentation.photo.photoFlight
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState

/** Share of an upright window above the sheet. The start of the facts is seen, so the user knows the sheet goes up. */
private const val SHEET_TOP_SHARE = 0.72f

/** The panel leaves the larger part of a narrow window to the photo. */
private const val PANEL_MAX_SHARE = 0.42f

/** From this scale on the photo of the screen is seen to be blurred; the full one is decoded this much larger. */
private const val FULL_PHOTO_SCALE = 1.5f
private const val FULL_PHOTO_ENLARGEMENT = 2.5f

/**
 * An upright window: the photo stays in place behind a sheet, which goes up over it. An upright photo fills the window,
 * the way it will look as a wallpaper; a wide one is shown whole above the sheet.
 */
@Composable
internal fun PhotoSheetContent(
    modifier: Modifier = Modifier,
    photo: Photo?,
    image: PhotoImageUi,
    uiState: UiState,
    scroll: ScrollState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val sheetTop = windowHeight * SHEET_TOP_SHARE
    val zoomState = remember { ZoomState() }

    ZoomCommands(state = zoomState)

    GlassBackdrop(
        modifier = modifier.fillMaxSize(),
        backdrop = {
            SheetBackdrop(image = image, zoomState = zoomState, sheetHeight = windowHeight - sheetTop)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // The photo lies under the list, so what is seen of it is touched here.
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetTop)
                    .zoomGestures(zoomState)
            )

            PhotoPanel(
                modifier = Modifier.asSheet(minHeight = windowHeight - sheetTop),
                photo = photo,
                uiState = uiState,
                collections = collections,
                obtainEvent = obtainEvent
            )
        }
    }
}

/** What lies behind the sheet: an upright photo fills the window, a wide one is whole above [sheetHeight]. */
@Composable
private fun SheetBackdrop(
    image: PhotoImageUi,
    zoomState: ZoomState,
    sheetHeight: Dp
) {
    if (image.aspectRatio < 1f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .zoomViewport(zoomState)
        ) {
            PhotoImage(
                modifier = Modifier
                    .fillMaxSize()
                    .covering(image.aspectRatio)
                    .zoomContent(zoomState)
                    .photoFlight(),
                image = image,
                zoomState = zoomState,
                contentScale = ContentScale.Crop
            )
        }
    } else {
        WholePhoto(image = image, zoomState = zoomState, photoPadding = PaddingValues(bottom = sheetHeight))
    }
}

/** The glass sheet the facts lie on, at least [minHeight] high and clear of the system bars. */
@Composable
private fun Modifier.asSheet(minHeight: Dp): Modifier {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    return widthIn(max = appSize.panel.sheetMaxWidth)
        .fillMaxWidth()
        .heightIn(min = minHeight)
        .aroundPhotoFlight()
        .glassSurface(
            level = GlassLevel.Panel,
            shape = RoundedCornerShape(topStart = appCorner.panel, topEnd = appCorner.panel)
        )
        .windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        )
        .padding(appPadding.mediumSpecial)
}

/** A window wider than high: the whole photo beside a floating panel with its own scroll. */
@Composable
internal fun PhotoBesidePanelContent(
    modifier: Modifier = Modifier,
    photo: Photo?,
    image: PhotoImageUi,
    uiState: UiState,
    scroll: ScrollState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val screenPadding = rememberScreenPadding()
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val panelWidth = minOf(appSize.panel.detailsWidth, windowWidth * PANEL_MAX_SHARE)
    val photoPadding = PaddingValues(
        start = screenPadding.start,
        end = panelWidth + screenPadding.end + appPadding.medium
    )
    val zoomState = remember { ZoomState() }

    ZoomCommands(state = zoomState)

    GlassBackdrop(
        modifier = modifier.fillMaxSize(),
        backdrop = {
            WholePhoto(
                modifier = Modifier.zoomGestures(zoomState, hasWheel = true),
                image = image,
                zoomState = zoomState,
                photoPadding = photoPadding
            )
        }
    ) {
        ZoomControlsUnderPhoto(padding = photoPadding, bottomPadding = screenPadding.bottom, zoomState = zoomState)

        PhotoPanel(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = screenPadding.endPanelTop, end = screenPadding.end, bottom = screenPadding.bottom)
                .width(panelWidth)
                .aroundPhotoFlight()
                .glassSurface(level = GlassLevel.Panel, shape = RoundedCornerShape(appCorner.panel))
                .verticalScroll(scroll)
                .padding(appPadding.mediumSpecial),
            photo = photo,
            uiState = uiState,
            collections = collections,
            obtainEvent = obtainEvent
        )
    }
}

/** The zoom buttons at the bottom of the place the photo has beside the panel. */
@Composable
private fun ZoomControlsUnderPhoto(
    padding: PaddingValues,
    bottomPadding: Dp,
    zoomState: ZoomState
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter
    ) {
        ZoomControls(modifier = Modifier.aroundPhotoFlight(), state = zoomState)
    }
}

/** Everything about the photo. While it is read ([photo] is `null`), the image is on the screen already. */
@Composable
private fun PhotoPanel(
    modifier: Modifier = Modifier,
    photo: Photo?,
    uiState: UiState,
    collections: Flow<PagingData<PhotoCollection>>,
    obtainEvent: (UiEvent) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        if (photo == null) {
            listOf(appSize.avatar.large, appSize.control.height, appSize.avatar.profile).forEach { height ->
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height),
                    shape = RoundedCornerShape(appCorner.medium)
                )
            }
        } else {
            PhotoSummary(photo = photo, uiState = uiState, obtainEvent = obtainEvent)

            PhotoDetails(photo = photo, uiState = uiState, collections = collections, obtainEvent = obtainEvent)
        }
    }
}

/**
 * The photo not cut, in the middle of what [photoPadding] leaves beside the panel. The same photo, blurred, fills the
 * rest of the window, so there are no empty bars around it.
 */
@Composable
private fun WholePhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    photoPadding: PaddingValues
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        SoftPhoto(modifier = Modifier.fillMaxSize(), image = image)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(photoPadding)
                .zoomViewport(zoomState),
            contentAlignment = Alignment.Center
        ) {
            PhotoImage(
                modifier = Modifier
                    .photoFlight()
                    .aspectRatio(image.aspectRatio)
                    .zoomContent(zoomState),
                image = image,
                zoomState = zoomState,
                contentScale = ContentScale.Fit
            )
        }
    }
}

/** The blurred photo that fills the place around the sharp one. */
@Composable
internal fun SoftPhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi
) {
    val appAlpha = AppTheme.alpha

    ProgressiveAsyncImage(
        modifier = modifier
            .screenCover()
            .alpha(appAlpha.largeSpecial)
            .softened(),
        color = image.colorArgb?.let(::Color),
        lowUrl = null,
        highUrl = image.lowUrl,
        photoKey = image.photoId
    )
}

/**
 * The photo in the quality chosen for this screen: its color, then the small version, then the chosen one. While it
 * loads, the image from the list the photo was opened from (already in memory) stands in. The addresses come ready
 * from the logic ([PhotoImageUi]). The full photo is loaded over it only when the user enlarges it.
 */
@Composable
internal fun PhotoImage(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    contentScale: ContentScale
) {
    val isFullNeeded by remember(zoomState) { derivedStateOf { zoomState.scale >= FULL_PHOTO_SCALE } }

    Box(modifier = modifier) {
        ProgressiveAsyncImage(
            modifier = Modifier.fillMaxSize(),
            color = image.colorArgb?.let(::Color),
            lowUrl = image.lowUrl,
            highUrl = image.highUrl,
            placeholderKey = image.placeholderKey,
            photoKey = image.photoId,
            contentScale = contentScale
        )

        if (isFullNeeded) {
            EnlargedAsyncImage(
                modifier = Modifier.fillMaxSize(),
                url = image.fullUrl,
                enlargement = FULL_PHOTO_ENLARGEMENT,
                contentScale = contentScale
            )
        }
    }
}

/**
 * Covers the place with the whole photo: what does not fit goes past its edges and is cut by the parent, not by the
 * image. The flight shows these edges, they are on the card too.
 */
internal fun Modifier.covering(aspectRatio: Float): Modifier = layout { measurable, constraints ->
    val width = maxOf(constraints.maxWidth, (constraints.maxHeight * aspectRatio).roundToInt())
    val height = maxOf(constraints.maxHeight, (constraints.maxWidth / aspectRatio).roundToInt())
    val placeable = measurable.measure(Constraints.fixed(width, height))

    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place((constraints.maxWidth - width) / 2, (constraints.maxHeight - height) / 2)
    }
}