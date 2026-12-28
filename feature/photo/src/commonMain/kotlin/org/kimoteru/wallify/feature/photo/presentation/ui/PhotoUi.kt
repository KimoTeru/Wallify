package org.kimoteru.wallify.feature.photo.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.fadeOnChange
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover
import org.kimoteru.wallify.core.designsystem.ui.full_screen_loader.DefaultFullScreenLoader
import org.kimoteru.wallify.core.designsystem.ui.glass.FloatingBarScreen
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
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
import org.kimoteru.wallify.core.presentation.base.BaseContract.UiEvent
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_back
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_both
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_home
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiState
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoBesidePanelContent
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoCommands
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoEditOverlay
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.PhotoSheetContent
import org.kimoteru.wallify.feature.photo.presentation.ui.utils.WallpaperSetup

object PhotoContract {
    /**
     * The image of the screen ready to draw: the small version [lowUrl], the chosen [highUrl], the address of the
     * same photo in the list ([placeholderKey], already in memory), the color (`0xFFRRGGBB`) and width / height.
     * [fullUrl] is the photo in its full size: it is loaded only when the user enlarges the photo.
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

    /** The screens the photo goes to, in the order of the choice. */
    enum class WallpaperTargetUi(val screens: Set<WallpaperScreen>, val label: StringResource) {
        Home(setOf(WallpaperScreen.Home), Res.string.wallpaper_home),
        Lock(setOf(WallpaperScreen.Lock), Res.string.wallpaper_lock),
        Both(WallpaperScreen.entries.toSet(), Res.string.wallpaper_both)
    }

    /**
     * The photo while it is being framed for the screens of [target], whose width / height is [screenRatio]. Only a
     * lock screen of its own can be chosen apart. The clock on them shows [time]. With [hasSameFrame] both screens get
     * the same part of the photo, without it each has its own. With [hasRoomOver] a place may be opened over the
     * photo; it comes a moment later than the rest, when the photo has been looked at.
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

    /** Fields of the form of an own photo. */
    enum class EditField { Description, Location, Make, Model, Exposure, Aperture, FocalLength, Iso }

    /** Text of the form of an own photo by its fields; an empty one means "not set". */
    @Immutable
    data class EditForm(val values: Map<EditField, String>) {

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
        /** The image of [photo] for the chosen quality; built with the photo. */
        val image: PhotoImageUi? = null,
        /** The avatar of the author of [photo]. */
        val author: AvatarUi? = null,
        val collections: List<PhotoCollection> = emptyList(),
        val memberCollectionIds: Set<String> = emptySet(),
        val pendingCollectionIds: Set<String> = emptySet(),
        val isLoading: Boolean = true,
        /** Failure of the photo load; the screen picks its text by the type and shows the code. */
        val error: ResponseError? = null,
        /** The download of this photo in the chosen quality, `null` before the first one. */
        val download: PhotoDownload? = null,
        /** The system can show the saved file in its folder; a phone only opens it. */
        val canReveal: Boolean = false,
        /** The step of putting this photo on the desktop; `null` if it is neither being set nor the last one set. */
        val wallpaperStage: WallpaperStage? = null,
        /** The photo being framed for the screens, `null` while the setup is closed. */
        val wallpaper: WallpaperUi? = null,
        /** Weight of the original file; `null` until the image server tells it. */
        val originalSizeBytes: Long? = null,
        val currentUserId: String? = null,

        /** The form of the photo while it is open, `null` while it is closed. */
        val editForm: EditForm? = null,
        val isSaving: Boolean = false,
        val detailImageQuality: ImageQuality = UserSettings.Default.detailImageQuality,

        /** Quality of the lists: the image already loaded there stands in while the chosen one loads. */
        val listImageQuality: ImageQuality = UserSettings.Default.listImageQuality
    ) : BaseContract.UiState {

        /** The photo belongs to the signed-in user, who may change it. */
        val isOwn: Boolean
            get() = photo?.user?.id?.let { authorId -> authorId == currentUserId } == true
    }

    sealed interface UiEvent : BaseContract.UiEvent {
        data object Retry : UiEvent

        /** The download button: starts the download, opens the list while it runs, shows the saved file after it. */
        data object Download : UiEvent

