package org.kimoteru.wallify.core.designsystem.ui.adaptive

import androidx.compose.runtime.Composable

/** Whether the device can ever show [WindowType.Expanded], whatever the window is right now. */
@Composable
expect fun rememberCanUseExpandedLayout(): Boolean