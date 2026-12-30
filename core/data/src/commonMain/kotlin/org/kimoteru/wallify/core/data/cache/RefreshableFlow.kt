package org.kimoteru.wallify.core.data.cache

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError

internal class ItemSource<Entity : Any, Domain : Any, Remote : Any>(
    val roomFlow: () -> Flow<Entity?>,
    val remoteCall: suspend () -> Response<Remote>,
    val save: suspend (Remote) -> Unit,
    val toDomain: (Entity) -> Domain
)

internal class ListSource<Entity : Any, Domain : Any, Remote : Any>(
    val roomFlow: () -> Flow<List<Entity>>,
    val remoteCall: suspend () -> Response<List<Remote>>,
    val save: suspend (List<Remote>) -> Unit,
    val toDomain: (Entity) -> Domain
)

/**
 * The screen only sees what the database holds. A failing backend keeps a saved row on screen (offline works); without
 * one it is [Resource.Error], and collecting the flow again retries.
 */
internal fun <Entity : Any, Domain : Any, Remote : Any> BackendCache.refreshableFlow(
    entry: CacheEntry,
    source: ItemSource<Entity, Domain, Remote>
): Flow<Resource<Domain>> = channelFlow {
    var isFirst = true

    source.roomFlow().distinctUntilChanged().collect { entity ->
        if (isFirst) {
            isFirst = false
            startItem(this@refreshableFlow, entry, source, entity)
        } else if (entity != null) {
            send(Resource.Success(source.toDomain(entity)))
        }
    }
}.flowOn(dispatchers.io)

/**
 * An empty saved list counts as "nothing yet" until the backend has answered, unless the empty list itself is fresh;
 * an empty answer is then emitted as an empty list.
 */
internal fun <Entity : Any, Domain : Any, Remote : Any> BackendCache.refreshableListFlow(
    entry: CacheEntry,
    source: ListSource<Entity, Domain, Remote>
): Flow<Resource<List<Domain>>> = channelFlow {
    var isFirst = true

    source.roomFlow().distinctUntilChanged().collect { entities ->
        if (isFirst) {
            isFirst = false
            startList(this@refreshableListFlow, entry, source, entities)
        } else {
            send(Resource.Success(entities.map(source.toDomain)))
        }
    }
}.flowOn(dispatchers.io)

private suspend fun <Entity : Any, Domain : Any, Remote : Any> ProducerScope<Resource<Domain>>.startItem(
    cache: BackendCache,
    entry: CacheEntry,
    source: ItemSource<Entity, Domain, Remote>,
    entity: Entity?
) {
    send(entity?.let { Resource.Success(source.toDomain(it)) } ?: Resource.Loading)
    val isDue = cache.loader.tryTakeLoad(entry.key, entry.ttl, hasSaved = entity != null, policy = entry.policy)
    // Without a row a fresh age means nothing: the row was removed, and there is nothing to show.
    if (isDue || entity == null) {
        launch {
            refresh(hasSaved = entity != null, remoteCall = source.remoteCall) { remote ->
                source.save(remote)
                cache.loader.markLoaded(entry.key)
            }
        }
    }
}

private suspend fun <Entity : Any, Domain : Any, Remote : Any> ProducerScope<Resource<List<Domain>>>.startList(
    cache: BackendCache,
    entry: CacheEntry,
    source: ListSource<Entity, Domain, Remote>,
    entities: List<Entity>
) {
    val isUnknown = entities.isEmpty() && !cache.loader.isFresh(entry.key, entry.ttl)
    send(if (isUnknown) Resource.Loading else Resource.Success(entities.map(source.toDomain)))
    if (cache.loader.tryTakeLoad(entry.key, entry.ttl, hasSaved = entities.isNotEmpty())) {
        launch {
            refresh(hasSaved = entities.isNotEmpty(), remoteCall = source.remoteCall) { remote ->
                source.save(remote)
                cache.loader.markLoaded(entry.key)
                // Saving an empty list changes no row, so the database stays silent: tell the screen.
                if (remote.isEmpty() && entities.isEmpty()) send(Resource.Success(emptyList()))
            }
        }
    }
}

private suspend fun <Remote : Any, Domain : Any> ProducerScope<Resource<Domain>>.refresh(
    hasSaved: Boolean,
    remoteCall: suspend () -> Response<Remote>,
    save: suspend (Remote) -> Unit
) {
    when (val response = remoteCall()) {
        is Response.Success -> try {
            save(response.data)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            if (!hasSaved) send(Resource.Error(ResponseError(message = error.message ?: "Unknown error")))
        }
        is Response.Error -> if (!hasSaved) send(Resource.Error(response.errorData))
    }
}