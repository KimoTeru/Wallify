package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.switch.DefaultSwitch

/** A choice of yes or no. The whole row is the control: a screen reader reads its text together with the state. */
@Composable
fun GlassSwitchRow(
    modifier: Modifier = Modifier,
    text: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .semantics { toggleableState = ToggleableState(checked) }
            .debouncedClickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onChange(!checked) }
            )
            .padding(appPadding.small),
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = text,
            style = appTypography.h6.medium,
            color = appColor.text.title
        )

        DefaultSwitch(checked = checked, enabled = enabled)
    }
}