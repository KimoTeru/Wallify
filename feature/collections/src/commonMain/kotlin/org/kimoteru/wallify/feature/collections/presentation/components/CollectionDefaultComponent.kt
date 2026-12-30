package org.kimoteru.wallify.feature.collections.presentation.components

import androidx.paging.PagingData
import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiEvent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract.UiState
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** The screen of one collection: keeps its logic and passes the presses that lead away to the graph above. */
class CollectionDefaultComponent(
    componentContext: ComponentContext,
    collectionId: String,
    navigateBack: () -> Unit,
    private val close: () -> Unit,
    private val openPhoto: (photoId: String) -> Unit,
    private val openCollection: (collectionId: String) -> Unit,
    private val openProfile: (username: String) -> Unit
) : BaseDefaultComponent<CollectionLogic, UiState, UiEvent, CollectionNavigationEvent>(
    componentContext = componentContext,
    navigateBack = navigateBack
),
    CollectionComponent {

    override val logic: CollectionLogic = retainedLogic { get<CollectionLogic> { parametersOf(collectionId) } }

    override val photos: Flow<PagingData<PhotoCardUi>> = logic.photos

    override fun obtainNavigateEvent(event: CollectionNavigationEvent) {
        when (event) {
            is CollectionNavigationEvent.Close -> close()
            is CollectionNavigationEvent.OpenPhoto -> openPhoto(event.photoId)
            is CollectionNavigationEvent.OpenCollection -> openCollection(event.collectionId)
            is CollectionNavigationEvent.OpenProfile -> openProfile(event.username)
        }
    }
}