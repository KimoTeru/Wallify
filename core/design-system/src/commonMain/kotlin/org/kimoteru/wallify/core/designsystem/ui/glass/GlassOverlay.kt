package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.rememberHazeState
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.headerGlass
import org.kimoteru.wallify.core.designsystem.ui.blur.underHeader
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.dialog.DefaultDialogContainer
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfComposable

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
    val appPadding = AppTheme.padding

    var isDismissRequested by remember { mutableStateOf(false) }
    val close = { isDismissRequested = true }

    DefaultDialogContainer(
        onDismiss = onDismiss,
        dismissRequested = isDismissRequested
    ) {
        OverlayPanel(
            modifier = modifier
                .align(if (isSheet) Alignment.BottomCenter else Alignment.Center)
                .imePadding()
                .padding(appPadding.small),
            isSheet = isSheet,
            title = title,
            close = close,
            footer = footer,
            content = content
        )
    }
}

/** The glass panel itself: the header and the scrolling content, the buttons of [footer] under them. */
@Composable
private fun OverlayPanel(
    modifier: Modifier = Modifier,
    isSheet: Boolean,
    title: String?,
    close: () -> Unit,
    footer: (@Composable ColumnScope.(close: () -> Unit) -> Unit)?,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner

    Column(
        modifier = modifier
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

        footer?.let { OverlayFooter(footer = it, close = close) }
    }
}

/** The buttons that stay in view under the content. */
@Composable
private fun OverlayFooter(
    footer: @Composable ColumnScope.(close: () -> Unit) -> Unit,
    close: () -> Unit
) {
    val appPadding = AppTheme.padding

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