package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassNavItem
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassRail

/**
 * The rail of a tablet and a desktop: a button in the bottom corner of the window that opens upwards. It slides in when
 * the window reaches its width and leaves at once: the dock takes its place in the same frame.
 */
@Composable
internal fun MainRail(
    modifier: Modifier = Modifier,
    isVisible: Boolean,
    isExpanded: Boolean,
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onExpansionChange: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    val appPadding = AppTheme.padding

    AnimatedVisibility(
        modifier = modifier,
        visible = isVisible,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = ExitTransition.None
    ) {
        GlassRail(
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                )
                .padding(start = appPadding.medium, bottom = appPadding.medium),
            isExpanded = isExpanded,
            items = items,
            selectedIndex = selectedIndex,
            onExpansionChange = onExpansionChange,
            onSelect = onSelect
        )
    }
}