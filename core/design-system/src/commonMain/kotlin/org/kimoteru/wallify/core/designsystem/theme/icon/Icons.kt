package org.kimoteru.wallify.core.designsystem.theme.icon

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.IconSize
import org.kimoteru.wallify.core.designsystem.ui.icon.ICON_VIEWPORT
import org.kimoteru.wallify.core.designsystem.ui.icon.IconMotion
import org.kimoteru.wallify.core.designsystem.ui.icon.MovingIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.PlainMotion
import org.kimoteru.wallify.core.designsystem.ui.icon.animatedIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.doubleBounce
import org.kimoteru.wallify.core.designsystem.ui.icon.eased
import org.kimoteru.wallify.core.designsystem.ui.icon.narrow
import org.kimoteru.wallify.core.designsystem.ui.icon.passThrough
import org.kimoteru.wallify.core.designsystem.ui.icon.shrink
import org.kimoteru.wallify.core.designsystem.ui.icon.squash
import org.kimoteru.wallify.core.designsystem.ui.icon.swing
import org.kimoteru.wallify.core.designsystem.ui.icon.thereAndBack
import org.kimoteru.wallify.core.designsystem.ui.icon.turn
import org.kimoteru.wallify.core.designsystem.ui.icon.within
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull

// A table: the file is past the limit of lines on purpose (code/quality.md § Size and complexity).

@Composable
fun IconBack(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Back,
        contentDescription = contentDescription,
        tint = tint
    )
}

@Composable
fun IconClose(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Close,
        contentDescription = contentDescription,
        tint = tint
    )
}

@Composable
fun IconSearch(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Search,
        tint = tint
    )
}

@Composable
fun IconTune(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Tune,
        tint = tint
    )
}

@Composable
fun IconGridView(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.GridView,
        tint = tint
    )
}

@Composable
fun IconAutoAwesome(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.AutoAwesome,
        tint = tint
    )
}

@Composable
fun IconShuffle(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Shuffle,
        tint = tint
    )
}

@Composable
fun IconCamera(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Camera,
        tint = tint
    )
}

@Composable
fun IconFlashlight(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Flashlight,
        tint = tint
    )
}

@Composable
fun IconLock(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Lock,
        tint = tint
    )
}

@Composable
fun IconPhone(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Phone,
        tint = tint
    )
}

@Composable
fun IconSettings(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Settings,
        tint = tint
    )
}

@Composable
fun IconDownload(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title,
    isDone: Boolean = false
) {
    AppIcon(
        modifier = modifier,
        icon = if (isDone) AppIcons.Check else AppIcons.Download,
        tint = tint
    )
}

@Composable
fun IconInfo(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title,
    isShown: Boolean = false
) {
    AppIcon(
        modifier = modifier,
        icon = if (isShown) AppIcons.Info else AppIcons.InfoBorder,
        tint = tint
    )
}

@Composable
fun IconCheck(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Check,
        tint = tint
    )
}

@Composable
fun IconAdd(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title,
    isAdded: Boolean = false
) {
    AppIcon(
        modifier = modifier,
        icon = if (isAdded) AppIcons.Check else AppIcons.Add,
        tint = tint
    )
}

@Composable
fun IconDelete(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Delete,
        tint = tint
    )
}

@Composable
fun IconLocation(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Location,
        tint = tint
    )
}

@Composable
fun IconPerson(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Person,
        tint = tint
    )
}

@Composable
fun IconLightMode(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.LightMode,
        tint = tint
    )
}

@Composable
fun IconBookmark(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Bookmark,
        tint = tint
    )
}

@Composable
fun IconBookmarkBorder(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.BookmarkBorder,
        tint = tint
    )
}

@Composable
fun IconFolder(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Folder,
        tint = tint
    )
}

@Composable
fun IconMenu(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Menu,
        tint = tint
    )
}

@Composable
fun IconWallpaper(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title,
    isDone: Boolean = false
) {
    AppIcon(
        modifier = modifier,
        icon = if (isDone) AppIcons.Check else AppIcons.Wallpaper,
        tint = tint
    )
}

@Composable
fun IconOpenInNew(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.OpenInNew,
        tint = tint
    )
}

@Composable
fun IconShare(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Share,
        tint = tint
    )
}

@Composable
fun IconLogout(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Logout,
        tint = tint
    )
}

