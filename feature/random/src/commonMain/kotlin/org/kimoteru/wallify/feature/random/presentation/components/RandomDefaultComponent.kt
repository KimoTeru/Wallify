package org.kimoteru.wallify.feature.random.presentation.components

import com.arkivanov.decompose.ComponentContext
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState
import org.koin.core.component.get

class RandomDefaultComponent(
    componentContext: ComponentContext,
    private val openPhoto: (card: PhotoCardUi) -> Unit
) : BaseDefaultComponent<RandomLogic, UiState, UiEvent, RandomNavigationEvent>(
    componentContext = componentContext
),
    RandomComponent {

    override val logic: RandomLogic = retainedLogic { get<RandomLogic>() }

    override fun obtainNavigateEvent(event: RandomNavigationEvent) {
        when (event) {
            is RandomNavigationEvent.OpenPhoto -> openPhoto(event.card)
        }
    }
}