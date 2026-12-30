package org.kimoteru.wallify.feature.root.screens

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoArgs
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent.Config

/** A photo lies in the root stack once, whichever of its cards is pressed. */
class PhotoStackTest : AppTest() {

    @Test
    fun photoOpenedFromAnotherCardIsReturnedTo() {
        val first = card("lake", "Kim").copy(imageUrl = "first")
        val second = first.copy(imageUrl = "second")
        val lifecycle = LifecycleRegistry()
        val root = RootGraphDefaultComponent(DefaultComponentContext(lifecycle), finishApp = {}, Config.Main)
        lifecycle.resume()
        queue.scheduler.runCurrent()
        val main = root.stack.value.active.instance as Child.Main
        val feed = main.component.stack.value.active.instance as MainGraphComponent.Child.Feed

        feed.component.obtainUiEvent(FeedContract.UiEvent.OpenPhoto(first))
        queue.scheduler.runCurrent()
        feed.component.obtainUiEvent(FeedContract.UiEvent.OpenPhoto(second))
        queue.scheduler.runCurrent()

        assertEquals(
            listOf<Any>(Config.Main, Config.Photo(PhotoArgs(photoId = "lake", card = first))),
            root.stack.value.items.map { child -> child.configuration }
        )
    }
}