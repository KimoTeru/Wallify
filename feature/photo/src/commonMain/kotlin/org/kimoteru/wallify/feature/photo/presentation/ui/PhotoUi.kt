package org.kimoteru.wallify.feature.photo.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.PagingData
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconBack
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover
import org.kimoteru.wallify.core.designsystem.ui.full_screen_loader.DefaultFullScreenLoader
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.layout.ErrorContentLayout
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.UpdatePhotoExif
import org.kimoteru.wallify.core.model.photo.UpdatePhotoLocation
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.model.wallpaper.WallpaperStage
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_both
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_home
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoBesidePanelContent
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoOverlays
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoSheetContent
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.rememberSidePanelState

/** [card] is drawn while the photo is read from the database. */
@Serializable
data class PhotoArgs(val photoId: String, val card: PhotoCardUi? = null)

object PhotoContract {
    /**
     * [placeholderKey] is the address of the same photo in the list, already in memory; the color is `0xFFRRGGBB`;
     * [fullUrl] is loaded only when the user enlarges the photo.
     */
    @Immutable
    data class PhotoImageUi(
        val photoId: String,
        val lowUrl: String,
        val highUrl: String,
        val fullUrl: String,
        val placeholderKey: String,
        val colorArgb: Long?,
        val aspectRatio: Float
    )

    enum class WallpaperTargetUi(val screens: Set<WallpaperScreen>, val label: StringResource) {
        Home(setOf(WallpaperScreen.Home), Res.string.wallpaper_home),
        Lock(setOf(WallpaperScreen.Lock), Res.string.wallpaper_lock),
        Both(WallpaperScreen.entries.toSet(), Res.string.wallpaper_both)
    }

    /**
     * [screenRatio] is width / height. [hasRoomOver]: a place may be opened over the photo; it comes a moment later
     * than the rest, when the photo has been looked at.
     */
    @Immutable
    data class WallpaperUi(
        val lockScreen: LockScreenWallpaper,
        val screenRatio: Float,
        val time: DeviceTime,
        val hasSameFrame: Boolean = true,
        val hasRoomOver: Boolean = false,
        val target: WallpaperTargetUi = when (lockScreen) {
            LockScreenWallpaper.Own, LockScreenWallpaper.SameAsHome -> WallpaperTargetUi.Both
            LockScreenWallpaper.InSettings, LockScreenWallpaper.Unknown -> WallpaperTargetUi.Home
        }
    )

    enum class EditField { Description, Location, Make, Model, Exposure, Aperture, FocalLength, Iso }

    /** An empty text means "not set". */
    @Immutable
    data class EditForm(
        val values: Map<EditField, String>
    ) {

        /** The backend takes the sensitivity as a number only. */
        val isValid: Boolean
            get() = this[EditField.Iso].isBlank() || this[EditField.Iso].trim().toIntOrNull() != null

        operator fun get(field: EditField): String = values[field].orEmpty()

        fun with(field: EditField, value: String): EditForm = copy(values = values + (field to value))

        /**
         * Only the fields that differ from [photo] are sent; the others stay as they are on the backend. A cleared
         * sensitivity is not sent either: the backend has no value for "no number".
         */
        fun changesTo(photo: Photo): UpdatePhotoParams {
            val saved = of(photo)
            fun changedOf(field: EditField): String? = this[field].trim().takeIf { it != saved[field] }

            val exif = UpdatePhotoExif(
                make = changedOf(EditField.Make),
                model = changedOf(EditField.Model),
                exposureTime = changedOf(EditField.Exposure),
                apertureValue = changedOf(EditField.Aperture),
                focalLength = changedOf(EditField.FocalLength),
                isoSpeedRatings = changedOf(EditField.Iso)?.toIntOrNull()
            )

            return UpdatePhotoParams(
                description = changedOf(EditField.Description),
                location = changedOf(EditField.Location)?.let { name -> UpdatePhotoLocation(name = name) },
                exif = exif.takeIf { it != UpdatePhotoExif() }
            )
        }

        companion object {
            fun of(photo: Photo): EditForm = EditForm(
                values = mapOf(
                    EditField.Description to photo.description.orEmpty(),
                    EditField.Location to photo.location.orEmpty(),
                    EditField.Make to photo.exif?.make.orEmpty(),
                    EditField.Model to photo.exif?.model.orEmpty(),
                    EditField.Exposure to photo.exif?.exposureTime.orEmpty(),
                    EditField.Aperture to photo.exif?.aperture.orEmpty(),
                    EditField.FocalLength to photo.exif?.focalLength.orEmpty(),
                    EditField.Iso to photo.exif?.iso?.toString().orEmpty()
                )
            )
        }
    }

