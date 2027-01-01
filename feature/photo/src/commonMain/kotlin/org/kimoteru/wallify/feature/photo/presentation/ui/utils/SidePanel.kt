package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.lerp
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconInfo
import org.kimoteru.wallify.core.designsystem.ui.adaptive.rememberIsShortWindow
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_details_hide
import org.kimoteru.wallify.core.resources.generated.resources.photo_details_show

/**
 * The details beside the photo, which slide out of the window and back. [isOpenedByUser] is `null` until the user has
 * pressed the button: the window decides then.
 */
@Stable
internal class SidePanelState(
    val scroll: ScrollState,
    val isOpen: Boolean,
    isOpenedByUser: MutableState<Boolean?>,
    private val transition: Transition<Boolean>,
    openShare: State<Float>
) {

    private var isOpenedByUser by isOpenedByUser

    /** 1 is the panel at its place, 0 is the hidden one. Read it only in the layout or while drawing. */
    val openShare by openShare

    val isVisible get() = transition.currentState || transition.targetState

    fun toggle() {
        isOpenedByUser = !isOpen
    }
}

@Composable
internal fun rememberSidePanelState(): SidePanelState {
    val appMotion = AppTheme.motion
    val appDurationAnim = AppTheme.durationAnim

    val scroll = rememberScrollState()
    val isOpenedByUser = rememberSaveable { mutableStateOf<Boolean?>(null) }
    // The height of a phone on its side is small, and the panel would take almost a half of the photo.
    val isOpen = isOpenedByUser.value ?: !rememberIsShortWindow()
    val transition = updateTransition(targetState = isOpen, label = "sidePanel")
    val openShare = transition.animateFloat(
        transitionSpec = { tween(if (appMotion.isEnabledTransitions) appDurationAnim.small else 0) },
        label = "sidePanelShare"
    ) { isShown -> if (isShown) 1f else 0f }

    return remember(scroll, isOpen, transition, openShare) {
        SidePanelState(
            scroll = scroll,
            isOpen = isOpen,
            isOpenedByUser = isOpenedByUser,
            transition = transition,
            openShare = openShare
        )
    }
}

/** [distance] takes the panel out of the window. */
internal fun Modifier.slideOut(panel: SidePanelState, distance: Dp): Modifier = offset {
    IntOffset(x = (distance * (1f - panel.openShare)).roundToPx(), y = 0)
}

/** It stands beside the panel, [distance] from the edge, and goes to the edge together with it. */
@Composable
internal fun SidePanelButton(
    modifier: Modifier = Modifier,
    panel: SidePanelState,
    distance: Dp
) {
    GlassIconButton(
        modifier = modifier.offset { IntOffset(x = -(distance * panel.openShare).roundToPx(), y = 0) },
        icon = { IconInfo(isShown = panel.isOpen) },
        contentDescription = stringResource(
            if (panel.isOpen) Res.string.photo_details_hide else Res.string.photo_details_show
        ),
        onClick = panel::toggle
    )
}

/** The photo takes the place of the leaving panel. It is read in the layout, so nothing is composed on a frame. */
internal class BesidePanelPadding(
    private val panel: SidePanelState,
    private val open: PaddingValues,
    private val hidden: PaddingValues
) : PaddingValues {

    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        between { padding -> padding.calculateLeftPadding(layoutDirection) }

    override fun calculateTopPadding(): Dp = between { padding -> padding.calculateTopPadding() }

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        between { padding -> padding.calculateRightPadding(layoutDirection) }

    override fun calculateBottomPadding(): Dp = between { padding -> padding.calculateBottomPadding() }

    private fun between(side: (PaddingValues) -> Dp): Dp = lerp(side(hidden), side(open), panel.openShare)
}