        /** The wallpaper button: the user frames the photo and chooses the screens. */
        data object ShowWallpaper : UiEvent
        data object HideWallpaper : UiEvent
        data class ChooseWallpaperTarget(val target: WallpaperTargetUi) : UiEvent
        data class ChangeSameFrame(val isSame: Boolean) : UiEvent
        data class SetWallpaper(val placement: WallpaperPlacement) : UiEvent
        data object OpenLockScreenSettings : UiEvent
        data object OpenSource : UiEvent
        data object Share : UiEvent
        data object OpenAuthor : UiEvent
        data class OpenTag(val tag: String) : UiEvent
        data class ToggleCollection(val collectionId: String) : UiEvent
        data object ShowEdit : UiEvent
        data object HideEdit : UiEvent
        data class ChangeEditField(val field: EditField, val value: String) : UiEvent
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
                @Composable
                override fun getUiState(): UiState = UiState()
            }
        )
    }
}

/** [openedCard] is the card the photo was opened from: it stands in while the photo is read. */
@Composable
fun PhotoUi(
    modifier: Modifier = Modifier,
    component: PhotoComponent,
    openedCard: PhotoCardUi? = null
) {
    val screenPadding = rememberScreenPadding()

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent
    val windowType = rememberWindowType()
    val windowSize = LocalWindowInfo.current.containerSize
    // An upright tablet has no room for a photo beside the panel, so it gets the sheet of a phone.
    val hasPanelBeside = windowType != WindowType.Compact && windowSize.width > windowSize.height
    val sheetScroll = rememberScrollState()
    val panelScroll = rememberScrollState()

    PhotoCommands(uiState = uiState, obtainEvent = obtainEvent)

    FloatingBarScreen(
        modifier = modifier,
        scrolledPx = { if (hasPanelBeside) panelScroll.value else sheetScroll.value },
        isBarPinned = true,
        bar = {
            DefaultTopBar(
                modifier = Modifier.screenCover(),
                paddingValues = screenPadding.startHeader,
                actionsLeft = {
                    GlassIconButton(
                        icon = AppIcons.Back,
                        contentDescription = stringResource(Res.string.common_back),
                        level = GlassLevel.Floating,
                        onClick = { component.obtainBaseEvent(UiEvent.NavigateBack) }
                    )
                }
            )
        }
    ) { _ ->
        val image = uiState.image ?: remember(openedCard) { openedCard?.toImageUi() }
        val isFailed = uiState.photo == null && !uiState.isLoading
        // A short fade hides the jump when the photo takes the place of the loader and when the sheet becomes a panel.
        val contentModifier = Modifier.fadeOnChange((image != null) to hasPanelBeside)

        when {
            isFailed -> ErrorContentLayout(
                error = uiState.error,
                onRetry = { obtainEvent(PhotoContract.UiEvent.Retry) }
            )

            image == null -> DefaultFullScreenLoader(modifier = Modifier.fillMaxSize())

            hasPanelBeside -> PhotoBesidePanelContent(
                modifier = contentModifier,
                photo = uiState.photo,
                image = image,
                uiState = uiState,
                scroll = panelScroll,
                obtainEvent = obtainEvent
            )

            else -> PhotoSheetContent(
                modifier = contentModifier,
                photo = uiState.photo,
                image = image,
                uiState = uiState,
                scroll = sheetScroll,
                obtainEvent = obtainEvent
            )
        }
    }

    val wallpaper = uiState.wallpaper
    val wallpaperImage = uiState.image
    if (wallpaper != null && wallpaperImage != null) {
        ScreenOverlay {
            WallpaperSetup(
                image = wallpaperImage,
                wallpaper = wallpaper,
                obtainEvent = obtainEvent
            )
        }
    }

    uiState.editForm?.let { form ->
        ScreenOverlay {
            PhotoEditOverlay(
                isSheet = windowType == WindowType.Compact,
                form = form,
                isSaving = uiState.isSaving,
                obtainEvent = obtainEvent
            )
        }
    }
}

/** The feed shows the photo of the day in its large version: from the small one it would open blurred. */
private fun PhotoCardUi.toImageUi(): PhotoImageUi = PhotoImageUi(
    photoId = id,
    lowUrl = lowImageUrl,
    highUrl = largeImageUrl ?: imageUrl,
    fullUrl = largeImageUrl ?: imageUrl,
    placeholderKey = largeImageUrl ?: imageUrl,
    colorArgb = colorArgb,
    aspectRatio = aspectRatio ?: SQUARE_RATIO
)

private const val SQUARE_RATIO = 1f