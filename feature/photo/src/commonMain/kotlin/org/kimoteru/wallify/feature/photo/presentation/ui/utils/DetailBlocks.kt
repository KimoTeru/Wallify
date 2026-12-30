package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassCard
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_color
import org.kimoteru.wallify.core.resources.generated.resources.photo_date
import org.kimoteru.wallify.core.resources.generated.resources.photo_months

/** One card of the panel: a title and what belongs to it. */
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

/** A line of a table; [leading] stands before the value. */
@Composable
internal fun DetailRow(
    label: String,
    value: String,
    leading: @Composable () -> Unit = {}
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(end = appPadding.medium),
            text = label,
            style = appTypography.h6.regular,
            color = appColor.text.subtitle
        )

        leading()

        Text(text = value, style = appTypography.h6.semiBold, color = appColor.text.title)
    }
}

/** A fact that stands out: an icon, the value in large letters and what it is under it. */
@Composable
internal fun PhotoFact(
    icon: ImageVector,
    label: String,
    value: String
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon = icon, tint = appColor.text.subtitle, size = appSize.icon.medium)

        Column {
            Text(text = value, style = appTypography.h5.semiBold, color = appColor.text.title)
            Text(text = label, style = appTypography.h7.regular, color = appColor.text.subtitle)
        }
    }
}

/** A line with a day; nothing if [date] is absent or is not a date. */
@Composable
internal fun DateRow(label: String, date: String?) {
    val day = date?.toPhotoDate()

    if (day != null) {
        // The names of the months may not be read yet on the first frame.
        val month = stringArrayResource(Res.array.photo_months).getOrElse(day.month - 1) { String.Empty }

        DetailRow(label = label, value = stringResource(Res.string.photo_date, day.day, month, day.year))
    }
}

/** The main color of the photo: its sample and its code [name]. */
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