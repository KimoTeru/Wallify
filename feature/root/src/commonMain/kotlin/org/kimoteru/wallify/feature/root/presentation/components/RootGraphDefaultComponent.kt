package org.kimoteru.wallify.feature.root.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.feature.auth.presentation.components.AuthDefaultComponent
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionDefaultComponent
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsDefaultComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedDefaultComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphDefaultComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent as MainUiEvent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoDefaultComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileDefaultComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileTarget
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.components.SplashDefaultComponent
import org.koin.core.component.get

/**
 * The root graph of the app: the stack of the screens over the splash, the sign-in or the tabs.
 * [finishApp] closes the app when there is nowhere to go back.
 */
class RootGraphDefaultComponent(
    componentContext: ComponentContext,
    private val finishApp: () -> Unit,
    initialConfiguration: Config = Config.Splash
) : BaseNavigationDefaultComponentCore<
    RootGraphComponent.Child,
    RootGraphDefaultComponent.Config,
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
        when (event) {
            is RootGraphNavigationEvent.Main -> navigateMain()
            is RootGraphNavigationEvent.Auth -> navigateAuth()
            is RootGraphNavigationEvent.OpenTab -> openTab(event.tab)
            is RootGraphNavigationEvent.OpenDownloads -> navigate(Config.Downloads)
        }
    }

    override fun child(
        config: Config,
        componentContext: ComponentContext
    ): RootGraphComponent.Child {
        return when (config) {
            is Config.Splash -> splashChild(componentContext)
            is Config.Main -> mainChild(componentContext)
            is Config.Search -> searchChild(config, componentContext)
            is Config.Photo -> photoChild(config, componentContext)
            is Config.Downloads -> downloadsChild(componentContext)
            is Config.Profile -> profileChild(config, componentContext)
            is Config.Collection -> collectionChild(config, componentContext)
            is Config.Auth -> authChild(componentContext)
        }
    }

    /**
     * Shows the tabs after the splash or the sign-in. The session repeats itself (a restore): then the photo or the
     * profile over the tabs stays where it is.
     */
    private fun navigateMain() {
        val active = stack.value.active.configuration
        val isBeforeMain = active is Config.Splash || active is Config.Auth

        if (isBeforeMain) navigateClearBackStack(Config.Main)
    }

    /** Replaces every screen with the sign-in: there is no session. */
    private fun navigateAuth() {
        if (stack.value.active.configuration !is Config.Auth) navigateClearBackStack(Config.Auth)
    }

    /** The tabs lie under every other screen; without them (the splash, the sign-in) there is nothing to open. */
    private fun openTab(tab: Tab) {
        val main = stack.value.items.first().instance as? RootGraphComponent.Child.Main ?: return

        main.component.obtainUiEvent(MainUiEvent.SelectTab(tab))
        onBackClicked(toIndex = 0)
    }

    /** The first screen, which tells the logic when it is over. */
    private fun splashChild(context: ComponentContext) = RootGraphComponent.Child.Splash(
        SplashDefaultComponent(componentContext = context, navigateNext = { logic.onSplashFinished() })
    )

    /** The tabs of the signed-in user. */
    private fun mainChild(context: ComponentContext) = RootGraphComponent.Child.Main(
        MainGraphDefaultComponent(
            componentContext = context,
            openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
            openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
            openProfile = { username -> navigate(Config.Profile(username)) },
            openDownloads = { navigate(Config.Downloads) }
        )
    )

    /** The search by a tag of a photo. */
    private fun searchChild(config: Config.Search, context: ComponentContext) = RootGraphComponent.Child.Search(
        FeedDefaultComponent(
            componentContext = context,
            initialQuery = config.query,
            navigateBack = { onBackClicked() },
            openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
            openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
            openProfile = { username -> navigate(Config.Profile(username)) }
        )
    )

    /** One photo over the screen it was opened from. */
    private fun photoChild(config: Config.Photo, context: ComponentContext) = RootGraphComponent.Child.Photo(
        photoId = config.photoId,
        component = PhotoDefaultComponent(
            componentContext = context,
            photoId = config.photoId,
            navigateBack = { onBackClicked() },
            openProfile = { username -> navigate(Config.Profile(username)) },
            openSearch = { query -> navigate(Config.Search(query)) },
            openDownloads = { navigate(Config.Downloads) }
        )
    )

    /** The list of the downloads. */
    private fun downloadsChild(context: ComponentContext) = RootGraphComponent.Child.Downloads(
        DownloadsDefaultComponent(
            componentContext = context,
            navigateBack = { onBackClicked() },
            openPhoto = { photoId -> navigate(Config.Photo(photoId)) }
        )
    )

    /** The profile of a user over the screen it was opened from. */
    private fun profileChild(config: Config.Profile, context: ComponentContext) = RootGraphComponent.Child.Profile(
        ProfileDefaultComponent(
            componentContext = context,
            target = ProfileTarget.Username(config.username),
            navigateBack = { onBackClicked() },
            openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
            openCollection = { collectionId -> navigate(Config.Collection(collectionId)) }
        )
    )

    /** One collection over the screen it was opened from. */
    private fun collectionChild(config: Config.Collection, context: ComponentContext) =
        RootGraphComponent.Child.Collection(
            CollectionDefaultComponent(
                componentContext = context,
                collectionId = config.collectionId,
                navigateBack = { onBackClicked() },
                // By its own config: "back" would close whatever was opened while the backend answered.
                close = { navigation.navigate { configs -> configs - config } },
                openPhoto = { photoId -> navigate(Config.Photo(photoId)) },
                openCollection = { collectionId -> navigate(Config.Collection(collectionId)) },
                openProfile = { username -> navigate(Config.Profile(username)) }
            )
        )

    /** The sign-in, shown while there is no session. */
    private fun authChild(context: ComponentContext) = RootGraphComponent.Child.Auth(
        AuthDefaultComponent(componentContext = context)
    )

    /** A screen of the root stack with its arguments, saved over a restart of the process. */
    @Serializable
    sealed interface Config : BaseNavigationConfig {

        /** The first screen. */
        @Serializable
        data object Splash : Config

        /** The tabs of the signed-in user. */
        @Serializable
        data object Main : Config

        /** The search for [query]. */
        @Serializable
        data class Search(val query: String) : Config

        /** The photo [photoId]. */
        @Serializable
        data class Photo(val photoId: String) : Config

        /** The profile of the user [username]. */
        @Serializable
        data class Profile(val username: String) : Config

        /** The collection [collectionId]. */
        @Serializable
        data class Collection(val collectionId: String) : Config

        /** The list of the downloads. */
        @Serializable
        data object Downloads : Config

        /** The sign-in. */
        @Serializable
        data object Auth : Config
    }
}