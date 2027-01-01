package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_color
import org.kimoteru.wallify.core.resources.generated.resources.photo_date
import org.kimoteru.wallify.core.resources.generated.resources.photo_months

@Composable
internal fun DetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        paddingValues = PaddingValues(appPadding.medium)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(appPadding.medium)) {
            Text(text = title, style = appTypography.h5.bold, color = appColor.text.title)

            content()
        }
    }
}

/** With a large font or in a narrow panel the value goes under its label. */
@Composable
internal fun DetailRow(
    label: String,
    value: String,
    leading: @Composable () -> Unit = {}
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.padding(end = appPadding.medium),
            text = label,
            style = appTypography.h6.regular,
            color = appColor.text.subtitle
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            leading()

            Text(text = value, style = appTypography.h6.semiBold, color = appColor.text.title)
        }
    }
}

@Composable
internal fun PhotoFact(
    icon: @Composable () -> Unit,
    label: String,
    value: String
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()

        Column {
            Text(text = value, style = appTypography.h5.semiBold, color = appColor.text.title)
            Text(text = label, style = appTypography.h7.regular, color = appColor.text.subtitle)
        }
    }
}

@Composable
internal fun DateRow(label: String, date: String?) {
    val day = date?.toPhotoDate()

    if (day != null) {
        // The names of the months may not be read yet on the first frame.
        val month = stringArrayResource(Res.array.photo_months).getOrElse(day.month - 1) { String.Empty }

        DetailRow(label = label, value = stringResource(Res.string.photo_date, day.day, month, day.year))
    }
}

@Composable
internal fun ColorRow(name: String, color: Color) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appBorderWidth = AppTheme.borderWidth

    DetailRow(label = stringResource(Res.string.photo_color), value = name.uppercase()) {
        Box(
            modifier = Modifier
                .padding(end = appPadding.small)
                .size(appSize.icon.mediumSpecial)
                .background(color, CircleShape)
                // A dark color would be lost on the dark card.
                .border(appBorderWidth.small, appColor.text.subtitle, CircleShape)
        )
    }
}