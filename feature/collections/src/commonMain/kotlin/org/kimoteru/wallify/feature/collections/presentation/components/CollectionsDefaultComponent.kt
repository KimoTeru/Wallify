package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsContract.UiState
import org.koin.core.component.get

/** The collections tab: keeps its logic and passes a tapped collection to the graph above. */
class CollectionsDefaultComponent(
    componentContext: ComponentContext,
    private val openCollection: (collectionId: String) -> Unit
) : BaseDefaultComponent<CollectionsLogic, UiState, UiEvent, CollectionsNavigationEvent>(
    componentContext = componentContext
),
    CollectionsComponent {

    override val logic: CollectionsLogic = retainedLogic { get<CollectionsLogic>() }

    override val collections: Flow<PagingData<CollectionCardUi>> = logic.collections

    override fun obtainNavigateEvent(event: CollectionsNavigationEvent) {
        when (event) {
            is CollectionsNavigationEvent.OpenCollection -> openCollection(event.collectionId)
        }
    }
}