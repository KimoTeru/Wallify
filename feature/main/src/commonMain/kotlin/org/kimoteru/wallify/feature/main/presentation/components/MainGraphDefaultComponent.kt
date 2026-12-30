package org.kimoteru.wallify.feature.main.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionsDefaultComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedDefaultComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent.Child
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileDefaultComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileArgs
import org.kimoteru.wallify.feature.random.presentation.components.RandomDefaultComponent
import org.kimoteru.wallify.feature.settings.presentation.components.SettingsDefaultComponent
import org.kimoteru.wallify.feature.topics.presentation.components.TopicsDefaultComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent as TopicsUiEvent
import org.koin.core.component.get

/** Photos, collections and authors are opened by the root graph, which puts them over the whole navigation. */
class MainGraphDefaultComponent(
    componentContext: ComponentContext,
    private val openPhoto: (card: PhotoCardUi) -> Unit,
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

    private fun createFeed(context: ComponentContext): Child = Child.Feed(
        FeedDefaultComponent(
            componentContext = context,
            openPhoto = openPhoto,
            openCollection = openCollection,
            openProfile = openProfile,
            openTopic = ::openTopic
        )
    )

    private fun createTopics(context: ComponentContext): Child =
        Child.Topics(TopicsDefaultComponent(componentContext = context, openPhoto = openPhoto))

    private fun createCollections(context: ComponentContext): Child =
        Child.Collections(CollectionsDefaultComponent(componentContext = context, openCollection = openCollection))

    private fun createRandom(context: ComponentContext): Child =
        Child.Random(RandomDefaultComponent(componentContext = context, openPhoto = openPhoto))

    private fun createStudio(context: ComponentContext): Child = Child.Studio(
        ProfileDefaultComponent(
            componentContext = context,
            args = ProfileArgs.CurrentUser,
            // A tab has no way back.
            navigateBack = null,
            openPhoto = openPhoto,
            openCollection = openCollection
        )
    )

    private fun createSettings(context: ComponentContext): Child =
        Child.Settings(SettingsDefaultComponent(componentContext = context, openDownloads = openDownloads))

    private fun openTopic(slug: String) {
        navigation.bringToFront(Config.Topics)
        // The stack switches at once, so the tab of the topics is already there.
        (stack.value.active.instance as? Child.Topics)
            ?.component
            ?.obtainUiEvent(TopicsUiEvent.SelectTopic(slug))
    }

    private fun Tab.toConfig(): Config = when (this) {
        Tab.Feed -> Config.Feed
        Tab.Topics -> Config.Topics
        Tab.Collections -> Config.Collections
        Tab.Random -> Config.Random
        Tab.Studio -> Config.Studio
        Tab.Settings -> Config.Settings
    }

    @Serializable
    sealed interface Config : BaseNavigationConfig {

        @Serializable
        data object Feed : Config

        @Serializable
        data object Topics : Config

        @Serializable
        data object Collections : Config

        @Serializable
        data object Random : Config

        @Serializable
        data object Studio : Config

        @Serializable
        data object Settings : Config
    }
}