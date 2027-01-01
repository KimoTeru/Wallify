package org.kimoteru.wallify.core.designsystem.ui.animation.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalAlphas
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim

/**
 * Fades the content in when [key] changes, but not when it first appears. For a layout that takes another shape at a
 * window width (the number of columns, one pane or two): between these widths it follows the window edge at once, and
 * the short fade hides the jump at them.
 */
fun Modifier.fadeOnChange(key: Any): Modifier = this then FadeOnChangeElement(key)

private data class FadeOnChangeElement(private val key: Any) : ModifierNodeElement<FadeOnChangeNode>() {

    override fun create() = FadeOnChangeNode()

    /** Called only for another [key]. */
    override fun update(node: FadeOnChangeNode) = node.fadeIn()

    override fun InspectorInfo.inspectableProperties() {
        name = "fadeOnChange"
        properties["key"] = key
    }
}

private class FadeOnChangeNode : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private var alpha = Animatable(1f)

    private var job: Job? = null

    /** The dimmed value is set at once, so the new shape is never drawn at full strength first. */
    fun fadeIn() {
        val appAlpha = currentValueOf(LocalAlphas)
        val appDurationAnim = currentValueOf(LocalDurationAnim)

        val started = Animatable(appAlpha.mediumSpecial)
        alpha = started
        job?.cancel()
        job = coroutineScope.launch { started.animateTo(appAlpha.full, tween(appDurationAnim.small)) }
    }

    /** In a list the node is taken for another item. */
    override fun onReset() {
        alpha = Animatable(1f)
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val shown = alpha

        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) { alpha = shown.value }
        }
    }
}