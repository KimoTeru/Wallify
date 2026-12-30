package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class GlassNavItem(
    val icon: ImageVector,
    val label: String
)