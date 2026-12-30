package org.kimoteru.wallify.core.designsystem.ui.click

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalAlphas
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalColors
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalDurationAnim
import org.kimoteru.wallify.core.designsystem.theme.compositions.LocalMotion
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.designsystem.ui.icon.playIcons

/** What is inside a control becomes a little smaller under the finger. */
internal const val PRESSED_CONTROL_SCALE = 0.95f

/** A photo grows inside its frame instead: made smaller, it would show the background at the edges of the card. */
const val PRESSED_CARD_SCALE = 1.04f

/**
 * Response of everything that is pressed: the content changes its scale to [pressedScale] and gets a light tint; the
 * pointer over the control and the keyboard focus leave the tint alone. The animated values are read only while
 * drawing, so a press composes and measures nothing. A press that is let go is also felt ([haptic]). The icons inside
 * the control play their motion when it is pressed or the pointer comes.
 */
internal data class PressIndication(
    private val pressedScale: Float,
    private val haptic: Haptic
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressIndicationNode(interactionSource, pressedScale, haptic)
}

/** Draws the press response of one element from its [interactionSource]. */
private class PressIndicationNode(
    private val interactionSource: InteractionSource,
    private val pressedScale: Float,
    private val haptic: Haptic
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    /** The scale of the content now. */
    private val scale = Animatable(1f)

    /** The strength of the tint now. */
    private val tint = Animatable(0f)

    /** Whether the pointer is over the element. */
    private var isHovered = false

    /** Whether the element has the keyboard focus. */
    private var isFocused = false

    /** The way into the pressed look, awaited before the way back. */
    private var pressJob: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> press()
                    is PressInteraction.Release -> {
                        currentValueOf(LocalHaptics).play(haptic)
                        release()
                        playIcons()
                    }
                    is PressInteraction.Cancel -> release()
                    is HoverInteraction.Enter -> {
                        updateTint(isHovered = true)
                        playIcons()
                    }
                    is HoverInteraction.Exit -> updateTint(isHovered = false)
                    is FocusInteraction.Focus -> updateTint(isFocused = true)
                    is FocusInteraction.Unfocus -> updateTint(isFocused = false)
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        if (scale.value == 1f) {
            drawContent()
        } else {
            scale(scale.value) { this@draw.drawContent() }
        }

        if (tint.value > 0f) drawRect(color = currentValueOf(LocalColors).text.title, alpha = tint.value)
    }

    /** Goes into the pressed look. */
    private fun press() {
        val duration = currentValueOf(LocalDurationAnim).smallExtra / 2
        val pressedTint = currentValueOf(LocalAlphas).smallSpecial

        pressJob = coroutineScope.launch {
            launch { tint.animateTo(pressedTint, tween(duration)) }
            if (currentValueOf(LocalMotion).isEnabledPresses) scale.animateTo(pressedScale, tween(duration))
        }
    }

    /** A quick tap lets go before the press is seen, so the way back waits for the way there. */
    private fun release() {
        val duration = currentValueOf(LocalDurationAnim).smallExtra
        val pressing = pressJob

        coroutineScope.launch {
            pressing?.join()
            launch { tint.animateTo(restTint(), tween(duration)) }
            scale.animateTo(1f, tween(duration))
        }
    }

    /** Changes the tint after the pointer or the focus has come or gone. */
    private fun updateTint(isHovered: Boolean = this.isHovered, isFocused: Boolean = this.isFocused) {
        this.isHovered = isHovered
        this.isFocused = isFocused

        coroutineScope.launch {
            tint.animateTo(restTint(), tween(currentValueOf(LocalDurationAnim).smallExtra))
        }
    }

    /** The tint of an element that is not pressed. */
    private fun restTint(): Float {
        val alphas = currentValueOf(LocalAlphas)

        return when {
            isFocused -> alphas.smallSpecial
            isHovered -> alphas.smallExtra
            else -> alphas.transparent
        }
    }
}