package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_months
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_date
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_weekdays

/*
 * What lies over a wallpaper: enough to see whether the clock or an icon covers the face on the photo. It is drawn as
 * large as on the real screen and made smaller together with it. A screen reader hears the names of the screens, not
 * what is drawn on them.
 */

/** Of the width of an upright and of a wide screen. */
private const val PHONE_CLOCK_SHARE = 0.27f
private const val WIDE_CLOCK_SHARE = 0.11f
private const val CLOCK_TOP_SHARE = 0.1f

private const val HOURS_OF_HALF_DAY = 12

private val AppRows = listOf(
    listOf(AppIcons.Location, AppIcons.LightMode, AppIcons.Bookmark, AppIcons.Folder),
    listOf(AppIcons.AutoAwesome, AppIcons.Person, AppIcons.Download, AppIcons.Settings)
)
private val DockApps = listOf(AppIcons.Phone, AppIcons.Language, AppIcons.Camera, AppIcons.GridView)

@Composable
internal fun LockSketch(time: DeviceTime) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
    ) {
        val clockSize = maxWidth * if (maxWidth < maxHeight) PHONE_CLOCK_SHARE else WIDE_CLOCK_SHARE
        val clockFont = with(LocalDensity.current) { clockSize.toSp() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = maxHeight * CLOCK_TOP_SHARE),
            verticalArrangement = Arrangement.spacedBy(appPadding.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppIcon(icon = AppIcons.Lock, tint = appColor.basic.white, size = appSize.icon.medium)

            SketchText(
                text = time.toText(),
                style = appTypography.h1.semiBold.copy(fontSize = clockFont, lineHeight = clockFont).tabularNumbers()
            )

            SketchText(text = time.toDateText(), style = appTypography.h4.medium)
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = appPadding.large, vertical = appPadding.largeExtra),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(AppIcons.Flashlight, AppIcons.Camera).forEach { icon -> LockButton(icon) }
        }

        HomeIndicator(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun LockButton(icon: ImageVector) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appSize = AppTheme.size

    Box(
        modifier = Modifier
            .size(appSize.avatar.large)
            .background(color = appColor.basic.black.withAlpha(appAlpha.medium), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(icon = icon, tint = appColor.basic.white, size = appSize.icon.medium)
    }
}

@Composable
internal fun HomeSketch(time: DeviceTime) {
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
    ) {
        val isUpright = maxWidth < maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = appPadding.largeSpecial, vertical = appPadding.medium),
            verticalArrangement = Arrangement.spacedBy(appPadding.largeSpecial),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatusBar(time)

            if (isUpright) {
                SketchText(
                    modifier = Modifier.fillMaxWidth(),
                    text = time.toDateText(),
                    style = appTypography.h3.semiBold
                )

                SearchBar()
            }

            Spacer(modifier = Modifier.weight(1f))

            if (isUpright) {
                AppRows.forEach { apps ->
                    // The margins of the dock, so the apps stand over those in it.
                    AppRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = appPadding.mediumSpecial),
                        apps = apps
                    )
                }
            }

            Dock(isWide = !isUpright)
        }

        if (isUpright) HomeIndicator(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun StatusBar(time: DeviceTime) {
    val appBorderWidth = AppTheme.borderWidth
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = appPadding.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SketchText(text = time.toText(), style = appTypography.h6.semiBold.tabularNumbers())

        // The battery.
        Box(
            modifier = Modifier
                .size(width = appSize.icon.medium, height = appSize.icon.smallSpecial)
                .border(
                    width = appBorderWidth.small,
                    color = appColor.basic.white,
                    shape = RoundedCornerShape(appCorner.smallSpecial)
                )
                .padding(appBorderWidth.large)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(appSize.icon.smallSpecial)
                    .background(appColor.basic.white)
            )
        }
    }
}

@Composable
private fun SearchBar() {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(appSize.control.height)
            .background(color = appColor.basic.white.withAlpha(appAlpha.large), shape = CircleShape)
            .padding(horizontal = appPadding.medium),
        contentAlignment = Alignment.CenterStart
    ) {
        AppIcon(icon = AppIcons.Search, tint = appColor.basic.black, size = appSize.icon.mediumSpecial)
    }
}

/** A wide screen has no rows of apps over the dock, so there are more of them in it. */
@Composable
private fun Dock(isWide: Boolean) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    val place = Modifier
        .padding(bottom = appPadding.small)
        .clip(RoundedCornerShape(appCorner.panel))
        .background(appColor.basic.white.withAlpha(appAlpha.mediumSpecial))
        .padding(appPadding.mediumSpecial)

    if (isWide) {
        AppRow(
            modifier = place,
            apps = DockApps + AppRows.first(),
            arrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
        )
    } else {
        AppRow(modifier = place.fillMaxWidth(), apps = DockApps)
    }
}

@Composable
private fun AppRow(
    modifier: Modifier = Modifier,
    apps: List<ImageVector>,
    arrangement: Arrangement.Horizontal = Arrangement.SpaceBetween
) {
    Row(modifier = modifier, horizontalArrangement = arrangement) {
        apps.forEach { icon -> App(icon) }
    }
}

@Composable
private fun RowScope.App(icon: ImageVector) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appSize = AppTheme.size

    Box(
        modifier = Modifier
            .align(Alignment.CenterVertically)
            .size(appSize.avatar.large)
            .background(
                color = appColor.basic.white.withAlpha(appAlpha.largeExtra),
                shape = RoundedCornerShape(appCorner.medium)
            ),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(icon = icon, tint = appColor.basic.black, size = appSize.icon.medium)
    }
}

/** The line at the lower edge that takes the user home. */
@Composable
private fun HomeIndicator(modifier: Modifier = Modifier) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    Box(
        modifier = modifier
            .padding(bottom = appPadding.small)
            .size(width = appSize.avatar.profile, height = appSize.bottomSheet.drag.height)
            .background(color = appColor.basic.white, shape = CircleShape)
    )
}

/** White is read on any photo thanks to the shadow. */
@Composable
private fun SketchText(
    modifier: Modifier = Modifier,
    text: String,
    style: TextStyle
) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    val blur = with(LocalDensity.current) { appPadding.small.toPx() }

    Text(
        modifier = modifier,
        text = text,
        style = style.copy(shadow = Shadow(appColor.basic.black.withAlpha(appAlpha.medium), blurRadius = blur)),
        color = appColor.basic.white,
        maxLines = 1
    )
}

internal fun DeviceTime.toText(): String {
    val shownHour = if (is24Hour) hour else (hour + HOURS_OF_HALF_DAY - 1) % HOURS_OF_HALF_DAY + 1

    return "$shownHour:${minute.toString().padStart(2, '0')}"
}

@Composable
private fun DeviceTime.toDateText(): String {
    // The names may not be read yet on the first frame.
    val weekdayName = stringArrayResource(Res.array.wallpaper_weekdays).getOrElse(weekday) { String.Empty }
    val monthName = stringArrayResource(Res.array.photo_months).getOrElse(month - 1) { String.Empty }

    return stringResource(Res.string.wallpaper_date, weekdayName, day, monthName)
}