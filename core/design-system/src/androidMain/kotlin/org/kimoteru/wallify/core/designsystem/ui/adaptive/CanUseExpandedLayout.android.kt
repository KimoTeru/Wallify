package org.kimoteru.wallify.core.designsystem.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.window.core.layout.WindowSizeClass

@Composable
actual fun rememberCanUseExpandedLayout(): Boolean =
    LocalConfiguration.current.smallestScreenWidthDp >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND