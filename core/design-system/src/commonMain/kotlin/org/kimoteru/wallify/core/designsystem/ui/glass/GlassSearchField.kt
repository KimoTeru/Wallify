package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.click.debouncedClickable
import org.kimoteru.wallify.core.designsystem.ui.edit_text.rememberValueFieldState
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_clear

/** Over scrolling content use [GlassLevel.Floating], so the text stays readable. */
@Composable
fun GlassSearchField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    level: GlassLevel = GlassLevel.Standard,
    focusRequester: FocusRequester = remember { FocusRequester() },
    trailing: (@Composable () -> Unit)? = null
) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .height(appSize.control.height)
            .glassSurface(level, CircleShape)
            .padding(horizontal = appPadding.mediumSpecial),
        horizontalArrangement = Arrangement.spacedBy(appPadding.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(
            icon = AppIcons.Search,
            tint = if (level == GlassLevel.Floating) appColor.text.title else appColor.text.subtitle,
            size = appSize.icon.mediumSpecial,
            isActive = isFocused
        )

        SearchInput(
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { state -> isFocused = state.isFocused },
            value = value,
            onValueChange = onValueChange,
            hint = hint,
            level = level,
            onSearch = onSearch
        )

        if (value.isNotEmpty()) {
            ClearButton(onClear = onClear)
        }

        trailing?.invoke()
    }
}

@Composable
private fun SearchInput(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    level: GlassLevel,
    onSearch: () -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    val textStyle = appTypography.h6.medium.copy(color = appColor.text.fieldType)

    val field = rememberValueFieldState(value = value, onValueChange = onValueChange)

    BasicTextField(
        state = field.textFieldState,
        modifier = modifier,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = KeyboardActionHandler {
            field.reportTyped()
            onSearch()
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(appColor.text.title),
        decorator = TextFieldDecorator { innerTextField ->
            HintedInput(field.textFieldState, hint, level, innerTextField)
        }
    )
}

/** Inside the field, so a screen reader names the empty field by the hint. */
@Composable
private fun HintedInput(
    state: TextFieldState,
    hint: String,
    level: GlassLevel,
    innerTextField: @Composable () -> Unit
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Box(modifier = Modifier.fillMaxWidth()) {
        if (state.text.isEmpty()) {
            Text(
                text = hint,
                style = appTypography.h6.medium,
                // The usual hint is too pale for a translucent field over a light photo.
                color = if (level == GlassLevel.Floating) appColor.text.title else appColor.text.fieldHint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        innerTextField()
    }
}

@Composable
private fun ClearButton(onClear: () -> Unit) {
    val appSize = AppTheme.size
    val appColor = AppTheme.color

    AppIcon(
        modifier = Modifier
            .clip(CircleShape)
            .debouncedClickable(role = Role.Button, onClick = onClear),
        icon = AppIcons.Close,
        contentDescription = stringResource(Res.string.common_clear),
        tint = appColor.text.subtitle,
        size = appSize.icon.mediumSpecial
    )
}