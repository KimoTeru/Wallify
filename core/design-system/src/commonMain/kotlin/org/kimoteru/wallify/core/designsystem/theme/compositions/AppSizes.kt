package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

data class AppSizes(
    val icon: IconSize = IconSize(),
    val bottomSheet: BottomSheetSizeSize = BottomSheetSizeSize(),
    val switch: SwitchSize = SwitchSize(),
    val slider: SliderSize = SliderSize(),
    val progressIndicator: ProgressIndicatorSize = ProgressIndicatorSize(),
    val divider: DividerSize = DividerSize(),
    val checkbox: CheckboxSize = CheckboxSize(),
    val pageIndicator: PageIndicatorSize = PageIndicatorSize(),
    val navigation: NavigationSize = NavigationSize(),
    val avatar: AvatarSize = AvatarSize(),
    val control: ControlSize = ControlSize(),
    val photoGrid: PhotoGridSize = PhotoGridSize(),
    val showcase: ShowcaseSize = ShowcaseSize(),
    val refreshIndicator: RefreshIndicatorSize = RefreshIndicatorSize(),
    val panel: PanelSize = PanelSize(),
    val chart: ChartSize = ChartSize(),
    val splash: SplashSize = SplashSize(),
    val window: WindowSizes = WindowSizes()
)

data class IconSize(
    val smallExtra: Dp = 8.dp,
    val smallSpecial: Dp = 12.dp,
    val small: Dp = 16.dp,
    val mediumSpecial: Dp = 22.dp,
    val medium: Dp = 24.dp,
    val largeSpecial: Dp = 32.dp,
    val large: Dp = 44.dp
)

data class BottomSheetSizeSize(
    val drag: DpSize = DpSize(36.dp, 4.dp)
)

data class SwitchSize(
    val trackWidth: Dp = 52.dp,
    val trackHeight: Dp = 32.dp,
    val thumbSize: Dp = 28.dp
)

data class SliderSize(
    val thumb: Dp = 28.dp,
    val track: Dp = 6.dp
)

data class ProgressIndicatorSize(
    val sizeMedium: Dp = 24.dp,
    val sizeLarge: Dp = 48.dp,
    val strokeWidthSmall: Dp = 2.dp,
    val strokeWidthLarge: Dp = 4.dp
)

data class DividerSize(
    val thickness: Dp = 1.dp,
    val dashLength: Dp = 6.dp,
    val gapLength: Dp = 4.dp
)

data class CheckboxSize(
    val size: Dp = 24.dp,
    val borderWidth: Dp = 2.dp,
    val innerPadding: Dp = borderWidth * 2
)

data class PageIndicatorSize(
    val defaultRadius: Dp = 6.dp,
    val selectedLength: Dp = defaultRadius * 2
)

/** The dock squeezed by the scroll is as low as a finger still hits. */
data class NavigationSize(
    val dockHeight: Dp = 64.dp,
    val dockItemWidth: Dp = 56.dp,
    val dockSqueezedHeight: Dp = 48.dp,
    val dockSqueezedItemWidth: Dp = 48.dp,
    val dockInset: Dp = 4.dp,
    val railWidth: Dp = 56.dp,
    val drawerWidth: Dp = 220.dp
)

/** [mark] is the letter of the app icon as large as Android draws it on its own splash, where the icon is 288 dp. */
data class SplashSize(
    val mark: DpSize = DpSize(140.dp, 94.dp)
)

data class AvatarSize(
    val small: Dp = 24.dp,
    val medium: Dp = 32.dp,
    val large: Dp = 56.dp,
    val profile: Dp = 96.dp
)

/**
 * [iconButton] is the smallest touch target Android asks for; a segmented control reaches it with [segmentHeight] and
 * its own frame. [actionButton] floats over a list, so it is larger than the buttons of a row.
 */
data class ControlSize(
    val height: Dp = 48.dp,
    val chipHeight: Dp = 32.dp,
    val segmentHeight: Dp = 40.dp,
    val optionHeight: Dp = 84.dp,
    val iconButton: Dp = 48.dp,
    val actionButton: Dp = 56.dp
)

/** A large window takes as many cards of [minCardWidth] as fit, but not fewer than [expandedColumns]. */
data class PhotoGridSize(
    val compactColumns: Int = 2,
    val mediumColumns: Int = 3,
    val expandedColumns: Int = 4,
    val minCardWidth: Dp = 190.dp,
    val listColumns: Int = 1,
    val listWideColumns: Int = 2,
    val spacing: Dp = 3.dp
)

/**
 * The photo of the day takes [heroShare] of the window height, from [heroMinHeight] to [heroMaxHeight]. The width of a
 * tile is the smallest one: the tiles of a row share the whole width.
 */
data class ShowcaseSize(
    val heroShare: Float = 0.52f,
    val heroMinHeight: Dp = 280.dp,
    val heroMaxHeight: Dp = 560.dp,
    val topic: DpSize = DpSize(112.dp, 132.dp),
    val topicMediumColumns: Int = 2,
    val topicExpandedColumns: Int = 3,
    val color: DpSize = DpSize(48.dp, 48.dp),
    val collection: DpSize = DpSize(160.dp, 144.dp)
)

/** A pull of [threshold], counted after damping, asks for a refresh. */
data class RefreshIndicatorSize(
    val size: Dp = 36.dp,
    val area: Dp = 64.dp,
    val threshold: Dp = 80.dp
)

/**
 * [dialogMaxWidth] and [sheetMaxWidth] are the limits of Material 3: a wider window gets a centered dialog or sheet of
 * that width instead of one stretched over the whole window.
 */
data class PanelSize(
    val inspectorWidth: Dp = 320.dp,
    val detailsWidth: Dp = 420.dp,
    val dialogWidth: Dp = 480.dp,
    val dialogMaxWidth: Dp = 560.dp,
    val sheetMaxWidth: Dp = 640.dp,
    val sheetDismissDrag: Dp = 96.dp,
    val contentMaxWidth: Dp = 640.dp
)

/**
 * [compactWidth], [mediumWidth] and [expandedWidth] are safely inside the breakpoints of their `WindowType`. A forced
 * layout needs room for the rail: below [mediumMinWidth] or [expandedMinWidth] the content of the screens is squeezed
 * into a few characters per line. [systemButtonsWidth] includes the gap after the buttons on macOS,
 * [titleButtonWidth] is for each button the app draws itself elsewhere.
 */
data class WindowSizes(
    val compactWidth: Dp = 400.dp,
    val mediumWidth: Dp = 720.dp,
    val expandedWidth: Dp = 1100.dp,
    val minWidth: Dp = 360.dp,
    val mediumMinWidth: Dp = 600.dp,
    val expandedMinWidth: Dp = 840.dp,
    val minHeight: Dp = 560.dp,
    val titleBarHeight: Dp = 32.dp,
    val titleButtonWidth: Dp = 46.dp,
    val systemButtonsWidth: Dp = 84.dp,
    val resizeEdge: Dp = 6.dp,
    val resizeCorner: Dp = 14.dp
)

/** A zero value of `BarChart` is a stub of [barChartMinBarHeight], so every day of the row stays visible. */
data class ChartSize(
    val sparklineHeight: Dp = 56.dp,
    val shareBarHeight: Dp = 6.dp,
    val barChartHeight: Dp = 96.dp,
    val barChartGap: Dp = 2.dp,
    val barChartMinBarHeight: Dp = 2.dp
)

val LocalSizes = staticCompositionLocalOf { AppSizes() }