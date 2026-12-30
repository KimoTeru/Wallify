package org.kimoteru.wallify.core.designsystem.ui.dialog

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingVerticalTopAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateFloat
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurLevel
import org.kimoteru.wallify.core.designsystem.ui.blur.blurBackdrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.IconClose
import org.kimoteru.wallify.core.designsystem.ui.icon.iconContainer

/**
 * The layer every dialog and overlay stands on: a blurred backdrop over the screen, above which [content] slides in.
 * A press outside the content or [dismissRequested] hides the layer, and [onDismiss] is called once it is gone.
 */
@Composable
fun DefaultDialogContainer(
    modifier: Modifier = Modifier,
    blurLevel: BlurLevel = BlurLevel.Medium,
    durationAnim: Int = AppTheme.durationAnim.smallExtra,
    onDismiss: () -> Unit,
    dismissRequested: Boolean = false,
    windowInsets: WindowInsets? = null,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val appAlpha = AppTheme.alpha
    val appZIndex = AppTheme.zIndex

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var isVisible by remember {
        mutableStateOf(false)
    }

    val backdropAlpha = animateFloat(
        targetValue = if (isVisible) appAlpha.full else 0f,
        animationSpec = tween(durationMillis = durationAnim)
    )

    LaunchedEffect(Unit) {
        isVisible = true
    }

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            delay(durationAnim.toLong())
            currentOnDismiss()
        }
    }

    LaunchedEffect(dismissRequested) { if (dismissRequested) isVisible = false }

    HidingVerticalTopAnimated(
        modifier = modifier
            .blurBackdrop(
                level = blurLevel,
                alpha = backdropAlpha
            )
            .windowInsetsPadding(windowInsets ?: WindowInsets.systemBars)
            .zIndex(appZIndex.dialogs),
        visible = isVisible,
        duration = durationAnim
    ) {
        Box(
            modifier = Modifier
                .debouncedClickable(onClick = { isVisible = false }, animateClick = false)
                .fillMaxSize(),
            content = content
        )
    }
}

/** The card of a dialog with [content] on it and, if [isVisibleCloseButton], a round close button under the card. */
@Composable
fun DefaultDialogLayout(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    isVisibleCloseButton: Boolean = true,
    alignment: Alignment = Alignment.BottomCenter,
    content: @Composable (() -> Unit)? = null
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    val bottomPadding = dialogBottomPadding()

    var dismissRequested by remember {
        mutableStateOf(false)
    }

    DefaultDialogContainer(
        onDismiss = onDismiss,
        dismissRequested = dismissRequested
    ) {
        Column(
            modifier = modifier
                .align(alignment)
                .padding(horizontal = appPadding.medium)
                .padding(bottom = bottomPadding)
                .widthIn(max = appSize.panel.dialogMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DialogCard(content = content)

            Spacer(Modifier.padding(top = if (isVisibleCloseButton) appPadding.large else appPadding.medium))

            if (isVisibleCloseButton) {
                DialogCloseButton(onClick = { dismissRequested = true })
            }
        }
    }
}

/** The space under a dialog that lifts it above the keyboard. */
@Composable
private fun dialogBottomPadding(): Dp {
    val appPadding = AppTheme.padding

    val keyboardHeight = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    return (keyboardHeight - navigationBarHeight + appPadding.small).coerceAtLeast(Dp.Hairline)
}

/** The surface of a dialog. A press on it is taken here, so it does not dismiss the dialog. */
@Composable
private fun DialogCard(content: @Composable (() -> Unit)?) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .debouncedClickable(animateClick = false)
            .clip(RoundedCornerShape(appCorner.panel))
            .background(appColor.basic.card.basic)
            .padding(
                horizontal = appPadding.medium,
                vertical = appPadding.largeSpecial
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content?.invoke()
    }
}

/**
 * The close button under a dialog. It has the surface of the dialog and the title color: a white-on-translucent button
 * vanished on the day scheme.
 */
@Composable
private fun DialogCloseButton(onClick: () -> Unit) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    IconClose(
        modifier = Modifier
            .padding(bottom = appPadding.medium)
            .iconContainer(
                color = appColor.basic.card.basic,
                onClick = onClick
            ),
        tint = appColor.text.title
    )
}