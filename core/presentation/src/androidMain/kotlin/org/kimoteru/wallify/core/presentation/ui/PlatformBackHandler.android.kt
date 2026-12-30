package org.kimoteru.wallify.core.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/** The system "back" of Android, its gesture included. */
@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit
) {
    BackHandler(enabled = enabled, onBack = onBack)
}