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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.icon.IconAutoAwesome
import org.kimoteru.wallify.core.designsystem.theme.icon.IconBookmark
import org.kimoteru.wallify.core.designsystem.theme.icon.IconCamera
import org.kimoteru.wallify.core.designsystem.theme.icon.IconDownload
import org.kimoteru.wallify.core.designsystem.theme.icon.IconFolder
import org.kimoteru.wallify.core.designsystem.theme.icon.IconGridView
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLanguage
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLightMode
import org.kimoteru.wallify.core.designsystem.theme.icon.IconLocation
import org.kimoteru.wallify.core.designsystem.theme.icon.IconPerson
import org.kimoteru.wallify.core.designsystem.theme.icon.IconPhone
import org.kimoteru.wallify.core.designsystem.theme.icon.IconSearch
import org.kimoteru.wallify.core.designsystem.theme.icon.IconSettings
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.platform.time.DeviceTime

@Composable
internal fun HomeSketch(time: DeviceTime) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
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

            if (isUpright) UprightHeader(time)

            Spacer(modifier = Modifier.weight(1f))

            if (isUpright) {
                // The margins of the dock, so the apps stand over those in it.
                val rowPlace = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = appPadding.mediumSpecial)

                Row(modifier = rowPlace, horizontalArrangement = Arrangement.SpaceBetween) { UpperApps() }

                Row(modifier = rowPlace, horizontalArrangement = Arrangement.SpaceBetween) { LowerApps() }
            }

            val dockPlace = Modifier
                .padding(bottom = appPadding.small)
                .clip(RoundedCornerShape(appCorner.panel))
                .background(appColor.basic.white.withAlpha(appAlpha.mediumSpecial))
                .padding(appPadding.mediumSpecial)

            // A wide screen has no rows of apps over the dock, so there are more of them in it.
            if (isUpright) {
                Row(modifier = dockPlace.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DockApps()
                }
            } else {
                Row(modifier = dockPlace, horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)) {
                    DockApps()
                    UpperApps()
                }
            }
        }

        if (isUpright) HomeIndicator(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun UprightHeader(time: DeviceTime) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(appPadding.largeSpecial)) {
        SketchText(
            modifier = Modifier.fillMaxWidth(),
            text = time.toDateText(),
            style = appTypography.h3.semiBold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(appSize.control.height)
                .background(color = appColor.basic.white.withAlpha(appAlpha.large), shape = CircleShape)
                .padding(horizontal = appPadding.medium),
            contentAlignment = Alignment.CenterStart
        ) {
            IconSearch(tint = appColor.basic.black)
        }
    }
}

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

@Composable
private fun RowScope.UpperApps() {
    val appColor = AppTheme.color

    App(icon = { IconLocation(tint = appColor.basic.black) })
    App(icon = { IconLightMode(tint = appColor.basic.black) })
    App(icon = { IconBookmark(tint = appColor.basic.black) })
    App(icon = { IconFolder(tint = appColor.basic.black) })
}

@Composable
private fun RowScope.LowerApps() {
    val appColor = AppTheme.color

    App(icon = { IconAutoAwesome(tint = appColor.basic.black) })
    App(icon = { IconPerson(tint = appColor.basic.black) })
    App(icon = { IconDownload(tint = appColor.basic.black) })
    App(icon = { IconSettings(tint = appColor.basic.black) })
}

@Composable
private fun RowScope.DockApps() {
    val appColor = AppTheme.color

    App(icon = { IconPhone(tint = appColor.basic.black) })
    App(icon = { IconLanguage(tint = appColor.basic.black) })
    App(icon = { IconCamera(tint = appColor.basic.black) })
    App(icon = { IconGridView(tint = appColor.basic.black) })
}

@Composable
private fun RowScope.App(icon: @Composable () -> Unit) {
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
        icon()
    }
}