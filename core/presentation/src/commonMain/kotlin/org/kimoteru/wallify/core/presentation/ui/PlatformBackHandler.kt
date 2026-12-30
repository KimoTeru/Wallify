package org.kimoteru.wallify.core.presentation.ui

import androidx.compose.runtime.Composable

/** Takes "back" before the navigation does. */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit
)