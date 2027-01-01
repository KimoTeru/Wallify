package org.kimoteru.wallify.feature.main.presentation.ui.utils

import org.kimoteru.wallify.core.presentation.commands.AppCommand
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab

internal val Tab.command: AppCommand
    get() = when (this) {
        Tab.Feed -> AppCommand.Feed
        Tab.Topics -> AppCommand.Topics
        Tab.Collections -> AppCommand.Collections
        Tab.Random -> AppCommand.Random
        Tab.Studio -> AppCommand.Studio
        Tab.Settings -> AppCommand.Settings
    }