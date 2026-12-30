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

/** What the menu bar and the keys do on any screen of the signed-in user: the tabs, the search and the way back. */
@Composable
internal fun RootCommands(component: RootGraphComponent) {
    val commands = LocalAppCommands.current ?: return
    val stack by component.stack.subscribeAsState()
    val hasTabs = stack.items.first().instance is Child.Main

    Tab.entries.forEach { tab ->
        CommandHandler(tab.command, isEnabled = hasTabs, isFallback = true) {
            component.obtainUiEvent(UiEvent.OpenTab(tab))
        }
    }

    // The search field is on the tab of the feed: it takes the focus as soon as the tab is open.
    CommandHandler(AppCommand.Search, isEnabled = hasTabs, isFallback = true) {
        commands.runWhenOpened(AppCommand.Search)
        component.obtainUiEvent(UiEvent.OpenTab(Tab.Feed))
    }

    CommandHandler(AppCommand.Downloads, isEnabled = hasTabs, isFallback = true) {
        component.obtainUiEvent(UiEvent.OpenDownloads)
    }

    CommandHandler(AppCommand.Back, isEnabled = stack.backStack.isNotEmpty(), isFallback = true) {
        component.onBackClicked()
    }
}

/** The command of the menu and the keys that opens this tab. */
private val Tab.command: AppCommand
    get() = when (this) {
        Tab.Feed -> AppCommand.Feed
        Tab.Topics -> AppCommand.Topics
        Tab.Collections -> AppCommand.Collections
        Tab.Random -> AppCommand.Random
        Tab.Studio -> AppCommand.Studio
        Tab.Settings -> AppCommand.Settings
    }