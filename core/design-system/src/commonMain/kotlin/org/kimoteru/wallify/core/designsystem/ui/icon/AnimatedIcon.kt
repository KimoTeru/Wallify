package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.TraversableNode.Companion.TraverseDescendantsAction
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.platform.InspectorInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalMotion

/** The moment at which an icon looks as it is drawn. */
private const val REST = 1f

/** Under this key the icons and the borders of controls are found in the tree of modifiers. */
private object IconMotionKey

/** Draws [icon] and plays its motion; the moment is read only while drawing, so nothing is composed for it. */
internal fun Modifier.animatedIcon(
    icon: ImageVector,
    tint: Color,
    isActive: Boolean,
    isLooping: Boolean
): Modifier = this then AnimatedIconElement(icon, tint, isActive, isLooping)

/** A control answers for its own icons only: [playIcons] of a card around it stops here. */
internal fun Modifier.iconMotionScope(): Modifier = this then IconMotionScopeElement

/** Plays the icons under this node, except the ones of controls inside. */
internal fun DelegatableNode.playIcons() = traverseDescendants(IconMotionKey) { node ->
    if (node is AnimatedIconNode) node.play()
    TraverseDescendantsAction.SkipSubtreeAndContinueTraversal
}

/** The paths of an icon, in the units of its viewport. */
internal fun ImageVector.toParts(): List<Path> =
    root.filterIsInstance<VectorPath>().map { part -> part.pathData.toPath().apply { fillType = part.pathFillType } }

/** Draws the parts of an icon at a [moment] of its [motion], scaled to the size of the canvas. */
internal fun DrawScope.drawIcon(parts: List<Path>, motion: IconMotion, moment: Float, tint: Color) {
    val scale = size.minDimension / ICON_VIEWPORT

    withTransform({ scale(scale, scale, Offset.Zero) }) {
        parts.forEachIndexed { index, part ->
            withTransform({ if (moment < REST) motion.move(this, index, moment) }) { drawPath(part, tint) }
        }
    }
}

/** Puts the border of a control on an element. */
private data object IconMotionScopeElement : ModifierNodeElement<IconMotionScopeNode>() {

    override fun create() = IconMotionScopeNode()

    override fun update(node: IconMotionScopeNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "iconMotionScope"
    }
}

/** The border of a control: the search for icons to play does not go past it. */
private class IconMotionScopeNode : Modifier.Node(), TraversableNode {
    override val traverseKey: Any = IconMotionKey
}

/** Puts a drawn and animated icon on an element. */
private data class AnimatedIconElement(
    private val icon: ImageVector,
    private val tint: Color,
    private val isActive: Boolean,
    private val isLooping: Boolean
) : ModifierNodeElement<AnimatedIconNode>() {

    override fun create() = AnimatedIconNode(icon, tint, isActive, isLooping)

    override fun update(node: AnimatedIconNode) = node.update(icon, tint, isActive, isLooping)

    override fun InspectorInfo.inspectableProperties() {
        name = "animatedIcon"
        properties["icon"] = icon.name
    }
}

/** Draws the icon and keeps the state of its motion. */
private class AnimatedIconNode(
    private var icon: ImageVector,
    private var tint: Color,
    private var isActive: Boolean,
    private var isLooping: Boolean
) : Modifier.Node(), DrawModifierNode, TraversableNode, CompositionLocalConsumerModifierNode {

    override val traverseKey: Any = IconMotionKey

    /** The paths of the icon. */
    private var parts = icon.toParts()

    /** How this icon moves. */
    private var motion = iconMotion(icon.name)

    /** The moment of the motion that is drawn. */
    private var moment: Animatable<Float, AnimationVector1D> = Animatable(REST)

    /** The motion that runs. */
    private var job: Job? = null

    /** Whether the icon has been on screen, so it is not drawn in twice. */
    private var wasShown = false

    /**
     * The end of a screen transition moves the screen to another place of the tree, and its icons are attached again.
     * That shows nothing new: a motion goes on from where it was, and an icon that was drawn in stays.
     */
    override fun onAttach() {
        when {
            isLooping -> loop()
            moment.value < REST -> finish()
            motion.isDrawnIn && !wasShown -> play()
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

    override fun ContentDrawScope.draw() {
        drawIcon(parts = parts, motion = motion, moment = moment.value, tint = tint.takeOrElse { Color.Black })
    }

    /** Takes new parameters and starts the motion the change calls for. */
    fun update(icon: ImageVector, tint: Color, isActive: Boolean, isLooping: Boolean) {
        val isReplaced = icon != this.icon
        val isActivated = isActive && !this.isActive
        val isLoopChanged = isLooping != this.isLooping

        this.icon = icon
        this.tint = tint
        this.isActive = isActive
        this.isLooping = isLooping

        if (isReplaced) {
            parts = icon.toParts()
            motion = iconMotion(icon.name)
            job?.cancel()
        }
        when {
            isLooping && (isLoopChanged || isReplaced) -> loop()
            isLoopChanged && !isReplaced -> finish()
            isReplaced || isActivated -> play()
        }
        invalidateDraw()
    }

    /** A motion that runs is not started over: the pointer comes to a control right before it is pressed. */
    fun play() {
        val duration = currentValueOf(LocalDurationAnim).medium
        val isRunning = job?.isActive == true

        if (!isRunning) startOnce(duration)
    }

    /** One pass of the motion; without motion the icon stands at its rest at once. */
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
        val duration = currentValueOf(LocalDurationAnim).large

        if (currentValueOf(LocalMotion).isEnabledPresses) repeatAfterCurrent(duration)
    }

    /** Repeats the motion, after the pass that runs now if there is one. */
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

    /** Plays the motion again and again until the job is cancelled. */
    private suspend fun Animatable<Float, AnimationVector1D>.repeat(duration: Int) {
        animateTo(REST, infiniteRepeatable(tween(duration, easing = LinearEasing)))
    }

    /** The work is over: the icon goes the rest of its way and stays. */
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
        moment = Animatable(0f).also { started -> job = coroutineScope.launch { started.animation() } }
        invalidateDraw()
    }
}