@Composable
fun IconRefresh(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Refresh,
        tint = tint
    )
}

@Composable
fun IconChevronRight(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.ChevronRight,
        tint = tint
    )
}

@Composable
fun IconEdit(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Edit,
        tint = tint
    )
}

@Composable
fun IconUpload(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Upload,
        tint = tint
    )
}

@Composable
fun IconLanguage(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Language,
        tint = tint
    )
}

@Composable
fun IconMinimize(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.Minimize,
        tint = tint
    )
}

@Composable
fun IconMaximize(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title,
    isMaximized: Boolean = false
) {
    AppIcon(
        modifier = modifier,
        icon = if (isMaximized) AppIcons.Restore else AppIcons.CropSquare,
        tint = tint
    )
}

@Composable
fun IconCropLandscape(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.CropLandscape,
        tint = tint
    )
}

@Composable
fun IconCropPortrait(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.CropPortrait,
        tint = tint
    )
}

@Composable
fun IconCropSquare(
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.color.text.title
) {
    AppIcon(
        modifier = modifier,
        icon = AppIcons.CropSquare,
        tint = tint
    )
}

/**
 * The size comes from the icon itself, a size in the [modifier] takes its place.
 *
 * [contentDescription] is for an icon that is a button itself; an icon inside a button or next to a text keeps `null`.
 */
@Composable
private fun AppIcon(
    modifier: Modifier = Modifier,
    icon: MovingIcon,
    contentDescription: String? = null,
    tint: Color
) {
    Spacer(
        modifier = modifier
            .applyIfNotNull {
                contentDescription?.let { description ->
                    semantics {
                        this.contentDescription = description
                        role = Role.Image
                    }
                }
            }
            .animatedIcon(icon = icon, tint = tint)
    )
}

/**
 * Icons drawn in code as [ImageVector], so they need no resource files and work on every target.
 * Paths use a 24x24 viewport, the fill color is replaced by the tint. Everyone else draws them by the functions above.
 *
 * The motion of an icon is written in the icon itself; without one it gives way like a button ([PlainMotion]).
 */
internal object AppIcons {

    val Back: MovingIcon by lazy {
        icon(
            "Back",
            "M15.41 7.41L14 6L8 12L14 18L15.41 16.59L10.83 12z",
            motion = IconMotion { _, moment -> translate(left = -3f * thereAndBack(moment)) }
        )
    }

    val Close: MovingIcon by lazy {
        icon(
            "Close",
            "M19 6.41L17.59 5L12 10.59L6.41 5L5 6.41L10.59 12L5 17.59L6.41 19L12 13.41L17.59 19L19 17.59L13.41 12z",
            motion = turn()
        )
    }

    val Search: MovingIcon by lazy {
        icon(
            "Search",
            "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16" +
                "c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 " +
                "9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
            motion = IconMotion { _, moment ->
                val angle = 2f * PI.toFloat() * eased(moment)
                translate(left = 2f * sin(angle), top = 2f * (cos(angle) - 1f))
            }
        )
    }

    val Tune: MovingIcon by lazy {
        icon(
            "Tune",
            "M3 5v2h10V5H3zM15 9h2V7h4V5h-4V3h-2v6z",
            "M7 9v2H3v2h4v2h2V9H7zM21 13v-2H11v2h10z",
            "M3 17v2h6v-2H3zM13 21v-2h8v-2h-8v-2h-2v6h2z",
            motion = IconMotion { part, moment ->
                val side = if (part == 1) 1f else -1f
                translate(left = side * 2.5f * sin(2f * PI.toFloat() * eased(moment)))
            }
        )
    }

    val GridView: MovingIcon by lazy {
        icon(
            "GridView",
            "M3 3v8h8V3H3zm6 6H5V5h4v4z",
            "M13 3v8h8V3h-8zm6 6h-4V5h4v4z",
            "M13 13v8h8v-8h-8zm6 6h-4v-4h4v4z",
            "M3 13v8h8v-8H3zm6 6H5v-4h4v4z",
            motion = IconMotion { part, moment ->
                val step = 10f * eased(moment)
                when (part) {
                    0 -> translate(left = step)
                    1 -> translate(top = step)
                    2 -> translate(left = -step)
                    else -> translate(top = -step)
                }
                // On the way the tiles pass each other's corners: smaller, they do not touch.
                shrink(
                    by = 0.4f * thereAndBack(moment),
                    pivot = Offset(x = if (part == 0 || part == 3) 7f else 17f, y = if (part < 2) 7f else 17f)
                )
            }
        )
    }

