package org.kimoteru.wallify.core.designsystem.ui.system_bars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover

/**
 * Fades the content out under the status bar and the navigation bar, so their icons stay readable over any photo
 * ([system bar protection](https://developer.android.com/develop/ui/compose/system/system-bars)). `BlurHost` draws it
 * once over every root screen, under the sheets. A desktop window has no such bars: the height is zero there and
 * nothing is drawn.
 */
@Composable
internal fun BoxScope.SystemBarsGradient() {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color

    val solid = appColor.basic.background.withAlpha(appAlpha.largeExtra)
    val clear = appColor.basic.background.withAlpha(appAlpha.transparent)
    val topBrush = remember(solid, clear) { Brush.verticalGradient(listOf(solid, clear)) }
    val bottomBrush = remember(solid, clear) { Brush.verticalGradient(listOf(clear, solid)) }

    Spacer(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .screenCover()
            .background(topBrush)
    )

    Spacer(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsBottomHeight(WindowInsets.navigationBars)
            .screenCover()
            .background(bottomBrush)
    )
}