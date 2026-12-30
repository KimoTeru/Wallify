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

interface RootGraphComponent : BaseNavigationComponentCore<UiState, UiEvent, RootGraphComponent.Child, Nothing> {

    sealed interface Child : BaseNavigationComponentCore.BaseNavigationChild {

        class Splash(val component: SplashComponent) : Child

        class Main(val component: MainGraphComponent) : Child

        class Search(val component: FeedComponent) : Child

        /** [photoId] tells the transition which card the photo flies from. */
        class Photo(val photoId: String, val component: PhotoComponent) : Child

        class Profile(val component: ProfileComponent) : Child

        class Collection(val component: CollectionComponent) : Child

        class Downloads(val component: DownloadsComponent) : Child

        class Auth(val component: AuthComponent) : Child
    }
}