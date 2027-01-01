package org.kimoteru.wallify.feature.root.screens

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.CollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract
import org.kimoteru.wallify.feature.feed.presentation.ui.FeedContract
import org.kimoteru.wallify.feature.main.presentation.components.MainGraphComponent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoArgs
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphComponent.Child
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent
import org.kimoteru.wallify.feature.root.presentation.components.RootGraphDefaultComponent.Config
import org.koin.mp.KoinPlatform

/** A deleted collection leaves the root stack wherever it lies by the time the backend answers. */
class CollectionDeletionTest : AppTest() {

    @Test
    fun photoOpenedDuringTheRemovalStaysAndTheDeletedCollectionLeaves() {
        val answer = CompletableDeferred<Response<Unit>>()
        val collections = KoinPlatform.getKoin().get<CollectionRepository>() as FakeCollectionRepository
        collections.deleteAnswer = { answer.await() }
        val lifecycle = LifecycleRegistry()
        val root = RootGraphDefaultComponent(DefaultComponentContext(lifecycle), finishApp = {}, Config.Main)
        lifecycle.resume()
        queue.scheduler.runCurrent()
        val main = root.stack.value.active.instance as Child.Main
        val feed = main.component.stack.value.active.instance as MainGraphComponent.Child.Feed
        feed.component.obtainUiEvent(FeedContract.UiEvent.OpenCollection("7"))
        queue.scheduler.runCurrent()
        val collection = (root.stack.value.active.instance as Child.Collection).component

        collection.obtainUiEvent(CollectionContract.UiEvent.Delete)
        queue.scheduler.runCurrent()
        val card = card("lake", "Kim")
        collection.obtainUiEvent(CollectionContract.UiEvent.OpenPhoto(card))
        queue.scheduler.runCurrent()
        answer.complete(Response.Success(Unit))
        queue.scheduler.runCurrent()

        assertEquals(
            listOf<Any>(Config.Main, Config.Photo(PhotoArgs(photoId = "lake", card = card))),
            root.stack.value.items.map { child -> child.configuration }
        )
    }
}