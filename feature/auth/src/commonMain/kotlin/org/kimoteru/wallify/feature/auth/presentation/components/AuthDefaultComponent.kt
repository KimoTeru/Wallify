package org.kimoteru.wallify.feature.auth.presentation.components

import com.arkivanov.decompose.ComponentContext
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiEvent
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthContract.UiState
import org.koin.core.component.get

/** The sign-in screen as the root graph creates it. */
class AuthDefaultComponent(
    componentContext: ComponentContext
) : BaseDefaultComponent<AuthLogic, UiState, UiEvent, AuthNavigationEvent>(
    componentContext = componentContext
),
    AuthComponent {

    override val logic: AuthLogic = retainedLogic { get<AuthLogic>() }

    override fun obtainNavigateEvent(event: AuthNavigationEvent) = Unit
}