package org.kimoteru.wallify.core.designsystem.ui.edit_text

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * A field that follows [value] and reports what is typed to [onValueChange].
 *
 * While [isHeld], a non-empty [value] waits: replacing the text under the keyboard would reset it.
 */
@Composable
internal fun rememberValueFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    isHeld: Boolean = false
): ValueFieldState {
    val state = rememberTextFieldState(value)
    val report = rememberUpdatedState(onValueChange)
    val field = remember(state) { ValueFieldState(state, report) }

    LaunchedEffect(field) {
        snapshotFlow { state.text.toString() }.collect {
            field.reportTyped()
        }
    }

    LaunchedEffect(value, isHeld) {
        val canReplace = !isHeld || value.isEmpty()

        if (canReplace) field.follow(value)
    }

    return field
}

internal class ValueFieldState(
    val textFieldState: TextFieldState,
    private val onValueChange: State<(String) -> Unit>
) {

    private val echo = FieldEcho(textFieldState.text.toString())

    /** The flow reports a frame later, so what must not overtake the text calls this first. */
    fun reportTyped() {
        val typed = textFieldState.text.toString()

        if (echo.isNews(typed)) onValueChange.value(typed)
    }

    fun follow(value: String) {
        if (echo.isFromOutside(value)) textFieldState.setTextAndPlaceCursorAtEnd(value)
    }
}

/** A value may come back after newer text is typed, so every reported text is awaited, not only the last one. */
private class FieldEcho(private var agreedText: String) {

    private val awaitedTexts = mutableListOf<String>()

    fun isNews(text: String): Boolean {
        val isNews = text != (awaitedTexts.lastOrNull() ?: agreedText)

        if (isNews) awaitedTexts.add(text)

        return isNews
    }

    fun isFromOutside(value: String): Boolean {
        val echoIndex = awaitedTexts.indexOf(value)
        val isEcho = echoIndex >= 0
        val isFromOutside = !isEcho && value != agreedText

        if (isEcho) awaitedTexts.subList(0, echoIndex + 1).clear()
        if (isFromOutside) awaitedTexts.clear()
        if (isEcho || isFromOutside) agreedText = value

        return isFromOutside
    }
}