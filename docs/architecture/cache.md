# Cache and paged lists

How answers of the backend are kept in Room, when they are asked for again and how a long list is loaded.

Related: `architecture/data.md`, `design/foundations.md` § Lists, `code/performance.md`.

## Cache

All backend data (photos, users, collections, topics, statistics) is saved in Room in typed tables; the database is the
only source of truth for screens, the backend updates it. This way the app opens and scrolls without network. There
are no other data caches (in memory, JSON responses, key-value): a new cache is a Room table.

- Tables and DAOs are in `core:database`: `photo`, `user`, `collection`, `topic`, `statistics` and the service ones
  `list_entry` / `list_state`. An entity is `XxxEntity`, the mappers `Xxx.toEntity(…)` and `XxxEntity.toDomain()` are
  in the same file as the entity (`core:database` depends on `core:model`). Nested models and lists lie in a column as
  JSON (`DatabaseConverters`).
- The order of a list is stored by `list_entry(listKey, position, itemId)`, not by the table of elements: one photo can
  be in the feed, a topic and a collection at the same time. The backend repeats an element on the next page if a new
  one appeared above. Do not delete the repeat from `list_entry`: the number of the next page is calculated from the
  number of rows (`countEntries`). The DAO query removes it (`GROUP BY itemId ORDER BY MIN(position)`), because two
  equal keys crash a lazy list; how many elements the screen sees is `countItems`. Write a new list query the same way.
  The age of a list and of a single element is `list_state(listKey, updatedAt)`, there is no second freshness
  mechanism. List keys are `ListKeys` (`core:data`): the kind of list and all parameters, a key starts with the kind,
  so that it can be reset as a whole (`ListKeys.COLLECTIONS_PREFIX`). Keys of single elements are `ItemKeys`, all
  start with `item:`.
- `CacheTtl` sets freshness: data younger than the TTL is shown from the database without a request. Set the TTL by
  how often the data actually changes, not by the desired freshness: the saved data is shown at once anyway, fresh data
  comes by pull-to-refresh. The TTL must be shorter than `CacheTtl.Retention`. A repeated subscription, a return to a
  tab and a recreation of the screen do not go to the network. Only user actions (pull-to-refresh, `retry()`, shuffle,
  change of filter) and a reset after a change (`CacheStore.invalidateLists`) bypass the TTL.
- The demo key gives 50 requests per hour for everything, so the work of the app by itself spends no more than five:
  `RequestBudget`. The rest go to what the user does, first of all to opened photos. `CacheLoader.tryTakeLoad` decides:
  stale but saved data is updated while there is room in the hour, otherwise it stays on the screen; unsaved data is
  always loaded and also takes room. `LoadPolicy` sets the exceptions: the limit does not concern `OpenedByUser` (a
  photo), `OnceOnly` (a collection, a topic) is not updated, because the row from the list is already full.
- A request goes out only when a screen shows its data: the Ui collects the `Flow` from the repository, load nothing in
  advance in `onCreate` of the logic, show `ShimmerBox` until the response. Before adding a request, look for the same
  in what is already loaded: "Photo of the day" is the first photo of the feed, download statistics are loaded only for
  the own profile.
- Write only changed rows to the database (`CacheStore`, `putEntries`), including the summaries from lists (photos,
  authors, collections, topics): Room invalidates every `PagingSource` of a table on any write, even an identical one,
  and a reloaded list loses its scroll position.
- Paged lists: `BackendCache.pager(…)` builds a `Pager` with a `RemoteMediator` (`ListRemoteMediator`); the screen reads
  a `PagingSource` from Room (`list_entry` JOIN the table of elements). Opening: a list younger than the TTL is shown
  as it is, an old or never loaded one is updated. An update (REFRESH) replaces the start of the list in place and
  trims the tail, the list on the screen does not become empty; on a failure the saved list stays, and
  `LoadState.refresh` carries `ResponseException`. The next page is calculated from the number of saved elements, so it
  works after a restart too. The database stores the end of a list: a page shorter than requested (including an empty
  one after a full one) writes `list_state.isEnded`, a number of elements that is not a multiple of the page is also
  the end; APPEND does not go to the network after this, otherwise every opening of a list that ends exactly on a page
  boundary would request an empty one. A refresh writes the flag anew.
- Single data (a photo, a user, a collection, a topic, statistics) and short lists (the user's collections, related
  collections): `refreshableFlow(…)` / `refreshableListFlow(…)` in `core:data`, the repository passes the key and the
  TTL; outward it is `Flow<Resource<T>>` (`getPhotoFlow`, `getUserFlow`, …). The screen reads only the table: a saved
  row comes at once (`Resource.Success`), and if there is none, `Resource.Loading`. If the row is not fresh, a request
  to the backend in parallel writes the response to the table through `CacheStore` and sets the age, the table emits
  the new row. A failed request does not set the age; a retry after an error is a new subscription (`collect` once
  more).
