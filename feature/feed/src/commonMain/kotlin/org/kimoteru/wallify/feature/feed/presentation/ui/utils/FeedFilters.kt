package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOption
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.presentation.photo.ContentFilterUi
import org.kimoteru.wallify.core.presentation.photo.PhotoColorSwatch
import org.kimoteru.wallify.core.presentation.photo.SearchOrderUi
import org.kimoteru.wallify.core.presentation.photo.toDomain
import org.kimoteru.wallify.core.presentation.ui.PlatformBackHandler
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_apply
import org.kimoteru.wallify.core.resources.generated.resources.common_reset
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_color
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_content
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_order
import org.kimoteru.wallify.core.resources.generated.resources.feed_filter_orientation
import org.kimoteru.wallify.core.resources.generated.resources.feed_filters_note
import org.kimoteru.wallify.core.resources.generated.resources.feed_filters_title
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiEvent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract.UiState

/** Samples in a row: all eleven colors take two rows on the narrowest phone. */
private const val COLORS_IN_ROW = 6

/** The filters drawn over the whole screen while they are open. */
@Composable
internal fun FeedFiltersLayer(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val isSheet = rememberWindowType() == WindowType.Compact

    if (uiState.isVisibleFilters) {
        ScreenOverlay {
            FeedFiltersOverlay(
                isSheet = isSheet,
                uiState = uiState,
                obtainEvent = obtainEvent
            )
        }
    }
}

/** Search filters over the feed: a bottom sheet on phones, a dialog on wider windows. */
@Composable
private fun FeedFiltersOverlay(
    isSheet: Boolean,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    GlassOverlay(
        isSheet = isSheet,
        title = stringResource(Res.string.feed_filters_title),
        onDismiss = { obtainEvent(UiEvent.HideFilters) },
        footer = { close -> FeedFiltersButtons(obtainEvent = obtainEvent, close = close) }
    ) { close ->
        PlatformBackHandler(onBack = close)

        FeedFiltersContent(uiState = uiState, obtainEvent = obtainEvent)
    }
}

/** All the filters one under another, with a note that they work only for a search. */
@Composable
private fun FeedFiltersContent(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(appPadding.medium)) {
        if (!uiState.isSearching) {
            Text(
                modifier = Modifier.padding(horizontal = appPadding.small),
                text = stringResource(Res.string.feed_filters_note),
                style = appTypography.h6.regular,
                color = appColor.text.subtitle
            )
        }

        OrientationFilter(uiState = uiState, obtainEvent = obtainEvent)

        ColorFilter(uiState = uiState, obtainEvent = obtainEvent)

        OrderFilter(uiState = uiState, obtainEvent = obtainEvent)

        ContentStrictnessFilter(uiState = uiState, obtainEvent = obtainEvent)
    }
}

/** Reset and apply, kept under the filters while they scroll. */
@Composable
private fun FeedFiltersButtons(
    obtainEvent: (UiEvent) -> Unit,
    close: () -> Unit
) {
    val appPadding = AppTheme.padding

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small)
    ) {
        GlassButton(
            modifier = Modifier.weight(1f),
            text = stringResource(Res.string.common_reset),
            onClick = { obtainEvent(UiEvent.ResetFilters) }
        )

        GlassButton(
            modifier = Modifier.weight(1f),
            text = stringResource(Res.string.common_apply),
            style = GlassButtonStyle.Solid,
            onClick = {
                obtainEvent(UiEvent.ApplyFilters)
                close()
            }
        )
    }
}

/** The choice of the shape of the photos. */
@Composable
private fun OrientationFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    FilterSection(title = stringResource(Res.string.feed_filter_orientation)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(appPadding.small)
        ) {
            uiState.orientations.forEach { orientation ->
                GlassOption(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    text = stringResource(orientation.label),
                    icon = orientation.icon,
                    selected = uiState.draftFilters.orientation == orientation.toDomain(),
                    onClick = { obtainEvent(UiEvent.ToggleOrientation(orientation.toDomain())) }
                )
            }
        }
    }
}

/** The choice of the color of the photos, as rows of samples. */
@Composable
private fun ColorFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding

    FilterSection(title = stringResource(Res.string.feed_filter_color)) {
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)) {
            uiState.colors.chunked(COLORS_IN_ROW).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { color ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            PhotoColorSwatch(
                                color = color,
                                selected = uiState.draftFilters.color == color.toDomain(),
                                onClick = { obtainEvent(UiEvent.ToggleColor(color.toDomain())) }
                            )
                        }
                    }

                    // The last row is shorter: its samples stay under the ones above.
                    repeat(COLORS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The choice of what comes first among the results. */
@Composable
private fun OrderFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    FilterSection(title = stringResource(Res.string.feed_filter_order)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.orders.map { order -> stringResource(order.label) },
            selectedIndex = uiState.orders.indexOfFirst { order ->
                order.toDomain() == (uiState.draftFilters.order ?: SearchOrderUi.Relevant.toDomain())
            },
            onSelect = { index ->
                obtainEvent(UiEvent.SelectOrder(uiState.orders[index].toDomain()))
            }
        )
    }
}

/** The choice of how strictly unsafe content is left out. */
@Composable
private fun ContentStrictnessFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    FilterSection(title = stringResource(Res.string.feed_filter_content)) {
        GlassSegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            options = uiState.contentFilters.map { filter -> stringResource(filter.label) },
            selectedIndex = uiState.contentFilters.indexOfFirst { filter ->
                filter.toDomain() == (uiState.draftFilters.contentFilter ?: ContentFilterUi.Low.toDomain())
            },
            onSelect = { index ->
                obtainEvent(UiEvent.SelectContentFilter(uiState.contentFilters[index].toDomain()))
            }
        )
    }
}

/** A filter with its name over it. */
@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(appPadding.small)) {
        Text(
            modifier = Modifier.padding(horizontal = appPadding.small),
            text = title,
            style = appTypography.h6.semiBold,
            color = appColor.text.title
        )

        content()
    }
}