package org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.kimoteru.wallify.core.presentation.base.BaseComponentLogic
import org.kimoteru.wallify.core.presentation.base.BaseNavigationEvent
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextContract.UiEvent
import org.kimoteru.wallify.core.presentation.components.description_clickable_text.presentation.ui.DescriptionClickableTextContract.UiState
import org.koin.core.annotation.Factory
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** A new logic of the consent line for the screen that shows it. */
fun KoinComponent.getDescriptionClickableTextLogic(): DescriptionClickableTextLogic {
    return get { parametersOf() }
}

/** Turns a press on a link of the consent line into the document to open. */
@Factory
class DescriptionClickableTextLogic :
    BaseComponentLogic<UiState, UiEvent, DescriptionClickableTextNavigationEvent>() {

    override val uiState: StateFlow<UiState>
        field = MutableStateFlow(UiState())

    override fun obtainUiEvent(event: UiEvent) {
        when (event) {
            is UiEvent.NavigateOnPrivacyPolicy -> navigate(
                DescriptionClickableTextNavigationEvent.PrivacyPolicy
            )

            is UiEvent.NavigateOnTermsOfService -> navigate(
                DescriptionClickableTextNavigationEvent.TermsOfService
            )

            is UiEvent.NavigateOnSubscriptionPolicy -> navigate(
                DescriptionClickableTextNavigationEvent.SubscriptionPolicy
            )
        }
    }
}

/** The legal document to open. */
sealed interface DescriptionClickableTextNavigationEvent : BaseNavigationEvent {
    /** How personal data is kept. */
    data object PrivacyPolicy : DescriptionClickableTextNavigationEvent

    /** The rules of use. */
    data object TermsOfService : DescriptionClickableTextNavigationEvent

    /** The rules of the paid subscription. */
    data object SubscriptionPolicy : DescriptionClickableTextNavigationEvent
}