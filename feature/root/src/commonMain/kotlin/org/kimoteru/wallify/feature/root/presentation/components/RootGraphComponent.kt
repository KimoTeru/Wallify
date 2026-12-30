package org.kimoteru.wallify.feature.root.presentation.components

import org.kimoteru.wallify.core.presentation.base.BaseNavigationComponentCore
import org.kimoteru.wallify.feature.auth.presentation.components.AuthComponent
import org.kimoteru.wallify.feature.collections.presentation.components.CollectionComponent
import org.kimoteru.wallify.feature.downloads.presentation.components.DownloadsComponent
import org.kimoteru.wallify.feature.feed.presentation.components.FeedComponent
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoComponent
import org.kimoteru.wallify.feature.profile.presentation.components.ProfileComponent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiEvent
import org.kimoteru.wallify.feature.root.presentation.ui.RootGraphContract.UiState
import org.kimoteru.wallify.feature.splash.presentation.components.SplashComponent

/** What the root screen may ask of its graph: the stack of the screens and the state shared by them. */
interface RootGraphComponent : BaseNavigationComponentCore<UiState, UiEvent, RootGraphComponent.Child, Nothing> {

    /** A screen of the root stack with its component. */
    sealed interface Child : BaseNavigationComponentCore.BaseNavigationChild {

        /** The first screen. */
        class Splash(val component: SplashComponent) : Child

        /** The tabs of the signed-in user. */
        class Main(val component: MainGraphComponent) : Child

        /** The feed opened as a search by a tag. */
        class Search(val component: FeedComponent) : Child

        /** One photo; [photoId] tells the transition which card it flies from. */
        class Photo(val photoId: String, val component: PhotoComponent) : Child

        /** The profile of another user. */
        class Profile(val component: ProfileComponent) : Child

        /** One collection. */
        class Collection(val component: CollectionComponent) : Child

        /** The list of the downloads. */
        class Downloads(val component: DownloadsComponent) : Child

        /** The sign-in. */
        class Auth(val component: AuthComponent) : Child
    }
}