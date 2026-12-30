package org.kimoteru.wallify.core.designsystem.ui.edit_text

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import org.kimoteru.wallify.core.common.constants.Constants
import org.kimoteru.wallify.core.common.extensions.isOne
import org.kimoteru.wallify.core.common.extensions.times2
import org.kimoteru.wallify.core.designsystem.extensions.times2
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

@Composable
fun DefaultTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    minLines: Int = Constants.DEFAULT_TEXT_FIELD_MIN_LINES,
    maxLines: Int = Constants.DEFAULT_TEXT_FIELD_MAX_LINES,
    maxLength: Int = Int.MAX_VALUE,
    textStyle: TextStyle = AppTheme.typography.h5.regular,
    backgroundColor: Color = AppTheme.color.basic.card.basic,
    shape: RoundedCornerShape = CircleShape,
    icons: @Composable (RowScope.() -> Unit)? = null,
    leadingIcon: @Composable (RowScope.() -> Unit)? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Unspecified),
    onKeyboardAction: KeyboardActionHandler? = null,
    paddingValues: PaddingValues = PaddingValues(
        start = AppTheme.padding.small, end = AppTheme.padding.smallSpecial,
        top = AppTheme.padding.medium, bottom = AppTheme.padding.medium
    ),
    outputTransformation: OutputTransformation? = null,
    inputTransformation: InputTransformation = InputTransformation
) {
    val appColor = AppTheme.color
    var isFocused by rememberSaveable { mutableStateOf(false) }
    // While the field is focused a value from outside only clears it.
    val field = rememberValueFieldState(value = value, onValueChange = onValueChange, isHeld = isFocused)
    val reportingAction = onKeyboardAction?.let { action ->
        KeyboardActionHandler { performDefaultAction ->
            field.reportTyped()
            action.onKeyboardAction(performDefaultAction)
        }
    }

    FieldSurface(
        modifier = modifier,
        shape = shape,
        backgroundColor = backgroundColor,
        isSingleLine = maxLines.isOne
    ) {
        leadingIcon?.invoke(this)

        BasicTextField(
            modifier = Modifier
                .weight(1f)
                .padding(paddingValues)
                .onFocusChanged { isFocused = it.isFocused || it.hasFocus },
            state = field.textFieldState,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = reportingAction,
            inputTransformation = inputTransformation.maxLengthTrim(maxLength),
            enabled = enabled,
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines),
            outputTransformation = outputTransformation,
            textStyle = textStyle,
            decorator = TextFieldDecorator { innerTextField ->
                FieldDecoration(field.textFieldState.text.isEmpty(), hint, textStyle, innerTextField)
            },
            cursorBrush = SolidColor(appColor.text.title)
        )

        icons?.invoke(this)
    }
}

@Composable
private fun FieldSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    backgroundColor: Color,
    isSingleLine: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = appPadding.small)
                .applyIf(isSingleLine) {
                    height(appSize.icon.medium + appPadding.medium.times2)
                },
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun FieldDecoration(
    isEmpty: Boolean,
    hint: String,
    textStyle: TextStyle,
    innerTextField: @Composable () -> Unit
) {
    val appColor = AppTheme.color

    if (isEmpty) {
        Text(
            text = hint,
            style = textStyle.copy(color = appColor.text.subtitle)
        )
    }
    innerTextField()
}