package org.kimoteru.wallify.core.data.repository

import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.data.cache.BackendCache
import org.kimoteru.wallify.core.data.cache.CacheLoader
import org.kimoteru.wallify.core.data.cache.CacheStore
import org.kimoteru.wallify.core.data.cache.RequestBudget
import org.kimoteru.wallify.core.data.cache.RoomCacheTransaction
import org.kimoteru.wallify.core.data.prefs.FakeDataStorePrefs
import org.kimoteru.wallify.core.database.AppDatabase
import org.kimoteru.wallify.core.testing.fake.FakeTimeProvider

/**
 * The real cache over a database in memory: what a repository saves is read back by the same queries as in the app.
 * The queries run on [dispatcher], so with the one of the test everything is done after `runCurrent()`; without it they
 * run on the threads of Room, and the test waits for what it reads.
 */
internal class CacheTestEnvironment(dispatcher: CoroutineDispatcher? = null) {
    val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .apply { dispatcher?.let(::setQueryCoroutineContext) }
        .build()
    val time = FakeTimeProvider(now = 1_000_000L)
    val budget = RequestBudget(preferences = FakeDataStorePrefs(), time = time)
    val loader = CacheLoader(
        listDao = database.listDao(),
        budget = budget,
        time = time,
        transaction = RoomCacheTransaction(database)
    )
    val store = CacheStore(
        photoDao = database.photoDao(),
        userDao = database.userDao(),
        collectionDao = database.collectionDao(),
        topicDao = database.topicDao(),
        statsDao = database.statsDao(),
        listDao = database.listDao(),
        time = time
    )

    /** The cache as a repository takes it. */
    fun backend(dispatchers: AppDispatchers) = BackendCache(loader = loader, store = store, dispatchers = dispatchers)
}

/** The items a screen gets once the list has any: Paging gives them only to a presenter, like the one of Compose. */
internal suspend fun <T : Any> Flow<PagingData<T>>.shownItems(): List<T> = coroutineScope {
    // Without the job of this scope: with it the cancellation below would not reach the presenter.
    val presenter = object : PagingDataPresenter<T>(mainContext = coroutineContext.minusKey(Job)) {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit
    }
    val collection = launch { collectLatest { data -> presenter.collectFrom(data) } }

    // The flow does not repeat its last event, and on an unconfined dispatcher the list may already be there.
    val items = presenter.onPagesUpdatedFlow
        .onStart { emit(Unit) }
        .map { presenter.snapshot().items }
        .first { items -> items.isNotEmpty() }

    collection.cancel()
    items
}