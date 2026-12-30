package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.responseError
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.network.networkErrorDescription
import org.kimoteru.wallify.core.designsystem.ui.paging.appendError
import org.kimoteru.wallify.core.designsystem.ui.paging.isAppending
import org.kimoteru.wallify.core.designsystem.ui.pull_to_refresh.AppendIndicator
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_retry

/**
 * The end of a paged grid, over its whole width: a loader while the next page of [paging] loads, and the failure with
 * "Try again" when it did not come, or the list would look finished.
 */
fun LazyStaggeredGridScope.appendStatusItem(paging: LazyPagingItems<*>) {
    val error = paging.appendError

    if (paging.isAppending) item(span = StaggeredGridItemSpan.FullLine) { AppendIndicator() }

    if (error != null) {
        item(span = StaggeredGridItemSpan.FullLine) {
            AppendError(error = error.responseError, onRetry = { paging.retry() })
        }
    }
}

/** Why the next page did not come and the button that asks for it again. */
@Composable
private fun AppendError(
    error: ResponseError?,
    onRetry: () -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(appPadding.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(appPadding.medium)
    ) {
        Text(
            text = networkErrorDescription(error),
            style = appTypography.h6.regular,
            color = appColor.text.subtitle,
            textAlign = TextAlign.Center
        )

        GlassButton(
            text = stringResource(Res.string.common_retry),
            onClick = onRetry
        )
    }
}