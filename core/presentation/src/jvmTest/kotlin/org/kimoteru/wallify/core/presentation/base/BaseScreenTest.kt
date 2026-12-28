package org.kimoteru.wallify.core.presentation.base

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.paging.KnownItems
import org.kimoteru.wallify.core.designsystem.ui.paging.rememberKnownItems
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.collection.toCardUi
import org.kimoteru.wallify.core.presentation.photo.collectionItems
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.fake.FakeAppDispatchers
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** What a screen reads from its component, and a list whose cards are not loaded yet. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class BaseScreenTest {

    /** Like the main thread: what a component starts in its constructor waits until the constructor is over. */
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun startKoinWithFakes() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        startKoin { modules(module { single<AppDispatchers> { FakeAppDispatchers(dispatcher) } }) }
    }

    @AfterTest
    fun stopKoinAfterTest() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun screenShowsTheStateOfItsLogicAndHearsItsEvents() {
        val heard = mutableListOf<String>()
        lateinit var component: PlainComponent

        screenTest(
            content = {
                component = remember {
                    PlainComponent(DefaultComponentContext(LifecycleRegistry()))
                }
                Text("${component.getUiState().text}, loading: ${component.getBaseUiState().isLoading}")
                component.collectComponentEvents { event -> heard += event.text }
            }
        ) {
            onNodeWithText("logic, loading: false").assertIsDisplayed()

            dispatcher.scheduler.runCurrent()
            component.obtainUiEvent(PlainEvent)
            dispatcher.scheduler.runCurrent()
            waitForIdle()
            assertEquals(listOf("told"), heard)
        }
    }

    /** A preview and a test draw a screen over an object with nothing but its state. */
    @Test
    fun screenWithNothingButItsStateIsEnough() {
        val screen = object : BaseComponentCore<PlainState, PlainEvent, PlainToldEvent> {
            @Composable
            override fun getUiState() = PlainState("preview")
        }

        screenTest(
            content = {
                Text("${screen.getUiState().text}, loading: ${screen.getBaseUiState().isLoading}")
                screen.collectComponentEvents { error("Nothing happens on a preview") }
            }
        ) {
            screen.obtainUiEvent(PlainEvent)
            screen.obtainBaseEvent(BaseContract.UiEvent.NavigateBack)

            onNodeWithText("preview, loading: false").assertIsDisplayed()
        }
    }

    @Test
    fun placeOfACardThatIsNotLoadedIsKept() {
        lateinit var cards: KnownItems<CollectionCardUi>
        val opened = mutableListOf<String>()

        screenTest(
            content = {
                val pages = remember {
                    Pager(PagingConfig(pageSize = 1, enablePlaceholders = true)) { FirstCardOnly() }.flow
                }
                cards = rememberKnownItems(paging = pages.collectAsLazyPagingItems(), id = { card -> card.id })
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1)) {
                    collectionItems(collections = cards, onOpen = { id -> opened += id })
                }
            }
        ) {
            waitForIdle()

            onNodeWithText("Sea", useUnmergedTree = true).assertIsDisplayed()
            assertEquals(3, cards.count)
            assertNull(cards.peek(1))
            assertFalse("sea" in opened)
        }
    }

    private fun screenTest(content: @Composable () -> Unit, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            AppTheme(languageTag = "en") {
                Column(modifier = Modifier.size(400.dp, 900.dp)) { content() }
            }
        }

        block()
    }

    private data class PlainState(val text: String) : BaseContract.UiState

    private data object PlainEvent : BaseContract.UiEvent

    private data class PlainToldEvent(val text: String) : BaseContract.ComponentEvent

    private interface NoNavigation : BaseNavigationEvent

    private class PlainLogic : BaseLogicCore<PlainState, PlainEvent, NoNavigation, PlainToldEvent>() {
        override val uiState = MutableStateFlow(PlainState("logic"))

        override fun obtainUiEvent(event: PlainEvent) = sendComponentEvent(PlainToldEvent("told"))
    }

    private class PlainComponent(context: ComponentContext) :
        BaseDefaultComponentCore<PlainLogic, PlainState, PlainEvent, NoNavigation, PlainToldEvent>(context) {
        override val logic = retainedLogic { PlainLogic() }
    }

    /** The next pages never come: their places stay empty. */
    private class FirstCardOnly : PagingSource<Int, CollectionCardUi>() {
        override fun getRefreshKey(state: PagingState<Int, CollectionCardUi>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CollectionCardUi> {
            if (params !is LoadParams.Refresh) awaitCancellation()

            return LoadResult.Page(
                data = listOf(collection(id = "sea").toCardUi(ImageQuality.Low).copy(title = "Sea")),
                prevKey = null,
                nextKey = 1,
                itemsBefore = 0,
                itemsAfter = 2
            )
        }
    }
}