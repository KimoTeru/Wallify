package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/** Destination of the main navigation. */
@Immutable
data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)