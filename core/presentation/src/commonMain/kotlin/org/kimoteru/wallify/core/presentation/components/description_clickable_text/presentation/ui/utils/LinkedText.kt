package org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/** [text] in [textStyle] with every one of [links] marked by [linkStyle]. */
internal fun linkedText(
    text: String,
    links: Set<String>,
    textStyle: SpanStyle,
    linkStyle: SpanStyle
): AnnotatedString = buildAnnotatedString {
    withStyle(textStyle) {
        append(text)
    }
    links.forEach { link ->
        val start = text.indexOf(link)
        if (start >= 0) addStyle(style = linkStyle, start = start, end = start + link.length)
    }
}

/** Runs the action of the link of [text] that stands at [position], if there is one. */
internal fun Map<String, () -> Unit>.runLinkAt(text: String, position: Int) {
    forEach { (link, action) ->
        val start = text.indexOf(link)
        val isPressed = start >= 0 && position in start until start + link.length
        if (isPressed) action()
    }
}