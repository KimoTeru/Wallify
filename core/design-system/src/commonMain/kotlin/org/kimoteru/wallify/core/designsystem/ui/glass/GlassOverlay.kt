package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.headerGlass
import org.kimoteru.wallify.core.designsystem.ui.blur.underHeader
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.dialog.DefaultDialogContainer
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfComposable
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close

/** How far a released sheet would still go at its speed, in seconds: a short flick closes it like a long drag. */
private const val FLING_SECONDS = 0.2f

/**
 * Glass panel over a blurred screen: a sheet floating at the bottom on phones ([isSheet]) and a centered dialog
 * elsewhere. Tapping outside dismisses it, a sheet is also pulled down. [content] gets `close`, which plays the exit
 * animation and then calls [onDismiss]. Put it into [ScreenOverlay]: the root screen draws it above everything, the
 * navigation included.
 *
 * The content scrolls by itself, between the [title] and the [footer] (the buttons that are always in view), and goes
 * under the title: there it is blurred and melts away (`headerGlass`). Without a title a sheet has only its handle.
 *
 * The gap between the panel and its content is the same on every side, so a control in its corner (`corner.large`, or
 * a capsule 48 high) follows the corner of the panel. The screen under it is blurred once as a whole, the panel itself
 * is only a tone over it. It stays above the system navigation bar and the keyboard, and the content shrinks with the
 * room left.
 */
@Composable
fun GlassOverlay(
    modifier: Modifier = Modifier,
    isSheet: Boolean,
    title: String? = null,
    onDismiss: () -> Unit,
    footer: (@Composable ColumnScope.(close: () -> Unit) -> Unit)? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    var dismissRequested by remember { mutableStateOf(false) }
    val close = { dismissRequested = true }

    DefaultDialogContainer(
        onDismiss = onDismiss,
        dismissRequested = dismissRequested
    ) {
        Column(
            modifier = modifier
                .align(if (isSheet) Alignment.BottomCenter else Alignment.Center)
                .imePadding()
                .padding(appPadding.small)
                .applyIf(isSheet) { sheet ->
                    if (sheet) {
                        widthIn(max = appSize.panel.sheetMaxWidth).fillMaxWidth()
                    } else {
                        width(appSize.panel.dialogWidth)
                    }
                }
                .applyIfComposable(isSheet) { pulledDown(onDismiss = close) }
                .semantics { dialog() }
                .debouncedClickable(animateClick = false)
                .glassSurface(GlassLevel.Sheet, RoundedCornerShape(appCorner.panel))
        ) {
            OverlayBody(
                modifier = Modifier.weight(1f, fill = false),
                hasFooter = footer != null,
                hasHeader = isSheet || title != null,
                header = {
                    if (isSheet) {
                        SheetHeader(title = title, close = close)
                    } else {
                        DialogHeader(title = title.orEmpty(), close = close)
                    }
                },
                content = { content(close) }
            )

            footer?.let {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = appPadding.mediumSpecial,
                            end = appPadding.mediumSpecial,
                            bottom = appPadding.mediumSpecial
                        ),
                    content = { footer(close) }
                )
            }
        }
    }
}

/** The [content] starts under the [header] and scrolls behind it. */
@Composable
private fun OverlayBody(
    modifier: Modifier = Modifier,
    hasFooter: Boolean,
    hasHeader: Boolean,
    header: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val appPadding = AppTheme.padding

    val glass = rememberHazeState()
    var headerHeight by remember { mutableIntStateOf(0) }
    val gap = appPadding.mediumSpecial
    val top = if (!hasHeader) gap else with(LocalDensity.current) { headerHeight.toDp() }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .underHeader(
                    state = glass,
                    headerHeight = headerHeight,
                    bottomFade = if (hasFooter) gap else Dp.Hairline
                )
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(start = gap, top = top, end = gap, bottom = gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )

        if (hasHeader) {
            Box(modifier = Modifier.fillMaxWidth().onSizeChanged { size -> headerHeight = size.height }) {
                Box(modifier = Modifier.matchParentSize().headerGlass(glass))

                header()
            }
        }
    }
}

