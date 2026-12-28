package org.kimoteru.wallify.core.designsystem.ui.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * How much of the screen under it a coming screen already covers, 0…1; `null` covers all of it. For a transition that
 * keeps one element solid while the rest of the screen appears around it: the background, painted by [blurSource],
 * follows the value by itself, the other elements take [screenCover].
 */
val LocalScreenCover = compositionLocalOf<State<Float>?> { null }

/** The element appears together with the background of its screen ([LocalScreenCover]). */
@Composable
fun Modifier.screenCover(): Modifier {
    val cover = LocalScreenCover.current

    return graphicsLayer { alpha = cover?.value ?: 1f }
}