- One stream, not a pair "read + `refresh()`": loading goes on screen opening, there is no background synchronization
  (like `Store5` and `NetworkBoundResource`). The logic subscribes in `onCreate` through a retry trigger:
  `reloadKey: MutableStateFlow<Int>` → `flatMapLatest { repository.getXxxFlow(…) }` → `collect` with a `when` of three
  branches: `Loading -> showLoading()`, `Success -> showXxx(data)`, `Error -> showLoadError(error)` (each method
  changes `isLoading` and `error` together). "Try again" increments the counter, `flatMapLatest` itself cancels the
  previous subscription. Do not write a manual `Job` with `cancel()` and `launch` again. An addition to a screen takes
  `successData()` (`architecture/data.md` § Response). The reference is `PhotoLogic`.
- A backend failure does not touch what is shown: with a saved row the screen keeps it (offline works), without a row
  `Resource.Error` with a code comes. A failed write to the database does not turn into an error if the row is already
  shown.
- Random photos (`getRandomPhoto`, `getRandomPhotos`): a call with `forceRefresh` (shuffle, retry after a failure)
  asks the backend for a new set and saves it into `photo` and into the list `photos:random:…`; opening a screen
  (`forceRefresh = false`) shows a set younger than `CacheTtl.Feed`. If the backend answered in such a way that the
  saved data will do (`canUseStaleData` by type: `Network`, `Server`, `RateLimited` and any 403), the last saved set
  for the same request is shown. Do not hide 401, 400 and 404 behind saved data.
- The `trackDownload` action is not written to the database: the backend requires reporting every download, the call
  cannot be skipped or substituted. `core:network` builds the file address in the chosen
  `UserSettings.downloadImageQuality` (`PhotoDownloadResponse.toFileUrl`).
- A list summary (what comes in lists) does not overwrite the details of the same photo or user (`CacheStore`):
  `exif`, tags, number of downloads, e-mail, counters stay until a full request replaces them. Picture links
  (`PhotoUrls`) stay the ones saved first: each endpoint sends its own `ixid`, and a different link would make the
  image loader download the same photo again (the picture blinks, the disk cache does not work).
- A change of data (creating, editing and deleting a collection, adding a photo) writes the backend response to the
  table and resets the age of the affected paged lists (`CacheStore.invalidateLists`): they reload on opening, and the
  saved data stays on the screen meanwhile. Open screens update by themselves, because they read the same row; the
  membership of a photo in the user's collections (`currentUserCollectionIds`) is edited in the `photo` table
  (`changePhotoMembership`).
- `UserRepository.currentUser` is a `StateFlow` built from the `user` table (the row with `isCurrent`), so the app
  starts with the saved user while the backend has not answered.
- Cleanup. When the session has ended (sign-out, 401 or the token removed in another way), `SessionDataCleaner` erases
  everything of the user. The changes still on their way are cancelled first (`AccountChanges`), so a late answer is not
  written back. It erases every table (`CacheDatabaseCleaner`), downloaded files (`FileDownloader.clear()`), the
  signed-in user, request counters (`RequestStatsRepository.reset()`) and the picture cache, memory and disk of Coil
  (`ImageCacheManager` in `core:platform`). App settings (theme, layout, language) stay. Room KMP cannot do
  `clearAllTables`, so a new table must be added to `CacheDatabaseCleaner.clearAll()`.
- Database growth. At app start `CacheDatabaseCleaner.pruneStale()` deletes what has not been loaded for longer than
  `CacheTtl.Retention`, and rows that no list refers to any more. A new table is also added to `pruneStale()`,
  otherwise it grows without limit.
- All writes of one page of a paged list (elements, order, tail, age) are one transaction (`CacheTransaction`), so
  the open lists reload once; the request stays outside it. Other writes have none: an intermediate state must be safe,
  first the elements, then the order; the start of a list is replaced in place, not deleted.

## Pagination

`androidx.paging` (multiplatform): `paging-common` in `core:common`, `paging-compose` in `core:design-system`.

