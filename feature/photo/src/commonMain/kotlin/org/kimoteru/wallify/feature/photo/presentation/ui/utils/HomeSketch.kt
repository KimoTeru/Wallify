package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.platform.time.DeviceTime

/** The rows of apps that stand over the dock of an upright screen. */
private val AppRows = listOf(
    listOf(AppIcons.Location, AppIcons.LightMode, AppIcons.Bookmark, AppIcons.Folder),
    listOf(AppIcons.AutoAwesome, AppIcons.Person, AppIcons.Download, AppIcons.Settings)
)

/** The apps of the dock. */
private val DockApps = listOf(AppIcons.Phone, AppIcons.Language, AppIcons.Camera, AppIcons.GridView)

/** What lies over a wallpaper on the desktop: the status bar, the apps and the dock. */
@Composable
internal fun HomeSketch(time: DeviceTime) {
    val appPadding = AppTheme.padding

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

            if (isUpright) UprightHeader(time)

            Spacer(modifier = Modifier.weight(1f))

            if (isUpright) UprightApps()

            Dock(isWide = !isUpright)
        }

        if (isUpright) HomeIndicator(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** The date and the search of an upright screen. */
@Composable
private fun ColumnScope.UprightHeader(time: DeviceTime) {
    val appTypography = AppTheme.typography

    SketchText(
        modifier = Modifier.fillMaxWidth(),
        text = time.toDateText(),
        style = appTypography.h3.semiBold
    )

    SearchBar()
}

/** The apps of an upright screen over its dock. */
@Composable
private fun UprightApps() {
    val appPadding = AppTheme.padding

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

/** The time and the battery at the top of the screen. */
@Composable
private fun StatusBar(time: DeviceTime) {
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = appPadding.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SketchText(text = time.toText(), style = appTypography.h6.semiBold.tabularNumbers())

        Battery()
    }
}

/** The sign of the battery. */
@Composable
private fun Battery() {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appBorderWidth = AppTheme.borderWidth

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

/** The search field of the desktop. */
@Composable
private fun SearchBar() {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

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

/** Apps in a line. */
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

/** One app: its icon on a light tile. */
@Composable
private fun RowScope.App(icon: ImageVector) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner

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