    val AutoAwesome: MovingIcon by lazy {
        icon(
            "AutoAwesome",
            "M11.5 9.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5z",
            "M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9z",
            "M19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z",
            motion = IconMotion { part, moment ->
                when (part) {
                    0 -> shrink(by = 0.25f * thereAndBack(moment), pivot = Offset(9f, 12f))
                    1 -> shrink(by = thereAndBack(moment.within(start = 0f, end = 0.7f)), pivot = Offset(19f, 5f))
                    else -> shrink(by = thereAndBack(moment.within(start = 0.3f, end = 1f)), pivot = Offset(19f, 19f))
                }
            }
        )
    }

    val Shuffle: MovingIcon by lazy {
        icon(
            "Shuffle",
            "M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41z",
            "M14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5z",
            "M14.83 13.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z",
            motion = IconMotion { part, moment ->
                val step = 2.5f * thereAndBack(moment)
                translate(left = step, top = if (part == 1) -step else step)
            }
        )
    }

    val Camera: MovingIcon by lazy {
        icon(
            "Camera",
            "M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15" +
                "c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z",
            "M12 8.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4z",
            motion = IconMotion { part, moment -> if (part == 1) shrink(by = 0.6f * thereAndBack(moment)) }
        )
    }

    val Flashlight: MovingIcon by lazy {
        icon(
            "Flashlight",
            "M6 2h12v3H6z",
            "M6 7v1l2 3v11h8V11l2-3V7H6zm6 8.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z"
        )
    }

    val Lock: MovingIcon by lazy {
        icon(
            "Lock",
            "M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10" +
                "c0-1.1-.9-2-2-2zM8.9 8V6c0-1.71 1.39-3.1 3.1-3.1s3.1 1.39 3.1 3.1v2H8.9z"
        )
    }

    val Phone: MovingIcon by lazy {
        icon(
            "Phone",
            "M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57" +
                ".55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2" +
                " 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"
        )
    }

    val Settings: MovingIcon by lazy {
        icon(
            "Settings",
            "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32c-.12-" +
                ".22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54c-.04-.24-.24-.41-.48-.41h-3.84" +
                "c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87" +
                "c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61" +
                "l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84" +
                "c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32" +
                "c.12-.22.07-.47-.12-.61l-2.01-1.58z" +
                "M12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z",
            motion = turn(degrees = 180f)
        )
    }

    val Download: MovingIcon by lazy {
        icon(
            "Download",
            "M19 9h-4V3H9v6H5l7 7 7-7z",
            "M5 18v2h14v-2H5z",
            motion = IconMotion { part, moment -> if (part == 0) passThrough(distance = 16f, moment = moment) }
        )
    }

    val Info: MovingIcon by lazy {
        icon(
            "Info",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"
        )
    }

    val InfoBorder: MovingIcon by lazy {
        icon(
            "InfoBorder",
            "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z" +
                "m0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z"
        )
    }

    val Check: MovingIcon by lazy {
        icon(
            "Check",
            "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z",
            motion = IconMotion(isDrawnIn = true) { _, moment ->
                clipRect(left = 0f, top = 0f, right = ICON_VIEWPORT * eased(moment), bottom = ICON_VIEWPORT)
            }
        )
    }

    val Add: MovingIcon by lazy {
        icon("Add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z", motion = turn())
    }

    val Delete: MovingIcon by lazy {
        icon(
            "Delete",
            "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12z",
            "M19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
            motion = IconMotion { part, moment ->
                if (part == 1) rotate(degrees = 22f * thereAndBack(moment), pivot = Offset(19f, 6f))
            }
        )
    }

    val Location: MovingIcon by lazy {
        icon(
            "Location",
            "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5" +
                "s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z",
            motion = IconMotion { _, moment -> translate(top = -4f * doubleBounce(moment)) }
        )
    }

    val Person: MovingIcon by lazy {
        icon(
            "Person",
            "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4z",
            "M12 14c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
            motion = IconMotion { part, moment -> if (part == 0) translate(top = -2f * doubleBounce(moment)) }
        )
    }

