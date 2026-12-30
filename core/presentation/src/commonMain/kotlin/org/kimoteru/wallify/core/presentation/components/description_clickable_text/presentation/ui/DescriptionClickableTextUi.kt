package org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.presentation.base.BaseContract
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextContract.UiState
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.utils.linkedText
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.utils.runLinkAt
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.legal_consent
import org.kimoteru.wallify.core.resources.generated.resources.legal_privacy_policy
import org.kimoteru.wallify.core.resources.generated.resources.legal_subscription_terms
import org.kimoteru.wallify.core.resources.generated.resources.legal_terms_of_service

/** State and events of the line about the legal documents. */
interface DescriptionClickableTextContract : BaseContract {
    /** The line has nothing to change. */
    @Immutable
    class UiState : BaseContract.UiState

    /** A press on one of the links. */
    sealed interface UiEvent : BaseContract.UiEvent {
        /** Opens the page about personal data. */
        data object NavigateOnPrivacyPolicy : UiEvent

        /** Opens the rules of use of the app. */
        data object NavigateOnTermsOfService : UiEvent

        /** Opens the conditions of the paid subscription. */
        data object NavigateOnSubscriptionPolicy : UiEvent
    }
}

/** The consent line of a sign-in, with the legal documents as links. */
@Composable
fun DescriptionClickableText(
    modifier: Modifier = Modifier,
    uiState: UiState,
    obtainEvent: (UiEvent) -> Unit,
    textColor: Color = AppTheme.color.text.reversed
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    val termsText = stringResource(Res.string.legal_terms_of_service)
    val privacyPolicyText = stringResource(Res.string.legal_privacy_policy)
    val subscriptionPolicyText = stringResource(Res.string.legal_subscription_terms)

    val fullText = stringResource(
        Res.string.legal_consent,
        termsText,
        privacyPolicyText,
        subscriptionPolicyText
    )

    val clickableLinks: Map<String, () -> Unit> = mapOf(
        termsText to { obtainEvent(UiEvent.NavigateOnTermsOfService) },
        privacyPolicyText to { obtainEvent(UiEvent.NavigateOnPrivacyPolicy) },
        subscriptionPolicyText to { obtainEvent(UiEvent.NavigateOnSubscriptionPolicy) }
    )

    val annotatedString = linkedText(
        text = fullText,
        links = clickableLinks.keys,
        textStyle = SpanStyle(color = textColor),
        linkStyle = SpanStyle(color = appColor.basic.primary, fontWeight = FontWeight.SemiBold)
    )

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(clickableLinks) {
                detectTapGestures { offset ->
                    val layout = textLayoutResult ?: return@detectTapGestures
                    clickableLinks.runLinkAt(text = fullText, position = layout.getOffsetForPosition(offset))
                }
            },
        text = annotatedString,
        style = appTypography.h6.regular.copy(textAlign = TextAlign.Center),
        onTextLayout = { textLayoutResult = it }
    )
}