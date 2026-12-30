package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_apply
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_hint
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock_in_settings
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock_same
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_open_settings
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_same_frame
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent as SetupEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

/** The largest share of the window the panel takes: the rest stays to the photo. */
private const val PANEL_MAX_SHARE = 0.5f

/** The larger part of the window stays to the photo: with a large font the notes are scrolled, the button is not. */
@Composable
internal fun SetupPanel(
    modifier: Modifier = Modifier,
    wallpaper: WallpaperUi,
    onSet: () -> Unit,
    onSameFrameChange: (Boolean) -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(appPadding.small)
            .widthIn(max = appSize.panel.sheetMaxWidth)
            .heightIn(max = windowHeight * PANEL_MAX_SHARE)
            .fillMaxWidth()
            .glassSurface(level = GlassLevel.Panel, shape = RoundedCornerShape(appCorner.panel))
            .padding(appPadding.mediumSpecial),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
        ) {
            SetupNote(stringResource(Res.string.wallpaper_hint))

            LockScreenChoice(wallpaper = wallpaper, onSameFrameChange = onSameFrameChange, obtainEvent = obtainEvent)
        }

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.wallpaper_apply),
            style = GlassButtonStyle.Solid,
            icon = AppIcons.Wallpaper,
            onClick = onSet
        )
    }
}

/** What can be done about the lock screen on this system: choose it, know it follows, or go to the settings. */
@Composable
private fun LockScreenChoice(
    wallpaper: WallpaperUi,
    onSameFrameChange: (Boolean) -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    when (wallpaper.lockScreen) {
        LockScreenWallpaper.Own -> Column {
            GlassSegmentedControl(
                modifier = Modifier.fillMaxWidth(),
                options = WallpaperTargetUi.entries.map { target -> stringResource(target.label) },
                selectedIndex = wallpaper.target.ordinal,
                onSelect = { index ->
                    val target = WallpaperTargetUi.entries[index]
                    obtainEvent(UiEvent.Wallpaper(SetupEvent.UpdateTarget(target)))
                }
            )

            SameFrameRow(
                isShown = wallpaper.target == WallpaperTargetUi.Both,
                isSame = wallpaper.hasSameFrame,
                onChange = onSameFrameChange
            )
        }

        LockScreenWallpaper.SameAsHome -> SetupNote(stringResource(Res.string.wallpaper_lock_same))

        LockScreenWallpaper.InSettings -> {
            SetupNote(stringResource(Res.string.wallpaper_lock_in_settings))

            GlassButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.wallpaper_open_settings),
                onClick = { obtainEvent(UiEvent.OpenLockScreenSettings) }
            )
        }

        LockScreenWallpaper.Unknown -> Unit
    }
}

/** The panel makes room for the row and takes it back in step with the screens. */
@Composable
private fun ColumnScope.SameFrameRow(
    isShown: Boolean,
    isSame: Boolean,
    onChange: (Boolean) -> Unit
) {
    val appMotion = AppTheme.motion
    val appPadding = AppTheme.padding
    val appDurationAnim = AppTheme.durationAnim

    val durationMillis = if (appMotion.isEnabledTransitions) appDurationAnim.medium else 0
    val sizeSpec = tween<IntSize>(durationMillis, easing = SetupEasing)
    val alphaSpec = tween<Float>(durationMillis, easing = SetupEasing)

    AnimatedVisibility(
        visible = isShown,
        enter = expandVertically(sizeSpec, expandFrom = Alignment.Top) + fadeIn(alphaSpec),
        exit = shrinkVertically(sizeSpec, shrinkTowards = Alignment.Top) + fadeOut(alphaSpec)
    ) {
        GlassSwitchRow(
            modifier = Modifier.padding(top = appPadding.mediumSpecial),
            text = stringResource(Res.string.wallpaper_same_frame),
            checked = isSame,
            onChange = onChange
        )
    }
}

/** A line of explanation in the panel. */
@Composable
private fun SetupNote(text: String) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = Modifier.fillMaxWidth(),
        text = text,
        style = appTypography.h6.regular,
        color = appColor.text.common,
        textAlign = TextAlign.Center
    )
}