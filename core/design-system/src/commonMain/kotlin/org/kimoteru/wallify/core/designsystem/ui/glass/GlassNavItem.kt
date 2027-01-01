package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

@Immutable
data class GlassNavItem(
    val icon: @Composable () -> Unit,
    val label: String
)