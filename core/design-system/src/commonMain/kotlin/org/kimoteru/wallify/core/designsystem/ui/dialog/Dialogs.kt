package org.kimoteru.wallify.core.designsystem.ui.dialog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withColor
import org.kimoteru.wallify.core.designsystem.ui.button.DefaultTextIconButton
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar

/**
 * A dialog that asks to choose an action: a title, an optional description and [content], and up to three buttons.
 * A button is shown when it has both a text and a click.
 */
@Composable
fun DefaultDialog(
    modifier: Modifier = Modifier,
    title: String,
    titleStyle: TextStyle = AppTheme.typography.h4.bold,
    description: String? = null,
    onDismiss: () -> Unit,
    primaryButtonText: String? = null,
    primaryButtonColor: Color = AppTheme.color.basic.button.primary,
    isEnabledPrimaryButton: Boolean = true,
    primaryButtonTextStyle: TextStyle = AppTheme.typography.h5.semiBold.withColor(AppTheme.color.text.reversed),
    primaryButtonIcon: @Composable (() -> Unit)? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryButtonText: String? = null,
    secondaryButtonColor: Color = Color.Transparent,
    secondaryButtonEnabled: Boolean = true,
    secondaryButtonTextStyle: TextStyle = AppTheme.typography.h5.semiBold.withColor(AppTheme.color.text.subtitle),
    secondaryButtonIcon: @Composable (() -> Unit)? = null,
    onSecondaryClick: (() -> Unit)? = null,
    tertiaryButtonText: String? = null,
    tertiaryButtonColor: Color = Color.Transparent,
    tertiaryButtonEnabled: Boolean = true,
    tertiaryButtonTextStyle: TextStyle = AppTheme.typography.h5.semiBold.withColor(AppTheme.color.text.subtitle),
    tertiaryButtonIcon: @Composable (() -> Unit)? = null,
    onTertiaryClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    isVisibleCloseButton: Boolean = true,
    alignment: Alignment = Alignment.BottomCenter,
    isNeedLargePaddingPrimaryButton: Boolean = true,
    headerContent: @Composable (() -> Unit)? = null,
    content: @Composable (() -> Unit)? = null
) {
    val buttons = DialogButtonsUi(
        primary = DialogButtonUi(
            text = primaryButtonText,
            icon = primaryButtonIcon,
            isEnabled = isEnabledPrimaryButton,
            textStyle = primaryButtonTextStyle,
            color = primaryButtonColor,
            onClick = onPrimaryClick
        ),
        secondary = DialogButtonUi(
            text = secondaryButtonText,
            icon = secondaryButtonIcon,
            isEnabled = secondaryButtonEnabled,
            textStyle = secondaryButtonTextStyle,
            color = secondaryButtonColor,
            onClick = onSecondaryClick
        ),
        tertiary = DialogButtonUi(
            text = tertiaryButtonText,
            icon = tertiaryButtonIcon,
            isEnabled = tertiaryButtonEnabled,
            textStyle = tertiaryButtonTextStyle,
            color = tertiaryButtonColor,
            onClick = onTertiaryClick
        )
    )

    DefaultDialogLayout(
        modifier = modifier,
        onDismiss = onDismiss,
        isVisibleCloseButton = isVisibleCloseButton,
        alignment = alignment
    ) {
        DialogHeader(title, titleStyle, onBackClick, headerContent)

        description?.let { DialogDescription(it) }

        content?.invoke()

        DialogButtons(buttons = buttons, isNeedLargePaddingPrimaryButton = isNeedLargePaddingPrimaryButton)
    }
}

/** A dialog that tells something: a title, one or two paragraphs and the buttons of [DefaultDialog]. */
@Composable
fun DefaultDescriptionDialog(
    modifier: Modifier = Modifier,
    title: String,
    description: String,
    additionalDescription: String? = null,
    primaryButtonText: String,
    primaryButtonColor: Color = AppTheme.color.basic.primary,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String? = null,
    secondaryButtonTextStyle: TextStyle = AppTheme.typography.h5.semiBold.withColor(AppTheme.color.text.subtitle),
    onSecondaryClick: (() -> Unit)? = null,
    secondaryButtonColor: Color = Color.Transparent,
    isVisibleCloseButton: Boolean = true,
    onDismiss: () -> Unit
) {
    DefaultDialog(
        modifier = modifier,
        title = title,
        onDismiss = onDismiss,
        primaryButtonText = primaryButtonText,
        primaryButtonColor = primaryButtonColor,
        onPrimaryClick = onPrimaryClick,
        secondaryButtonText = secondaryButtonText,
        secondaryButtonTextStyle = secondaryButtonTextStyle,
        secondaryButtonColor = secondaryButtonColor,
        onSecondaryClick = onSecondaryClick,
        isVisibleCloseButton = isVisibleCloseButton,
        content = {
            DialogParagraphs(description = description, additionalDescription = additionalDescription)
        }
    )
}

