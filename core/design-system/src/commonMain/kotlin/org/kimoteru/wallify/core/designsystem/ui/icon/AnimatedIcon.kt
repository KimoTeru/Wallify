package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.TraversableNode.Companion.TraverseDescendantsAction
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalMotion

private object IconMotionKey

private object IconStateKey

/**
 * Draws the icon and gives the element its size, as `Modifier.paint` does; a size that stands before it in the chain
 * wins. The moment is read only while drawing, so nothing is composed for it.
 */
internal fun Modifier.animatedIcon(
    icon: MovingIcon,
    tint: Color
): Modifier = this then AnimatedIconElement(icon, tint)

/**
 * For a control: the icons in it play when it becomes [isActive] (a chosen tab, a field with the focus), and again and
 * again while it [isLooping] (the work goes on). A press and the pointer move them without it.
 * In the chain of modifiers it stands after the click.
 */
fun Modifier.iconState(
    isActive: Boolean = false,
    isLooping: Boolean = false
): Modifier = this then IconStateElement(isActive, isLooping)

/** A control answers for its own icons only: [playIcons] of a card around it stops here. */
internal fun Modifier.iconMotionScope(): Modifier = this then IconMotionScopeElement

internal fun DelegatableNode.playIcons() = forEachIcon { icon -> icon.play() }

private fun DelegatableNode.forEachIcon(action: (AnimatedIconNode) -> Unit) =
    traverseDescendants(IconMotionKey) { node ->
        if (node is AnimatedIconNode) action(node)
        TraverseDescendantsAction.SkipSubtreeAndContinueTraversal
    }

private data object IconMotionScopeElement : ModifierNodeElement<IconMotionScopeNode>() {

    override fun create() = IconMotionScopeNode()

    override fun update(node: IconMotionScopeNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "iconMotionScope"
    }
}

private class IconMotionScopeNode : Modifier.Node(), TraversableNode {
    override val traverseKey: Any = IconMotionKey
}

private data class IconStateElement(
    private val isActive: Boolean,
    private val isLooping: Boolean
) : ModifierNodeElement<IconStateNode>() {

    override fun create() = IconStateNode(isActive, isLooping)

    override fun update(node: IconStateNode) = node.update(isActive, isLooping)

    override fun InspectorInfo.inspectableProperties() {
        name = "iconState"
        properties["isActive"] = isActive
        properties["isLooping"] = isLooping
    }
}

private class IconStateNode(
    private var isActive: Boolean,
    isLooping: Boolean
) : Modifier.Node(), TraversableNode {

    override val traverseKey: Any = IconStateKey

    var isLooping = isLooping
        private set

    fun update(isActive: Boolean, isLooping: Boolean) {
        val isActivated = isActive && !this.isActive
        val isLoopChanged = isLooping != this.isLooping

        this.isActive = isActive
        this.isLooping = isLooping

        when {
            isLoopChanged -> forEachIcon { icon -> icon.updateIsLooping(isLooping) }
            isActivated -> playIcons()
        }
    }
}

private data class AnimatedIconElement(
    private val icon: MovingIcon,
    private val tint: Color
) : ModifierNodeElement<AnimatedIconNode>() {

    override fun create() = AnimatedIconNode(icon, tint)

    override fun update(node: AnimatedIconNode) = node.update(icon, tint)

    override fun InspectorInfo.inspectableProperties() {
        name = "animatedIcon"
        properties["icon"] = icon.image.name
    }
}

private class AnimatedIconNode(
    private var icon: MovingIcon,
    private var tint: Color
) : Modifier.Node(), LayoutModifierNode, DrawModifierNode, TraversableNode, CompositionLocalConsumerModifierNode {

    override val traverseKey: Any = IconMotionKey

    /** A color that changes on every frame must not lay the icon out again. */
    override val shouldAutoInvalidate: Boolean = false

    private var isLooping = false

    private var parts = icon.image.toParts()

    private var moment: Animatable<Float, AnimationVector1D> = Animatable(REST)

    private var job: Job? = null

    /** So the icon is not drawn in twice. */
    private var wasShown = false

    /**
     * The end of a screen transition moves the screen to another place of the tree, and its icons are attached again.
     * That shows nothing new: a motion goes on from where it was, and an icon that was drawn in stays.
     */
    override fun onAttach() {
        isLooping = (findNearestAncestor(IconStateKey) as? IconStateNode)?.isLooping == true
        when {
            isLooping -> loop()
            moment.value < REST -> finish()
            icon.motion.isDrawnIn && !wasShown -> play()
        }
        wasShown = true
    }

    /** The scope of the node is gone with its animation. */
    override fun onDetach() {
        job = null
    }

    /** In a list the node is taken for another item. */
    override fun onReset() {
        moment = Animatable(REST)
        wasShown = false
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(
            Constraints.fixed(
                width = constraints.constrainWidth(icon.image.defaultWidth.roundToPx()),
                height = constraints.constrainHeight(icon.image.defaultHeight.roundToPx())
            )
        )

        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun ContentDrawScope.draw() {
        // A preview shows only the first frame, where a drawn in icon is empty.
        val drawnMoment = if (currentValueOf(LocalInspectionMode)) REST else moment.value

        drawIcon(parts = parts, motion = icon.motion, moment = drawnMoment, tint = tint.takeOrElse { Color.Black })
    }

    fun update(icon: MovingIcon, tint: Color) {
        val isReplaced = icon != this.icon

        this.icon = icon
        this.tint = tint

        if (isReplaced) {
            parts = icon.image.toParts()
            invalidateMeasurement()
            job?.cancel()
            if (isLooping) loop() else play()
        }
        invalidateDraw()
    }

    fun updateIsLooping(isLooping: Boolean) {
        this.isLooping = isLooping
        if (isLooping) loop() else finish()
    }

    /** A motion that runs is not started over: the pointer comes to a control right before it is pressed. */
    fun play() {
        if (job?.isActive != true) startOnce(currentValueOf(LocalDurationAnim).medium)
    }

    private fun startOnce(duration: Int) {
        val isAnimated = currentValueOf(LocalMotion).isEnabledPresses && duration != 0

        if (isAnimated) {
            start { animateTo(REST, tween(duration, easing = LinearEasing)) }
        } else {
            moment = Animatable(REST)
        }
    }

    /** The press that has started the work moves the icon already: the loop goes on from there, not from the start. */
    private fun loop() {
        if (currentValueOf(LocalMotion).isEnabledPresses) repeatAfterCurrent(currentValueOf(LocalDurationAnim).large)
    }

    private fun repeatAfterCurrent(duration: Int) {
        val played = job?.takeIf { it.isActive }
        if (played == null) {
            start { repeat(duration) }
        } else {
            val current = moment
            job = coroutineScope.launch {
                played.join()
                current.snapTo(0f)
                current.repeat(duration)
            }
        }
    }

    private suspend fun Animatable<Float, AnimationVector1D>.repeat(duration: Int) {
        animateTo(REST, infiniteRepeatable(tween(duration, easing = LinearEasing)))
    }

    private fun finish() {
        val duration = currentValueOf(LocalDurationAnim).medium
        val current = moment

        job?.cancel()
        job = coroutineScope.launch {
            current.animateTo(REST, tween((duration * (REST - current.value)).toInt(), easing = LinearEasing))
        }
    }

    /** The first moment is set at once: a coroutine starts later, and the drawn look would flash for a frame. */
    private fun start(animation: suspend Animatable<Float, AnimationVector1D>.() -> Unit) {
        job?.cancel()
        val started = Animatable(0f)
        moment = started
        job = coroutineScope.launch { started.animation() }
        invalidateDraw()
    }
}