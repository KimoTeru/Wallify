package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.toCompactString
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_empty
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_estimated
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_unknown
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_remaining_value
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_reset
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_title
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_top
import org.kimoteru.wallify.core.resources.generated.resources.settings_requests_total
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

/** The numbers of the app's requests to the photo service and what is left of its limit. */
@Composable
internal fun RequestsSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_requests_title)) {
        StatsRow(
            firstValue = uiState.requestTotal.toCompactString(),
            firstLabel = stringResource(Res.string.settings_requests_total),
            secondValue = remainingValue(uiState.rateLimit),
            secondLabel = remainingLabel(uiState.rateLimit)
        )

        RequestDays(
            days = uiState.requestDays,
            total = uiState.requestDaysTotal,
            max = uiState.requestDaysMax
        )

        SectionCaption(text = stringResource(Res.string.settings_requests_top))

        TopEndpoints(uiState = uiState)

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.settings_requests_reset),
            icon = AppIcons.Refresh,
            enabled = uiState.canResetRequestStats,
            onClick = { obtainEvent(UiEvent.ResetRequestStats) }
        )

        SectionNote(text = stringResource(Res.string.settings_requests_description))
    }
}

/** The most requested endpoints with their shares, or the note that nothing is counted yet. */
@Composable
private fun TopEndpoints(uiState: UiState) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    if (uiState.topEndpoints.isEmpty()) {
        Text(
            text = stringResource(Res.string.settings_requests_empty),
            style = appTypography.h6.regular,
            color = appColor.text.common
        )
    } else {
        uiState.topEndpoints.forEach { endpoint ->
            EndpointShare(
                endpoint = endpoint.endpoint,
                count = endpoint.count,
                total = uiState.requestTotal
            )
        }
    }
}

/** What is left of the limit out of the whole, as text. */
@Composable
private fun remainingValue(rateLimit: RateLimit?): String = if (rateLimit == null) {
    stringResource(Res.string.settings_requests_remaining_unknown)
} else {
    stringResource(
        Res.string.settings_requests_remaining_value,
        rateLimit.remaining.toLong().toCompactString(),
        rateLimit.limit.toLong().toCompactString()
    )
}

/** The caption under what is left; it says when the number is only an estimate. */
@Composable
private fun remainingLabel(rateLimit: RateLimit?): String = stringResource(
    if (rateLimit?.isEstimated == true) {
        Res.string.settings_requests_remaining_estimated
    } else {
        Res.string.settings_requests_remaining
    }
)