package org.kimoteru.wallify.feature.feed.presentation.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.adaptive.WindowType
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberWindowType
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateColor
import org.kimoteru.wallify.core.designsystem.ui.glass.ColorSwatch
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOption
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassOverlay
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.ScreenOverlay
import org.kimoteru.wallify.core.presentation.photo.ContentFilterUi
import org.kimoteru.wallify.core.presentation.photo.IconOrientation
import org.kimoteru.wallify.core.presentation.photo.SearchOrderUi
import org.kimoteru.wallify.core.presentation.photo.sample
import org.kimoteru.wallify.core.presentation.photo.secondSample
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

@Composable
internal fun FeedFiltersLayer(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val isSheet = rememberWindowType() == WindowType.Compact

    if (uiState.isVisibleFilters) {
        ScreenOverlay {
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
    }
}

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
}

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

@Composable
private fun OrientationFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    FilterSection(title = stringResource(Res.string.feed_filter_orientation)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(appPadding.small)
        ) {
            uiState.orientations.forEach { orientation ->
                val isSelected = uiState.draftFilters.orientation == orientation.toDomain()
                val contentColor = animateColor(if (isSelected) appColor.text.reversed else appColor.text.common)

                GlassOption(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    selected = isSelected,
                    onClick = { obtainEvent(UiEvent.ToggleOrientation(orientation.toDomain())) }
                ) {
                    IconOrientation(
                        modifier = Modifier.size(appSize.icon.largeSpecial),
                        orientation = orientation,
                        tint = contentColor
                    )

                    Text(
                        text = stringResource(orientation.label),
                        style = appTypography.h7.semiBold,
                        color = contentColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorFilter(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding
    val appPhotoColor = AppTheme.color.photo

    FilterSection(title = stringResource(Res.string.feed_filter_color)) {
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.smallExtra)) {
            uiState.colors.chunked(COLORS_IN_ROW).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { color ->
                        ColorSwatch(
                            modifier = Modifier
                                .weight(1f)
                                .wrapContentWidth(),
                            color = color.sample(appPhotoColor),
                            secondColor = color.secondSample(appPhotoColor),
                            contentDescription = stringResource(color.label),
                            selected = uiState.draftFilters.color == color.toDomain(),
                            onClick = { obtainEvent(UiEvent.ToggleColor(color.toDomain())) }
                        )
                    }

                    // The last row is shorter: its samples stay under the ones above.
                    repeat(COLORS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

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