package org.kimoteru.wallify.feature.settings.presentation.ui.utils

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.AppMenu
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.settings_shortcuts

/** The keys of the desktop app, in the order of its menu bar. */
@Composable
internal fun ShortcutsSection(commands: AppCommands) {
    SettingsSection(title = stringResource(Res.string.settings_shortcuts)) {
        AppMenu.entries.forEach { menu ->
            SectionCaption(text = stringResource(menu.label))

            AppCommand.entries.filter { command -> command.menu == menu }.forEach { command ->
                ShortcutRow(label = stringResource(command.label), keys = commands.shortcutOf(command))
            }
        }
    }
}

/** A command of the menu and the keys that run it. */
@Composable
private fun ShortcutRow(label: String, keys: String) {
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = appTypography.h6.medium,
            color = appColor.text.title
        )

        Text(
            modifier = Modifier
                .glassSurface(level = GlassLevel.Sub, shape = RoundedCornerShape(appCorner.small))
                .padding(horizontal = appPadding.small, vertical = appPadding.smallExtra),
            text = keys,
            style = appTypography.h7.semiBold,
            color = appColor.text.subtitle
        )
    }
}