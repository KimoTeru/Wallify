package org.kimoteru.wallify.core.designsystem.ui.blur

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositeKeyHashCode
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeSourceSelection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassMaterial
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalGlassLook
import org.kimoteru.wallify.core.designsystem.ui.glass.LocalOverlayHost
import org.kimoteru.wallify.core.designsystem.ui.glass.OverlayHost
import org.kimoteru.wallify.core.designsystem.ui.system_bars.SystemBarsGradient

/**
 * Shared Haze state of the current blur scope, or null when there is no [BlurHost].
 * Without a state every blur modifier falls back to a plain translucent scrim, so previews and tests keep working.
 */
internal val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Tells the content of one screen from another inside the same [BlurHost]: while one tab replaces another, both are
 * sources. The glass of a screen takes only the content marked with its own key, and glass without a key, the dock
 * over all of the tabs, takes everything. The key is the place of the screen in the composition.
 */
internal val LocalBlurKey = staticCompositionLocalOf<CompositeKeyHashCode?> { null }

@Composable
internal fun rememberGlassInput(state: HazeState): HazeInput {
    val key = LocalBlurKey.current

    return remember(state, key) {
        if (key == null) {
            HazeInput.Backdrop(state)
        } else {
            HazeInput.Backdrop(
                HazeInput.Sources(state, HazeSourceSelection.Behind.where { source -> source.key == key })
            )
        }
    }
}

/**
 * The blur scope of one root screen. Inside it the content of the screen is marked with [blurSource]
 * (`FloatingBarScreen` does it for its list), the frosted bars (top bar, dock, rail) are siblings of that content,
 * and the overlays of the screen (`ScreenOverlay`: sheets and dialogs) are drawn here, after everything the screen
 * owns. The host itself is no source: an effect inside a source cannot sample it. See `docs/design/glass.md`
 * § Blur. Without a state no surface samples the screen, so the plain material gets none.
 */
@Composable
fun BlurHost(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = rememberHazeState()
    val overlayHost = remember { OverlayHost() }
    val hasBlur = LocalGlassLook.current.material != GlassMaterial.Plain

    CompositionLocalProvider(
        LocalHazeState provides hazeState.takeIf { hasBlur },
        LocalOverlayHost provides overlayHost
    ) {
        Box(modifier = modifier) {
            content()

            SystemBarsGradient()

            overlayHost.content?.invoke(this)
        }
    }
}

/**
 * Glass inside the scrolling content of a screen: a panel over its own photo. The content of the screen is the blur
 * source of the bars, and an effect inside a source cannot sample it, so [backdrop] is a source of its own here and
 * the panels of [content] are its siblings. [backdrop] fills the place [content] takes, or sets a larger one itself
 * with [modifier].
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    backdrop: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = rememberHazeState()
    val hasBlur = LocalGlassLook.current.material != GlassMaterial.Plain

    CompositionLocalProvider(LocalHazeState provides hazeState.takeIf { hasBlur }, LocalBlurKey provides null) {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blurSource(),
                content = backdrop
            )

            content()
        }
    }
}