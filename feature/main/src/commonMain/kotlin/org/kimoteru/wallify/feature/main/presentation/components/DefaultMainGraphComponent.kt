package org.kimoteru.wallify.feature.main.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.feature.collections.presentation.components.DefaultCollectionsComponent
import org.kimoteru.wallify.feature.feed.presentation.components.DefaultFeedComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiState
import org.kimoteru.wallify.feature.profile.presentation.components.DefaultProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.random.presentation.components.DefaultRandomComponent
import org.kimoteru.wallify.feature.settings.presentation.components.DefaultSettingsComponent
import org.kimoteru.wallify.feature.topics.presentation.components.DefaultTopicsComponent
import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract
import org.koin.core.component.get

/**
 * The screens of the signed-in user behind one navigation: feed, curated topics, collections, random photos, the user's
 * own profile and the settings. The tabs keep their state while the user switches between them; opening a photo, a
 * collection or an author is left to the root graph, which puts it over the whole navigation.
 */
class DefaultMainGraphComponent(
    componentContext: ComponentContext,
    private val openPhoto: (photoId: String) -> Unit,
    private val openCollection: (collectionId: String) -> Unit,
    private val openProfile: (username: String) -> Unit,
    private val openDownloads: () -> Unit
) : BaseNavigationDefaultComponentCore<
        MainGraphComponent.Child,
        DefaultMainGraphComponent.Config,
        MainGraphLogic,
        UiState,
        UiEvent,
        MainGraphNavigationEvent,
        Nothing
        >(
    componentContext = componentContext
),
    MainGraphComponent {

    override val stack: Value<ChildStack<*, MainGraphComponent.Child>> =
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
            logic.onTabShown(state.active.instance.toTab())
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
    ): MainGraphComponent.Child {
        return when (config) {
            is Config.Feed -> MainGraphComponent.Child.Feed(
                DefaultFeedComponent(
                    componentContext = componentContext,
                    openPhoto = openPhoto,
                    openCollection = openCollection,
                    openProfile = openProfile,
                    openTopic = ::openTopic
                )
            )

            is Config.Topics -> MainGraphComponent.Child.Topics(
                DefaultTopicsComponent(componentContext = componentContext, openPhoto = openPhoto)
            )

            is Config.Collections -> MainGraphComponent.Child.Collections(
                DefaultCollectionsComponent(componentContext = componentContext, openCollection = openCollection)
            )

            is Config.Random -> MainGraphComponent.Child.Random(
                DefaultRandomComponent(componentContext = componentContext, openPhoto = openPhoto)
            )

            is Config.Studio -> MainGraphComponent.Child.Studio(
                DefaultProfileComponent(
                    componentContext = componentContext,
                    target = ProfileTarget.CurrentUser,
                    navigateBack = null,
                    openPhoto = openPhoto,
                    openCollection = openCollection
                )
            )

            is Config.Settings -> MainGraphComponent.Child.Settings(
                DefaultSettingsComponent(componentContext = componentContext, openDownloads = openDownloads)
            )
        }
    }

    /** The tab of the topics opens with the tapped one chosen; the stack switches at once, so it is already there. */
    private fun openTopic(slug: String) {
        navigation.bringToFront(Config.Topics)
        (stack.value.active.instance as? MainGraphComponent.Child.Topics)
            ?.component
            ?.obtainUiEvent(TopicsContract.UiEvent.SelectTopic(slug))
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