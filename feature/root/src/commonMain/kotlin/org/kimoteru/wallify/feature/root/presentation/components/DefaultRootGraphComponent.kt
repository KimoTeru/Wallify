package org.kimoteru.wallify.feature.root.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.feature.auth.presentation.components.DefaultAuthComponent
import org.kimoteru.wallify.feature.collections.presentation.components.DefaultCollectionComponent
import org.kimoteru.wallify.feature.downloads.presentation.components.DefaultDownloadsComponent
import org.kimoteru.wallify.feature.feed.presentation.components.DefaultFeedComponent
import org.kimoteru.wallify.feature.main.presentation.components.DefaultMainGraphComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.photo.presentation.components.DefaultPhotoComponent
import org.kimoteru.wallify.feature.profile.presentation.components.DefaultProfileComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.components.DefaultSplashComponent
import org.koin.core.component.get

class DefaultRootGraphComponent(
    componentContext: ComponentContext,
    private val finishApp: () -> Unit,
    initialConfiguration: Config = Config.Splash
) : BaseNavigationDefaultComponentCore<
        RootGraphComponent.Child,
        DefaultRootGraphComponent.Config,
        RootGraphLogic,
        UiState,
        UiEvent,
        RootGraphNavigationEvent,
        Nothing
        >(
    componentContext = componentContext,
    finishApp = finishApp
),
    RootGraphComponent {

    override val stack: Value<ChildStack<*, RootGraphComponent.Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = initialConfiguration,
            handleBackButton = true,
            childFactory = ::child
        )

    override val logic: RootGraphLogic = retainedLogic { get<RootGraphLogic>() }

    init {
        // The app restored past the splash has no splash to wait for: the session decides the screen at once.
        if (stack.value.active.configuration !is Config.Splash) {
            logic.onSplashFinished()
        }
    }

    override fun obtainNavigateEvent(event: RootGraphNavigationEvent) {
        val active = stack.value.active.configuration
        when (event) {
            // The session repeats itself (a restore): the photo or the profile over the tabs stays where it is.
            is RootGraphNavigationEvent.Main -> if (active is Config.Splash || active is Config.Auth) {
                navigateClearBackStack(Config.Main)
            }

            is RootGraphNavigationEvent.Auth -> if (active !is Config.Auth) {
                navigateClearBackStack(Config.Auth)
            }

            is RootGraphNavigationEvent.OpenTab -> openTab(event.tab)
            is RootGraphNavigationEvent.OpenDownloads -> navigate(Config.Downloads)
        }
    }

    /** The tabs lie under every other screen; without them (the splash, the sign-in) there is nothing to open. */
    private fun openTab(tab: Tab) {
        val main = stack.value.items.first().instance as? RootGraphComponent.Child.Main ?: return

        main.component.obtainUiEvent(MainGraphContract.UiEvent.SelectTab(tab))
        onBackClicked(toIndex = 0)
    }

    override fun child(
        config: Config,
        componentContext: ComponentContext
    ): RootGraphComponent.Child {
        return when (config) {
            is Config.Splash -> RootGraphComponent.Child.Splash(
                DefaultSplashComponent(
                    componentContext = componentContext,
                    navigateNext = { logic.onSplashFinished() }
                )
            )

            is Config.Main -> RootGraphComponent.Child.Main(
                DefaultMainGraphComponent(
                    componentContext = componentContext,
                    openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
                    openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
                    openProfile = { username -> navigate(Config.Profile(username)) },
                    openDownloads = { navigate(Config.Downloads) }
                )
            )

            is Config.Search -> RootGraphComponent.Child.Search(
                DefaultFeedComponent(
                    componentContext = componentContext,
                    initialQuery = config.query,
                    navigateBack = { onBackClicked() },
                    openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
                    openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
                    openProfile = { username -> navigate(Config.Profile(username)) }
                )
            )

            is Config.Photo -> RootGraphComponent.Child.Photo(
                photoId = config.photoId,
                component = DefaultPhotoComponent(
                    componentContext = componentContext,
                    photoId = config.photoId,
                    navigateBack = { onBackClicked() },
                    openProfile = { username -> navigate(Config.Profile(username)) },
                    openSearch = { query -> navigate(Config.Search(query)) },
                    openDownloads = { navigate(Config.Downloads) }
                )
            )

            is Config.Downloads -> RootGraphComponent.Child.Downloads(
                DefaultDownloadsComponent(
                    componentContext = componentContext,
                    navigateBack = { onBackClicked() },
                    openPhoto = { photoId -> navigate(Config.Photo(photoId)) }
                )
            )

            is Config.Profile -> RootGraphComponent.Child.Profile(
                DefaultProfileComponent(
                    componentContext = componentContext,
                    target = ProfileTarget.Username(config.username),
                    navigateBack = { onBackClicked() },
                    openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
                    openCollection = { collectionId -> navigate(Config.Collection(collectionId)) }
                )
            )

            is Config.Collection -> RootGraphComponent.Child.Collection(
                DefaultCollectionComponent(
                    componentContext = componentContext,
                    collectionId = config.collectionId,
                    navigateBack = { onBackClicked() },
                    openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
                    openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
                    openProfile = { username -> navigate(Config.Profile(username)) }
                )
            )

            is Config.Auth -> RootGraphComponent.Child.Auth(
                DefaultAuthComponent(componentContext = componentContext)
            )
        }
    }

    @Serializable
    sealed interface Config : BaseNavigationConfig {
        @Serializable
        data object Splash : Config

        @Serializable
        data object Main : Config

        @Serializable
        data class Search(val query: String) : Config

        @Serializable
        data class Photo(val photoId: String) : Config

        @Serializable
        data class Profile(val username: String) : Config

        @Serializable
        data class Collection(val collectionId: String) : Config

        @Serializable
        data object Downloads : Config

        @Serializable
        data object Auth : Config
    }
}