    val DarkMode: MovingIcon by lazy {
        icon(
            "DarkMode",
            "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9 9-4.03 9-9c0-.46-.04-.92-.1-1.36-.98 1.37-2.58 2.26-4.4 2.26-2.98 0" +
                "-5.4-2.42-5.4-5.4 0-1.81.89-3.42 2.26-4.4-.44-.06-.9-.1-1.36-.1z",
            motion = swing(degrees = 25f)
        )
    }

    val LightMode: MovingIcon by lazy {
        icon(
            "LightMode",
            "M6.76 4.84l-1.8-1.79-1.41 1.41 1.79 1.79 1.42-1.41zM4 10.5H1v2h3v-2zm9-9.95h-2V3.5h2V.55zm7.45 3.91l-" +
                "1.41-1.41-1.79 1.79 1.41 1.41 1.79-1.79zm-3.21 13.7l1.79 1.8 1.41-1.41-1.8-1.79-1.4 1.4zM20 10.5v2h3" +
                "v-2h-3zm-8-5c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6-2.69-6-6-6zm-1 16.95h2V19.5h-2v2.95zm-7.45-3." +
                "91l1.41 1.41 1.79-1.8-1.41-1.41-1.79 1.8z",
            motion = turn(pivot = Offset(12f, 11.5f))
        )
    }

    val Visibility: MovingIcon by lazy {
        icon(
            "Visibility",
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-" +
                "2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1." +
                "34-3-3-3z",
            motion = squash(by = 0.9f)
        )
    }

    val Bookmark: MovingIcon by lazy {
        icon(
            "Bookmark",
            "M17 3H7c-1.1 0-1.99.9-1.99 2L5 21l7-3 7 3V5c0-1.1-.9-2-2-2z",
            motion = squash(by = 0.25f, pivot = Offset(12f, 3f))
        )
    }

    val BookmarkBorder: MovingIcon by lazy {
        icon(
            "BookmarkBorder",
            "M17 3H7c-1.1 0-1.99.9-1.99 2L5 21l7-3 7 3V5c0-1.1-.9-2-2-2zm0 15l-5-2.18L7 18V5h10v13z",
            motion = squash(by = 0.25f, pivot = Offset(12f, 3f))
        )
    }

    val Folder: MovingIcon by lazy {
        icon(
            "Folder",
            "M9.17 6l2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8" +
                "c0-1.1-.9-2-2-2h-8l-2-2z",
            motion = squash(by = 0.25f, pivot = Offset(12f, 20f))
        )
    }

    val Menu: MovingIcon by lazy {
        icon(
            "Menu",
            "M3 6v2h18V6H3z",
            "M3 13h18v-2H3v2z",
            "M3 18h18v-2H3v2z",
            motion = IconMotion { part, moment ->
                val start = 0.2f * part
                translate(left = 3f * thereAndBack(moment.within(start = start, end = start + 0.6f)))
            }
        )
    }

    val Wallpaper: MovingIcon by lazy {
        icon(
            "Wallpaper",
            "M21 2H3c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h7v2H8v2h8v-2h-2v-2h7c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z" +
                "m0 14H3V4h18v12z",
            "M14.5 7l-3.5 4.5L8.5 8.5 5 14h14l-4.5-7z",
            motion = IconMotion { part, moment ->
                if (part == 1) {
                    clipRect(left = 3f, top = 4f, right = 21f, bottom = 16f)
                    translate(top = 10f * thereAndBack(moment))
                }
            }
        )
    }

    val OpenInNew: MovingIcon by lazy {
        icon(
            "OpenInNew",
            "M19 19H5V5h7V3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2v-7h-2v7z",
            "M14 3v2h3.59l-9.83 9.83 1.41 1.41L19 6.41V10h2V3h-7z",
            motion = IconMotion { part, moment ->
                val step = 2.5f * thereAndBack(moment)
                if (part == 1) translate(left = step, top = -step)
            }
        )
    }

    val Share: MovingIcon by lazy {
        icon(
            "Share",
            "M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 " +
                "2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9" +
                "c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 " +
                "2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92z",
            motion = swing(degrees = 14f, pivot = Offset(6f, 12f))
        )
    }

    val Logout: MovingIcon by lazy {
        icon(
            "Logout",
            "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5z",
            "M4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z",
            motion = IconMotion { part, moment -> if (part == 0) translate(left = 2f * thereAndBack(moment)) }
        )
    }

