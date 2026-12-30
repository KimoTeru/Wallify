package org.kimoteru.wallify.core.data.cache

import kotlin.time.Duration
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.koin.core.annotation.Singleton

/**
 * The cache of backend data as a repository uses it: [loader] decides when to ask the backend, [store] writes the
 * answers, and both work on the threads of [dispatchers]. Paged lists are its [pager], single items and short lists
 * its [refreshableFlow] and [refreshableListFlow].
 */
@Singleton
class BackendCache(
    val loader: CacheLoader,
    val store: CacheStore,
    val dispatchers: AppDispatchers
)

/** Which saved data is meant: its [key] of the age, how long it stays fresh and what an old one costs. */
internal class CacheEntry(
    val key: String,
    val ttl: Duration,
    val policy: LoadPolicy = LoadPolicy.Background
)