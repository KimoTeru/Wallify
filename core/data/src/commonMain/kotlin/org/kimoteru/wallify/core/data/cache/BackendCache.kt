package org.kimoteru.wallify.core.data.cache

import kotlin.time.Duration
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.koin.core.annotation.Singleton

@Singleton
class BackendCache(
    val loader: CacheLoader,
    val store: CacheStore,
    val dispatchers: AppDispatchers
)

internal class CacheEntry(
    val key: String,
    val ttl: Duration,
    val policy: LoadPolicy = LoadPolicy.Background
)