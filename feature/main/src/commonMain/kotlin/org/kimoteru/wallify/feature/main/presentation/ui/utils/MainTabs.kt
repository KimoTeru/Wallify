package org.kimoteru.wallify.feature.main.presentation.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionsUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.random.presentation.ui.RandomUi
import org.kimoteru.wallify.feature.settings.presentation.ui.SettingsUi
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsUi

/** The screen of the chosen tab; a new one opens from the place of [lastPress]. */
@Composable
internal fun MainTabs(
    modifier: Modifier = Modifier,
    stack: Value<ChildStack<*, Child>>,
    lastPress: LastPress
) {
    Children(
        stack = stack,
        animation = rememberTabTransition(lastPress),
        modifier = modifier
    ) { child ->
        // The feed tells it itself, when its photos are here; the app may be restored on another tab.
        if (child.instance !is Child.Feed) ReportContentShown { true }

        TabScreen(child = child.instance)
    }
}

/** The screen that belongs to the component of a tab. */
@Composable
private fun TabScreen(child: Child) {
    when (child) {
        is Child.Feed -> FeedUi(component = child.component)
        is Child.Topics -> TopicsUi(component = child.component)
        is Child.Collections -> CollectionsUi(component = child.component)
        is Child.Random -> RandomUi(component = child.component)
        is Child.Studio -> ProfileUi(component = child.component)
        is Child.Settings -> SettingsUi(component = child.component)
    }
}