package org.kimoteru.wallify.feature.root.presentation.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.presentation.base.BaseNavigationDefaultComponentCore
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.feature.auth.presentation.components.AuthDefaultComponent
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionDefaultComponent
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionArgs
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsDefaultComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedDefaultComponent
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedArgs
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphDefaultComponent
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.Tab
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphContract.UiEvent as MainUiEvent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoDefaultComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoArgs
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileDefaultComponent
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileArgs
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.components.SplashDefaultComponent
import org.koin.core.component.get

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
    ): RootGraphComponent.Child = when (config) {
        is Config.Splash -> splashChild(componentContext)
        is Config.Main -> mainChild(componentContext)
        is Config.Search -> searchChild(config, componentContext)
        is Config.Photo -> photoChild(config, componentContext)
        is Config.Downloads -> downloadsChild(componentContext)
        is Config.Profile -> profileChild(config, componentContext)
        is Config.Collection -> collectionChild(config, componentContext)
        is Config.Auth -> authChild(componentContext)
    }

    /**
     * The session repeats itself (a restore), so the tabs are shown only after the splash or the sign-in: a photo or a
     * profile over the tabs stays where it is.
     */
    private fun navigateMain() {
        val active = stack.value.active.configuration
        val isBeforeMain = active is Config.Splash || active is Config.Auth

        if (isBeforeMain) navigateClearBackStack(Config.Main)
    }

    private fun navigateAuth() {
        if (stack.value.active.configuration !is Config.Auth) navigateClearBackStack(Config.Auth)
    }

    /** The tabs lie under every other screen; without them (the splash, the sign-in) there is nothing to open. */
    private fun openTab(tab: Tab) {
        val main = stack.value.items.first().instance as? RootGraphComponent.Child.Main ?: return

        main.component.obtainUiEvent(MainUiEvent.SelectTab(tab))
        onBackClicked(toIndex = 0)
    }

    private fun openPhoto(photoId: String, card: PhotoCardUi? = null) {
        // The cards make the configs of one photo differ, so the opened one is looked for by the id.
        val opened = stack.value.items
            .map { child -> child.configuration }
            .filterIsInstance<Config.Photo>()
            .firstOrNull { config -> config.args.photoId == photoId }

        navigate(opened ?: Config.Photo(PhotoArgs(photoId = photoId, card = card)))
    }

    private fun splashChild(context: ComponentContext) = RootGraphComponent.Child.Splash(
        SplashDefaultComponent(componentContext = context, navigateNext = { logic.onSplashFinished() })
    )

    private fun mainChild(context: ComponentContext) = RootGraphComponent.Child.Main(
        MainGraphDefaultComponent(
            componentContext = context,
            openPhoto = { card -> openPhoto(card.id, card) },
            openCollection = { collectionId -> navigate(Config.Collection(CollectionArgs(collectionId))) },
            openProfile = { username -> navigate(Config.Profile(ProfileArgs.Username(username))) },
            openDownloads = { navigate(Config.Downloads) }
        )
    )

    private fun searchChild(config: Config.Search, context: ComponentContext) = RootGraphComponent.Child.Search(
        FeedDefaultComponent(
            componentContext = context,
            args = config.args,
            navigateBack = ::onBackClicked,
            openPhoto = { card -> openPhoto(card.id, card) },
            openCollection = { collectionId -> navigate(Config.Collection(CollectionArgs(collectionId))) },
            openProfile = { username -> navigate(Config.Profile(ProfileArgs.Username(username))) }
        )
    )

    private fun photoChild(config: Config.Photo, context: ComponentContext) = RootGraphComponent.Child.Photo(
        photoId = config.args.photoId,
        component = PhotoDefaultComponent(
            componentContext = context,
            args = config.args,
            navigateBack = ::onBackClicked,
            openProfile = { username -> navigate(Config.Profile(ProfileArgs.Username(username))) },
            openSearch = { query -> navigate(Config.Search(FeedArgs(query))) },
            openDownloads = { navigate(Config.Downloads) }
        )
    )

    private fun downloadsChild(context: ComponentContext) = RootGraphComponent.Child.Downloads(
        DownloadsDefaultComponent(
            componentContext = context,
            navigateBack = ::onBackClicked,
            openPhoto = { photoId -> openPhoto(photoId) }
        )
    )

    private fun profileChild(config: Config.Profile, context: ComponentContext) = RootGraphComponent.Child.Profile(
        ProfileDefaultComponent(
            componentContext = context,
            args = config.args,
            navigateBack = ::onBackClicked,
            openPhoto = { card -> openPhoto(card.id, card) },
            openCollection = { collectionId -> navigate(Config.Collection(CollectionArgs(collectionId))) }
        )
    )

    private fun collectionChild(config: Config.Collection, context: ComponentContext) =
        RootGraphComponent.Child.Collection(
            CollectionDefaultComponent(
                componentContext = context,
                args = config.args,
                navigateBack = ::onBackClicked,
                // By its own config: "back" would close whatever was opened while the backend answered.
                close = { navigation.navigate { configs -> configs - config } },
                openPhoto = { card -> openPhoto(card.id, card) },
                openCollection = { collectionId -> navigate(Config.Collection(CollectionArgs(collectionId))) },
                openProfile = { username -> navigate(Config.Profile(ProfileArgs.Username(username))) }
            )
        )

    private fun authChild(context: ComponentContext) = RootGraphComponent.Child.Auth(
        AuthDefaultComponent(componentContext = context)
    )

    @Serializable
    sealed interface Config : BaseNavigationConfig {

        @Serializable
        data object Splash : Config

        @Serializable
        data object Main : Config

        @Serializable
        data class Search(val args: FeedArgs) : Config

        @Serializable
        data class Photo(val args: PhotoArgs) : Config

        @Serializable
        data class Profile(val args: ProfileArgs) : Config

        @Serializable
        data class Collection(val args: CollectionArgs) : Config

        @Serializable
        data object Downloads : Config

        @Serializable
        data object Auth : Config
    }
}