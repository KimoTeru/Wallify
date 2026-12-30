package org.kimoteru.wallify.core.presentation.components.default_components.default_bottom_sheet.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.button.DefaultTextButton
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar

/** The handle the sheet is dragged by and the bar with [title] and the close button. */
@Composable
internal fun ColumnScope.SheetHeader(
    title: String?,
    onClose: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding

    Box(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .clip(RoundedCornerShape(appCorner.smallSpecial))
            .background(appColor.icons.care)
            .size(appSize.bottomSheet.drag)
    )

    DefaultTopBar(
        modifier = Modifier.padding(top = appPadding.small),
        title = title,
        paddingValues = PaddingValues(),
        onClose = onClose
    )
}

/** The button under the content; it is there only with both a [text] and an [onClick]. */
@Composable
internal fun SheetButton(
    text: String?,
    color: Color,
    isEnabled: Boolean,
    onClick: (() -> Unit)?
) {
    if (text != null && onClick != null) {
        DefaultTextButton(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            text = text,
            backgroundColor = color,
            enabled = isEnabled,
            onClick = onClick
        )
    }
}