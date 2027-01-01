package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.lerp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.iconState

/**
 * How small the dock is now, 0 is the whole one ([DockScroll.squeeze]). The navigation host provides it, so what floats
 * beside the dock changes in step with it. Read it only in the layout or while drawing.
 */
val LocalDockSqueeze = staticCompositionLocalOf { { 0f } }

@Composable
fun GlassActionButton(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    contentDescription: String,
    isBusy: Boolean = false,
    onClick: () -> Unit
) {
    val appSize = AppTheme.size
    val appAlpha = AppTheme.alpha

    val squeeze = LocalDockSqueeze.current
    val side = { lerp(appSize.control.actionButton, appSize.navigation.dockSqueezedHeight, squeeze()) }

    // Its place stays as large as the whole button: another size on every frame would lay out the screen again.
    Box(modifier = modifier.size(appSize.control.actionButton), contentAlignment = Alignment.BottomEnd) {
        Box(
            modifier = Modifier
                .alpha(if (isBusy) appAlpha.medium else appAlpha.full)
                .sized(width = side, height = side)
                .glassSurface(level = GlassLevel.Frosted, shape = CircleShape)
                .semantics { this.contentDescription = contentDescription }
                .debouncedClickable(enabled = !isBusy, role = Role.Button, onClick = onClick)
                .iconState(isLooping = isBusy),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}