    @Immutable
    data class UiState(
        val photo: Photo? = null,
        val image: PhotoImageUi? = null,
        val author: AvatarUi? = null,
        val memberCollectionIds: Set<String> = emptySet(),
        val pendingCollectionIds: Set<String> = emptySet(),
        val isLoading: Boolean = true,
        val error: ResponseError? = null,
        /** `null` before the first download. */
        val download: PhotoDownload? = null,
        /** A phone cannot show a saved file in its folder, it only opens it. */
        val canReveal: Boolean = false,
        /** `null` if the photo is neither being set on the desktop nor the last one set. */
        val wallpaperStage: WallpaperStage? = null,
        /** `null` while the setup is closed. */
        val wallpaper: WallpaperUi? = null,
        /** `null` until the image server tells it. */
        val originalSizeBytes: Long? = null,
        val currentUserId: String? = null,
        val edit: PhotoEditContract.UiState = PhotoEditContract.UiState(),
        val detailImageQuality: ImageQuality = UserSettings.Default.detailImageQuality,
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality
    ) : BaseContract.UiState {

        val isOwn: Boolean
            get() = photo?.user?.id?.let { authorId -> authorId == currentUserId } == true
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Retry : UiEvent
        data object Download : UiEvent
        data object ShowWallpaper : UiEvent
        data class Wallpaper(val event: WallpaperSetupContract.UiEvent) : UiEvent
        data class SetWallpaper(val placement: WallpaperPlacement) : UiEvent
        data object OpenLockScreenSettings : UiEvent
        data object OpenSource : UiEvent
        data object Share : UiEvent
        data object OpenAuthor : UiEvent
        data class OpenTag(val tag: String) : UiEvent
        data class ToggleCollection(val collectionId: String) : UiEvent
        data object ShowEdit : UiEvent
        data class Edit(val event: PhotoEditContract.UiEvent) : UiEvent
        data object SaveEdit : UiEvent
    }
}

@Preview
@Composable
fun PreviewPhotoUi() {
    AppTheme {
        PhotoUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : PhotoComponent {
                override val collections = flowOf(PagingData.empty<PhotoCollection>())

                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

@Composable
fun PhotoUi(
    modifier: Modifier = Modifier,
    component: PhotoComponent
) {
    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val windowType = rememberWindowType()
    val windowSize = LocalWindowInfo.current.containerSize
    // An upright tablet has no room for a photo beside the panel, so it gets the sheet of a phone.
    val hasPanelBeside = windowType != WindowType.Compact && windowSize.width > windowSize.height
    val sheetScroll = rememberScrollState()
    val sidePanel = rememberSidePanelState()

    CommandHandler {
        if (uiState.photo != null) {
            on(AppCommand.Download) { obtainEvent(UiEvent.Download) }
            on(AppCommand.SetWallpaper) { obtainEvent(UiEvent.ShowWallpaper) }
            on(AppCommand.Share) { obtainEvent(UiEvent.Share) }
        }
        if (uiState.photo?.htmlUrl != null) on(AppCommand.OpenSource) { obtainEvent(UiEvent.OpenSource) }
    }

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { if (hasPanelBeside) sidePanel.scroll.value else sheetScroll.value },
        isBarPinned = true,
        bar = {
            DefaultTopBar(
                modifier = Modifier.screenCover(),
                paddingValues = rememberScreenPadding().startHeader,
                actionsLeft = {
                    GlassIconButton(
                        icon = { IconBack() },
                        contentDescription = stringResource(Res.string.common_back),
                        onClick = { component.obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }
                    )
                }
            )
        }
    ) { _ ->
        val image = uiState.image
        val isFailed = uiState.photo == null && !uiState.isLoading
        // A short fade hides the jump when the photo takes the place of the loader and when the sheet becomes a panel.
        val contentModifier = Modifier.fadeOnChange((image != null) to hasPanelBeside)

        when {
            isFailed -> ErrorContentLayout(error = uiState.error, onRetry = { obtainEvent(UiEvent.Retry) })

            image == null -> DefaultFullScreenLoader(modifier = Modifier.fillMaxSize())

            hasPanelBeside -> PhotoBesidePanelContent(
                modifier = contentModifier,
                photo = uiState.photo,
                image = image,
                uiState = uiState,
                panel = sidePanel,
                collections = component.collections,
                obtainEvent = obtainEvent
            )

            else -> PhotoSheetContent(
                modifier = contentModifier,
                photo = uiState.photo,
                image = image,
                uiState = uiState,
                scroll = sheetScroll,
                collections = component.collections,
                obtainEvent = obtainEvent
            )
        }
    }

    PhotoOverlays(uiState = uiState, windowType = windowType, obtainEvent = obtainEvent)
}