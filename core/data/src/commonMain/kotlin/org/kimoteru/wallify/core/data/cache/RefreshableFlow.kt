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

/** Where one item ([Domain]) comes from: its saved row ([Entity]) and the answer of the backend ([Remote]). */
internal class ItemSource<Entity : Any, Domain : Any, Remote : Any>(
    /** The saved row, emitted again on every change; `null` while there is none. */
    val roomFlow: () -> Flow<Entity?>,
    val remoteCall: suspend () -> Response<Remote>,
    val save: suspend (Remote) -> Unit,
    val toDomain: (Entity) -> Domain
)

/** Where a short list comes from, the same way as [ItemSource]; an empty list of rows is "none saved". */
internal class ListSource<Entity : Any, Domain : Any, Remote : Any>(
    val roomFlow: () -> Flow<List<Entity>>,
    val remoteCall: suspend () -> Response<List<Remote>>,
    val save: suspend (List<Remote>) -> Unit,
    val toDomain: (Entity) -> Domain
)

/**
 * One item with the database as the single source of truth: the screen only ever sees what the database holds.
 *
 * The saved row is emitted at once ([Resource.Success]) or, if there is none yet, [Resource.Loading]. Unless the row
 * was loaded less than [CacheEntry.ttl] ago (see [ItemKeys]) or [CacheEntry.policy] saves the request
 * ([CacheLoader.tryTakeLoad]), the backend is asked and the answer is written into the database, which makes the
 * source emit the new row. Every later change of the row (a refresh, a write from another screen) is emitted the
 * same way.
 *
 * A failing backend does not touch what is shown: with a saved row the screen keeps it (offline works), without one
 * it gets [Resource.Error] and retries by collecting the flow again.
 *
 * The request, the decoding, the saving and the mapping run on `dispatchers.io` of the repository (`flowOn`); the
 * screen only gets the result.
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
 * A short list with the database as the single source of truth, the same way as [refreshableFlow]. An empty saved
 * list counts as "nothing yet" until the backend has answered, unless the empty list itself is fresh; an empty answer
 * is then emitted as an empty list.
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

/** The first answer of an item: the saved row, and a request next to it if the row is due. */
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

/** The first answer of a list: the saved rows, and a request next to them if the list is due. */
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

/** Saves the answer of the backend; a failure is sent as [Resource.Error] only if nothing is shown yet. */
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