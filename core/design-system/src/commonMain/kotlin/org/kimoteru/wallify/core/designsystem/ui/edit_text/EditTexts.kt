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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import org.kimoteru.wallify.core.common.constants.Constants
import org.kimoteru.wallify.core.common.extensions.isOne
import org.kimoteru.wallify.core.common.extensions.times2
import org.kimoteru.wallify.core.designsystem.extensions.times2
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** The text field of the app: a hint, optional icons at the sides and a limit of length. */
@Composable
fun DefaultTextField(
    modifier: Modifier = Modifier,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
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
    keyboardActions: KeyboardActions = KeyboardActions(),
    paddingValues: PaddingValues = PaddingValues(
        start = AppTheme.padding.small, end = AppTheme.padding.smallSpecial,
        top = AppTheme.padding.medium, bottom = AppTheme.padding.medium
    ),
    visualTransformation: VisualTransformation = VisualTransformation.None,
    filterInput: (TextFieldValue) -> TextFieldValue = { it }
) {
    val appColor = AppTheme.color
    var isFocused by rememberSaveable { mutableStateOf(false) }
    var localValue by rememberFieldValue(value, isFocused)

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
            value = localValue,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            onValueChange = { new ->
                val applied = filterInput(new).limitTo(maxLength)
                localValue = applied
                onValueChange(applied)
            },
            enabled = enabled,
            maxLines = maxLines,
            minLines = minLines,
            visualTransformation = visualTransformation,
            textStyle = textStyle,
            decorationBox = { innerTextField ->
                FieldDecoration(localValue.text.isEmpty(), hint, textStyle, innerTextField)
            },
            cursorBrush = SolidColor(appColor.text.title)
        )

        icons?.invoke(this)
    }
}

/** The background of the field with the row of its parts; a field of one line has a fixed height. */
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

/** The value cut to [max] characters, with the cursor at its end if it had to be cut. */
private fun TextFieldValue.limitTo(max: Int): TextFieldValue {
    val shortened = text.take(max)

    return if (text.length <= max) {
        this
    } else {
        copy(text = shortened, selection = TextRange(shortened.length), composition = null)
    }
}

/**
 * The text the field holds itself. [value] from outside does not replace it while the field [isFocused]: that would
 * reset the keyboard.
 */
@Composable
private fun rememberFieldValue(
    value: TextFieldValue,
    isFocused: Boolean
): MutableState<TextFieldValue> {
    val fieldValue = rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(value) }

    LaunchedEffect(value.text, isFocused) {
        val canReplace = !isFocused || value.text.isEmpty()

        if (canReplace && value.text != fieldValue.value.text) {
            fieldValue.value = value.copy(composition = null)
        }
    }

    return fieldValue
}

/** The content of the field: the typed text, with [hint] under it while there is none. */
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