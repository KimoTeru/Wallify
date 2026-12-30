package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSlider
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_description
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_reset
import org.kimoteru.wallify.core.resources.generated.resources.settings_glass_sample
import org.kimoteru.wallify.core.resources.generated.resources.settings_percent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState

/** The kind of the glass, its strengths and a sample that shows every change at once. */
@Composable
internal fun GlassSection(
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit
) {
    SettingsSection(title = stringResource(Res.string.settings_glass)) {
        GlassSample()

        if (uiState.glassModes.size > 1) {
            GlassSegmentedControl(
                modifier = Modifier.fillMaxWidth(),
                options = uiState.glassModes.map { mode -> stringResource(mode.label) },
                selectedIndex = uiState.glassModes.indexOf(uiState.glassMode),
                onSelect = { index -> obtainEvent(UiEvent.SelectGlass(uiState.glassModes[index])) }
            )
        }

        uiState.glassParameters.forEach { parameter ->
            GlassSlider(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(parameter.label),
                percent = parameter.percentOf(uiState.glass),
                percentText = { percent -> stringResource(Res.string.settings_percent, percent) },
                onChange = { percent -> obtainEvent(UiEvent.ChangeGlass(parameter, percent)) }
            )
        }

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.settings_glass_reset),
            icon = AppIcons.Refresh,
            enabled = uiState.canResetGlass,
            onClick = { obtainEvent(UiEvent.ResetGlass) }
        )

        SectionNote(text = stringResource(Res.string.settings_glass_description))
    }
}

/** A capsule of the glass over stripes: their straight edges show the refraction and the blur better than a photo. */
@Composable
private fun GlassSample() {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    GlassBackdrop(
        modifier = Modifier
            .fillMaxWidth()
            .height(appSize.showcase.collection.height)
            .clip(RoundedCornerShape(appCorner.small)),
        backdrop = { Stripes() }
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .height(appSize.navigation.dockHeight)
                .glassSurface(GlassLevel.Frosted, CircleShape)
                .padding(horizontal = appPadding.largeSpecial),
            horizontalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(icon = AppIcons.AutoAwesome, tint = appColor.basic.primary, size = appSize.icon.medium)

            Text(
                text = stringResource(Res.string.settings_glass_sample),
                style = appTypography.h6.semiBold,
                color = appColor.text.title
            )
        }
    }
}

/** Upright stripes of contrasting colors behind the sample of the glass. */
@Composable
private fun BoxScope.Stripes() {
    val appPhotoColor = AppTheme.color.photo

    Row(modifier = Modifier.fillMaxSize()) {
        listOf(
            appPhotoColor.blue,
            appPhotoColor.white,
            appPhotoColor.teal,
            appPhotoColor.black,
            appPhotoColor.yellow,
            appPhotoColor.orange,
            appPhotoColor.magenta,
            appPhotoColor.white,
            appPhotoColor.purple
        ).forEach { color ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}