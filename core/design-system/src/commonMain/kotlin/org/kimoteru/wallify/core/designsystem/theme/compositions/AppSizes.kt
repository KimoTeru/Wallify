package org.kimoteru.wallify.core.designsystem.theme.compositions

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** The sizes of icons and of particular components, a group per component. */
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

/** The scale of icon sizes. */
data class IconSize(
    val smallExtra: Dp = 8.dp,
    val smallSpecial: Dp = 12.dp,
    val small: Dp = 16.dp,
    val mediumSpecial: Dp = 22.dp,
    val medium: Dp = 24.dp,
    val largeSpecial: Dp = 32.dp,
    val large: Dp = 44.dp
)

/** The handle a bottom sheet is dragged by. */
data class BottomSheetSizeSize(
    val drag: DpSize = DpSize(36.dp, 4.dp)
)

/** The track and the thumb of a switch. */
data class SwitchSize(
    val trackWidth: Dp = 52.dp,
    val trackHeight: Dp = 32.dp,
    val thumbSize: Dp = 28.dp
)

/** `GlassSlider`: a strength of the glass in the settings. */
data class SliderSize(
    val thumb: Dp = 28.dp,
    val track: Dp = 6.dp
)

/** The two sizes of a spinner and of its line. */
data class ProgressIndicatorSize(
    val sizeMedium: Dp = 24.dp,
    val sizeLarge: Dp = 48.dp,
    val strokeWidthSmall: Dp = 2.dp,
    val strokeWidthLarge: Dp = 4.dp
)

/** The thickness of a divider and the dashes of a dashed one. */
data class DividerSize(
    val thickness: Dp = 1.dp,
    val dashLength: Dp = 6.dp,
    val gapLength: Dp = 4.dp
)

/** The round checkbox: its size, its ring and the gap to the mark inside. */
data class CheckboxSize(
    val size: Dp = 24.dp,
    val borderWidth: Dp = 2.dp,
    val innerPadding: Dp = borderWidth * 2
)

/** The dots of a page indicator; the current page is a longer one. */
data class PageIndicatorSize(
    val defaultRadius: Dp = 6.dp,
    val selectedLength: Dp = defaultRadius * 2
)

/**
 * Floating dock on phones, rail on wider windows; the width of a permanent drawer (`GlassDrawer`). The dock squeezed by
 * the scroll is as low as a finger still hits.
 */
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

/** The diameters of a user's avatar, from a pill over a photo to the profile. */
data class AvatarSize(
    val small: Dp = 24.dp,
    val medium: Dp = 32.dp,
    val large: Dp = 56.dp,
    val profile: Dp = 96.dp
)

/**
 * [iconButton] is the smallest touch target Android asks for; a segmented control reaches it with [segmentHeight] and
 * its own frame. [actionButton] floats over a list, so it is larger than the buttons of a row. [optionHeight] is a
 * choice with a picture over its label (the shape of a photo).
 */
data class ControlSize(
    val height: Dp = 48.dp,
    val chipHeight: Dp = 32.dp,
    val segmentHeight: Dp = 40.dp,
    val optionHeight: Dp = 84.dp,
    val iconButton: Dp = 48.dp,
    val actionButton: Dp = 56.dp
)

/**
 * Columns of the photo grid per window width. A large window takes as many cards of [minCardWidth] as fit, but not
 * fewer than [expandedColumns]. The list layout has its own, fewer columns ([listColumns] on a phone,
 * [listWideColumns] on wider windows). [spacing] is the hairline between the photos of a mosaic, in both directions.
 */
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
 * Tiles over the feed. The photo of the day takes [heroShare] of the window height, from [heroMinHeight] to
 * [heroMaxHeight]. Under it are the topics, square tiles of [topic]; on wider windows they stand beside it in
 * [topicMediumColumns] or [topicExpandedColumns]. Then come the colors ([color] square) and the collections.
 */
data class ShowcaseSize(
    val heroShare: Float = 0.52f,
    val heroMinHeight: Dp = 280.dp,
    val heroMaxHeight: Dp = 560.dp,
    val topic: Dp = 132.dp,
    val topicMediumColumns: Int = 2,
    val topicExpandedColumns: Int = 3,
    val color: Dp = 56.dp,
    val collection: DpSize = DpSize(216.dp, 144.dp)
)

/**
 * The shutter that shows a refresh at the top of a list and the next page at its end: it is [size] wide and sits in an
 * item that grows to [area] high while the list is pulled or loading. A pull of [threshold] (after damping) asks for a
 * refresh.
 */
data class RefreshIndicatorSize(
    val size: Dp = 36.dp,
    val area: Dp = 64.dp,
    val threshold: Dp = 80.dp
)

/**
 * Width of side panels (detail inspector, filter dialog) and the readable width of text screens.
 * [dialogMaxWidth] and [sheetMaxWidth] are the limits of Material 3 for dialogs and bottom sheets: wider windows
 * get a centered dialog or sheet of that width instead of one stretched over the whole window. A sheet pulled down by
 * [sheetDismissDrag] closes.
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
 * Sizes of a desktop window. A typical width for each `WindowType`, safely inside its breakpoints, is what the
 * window takes when the user picks that screen layout in the settings; [minWidth] and [minHeight] are the
 * smallest the window can be dragged to. A forced layout needs room for its navigation (the rail), so
 * with it the window cannot be narrower than [mediumMinWidth] or [expandedMinWidth]: below that the content of
 * the screens is squeezed into a few characters per line. The app draws over the whole window, its buttons lie over
 * the corner: [titleBarHeight] high, [systemButtonsWidth] wide with the gap after them on macOS, and
 * [titleButtonWidth] for each one the app draws itself elsewhere. A window without a system frame is resized by
 * grabbing [resizeEdge] wide edges and [resizeCorner] corners.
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

/**
 * [shareBarHeight] is the thickness of `ShareBar`, e.g. the share of one endpoint among all requests. `BarChart`,
 * e.g. requests per day for a month, is [barChartHeight] high with [barChartGap] between the bars; a zero value is
 * a stub of [barChartMinBarHeight], so every day of the row stays visible.
 */
data class ChartSize(
    val sparklineHeight: Dp = 56.dp,
    val shareBarHeight: Dp = 6.dp,
    val barChartHeight: Dp = 96.dp,
    val barChartGap: Dp = 2.dp,
    val barChartMinBarHeight: Dp = 2.dp
)

/** Sizes of the theme in the composition, read through `AppTheme.size`. */
val LocalSizes = staticCompositionLocalOf { AppSizes() }