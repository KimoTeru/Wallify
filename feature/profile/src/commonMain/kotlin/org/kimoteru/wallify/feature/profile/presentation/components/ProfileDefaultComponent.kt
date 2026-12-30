package org.kimoteru.wallify.feature.profile.presentation.components

import androidx.paging.PagingData
import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.flow.Flow
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileArgs
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiState
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

class ProfileDefaultComponent(
    componentContext: ComponentContext,
    args: ProfileArgs,
    navigateBack: (() -> Unit)?,
    private val openPhoto: (photoId: String) -> Unit,
    private val openCollection: (collectionId: String) -> Unit
) : BaseDefaultComponent<ProfileLogic, UiState, UiEvent, ProfileNavigationEvent>(
    componentContext = componentContext,
    navigateBack = navigateBack
),
    ProfileComponent {

    override val logic: ProfileLogic = retainedLogic { get<ProfileLogic> { parametersOf(args) } }

    override val canNavigateBack: Boolean = navigateBack != null

    override val photos: Flow<PagingData<PhotoCardUi>> = logic.photos

    override val collections: Flow<PagingData<CollectionCardUi>> = logic.collections

    override fun obtainNavigateEvent(event: ProfileNavigationEvent) {
        when (event) {
            is ProfileNavigationEvent.OpenPhoto -> openPhoto(event.photoId)
            is ProfileNavigationEvent.OpenCollection -> openCollection(event.collectionId)
        }
    }
}