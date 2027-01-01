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
import androidx.compose.foundation.layout.size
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
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconClose
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.HidingVerticalTopAnimated
import org.kimoteru.wallify.core.designsystem.ui.animation.compose.animateFloat
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurLevel
import org.kimoteru.wallify.core.designsystem.ui.blur.blurBackdrop
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.icon.iconContainer
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close

/** [onDismiss] is called only once the layer has animated away. */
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

@Composable
fun DefaultDialogLayout(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    isVisibleCloseButton: Boolean = true,
    alignment: Alignment = Alignment.BottomCenter,
    content: @Composable (() -> Unit)? = null
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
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
            // A press on the card is taken here, so it does not dismiss the dialog.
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

            Spacer(Modifier.padding(top = if (isVisibleCloseButton) appPadding.large else appPadding.medium))

            if (isVisibleCloseButton) {
                IconClose(
                    modifier = Modifier
                        .padding(bottom = appPadding.medium)
                        .iconContainer(
                            color = appColor.basic.card.basic,
                            onClick = { dismissRequested = true }
                        )
                        .size(appSize.icon.medium),
                    contentDescription = stringResource(Res.string.common_close),
                    tint = appColor.text.title
                )
            }
        }
    }
}

@Composable
private fun dialogBottomPadding(): Dp {
    val appPadding = AppTheme.padding

    val keyboardHeight = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    return (keyboardHeight - navigationBarHeight + appPadding.small).coerceAtLeast(Dp.Hairline)
}