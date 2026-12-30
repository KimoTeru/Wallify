package org.kimoteru.wallify.core.designsystem.ui.click

import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import kotlin.time.Clock
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.icon.iconMotionScope

/** Drops a second press that comes right after the first one, for the whole app at once. */
internal object ClickDebounce {
    /** When the last press was let through. */
    private var lastPressAt: Long = 0

    /** The time of the press at hand. */
    private val now: Long
        get() = Clock.System.now().toEpochMilliseconds()

    /** Runs [click] unless another one has just run. */
    fun onClick(click: () -> Unit) {
        if (now - lastPressAt >= 300L) {
            click.invoke()
            lastPressAt = now
        }
    }
}

/**
 * `clickable` that ignores a second tap within a short time (protection from double taps).
 *
 * A plain modifier chain, not `composed {}`: `composed` adds a composition with its own `remember` to every element
 * that carries it (every card of a grid) and keeps the modifier from being skipped. `interactionSource = null` lets
 * `clickable` create the source only when the element is pressed, and [PressIndication] is an `IndicationNodeFactory`,
 * not a composable (Compose guide "Custom modifiers"). [role] is what a screen reader calls the element. [pressedScale]
 * is the scale of the content under the finger.
 *
 * Under a mouse and a finger the element is tinted up to its bounds, so everything but a photo is clipped to its shape
 * before this modifier: otherwise the tint is a square.
 */
fun Modifier.debouncedClickable(
    enabled: Boolean = true,
    animateClick: Boolean = true,
    role: Role? = null,
    pressedScale: Float = PRESSED_CONTROL_SCALE,
    onClick: () -> Unit = {}
): Modifier = iconMotionScope().clickable(
    enabled = enabled,
    role = role,
    interactionSource = null,
    indication = if (animateClick && enabled) PressIndication(pressedScale, role.haptic) else null,
    onClick = { ClickDebounce.onClick(onClick) }
)

/** A choice (a tab, a switch, an option) is felt a little clearer than a plain button. */
private val Role?.haptic: Haptic
    get() = if (this == null || this == Role.Button) Haptic.Press else Haptic.Choice