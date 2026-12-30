package org.kimoteru.wallify.feature.root.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.core.presentation.commands.CommandHandler
import org.kimoteru.wallify.core.presentation.commands.LocalAppCommands
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent

@Composable
internal fun RootCommands(component: RootGraphComponent) {
    val commands = LocalAppCommands.current ?: return
    val stack by component.stack.subscribeAsState()

    CommandHandler {
        if (stack.items.first().instance is Child.Main) {
            Tab.entries.forEach { tab ->
                on(tab.command) { component.obtainUiEvent(UiEvent.OpenTab(tab)) }
            }
            // The search field is on the tab of the feed: it takes the focus as soon as the tab is open.
            on(AppCommand.Search) {
                commands.runWhenOpened(AppCommand.Search)
                component.obtainUiEvent(UiEvent.OpenTab(Tab.Feed))
            }
            on(AppCommand.Downloads) { component.obtainUiEvent(UiEvent.OpenDownloads) }
        }

        if (stack.backStack.isNotEmpty()) on(AppCommand.Back) { component.onBackClicked() }
    }
}

private val Tab.command: AppCommand
    get() = when (this) {
        Tab.Feed -> AppCommand.Feed
        Tab.Topics -> AppCommand.Topics
        Tab.Collections -> AppCommand.Collections
        Tab.Random -> AppCommand.Random
        Tab.Studio -> AppCommand.Studio
        Tab.Settings -> AppCommand.Settings
    }