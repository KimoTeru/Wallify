package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCamera
import org.kimoteru.wallify.core.designsystem.theme.icon.IconFlashlight
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLock
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_months
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_date
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_weekdays

/*
 * Drawn only to see whether the clock or an icon covers the face on the photo, as large as on the real screen and made
 * smaller together with it. A screen reader hears the names of the screens, not what is drawn on them.
 */

/** Height of the clock as a share of the width of an upright screen. */
private const val PHONE_CLOCK_SHARE = 0.27f

/** Height of the clock as a share of the width of a wide screen. */
private const val WIDE_CLOCK_SHARE = 0.11f

/** Where the clock starts, as a share of the height of the screen. */
private const val CLOCK_TOP_SHARE = 0.1f

private const val HOURS_OF_HALF_DAY = 12

@Composable
internal fun LockSketch(time: DeviceTime) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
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
            IconLock(modifier = Modifier.size(appSize.icon.medium), tint = appColor.basic.white)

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
            LockButton(icon = { IconFlashlight(tint = appColor.basic.white) })

            LockButton(icon = { IconCamera(tint = appColor.basic.white) })
        }

        HomeIndicator(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun LockButton(icon: @Composable () -> Unit) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    Box(
        modifier = Modifier
            .size(appSize.avatar.large)
            .background(color = appColor.basic.black.withAlpha(appAlpha.medium), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

@Composable
internal fun HomeIndicator(modifier: Modifier = Modifier) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    Box(
        modifier = modifier
            .padding(bottom = appPadding.small)
            .size(width = appSize.avatar.profile, height = appSize.bottomSheet.drag.height)
            .background(color = appColor.basic.white, shape = CircleShape)
    )
}

/** White is read on any photo thanks to the shadow. */
@Composable
internal fun SketchText(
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
internal fun DeviceTime.toDateText(): String {
    // The names may not be read yet on the first frame.
    val weekdayName = stringArrayResource(Res.array.wallpaper_weekdays).getOrElse(weekday) { String.Empty }
    val monthName = stringArrayResource(Res.array.photo_months).getOrElse(month - 1) { String.Empty }

    return stringResource(Res.string.wallpaper_date, weekdayName, day, monthName)
}