    val Refresh: MovingIcon by lazy {
        icon(
            "Refresh",
            "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08" +
                "c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z",
            motion = turn(degrees = 360f)
        )
    }

    val ChevronRight: MovingIcon by lazy {
        icon(
            "ChevronRight",
            "M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z",
            motion = IconMotion { _, moment -> translate(left = 3f * thereAndBack(moment)) }
        )
    }

    val Edit: MovingIcon by lazy {
        icon(
            "Edit",
            "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-" +
                "1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z",
            motion = swing(degrees = 12f, pivot = Offset(3f, 21f))
        )
    }

    val Upload: MovingIcon by lazy {
        icon(
            "Upload",
            "M9 16h6v-6h4l-7-7-7 7h4v6z",
            "M5 18h14v2H5v-2z",
            motion = IconMotion { part, moment -> if (part == 0) passThrough(distance = -16f, moment = moment) }
        )
    }

    val Language: MovingIcon by lazy {
        icon(
            "Language",
            "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zm6.93 6h-2.95c-." +
                "32-1.25-.78-2.45-1.38-3.56 1.84.63 3.37 1.91 4.33 3.56zM12 4.04c.83 1.2 1.48 2.53 1.91 3.96h-3.82c." +
                "43-1.43 1.08-2.76 1.91-3.96zM4.26 14C4.1 13.36 4 12.69 4 12s.1-1.36.26-2h3.38c-.08.66-.14 1.32-.14 " +
                "2 0 .68.06 1.34.14 2H4.26zm.82 2h2.95c.32 1.25.78 2.45 1.38 3.56-1.84-.63-3.37-1.9-4.33-3.56zm2.95-" +
                "8H5.08c.96-1.66 2.49-2.93 4.33-3.56C8.81 5.55 8.35 6.75 8.03 8zM12 19.96c-.83-1.2-1.48-2.53-1.91-3." +
                "96h3.82c-.43 1.43-1.08 2.76-1.91 3.96zM14.34 14H9.66c-.09-.66-.16-1.32-.16-2 0-.68.07-1.35.16-2h4.6" +
                "8c.09.65.16 1.32.16 2 0 .68-.07 1.34-.16 2zm.25 5.56c.6-1.11 1.06-2.31 1.38-3.56h2.95c-.96 1.65-2.4" +
                "9 2.93-4.33 3.56zM16.36 14c.08-.66.14-1.32.14-2 0-.68-.06-1.34-.14-2h3.38c.16.64.26 1.31.26 2s-.1 1" +
                ".36-.26 2h-3.38z",
            motion = narrow(by = 0.9f)
        )
    }

    val Minimize: MovingIcon by lazy {
        icon("Minimize", "M19 13H5v-2h14v2z", motion = narrow(by = 0.5f))
    }

    val Restore: MovingIcon by lazy {
        icon(
            "Restore",
            "M3 5H1v16c0 1.1.9 2 2 2h16v-2H3V5zm18-4H7c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V3c0-1.1-." +
                "9-2-2-2zm0 16H7V3h14v14z"
        )
    }

    val CropLandscape: MovingIcon by lazy {
        icon(
            "CropLandscape",
            "M19 5H5c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 12H5V7h14v10z"
        )
    }

    val CropPortrait: MovingIcon by lazy {
        icon(
            "CropPortrait",
            "M17 3H7c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H7V5h10v14z"
        )
    }

    val CropSquare: MovingIcon by lazy {
        icon(
            "CropSquare",
            "M18 4H6c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 14H6V6h12v12z"
        )
    }

    /** The parts that the [motion] moves apart from each other are separate paths. */
    private fun icon(
        name: String,
        vararg parts: String,
        motion: IconMotion = PlainMotion
    ): MovingIcon {
        // The tokens of the theme: `AppTheme.size` is read only in a composable.
        val iconSize = IconSize()

        val image = ImageVector.Builder(
            name = name,
            defaultWidth = iconSize.medium,
            defaultHeight = iconSize.medium,
            viewportWidth = ICON_VIEWPORT,
            viewportHeight = ICON_VIEWPORT
        ).apply {
            parts.forEach { part ->
                addPath(pathData = PathParser().parsePathString(part).toNodes(), fill = SolidColor(Color.Black))
            }
        }.build()

        return MovingIcon(image = image, motion = motion)
    }
}