- A repository of backend data gives `Flow<PagingData<T>>` through `BackendCache.pager(…)` (Room + `RemoteMediator`,
  § Cache). `createPager(pageSize) { page, loadSize -> Response<List<T>> }` from `core:common` is a paged list without
  a database, for data that we do not cache.
  The first page is 1; a page shorter than requested is the last one. `initialLoadSize` and `prefetchDistance` are
  equal to `pageSize`, do not change them: this is only about `createPager`, where otherwise the arithmetic of page
  numbers breaks. In `BackendCache.pager(…)` `prefetchDistance` is three elements (see below), `initialLoadSize` equals
  the page. Paging calls APPEND of the mediator as soon as the load of the source from Room returned `nextKey = null`,
  that is, reached the end of the saved rows (`PageFetcherSnapshot`, not `prefetchDistance`), right after the first
  page is saved, without scrolling. That is why `OpenEndPagingSource` wraps the Room source: while the list is not
  saved up to the last page (the `list_state.isEnded` flag), it gives the end of the saved rows as "there is a next
  key". Paging and the mediator request the next page only when the user has scrolled to the end: opening a new or
  stale list and a refresh cost exactly one request. A new source around Room without the wrapper, or a large
  `prefetchDistance`, bring back an extra request: a wide window shows almost the whole page at once, and the second
  one would go out without scrolling.
  A refresh that brought the same first page does not throw away the saved pages after it (`putEntries`): each of them
  has already been paid for with a request. A list marked stale (no `list_state` row) is the exception: something
  changed in it, maybe further than the first page, so its tail goes.
- Stale APPEND. Paging queues an APPEND even for an empty source while a REFRESH is running (after success the queue
  is executed: `RemoteMediatorAccessor`), and for a source reread between the writes of a page. It does not check that
  the request is stale, so `ListRemoteMediator` itself answers an APPEND without a request if the database has more
  rows than the source has seen (`itemsBefore` of the first page + elements of the pages of `PagingState`): the write
  that added rows has invalidated the old source, the new one will read them and ask further only when the user reaches
  its end. A test of the kind "APPEND with an empty `PagingState`" must pass into the state as many rows as are saved.
- Lost change. Room silently skips a write that came while the source was reading the table for the first time: the
  list is saved, but the screen is empty. That is why `OpenEndPagingSource` compares the contents of the list before
  and after the first read and answers `LoadResult.Invalid` on a difference. Do not give a Room source to a list
  without this wrapper.
- A page error comes as `ResponseException(error: ResponseError)` (`code`, `type`); the Ui takes it out of `LoadState`
  through `Throwable.responseError` (a thrown exception is an error without a code).
- A trade-off accepted deliberately: the domain interfaces (`core:domain`) give `Flow<PagingData<T>>` from AndroidX
  Paging, so `paging-common` is declared in `core:common` as `api` and is visible to `core:domain`, `core:data` and
  features. Do not introduce your own domain page type: it would duplicate `PagingData`, and `cachedIn` and
  `collectAsLazyPagingItems()` require it anyway. Other types of the Paging libraries (`PagingSource`,
  `RemoteMediator`) live in `core:common`, `core:database` and `core:data` and do not go higher.
- In `Logic` the stream is cached with `cachedForScreen(coroutineScope)` (`core:presentation`, on top of `cachedIn`),
  in the Ui with `collectAsLazyPagingItems()` (`design/foundations.md` § Lists). A `Pager` is created once per `Logic`:
  a repeated subscription takes the last `PagingData` from `cachedIn`.
- Thread. Paging runs `RemoteMediator` and `PagingSource` in the coroutine that collects the list, and `cachedIn` of
  the logic collects it on the main thread. So `ListRemoteMediator` does the request, the JSON parsing (`body<T>()`
  goes in the coroutine of the call), the mapping and the write of a page in `withContext(dispatchers.io)`, and
  `refreshableFlow` / `refreshableListFlow` use `flowOn(dispatchers.io)`. Only the repository holds dispatchers: it
  takes `AppDispatchers` in the constructor, each of its `suspend` methods is `withContext(dispatchers.io)`, each of
  its streams is `flowOn(dispatchers.io)`. A repository over the cache takes them inside `BackendCache` together with
  `CacheLoader` and `CacheStore`; `pager(…)`, `refreshableFlow(…)`, `refreshableListFlow(…)` are called on it.
  `CacheLoader` does not store dispatchers. Do not pass a separate dispatcher as a
  parameter (`ioDispatcher` and similar names): everywhere `dispatchers: AppDispatchers` and `dispatchers.io` at the
  place of the call.
  Otherwise a page loaded during scrolling is parsed in the UI thread and drops frames. Your own `PagingSource` with
  network (`createPager`) does the same in `load`.
- Lists from Room use `enablePlaceholders = true` (`CachedPager.kt`): Room reloads the source from an offset in the
  table, and without placeholders the position is lost after the source is invalidated, the list "jumps". The Ui draws
  a `null` element with the `PhotoCardPlaceholder` placeholder (`design/foundations.md` § Lists).
- Pull-to-refresh of a list is `LazyPagingItems.refresh()`: the REFRESH of the mediator goes to the network at any age
  of the list.
- A `RemoteMediator` error also comes as `ResponseException` with `ResponseError`: the screen shows it only if the
  list has no saved elements yet.