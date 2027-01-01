package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.icon.IconClose
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close

/** The handle also closes the sheet by a press: a screen reader and a mouse cannot pull it. */
@Composable
internal fun SheetHeader(
    title: String?,
    close: () -> Unit
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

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

@Composable
internal fun DialogHeader(
    title: String,
    close: () -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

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
            icon = { IconClose() },
            contentDescription = stringResource(Res.string.common_close),
            level = GlassLevel.Elevated,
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