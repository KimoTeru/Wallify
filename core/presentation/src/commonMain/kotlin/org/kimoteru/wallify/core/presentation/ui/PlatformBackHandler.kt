package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable

/** Takes "back" of the platform while [enabled], before the navigation does. */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit
)