/** How one button of [DefaultDialog] looks and what it does. */
private data class DialogButtonUi(
    /** The label; `null` means there is no such button. */
    val text: String?,
    /** A picture next to the label. */
    val icon: @Composable (() -> Unit)?,
    /** Whether the button answers a press. */
    val isEnabled: Boolean,
    /** The style of the label. */
    val textStyle: TextStyle,
    /** The fill of the button. */
    val color: Color,
    /** The action; `null` means there is no such button. */
    val onClick: (() -> Unit)?
)

/** The three buttons of [DefaultDialog], from the most important one. */
private data class DialogButtonsUi(
    /** The main action of the dialog. */
    val primary: DialogButtonUi,
    /** Usually the refusal. */
    val secondary: DialogButtonUi,
    /** A rare third action. */
    val tertiary: DialogButtonUi
)

/** What stands above the text of a dialog: [headerContent] and the title with its back button. */
@Composable
private fun DialogHeader(
    title: String,
    titleStyle: TextStyle,
    onBackClick: (() -> Unit)?,
    headerContent: @Composable (() -> Unit)?
) {
    val appPadding = AppTheme.padding

    headerContent?.invoke()

    DefaultTopBar(
        modifier = Modifier
            .fillMaxWidth()
            .applyIfNotNull {
                headerContent?.let {
                    padding(top = appPadding.largeSpecial)
                }
            },
        title = title,
        titleStyle = titleStyle,
        paddingValues = PaddingValues(),
        onBack = onBackClick
    )
}

/** The short explanation under the title of [DefaultDialog]. */
@Composable
private fun DialogDescription(description: String) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    Text(
        modifier = Modifier.padding(top = appPadding.small),
        text = description,
        style = appTypography.h5.medium,
        color = appColor.text.subtitle,
        textAlign = TextAlign.Center
    )
}

/** The paragraphs of [DefaultDescriptionDialog]. */
@Composable
private fun DialogParagraphs(
    description: String,
    additionalDescription: String?
) {
    val appPadding = AppTheme.padding

    DialogParagraph(text = description, topPadding = appPadding.medium)

    additionalDescription?.let {
        DialogParagraph(text = it, topPadding = appPadding.small)
    }
}

/** One centered paragraph of body text in a dialog. */
@Composable
private fun DialogParagraph(
    text: String,
    topPadding: Dp
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = Modifier.padding(top = topPadding),
        text = text,
        style = appTypography.h6.regular,
        color = appColor.text.subtitle,
        textAlign = TextAlign.Center
    )
}

/** The buttons of [DefaultDialog] one under another, with more room above the first one that is shown. */
@Composable
private fun DialogButtons(
    buttons: DialogButtonsUi,
    isNeedLargePaddingPrimaryButton: Boolean
) {
    val appPadding = AppTheme.padding

    val hasPrimaryButton = buttons.primary.text != null && buttons.primary.onClick != null

    DialogButton(
        button = buttons.primary,
        topPadding = if (isNeedLargePaddingPrimaryButton) appPadding.medium else appPadding.largeSpecial
    )

    DialogButton(
        button = buttons.secondary,
        topPadding = if (hasPrimaryButton) appPadding.small else appPadding.largeSpecial
    )

    DialogButton(button = buttons.tertiary, topPadding = appPadding.small)
}

/** One full-width button of [DefaultDialog]; without a text or a click there is no button. */
@Composable
private fun DialogButton(
    button: DialogButtonUi,
    topPadding: Dp
) {
    val text = button.text
    val onClick = button.onClick

    if (text != null && onClick != null) {
        DefaultTextIconButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPadding),
            text = text,
            icon = button.icon,
            enabled = button.isEnabled,
            textStyle = button.textStyle,
            backgroundColor = button.color,
            onClick = onClick
        )
    }
}