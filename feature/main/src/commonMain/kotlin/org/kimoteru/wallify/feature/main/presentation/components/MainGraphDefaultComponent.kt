package org.kimoteru.wallify.feature.main.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsDefaultComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedDefaultComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileDefaultComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.random.presentation.components.RandomDefaultComponent
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsDefaultComponent
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsDefaultComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent as TopicsUiEvent
import org.koin.core.component.get

/**
 * The screens of the signed-in user behind one navigation: feed, curated topics, collections, random photos, the user's
 * own profile and the settings. The tabs keep their state while the user switches between them; opening a photo, a
 * collection or an author is left to the root graph, which puts it over the whole navigation.
 */
class MainGraphDefaultComponent(
    componentContext: ComponentContext,
    private val openPhoto: (photoId: String) -> Unit,
    private val openCollection: (collectionId: String) -> Unit,
    private val openProfile: (username: String) -> Unit,
    private val openDownloads: () -> Unit
) : BaseNavigationDefaultComponentCore<
    Child,
    MainGraphDefaultComponent.Config,
    MainGraphLogic,
    UiState,
    UiEvent,
    MainGraphNavigationEvent,
    Nothing
    >(
    componentContext = componentContext
),
    MainGraphComponent {

    override val stack: Value<ChildStack<*, Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = Config.Feed,
            childFactory = ::child
        )

    override val logic: MainGraphLogic = retainedLogic { get<MainGraphLogic>() }

    /** Back from any tab but the start one leads to the start tab, not through the history of the switches. */
    private val backToFeedCallback = BackCallback(isEnabled = false) {
        navigation.bringToFront(Config.Feed)
    }

    init {
        backHandler.register(backToFeedCallback)

        stack.subscribe { state ->
            backToFeedCallback.isEnabled = state.active.configuration !is Config.Feed
            logic.updateShownTab(state.active.instance.toTab())
        }
    }

    override fun obtainNavigateEvent(event: MainGraphNavigationEvent) {
        when (event) {
            is MainGraphNavigationEvent.SelectTab -> navigation.bringToFront(event.tab.toConfig())
        }
    }

    override fun child(
        config: Config,
        componentContext: ComponentContext
    ): Child = when (config) {
        is Config.Feed -> createFeed(componentContext)
        is Config.Topics -> createTopics(componentContext)
        is Config.Collections -> createCollections(componentContext)
        is Config.Random -> createRandom(componentContext)
        is Config.Studio -> createStudio(componentContext)
        is Config.Settings -> createSettings(componentContext)
    }

    /** The feed, which also sends the user to the tab of a topic. */
    private fun createFeed(context: ComponentContext): Child = Child.Feed(
        FeedDefaultComponent(
            componentContext = context,
            openPhoto = openPhoto,
            openCollection = openCollection,
            openProfile = openProfile,
            openTopic = ::openTopic
        )
    )

    /** The curated topics. */
    private fun createTopics(context: ComponentContext): Child =
        Child.Topics(TopicsDefaultComponent(componentContext = context, openPhoto = openPhoto))

    /** The collections. */
    private fun createCollections(context: ComponentContext): Child =
        Child.Collections(CollectionsDefaultComponent(componentContext = context, openCollection = openCollection))

    /** The random photos. */
    private fun createRandom(context: ComponentContext): Child =
        Child.Random(RandomDefaultComponent(componentContext = context, openPhoto = openPhoto))

    /** The profile of the signed-in user; as a tab it has no way back. */
    private fun createStudio(context: ComponentContext): Child = Child.Studio(
        ProfileDefaultComponent(
            componentContext = context,
            target = ProfileTarget.CurrentUser,
            navigateBack = null,
            openPhoto = openPhoto,
            openCollection = openCollection
        )
    )

    /** The settings. */
    private fun createSettings(context: ComponentContext): Child =
        Child.Settings(SettingsDefaultComponent(componentContext = context, openDownloads = openDownloads))

    /** The tab of the topics opens with the tapped one chosen; the stack switches at once, so it is already there. */
    private fun openTopic(slug: String) {
        navigation.bringToFront(Config.Topics)
        (stack.value.active.instance as? Child.Topics)
            ?.component
            ?.obtainUiEvent(TopicsUiEvent.SelectTopic(slug))
    }

    /** The configuration of the stack that shows this tab. */
    private fun Tab.toConfig(): Config = when (this) {
        Tab.Feed -> Config.Feed
        Tab.Topics -> Config.Topics
        Tab.Collections -> Config.Collections
        Tab.Random -> Config.Random
        Tab.Studio -> Config.Studio
        Tab.Settings -> Config.Settings
    }

    /** What the stack saves about a tab to create its screen again. */
    @Serializable
    sealed interface Config : BaseNavigationConfig {

        /** The feed, the start tab. */
        @Serializable
        data object Feed : Config

        /** The curated topics. */
        @Serializable
        data object Topics : Config

        /** The collections. */
        @Serializable
        data object Collections : Config

        /** The random photos. */
        @Serializable
        data object Random : Config

        /** The user's own profile. */
        @Serializable
        data object Studio : Config

        /** The settings. */
        @Serializable
        data object Settings : Config
    }
}