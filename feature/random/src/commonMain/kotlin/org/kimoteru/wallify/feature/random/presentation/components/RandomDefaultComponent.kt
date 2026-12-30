package org.kimoteru.wallify.feature.random.presentation.components

import com.arkivanov.decompose.ComponentContext
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiEvent
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract.UiState
import org.koin.core.component.get

/** The component of the random screen: keeps its logic over recreation and passes a tapped photo to the graph. */
class RandomDefaultComponent(
    componentContext: ComponentContext,
    /** Opens the screen of a photo; the graph above knows the way. */
    private val openPhoto: (photoId: String) -> Unit
) : BaseDefaultComponent<RandomLogic, UiState, UiEvent, RandomNavigationEvent>(
    componentContext = componentContext
),
    RandomComponent {

    override val logic: RandomLogic = retainedLogic { get<RandomLogic>() }

    override fun obtainNavigateEvent(event: RandomNavigationEvent) {
        when (event) {
            is RandomNavigationEvent.OpenPhoto -> openPhoto(event.photoId)
        }
    }
}