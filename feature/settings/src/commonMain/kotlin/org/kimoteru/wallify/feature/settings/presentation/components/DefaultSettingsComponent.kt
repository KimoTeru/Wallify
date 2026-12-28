package org.kimoteru.wallify.feature.settings.presentation.components

import com.arkivanov.decompose.ComponentContext
import org.kimoteru.wallify.core.presentation.base.BaseDefaultComponent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiEvent
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsContract.UiState
import org.koin.core.component.get

class DefaultSettingsComponent(
    componentContext: ComponentContext,
    private val openDownloads: () -> Unit
) : BaseDefaultComponent<SettingsLogic, UiState, UiEvent, SettingsNavigationEvent>(
    componentContext = componentContext
),
    SettingsComponent {

    override val logic: SettingsLogic = retainedLogic { get<SettingsLogic>() }

    override fun obtainNavigateEvent(event: SettingsNavigationEvent) {
        when (event) {
            is SettingsNavigationEvent.OpenDownloads -> openDownloads()
        }
    }
}