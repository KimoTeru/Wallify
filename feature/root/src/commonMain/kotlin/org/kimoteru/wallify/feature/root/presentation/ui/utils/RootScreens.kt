package org.kimoteru.wallify.feature.root.presentation.ui.utils

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import org.kimoteru.wallify.core.designsystem.ui.blur.BlurHost
import org.kimoteru.wallify.core.presentation.photo.LocalPhotoFlight
import org.kimoteru.wallify.core.presentation.photo.PhotoFlight
import org.kimoteru.wallify.core.presentation.ui.ContentShown
import org.kimoteru.wallify.core.presentation.ui.LocalContentShown
import org.kimoteru.wallify.core.presentation.ui.ReportContentShown
import org.kimoteru.wallify.feature.auth.presentation.ui.AuthUi
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionUi
import org.kimoteru.wallify.feature.downloads.presentation.ui.DownloadsUi
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedUi
import org.kimoteru.wallify.feature.main.presentation.ui.MainGraphUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoUi
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileUi
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.splash.presentation.ui.SplashUi

/**
 * The stack of the root screens with its transitions. [flight] carries a photo out of its card, [content] learns when
 * the first screen has something to show.
 */
@Composable
internal fun RootScreens(
    component: RootGraphComponent,
    flight: PhotoFlight,
    content: ContentShown
) {
    CompositionLocalProvider(LocalPhotoFlight provides flight, LocalContentShown provides content) {
        Children(
            stack = component.stack,
            modifier = Modifier.fillMaxSize(),
            animation = rememberRootAnimation(flight)
        ) { child ->
            // The feed of the main screen tells it itself, when its photos are here.
            if (child.instance !is Child.Splash && child.instance !is Child.Main) ReportContentShown { true }

            BlurHost(modifier = Modifier.fillMaxSize()) {
                RootScreen(screen = child.instance, flight = flight)
            }
        }
    }
}

/** One screen of the root stack; a photo gets the card it has flown out of. */
@Composable
private fun RootScreen(
    screen: Child,
    flight: PhotoFlight
) {
    when (screen) {
        is Child.Splash -> SplashUi(component = screen.component)
        is Child.Main -> MainGraphUi(component = screen.component)
        is Child.Search -> FeedUi(component = screen.component)
        is Child.Photo -> PhotoUi(
            component = screen.component,
            openedCard = flight.card?.takeIf { card -> card.id == screen.photoId }
        )
        is Child.Profile -> ProfileUi(component = screen.component)
        is Child.Collection -> CollectionUi(component = screen.component)
        is Child.Downloads -> DownloadsUi(component = screen.component)
        is Child.Auth -> AuthUi(component = screen.component)
    }
}