/** The handle also closes the sheet by a press: a screen reader and a mouse cannot pull it. */
@Composable
private fun SheetHeader(
    title: String?,
    close: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val closeLabel = stringResource(Res.string.common_close)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .debouncedClickable(role = Role.Button, onClick = close)
                .semantics { contentDescription = closeLabel }
                .padding(horizontal = appPadding.medium, vertical = appPadding.small)
                .size(appSize.bottomSheet.drag)
                .background(appColor.icons.care, CircleShape)
        )

        title?.let {
            HeaderTitle(
                modifier = Modifier.padding(
                    start = appPadding.medium,
                    end = appPadding.medium,
                    bottom = appPadding.medium
                ),
                text = title
            )
        }
    }
}

/** The title is in the middle, as in a sheet, and the cross follows the corner of the panel. */
@Composable
private fun DialogHeader(
    title: String,
    close: () -> Unit
) {
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(appPadding.mediumSpecial)
    ) {
        HeaderTitle(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = appSize.control.iconButton + appPadding.small),
            text = title
        )

        GlassIconButton(
            modifier = Modifier.align(Alignment.CenterEnd),
            icon = AppIcons.Close,
            contentDescription = stringResource(Res.string.common_close),
            onClick = close
        )
    }
}

@Composable
private fun HeaderTitle(
    modifier: Modifier = Modifier,
    text: String
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = modifier.semantics { heading() },
        text = text,
        style = appTypography.h4.semiBold,
        color = appColor.text.title,
        textAlign = TextAlign.Center
    )
}

/**
 * The sheet follows the finger down and closes past `panel.sheetDismissDrag`, otherwise it returns. A drag that starts
 * on a scrolling content scrolls it to its top first and moves the sheet with the rest (nested scroll). The offset is
 * read only when the layer is drawn, so a drag composes nothing.
 */
@Composable
private fun Modifier.pulledDown(onDismiss: () -> Unit): Modifier {
    val threshold = with(LocalDensity.current) { AppTheme.size.panel.sheetDismissDrag.toPx() }

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val haptics by rememberUpdatedState(LocalHaptics.current)
    val pull = remember(threshold) {
        SheetPull(
            threshold = threshold,
            onThreshold = { haptics.play(Haptic.Threshold) },
            onDismiss = { currentOnDismiss() }
        )
    }

    return this
        .nestedScroll(pull)
        .draggable(
            state = rememberDraggableState { delta -> pull.move(delta) },
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> pull.release(velocity) }
        )
        .graphicsLayer { translationY = pull.offset }
}

/** Where the pulled sheet is, moved by its own drags and by what a scrolling content has left of its ones. */
@Stable
private class SheetPull(
    private val threshold: Float,
    private val onThreshold: () -> Unit,
    private val onDismiss: () -> Unit
) : NestedScrollConnection {

    var offset by mutableFloatStateOf(0f)
        private set

    /** Returns how much of [delta] the sheet took: it does not go above its place. */
    fun move(delta: Float): Float {
        val old = offset
        offset = (old + delta).coerceAtLeast(0f)
        if ((old > threshold) != (offset > threshold)) onThreshold()
        return offset - old
    }

    suspend fun release(velocity: Float) {
        if (offset + velocity * FLING_SECONDS > threshold) {
            onDismiss()
        } else {
            animate(initialValue = offset, targetValue = 0f) { value, _ -> offset = value }
        }
    }

    /** A pulled sheet goes back up before its content scrolls. */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) Offset(x = 0f, y = move(available.y)) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            Offset(x = 0f, y = move(available.y))
        } else {
            Offset.Zero
        }

    /** Only a sheet that has moved takes the fling: at its place the fling belongs to the content. */
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset == 0f) return Velocity.Zero
        release(available.y)
        return available
    }
}