package org.kimoteru.wallify.core.designsystem.ui.modifier

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.kimoteru.wallify.core.designsystem.componentTest
import org.kimoteru.wallify.core.designsystem.extensions.fifth
import org.kimoteru.wallify.core.designsystem.extensions.half
import org.kimoteru.wallify.core.designsystem.extensions.maxOf
import org.kimoteru.wallify.core.designsystem.extensions.quarter
import org.kimoteru.wallify.core.designsystem.extensions.third
import org.kimoteru.wallify.core.designsystem.extensions.times1_5
import org.kimoteru.wallify.core.designsystem.extensions.times2
import org.kimoteru.wallify.core.designsystem.extensions.times3
import org.kimoteru.wallify.core.designsystem.extensions.times4
import org.kimoteru.wallify.core.designsystem.ui.compose.LifecycleHandler
import org.kimoteru.wallify.core.designsystem.ui.paging.PagingListInsert
import org.kimoteru.wallify.core.designsystem.ui.paging.PagingStaggeredInsert
import org.kimoteru.wallify.core.designsystem.ui.paging.pagingItemsWithInsert
import org.kimoteru.wallify.core.designsystem.ui.shadow.shadowPlus

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class LayoutHelpersTest {

    /** Paging hands its lists over on the main thread, and there is none in a test. */
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun distancesAreCounted() {
        assertEquals(listOf(90.dp, 120.dp, 180.dp, 240.dp), 60.dp.run { listOf(times1_5, times2, times3, times4) })
        assertEquals(listOf(30.dp, 20.dp, 15.dp, 12.dp), 60.dp.run { listOf(half, third, quarter, fifth) })
        assertEquals(8.dp, maxOf(8.dp as androidx.compose.ui.unit.Dp?, 4.dp))
        assertNull(maxOf(null, 4.dp))
    }

    @Test
    fun twoBlocksGetTheLargestOfTheirSizes() {
        var group by mutableStateOf(SyncedSizeGroup2())

        componentTest(
            content = {
                val density = LocalDensity.current
                Column {
                    SyncedSizeSlotType2.entries.forEach { slot ->
                        Box(
                            modifier = Modifier
                                .testTag(slot.name)
                                .syncedSize2(group, slot, density) { size -> group = group.update(slot, size) }
                        ) {
                            val isFirst = slot == SyncedSizeSlotType2.FIRST
                            Box(modifier = if (isFirst) Modifier.size(40.dp, 20.dp) else Modifier.size(20.dp, 60.dp))
                        }
                    }
                }
            }
        ) {
            waitForIdle()
            assertEquals(DpSize(40.dp, 60.dp), group.synced)
            SyncedSizeSlotType2.entries.forEach { slot -> assertEquals(DpSize(40.dp, 60.dp), size(slot.name)) }
        }
    }

    @Test
    fun sizeMayBeSharedInOneDirection() = componentTest(
        content = {
            Column {
                Box(modifier = Modifier.testTag("width").applySyncedSize(DpSize(50.dp, 50.dp), SyncMode.WIDTH)) {
                    Box(modifier = Modifier.size(10.dp))
                }
                Box(modifier = Modifier.testTag("height").applySyncedSize(DpSize(50.dp, 50.dp), SyncMode.HEIGHT)) {
                    Box(modifier = Modifier.size(10.dp))
                }
                Box(modifier = Modifier.testTag("own").applySyncedSize(null)) { Box(modifier = Modifier.size(10.dp)) }
            }
        }
    ) {
        assertEquals(DpSize(50.dp, 10.dp), size("width"))
        assertEquals(DpSize(10.dp, 50.dp), size("height"))
        assertEquals(DpSize(10.dp, 10.dp), size("own"))
        assertNull(maxSyncedSizeOf(MeasuredSize()))
    }

    @Test
    fun cardsOfARowAreAsHighAsTheHighestOne() {
        var isHigher by mutableStateOf(false)

        componentTest(
            content = {
                val state = rememberEqualRowHeights(columns = 2)
                val density = LocalDensity.current
                Row {
                    listOf(20.dp, if (isHigher) 80.dp else 40.dp).forEachIndexed { index, height ->
                        Box(modifier = Modifier.testTag("$index").equalRowHeight(index, state, density, height)) {
                            Box(modifier = Modifier.size(20.dp, height))
                        }
                    }
                }
            }
        ) {
            waitForIdle()
            assertEquals(40.dp, size("0").height)

            isHigher = true
            waitForIdle()
            assertEquals(80.dp, size("0").height)
        }
    }

    @Test
    fun modifiersAreAddedOnlyOnTheirCondition() = componentTest(
        content = {
            val add: Modifier.() -> Modifier = { size(20.dp) }
            Column {
                Box(modifier = Modifier.testTag("if").applyIf(true, add))
                Box(modifier = Modifier.testTag("ifNot").applyIf(false, add))
                Box(modifier = Modifier.testTag("null").applyIfNull(null, add))
                Box(modifier = Modifier.testTag("notNull").applyIfNull(1, add))
                Box(modifier = Modifier.testTag("composable").applyIfComposable(true) { add() })
                Box(modifier = Modifier.testTag("composableNot").applyIfComposable(false) { add() })
                Box(modifier = Modifier.testTag("nullable").applyIfNotNullComposable { null })
                Box(modifier = Modifier.testTag("value").applyIf(value = 30.dp) { side -> size(side) })
            }
        }
    ) {
        listOf("if", "null", "composable").forEach { assertEquals(DpSize(20.dp, 20.dp), size(it), it) }
        listOf("ifNot", "notNull", "composableNot", "nullable").forEach { assertEquals(DpSize.Zero, size(it), it) }
        assertEquals(DpSize(30.dp, 30.dp), size("value"))
    }

    @Test
    fun edgeFadesAndTheColumnScrolls() = componentTest(
        content = {
            Column {
                Box(
                    modifier = Modifier
                        .testTag("faded")
                        .size(40.dp)
                        .fadingEdge(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black)))
                        .background(Color.Red)
                )
                Box(modifier = Modifier.testTag("shadow").size(40.dp).shadowPlus(Color.Black).background(Color.Red))
                Column(modifier = Modifier.columnImePadding()) { Text("Scrolled") }
            }
        }
    ) {
        val pixels = onNodeWithTag("faded").captureToImage().toPixelMap()
        assertTrue(pixels[1, 10].alpha < pixels[pixels.width - 2, 10].alpha)
        onNodeWithTag("shadow").assertIsDisplayed()
        onNodeWithText("Scrolled").assertIsDisplayed()
    }

    @Test
    fun insertStandsInsideAPagedList() = componentTest(
        content = {
            val paging = remember { flowOf(PagingData.from(listOf("a", "b", "c"))) }.collectAsLazyPagingItems()
            Column {
                LazyColumn(modifier = Modifier.size(100.dp, 200.dp)) {
                    pagingItemsWithInsert(
                        paging = paging,
                        insert = PagingListInsert(globalIndex = 1) { Text("list insert") },
                        itemKey = { it }
                    ) { index -> Text("list ${paging[index]}") }
                }
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1), modifier = Modifier.size(100.dp, 200.dp)) {
                    pagingItemsWithInsert(
                        paging = paging,
                        insert = PagingStaggeredInsert(99, span = StaggeredGridItemSpan.FullLine) {
                            Text("grid insert")
                        },
                        itemKey = { it }
                    ) { index -> Text("grid ${paging[index]}") }
                }
                LazyColumn(modifier = Modifier.size(100.dp)) {
                    pagingItemsWithInsert(paging = paging, itemKey = { it }) { Text("plain ${paging[it]}") }
                }
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(1), modifier = Modifier.size(100.dp)) {
                    pagingItemsWithInsert(paging = paging, itemKey = { it }) { Text("cell ${paging[it]}") }
                }
            }
        }
    ) {
        waitForIdle()

        assertTrue(top("list a") < top("list insert") && top("list insert") < top("list b"))
        assertTrue(top("grid c") < top("grid insert"))
        listOf("plain a", "cell a").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun screenHearsEveryStepOfItsLife() {
        val steps = mutableListOf<String>()
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }

        componentTest(
            content = {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    LifecycleHandler(
                        onCreate = { steps += "create" },
                        onStart = { steps += "start" },
                        onResume = { steps += "resume" },
                        onPause = { steps += "pause" },
                        onStop = { steps += "stop" },
                        onDestroy = { steps += "destroy" }
                    )
                }
            }
        ) {
            waitForIdle()
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            owner.lifecycle.currentState = Lifecycle.State.DESTROYED

            assertEquals(listOf("create", "start", "resume", "pause", "stop", "destroy"), steps)
        }
    }

    private fun ComposeUiTest.size(tag: String): DpSize =
        onNodeWithTag(tag).getUnclippedBoundsInRoot().run { DpSize(width, height) }

    private fun ComposeUiTest.top(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot().top
}