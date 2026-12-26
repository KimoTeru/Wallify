package org.kimoteru.wallify.feature.downloads.presentation.components

import com.arkivanov.decompose.ComponentContext
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiEvent
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsContract.UiState
import org.koin.core.component.get

class DefaultDownloadsComponent(
    componentContext: ComponentContext,
    navigateBack: () -> Unit,
    private val openPhoto: (photoId: String) -> Unit
) : BaseDefaultComponent<DownloadsLogic, UiState, UiEvent, DownloadsNavigationEvent>(
    componentContext = componentContext,
    navigateBack = navigateBack
),
    DownloadsComponent {

    override val logic: DownloadsLogic = retainedLogic { get<DownloadsLogic>() }

    override fun obtainNavigateEvent(event: DownloadsNavigationEvent) {
        when (event) {
            is DownloadsNavigationEvent.OpenPhoto -> openPhoto(event.photoId)
        }
    }
}