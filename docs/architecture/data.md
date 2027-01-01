# Data: Response, network, session, storage, files

How the data layer is built. What goes where by layer: `architecture/layers.md`. The cache in Room and paged lists:
`architecture/cache.md`.

Related: `setup/config-and-secrets.md`, `code/di.md`, `design/foundations.md` § Lists.

## Response

`Response<T>` from `core:common` is the only result type of a data operation: `Response.Success(data)` or
`Response.Error(ResponseError(message, code))`. There is no second result type.

- `code` is the HTTP status; `ResponseError.DEBUG_ERROR_CODE` (`-1`) if there is no code (network unavailable,
  parsing error); the one other code of our own is `RETURN_ADDRESS_BUSY_CODE` (`-2`): the sign-in found its return
  address taken.
- The error type is `ResponseError.type` (`ResponseErrorType`, `core:common`): `Network` (no code), `BadRequest`,
  `Unauthorized`, `Forbidden`, `RateLimited`, `NotFound`, `Server` (5xx), `Unknown`. It does not depend on the
  backend; make decisions about an error (`isUnauthorized`, `canUseStaleData`, the text on the screen) by the type,
  not by comparing `code` with numbers. `core:network` recognizes a request limit that the backend sends with the same
  status as another error (403) and sets `ResponseError.isRateLimited`; 429 is `RateLimited` without the flag.
- Handling: `map`, `flatMap`, `onSuccess`, `onError`, `handleResponse`, `getOrNull`; dependent calls in a row use
  `combineResponse` (up to five steps), independent ones use `combineResponses`.
- A block that can throw is wrapped in `responseOf { … }`: `CancellationException` is rethrown, everything else
  becomes `Response.Error`.
- A typed error (a code, an enum of the backend) is `DetailedResponse<T, E>`; `executeRequestWithErrorCode` returns
  `DetailedResponse<T, Int>`.
- `Resource<T>` (`Loading` / `Success` / `Error`) is not a second result type but the state of a stream for the UI: a
  wrapper of `Flow` values with loading, first of all of data from the Room cache (`Flow<Resource<T>>`, `architecture/cache.md` § Cache).
  `Response<T>` is the outcome of a one-off operation (a `suspend` call, a request to the API, a user action): it is
  already received and has no "loading" state. Rule: a one-off operation returns `Response`, a stream of values that
  the screen follows returns `Flow<Resource<T>>`. `Response` turns into `Resource` through `asResource()`, a stream of
  responses through `asResourceFlow()` (it adds `Loading` at the start); `Flow<T>.asResource()` wraps values in
  `Success` and turns an exception (except `CancellationException`) into `Resource.Error`. There is no way back: the
  data layers do not accept `Resource`. An addition to a screen that has no loading and failure of its own (profile
  statistics, collections on the photo screen) takes only the data: `Flow<Resource<T>>.successData()`, not
  `if (resource is Resource.Success)`.
- An expected failure (network, server, limit) is a value (`Response.Error`, `Resource.Error`), not an exception: this
  way it cannot be skipped, and a forgotten `catch` does not crash the logic. Use an exception only where a library
  has no other channel: a Paging page (`LoadState.Error`) carries `ResponseException(error: ResponseError)` (`code`,
  `type`), and the Ui gets it through `Throwable.responseError` (a foreign exception is an error without a code).
- `catch (error: Exception)` in `suspend` code always lets `CancellationException` through.

## Network

`core:network`. One `HttpClient` from Koin, built by `HttpClientFactory`.

- A request is `executeRequest<XxxResponse> { client.get("path") }`, it returns `Response<XxxResponse>`. Non-2xx turns
  into `Response.Error` with the HTTP code; the text is taken from the body (`ApiErrorBody`: `errors`, `message` or
  `error`). A 403 with `X-Ratelimit-Remaining: 0` or the text `Rate Limit Exceeded` gets `isRateLimited`
  (`toResponse`).
- An API class is a small class with `HttpClient` in the constructor and methods per endpoint; relative paths, without
  the base address.
- The base address, timeouts, logging and static headers come from `NetworkConfig`. The address and everything
  specific to the backend (names and format of the authorization and version headers) is defined in
  `apiNetworkConfig`. Names of query parameters, formats of request bodies, the `XxxRequest` / `XxxResponse` models
  are in the API classes (`api/`) and in `model/request`, `model/response` of the `core:network` module. The rest of
  the code does not know these details: a repository accepts models and enums from `core:model`, and the API class
  turns them into strings and parameter values (`toQuery()` in `api/RequestParameters.kt`).
- A response model (`XxxResponse`) is full: it has all the fields from the backend documentation, so that a change in
  the needs of the app does not require editing the network. `@Serializable` with `@SerialName` for snake_case, each
  property has its annotation on its own line; optional fields are `null` by default, lists are `emptyList()`. Dates
  stay strings: there is no date library in the project. A field without a documented shape is `JsonElement` /
  `JsonObject`.
- A domain model (`core:model`) has only what the app needs; without default values, `null` where the data may be
  absent, otherwise substitute a value in the mapper (`?: String.Empty`, `?: 0`). Add a new field to the model when a
  screen needs it; `XxxResponse` already has it.
- A mapper is a public extension function in the same file as the model: `XxxResponse.toDomain()` under the response
  model, `XxxParams.toRequest()` under the request model. There are no separate mapper files; each nested model has its
  own `toDomain()`. `XxxRemoteDataSourceImpl` calls it (import `…model.response.<area>.toDomain`).
- The mapper decides what is backend-specific: the mark of an illustration topic (`Topic.isIllustration`) is derived in
  `TopicResponse.toDomain()`. Such topics are stored in Room in full, and the repository of the screen removes them
  through `PagingData.filter` (`TopicsScreenRepositoryImpl`): a filter before `ListRemoteMediator` would make a full
  page short, and the list would "end" earlier.
- A request with a body is a form (`formContent(...)` from `core:network`), `null` fields do not get into the body.
- A response with an empty body (204) is `executeRequest<Unit>`.
- The chain for backend data: `XxxApi` (`core:network`, `Response<XxxResponse>`) → `XxxRemoteDataSource` + `Impl`
  (`core/data/.../remote/`, calls the API and `toDomain()`) → `XxxRepository` + `Impl` (pagination, cache in Room:
  `architecture/cache.md` § Cache). Methods: `getXxx`, `searchXxx`, paged ones are `getXxxFlow`.
- HTTP logging is on in the debug build and off in release (`AppBuild` from `core:network`): on Android it is the
  `debuggable` flag of the app, on Desktop the `wallify.debug` property, which only the `run` and `hotRun` tasks set
  (`build-logic`). The `Authorization` header is hidden in the logs (`sensitiveHeaders`). Ktor writes through `log`
  from `core:common` (tag `Http`), not through its own `Logger.DEFAULT`. Inside Ktor itself SLF4J remains: the
  `slf4j-simple` provider is connected in `core:network` and lets through only warnings (`simplelogger.properties`).
- Check the type of a response field against a live response, not against the name: the `id` of a collection is a
  string. A field with a different type breaks the parsing of the whole response, nothing gets into the database, and
  every opening of the screen spends a request again.
- Dynamic headers (user token, language) are added by `AuthHeadersPlugin` from `HeadersCollectorRepository`; do not
  set them by hand in requests. It also reports a rejected user token (§ Session).
- Request accounting is `RequestStatsPlugin` of the API client (`DownloadHttpClient` is not counted): for every
  backend response it puts the endpoint template (`GET /photos/{id}`) and the limit from the response headers into the
  queue of `RequestStatsCollector`. Path templates are `EndpointTemplates` in `api/`, names of the limit headers are in
  the plugin; a new path in an API class is also added to the templates (otherwise it is counted as
  `GET /<first segment>/*`). `RequestStatsRepository` (`core:data`, starts with Koin) counts and stores: one
  `StateFlow`, saved to DataStore a second after the last change. A screen sees only `RequestStats` from `core:model`.
- To download arbitrary files a separate `DownloadHttpClient` is used, without a base address and without API
  headers: the key does not leak to third-party hosts.
- The network state is `NetworkMonitor`; features see it only as `ConnectivityRepository` from `core:domain`. Online
  means access to the internet, not an interface that is up: on Android it is the default network
  (`registerDefaultNetworkCallback`) with `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED`, take the state from
  `onCapabilitiesChanged`, not from a synchronous read inside the callback (race); on Desktop it is a TCP connection to
  the API host once every few seconds. The monitor works between `start()` and `stop()` (the root calls them in
  `onResume` / `onPause`), `start()` rereads the state. `ConnectivityRepository` smooths it: "offline" counts only if
  it has held for `OFFLINE_GRACE` (3 s), "online" counts at once. Otherwise a change of network or a check of a new
  network gives "offline" for a moment, and the "no internet" snackbar blinks. Smoothing is only in the repository,
  platform monitors give the raw state.
- A new API class is tested through `MockEngine` (`NetworkClientTest`).

## Photo backend

The API (Unsplash) rules that the code follows:

- Show pictures only by the URL from the response (`PhotoUrls`); change the size with the parameters of this URL, do
  not remove `ixid` from it. Do not send the key to the picture host: `DownloadHttpClient` downloads the files.
- Every "download" of a photo (save, set as wallpaper) is accompanied by `PhotoRepository.trackDownload(photoId,
  quality)`; do not download the file without this call.
- When showing a photo, name the author and the source with links to their profiles; add
  `utm_source=<app name>&utm_medium=referral` to the links. The network layer does this (`withReferral()` in the
  mappers of `Photo.htmlUrl` and `User.profileUrl`): screens open these links as they are.
- The app itself downloads a photo, do not open the browser (§ Downloading files).
- Camera and shooting settings (`Photo.exif`) and the membership of a photo in the user's collections
  (`Photo.currentUserCollectionIds`) come only in the full photo (`getPhoto`), lists do not have them.
- The page limit is 30 (`DEFAULT_PAGE_SIZE`); in demo mode 50 requests per hour, running out arrives as 403.
- Do not use the name of the backend in the app name or in the icon.
- User requests (`/me`, the user's collections, changing a photo) work only with the user token (`Bearer`, see
  § Session); with only the access key the backend answers 401.
- A photo cannot be uploaded through the API (there is no endpoint): the screen opens the upload page of the site
  (`UserRepository.uploadPageUrl`) in an external browser. Addresses of the site pages live in `WebLinks`
  (`core:network`) and are built from `WEB_BASE_URL` from `ApiNetworkConfig.kt`, not in the API classes with requests;
  and when the user has returned (`onResume`), it resets the saved lists of their photos (`invalidateUserPhotos`) and
  loads the profile again.
- The search language is `lang` of the photo search (`SearchRepository` takes it from `UserSettings.languageTag`;
  `null` and English are not sent). Search not in English is a beta of the backend, enabled on request of the key
  owner; the language is part of the key of the saved list, so that results of different languages do not mix.

## Session

- `SessionRepository` stores the user token in DataStore (`updateAuthToken`, `clear`). Without a token the app works
  as an anonymous client with the static key.
- `SessionHeadersSynchronizer` starts together with Koin and brings the token and the language (from `UserSettings` or
  the system one) into `HeadersCollectorRepository`. The token goes as `Bearer <token>`, replacing the static
  authorization header.
- An expired session is the business of the data layer, one mechanism for any request. `AuthHeadersPlugin`
  (`core:network`) notices a 401 response to a request that went with the user token (`Authorization: Bearer …`) and
  puts this header into `SessionExpiryCollector` (a queue, like in `RequestStatsCollector`). `SessionExpiryHandler`
  (`core:data`, starts with Koin) reads the queue and clears the session with `session.clear()` if the header is still
  the current one (a late response to a request with the old token does not throw out the new user); then
  `SessionDataCleaner` erases the data, and the root graph shows sign-in by `isSignedIn`. A 401 of the anonymous client
  (static key) and of the OAuth pages (the exchange of a code for a token goes without `Bearer`, its 401 is a refusal
  to the app, `AuthApiError`) do not touch the session. The screen, the root and `handleResponse` do and show nothing
  on 401; do not write your own cleanup on 401 next to it.
- Screens do not load data that many screens need (the signed-in user). The repository itself loads it and keeps it in
  a `StateFlow` (like `TraktAuthRepository` in Tivi): `UserRepositoryImpl` is created together with Koin and through
  its part `SignedInUser` with `CurrentUserSync` (`core:data`, `session/`; the latter is a separate class only for the
  sake of a test without a database)
  follows `Authorization` from `HeadersCollectorRepository` (not the saved token: the request must go out already with
  the new token). On a new token it loads the user, without a token it erases the user, but only if there is no token
  in storage either: the client starts without a token and gets it from storage a bit later, and such a start is not a
  sign-out (otherwise the saved user would be erased at every launch, and the profile without network would be empty).
  A screen reads `UserRepository.currentUser`; the own profile opens with the saved user already there. A saved user
  younger than `CacheTtl.Item` is not loaded again (app launch without a request), but only within the same session:
  the saved user is bound to the token it was loaded for (a hash of `Authorization` in DataStore, do not store the
  token itself a second time), and a new token is a sign-in, possibly to another account, and always loads `/me`. The
  `/me` response sets the profile age `ItemKeys.user`: the own profile of the same user is not asked for a second time.
  Loading is an internal matter of the repository: there is no "load yourself" method in the interface, and nobody
  calls it from outside.
- The data layer does not show dialogs, but does not hide failures either: the repository itself gives out the state of
  its loading, not a separate "manager" in the domain. A failure to load the signed-in user is
  `UserRepository.currentUserLoadError`, the retry is `retryCurrentUserLoad()`. The root (`RootGraphLogic`) decides
  what to show: a failure (not 401) gives a snackbar with "Try again", but only while the device is online: without
  network the snackbar about the internet is already visible, and the loading repeats by itself every time the network
  returns. The background retry waits for the network to return or for the user's button, it does not spin on a timer.
- User sign-in is `AuthRepository.signIn()` (OAuth, authorization code, system browser): in one call it opens the
  sign-in page, waits for the user to return, exchanges the code for a token and puts it into `SessionRepository`; the
  screen does not see the token. The result is `Response<Boolean>`: `true` signed in, `false` refused or did not return
  within 5 minutes, `Error` means the browser did not open or the backend rejected the code. The waiting is cancelled
  by cancelling the coroutine. Sign-out is `signOut()`; the token does not expire, there is nothing to revoke it with
  on the backend. The root graph decides which screen to show by the session (`code/navigation.md` § Screen by
  session).
- The browser is opened by the platform `AuthBrowser` (`core:platform`), which knows its `redirectUri` itself: Android
  uses the link `wallify://oauth/callback`, which `MainActivity` (`singleTask`) accepts and passes to
  `AuthRedirectBus`; Desktop uses a temporary HTTP server on `127.0.0.1` (`JvmAuthBrowser`) that lives only while the
  waiting goes on.
- Every sign-in has its own `state` (`AuthStateSource`, `core:data`). The browser waits for an address that
  `AuthApi.parseRedirect` accepts for that `state`: the rule is in this one place, the platforms only ask it.
- Authorization addresses, the list of permissions and field names are in `AuthApi` (`core:network`); `redirect_uri`
  comes to it as an argument. The secret key goes only into the token request.

## Storage

| What | Where | Rule |
|---|---|---|
| Relational data and cache of backend responses | `core:database` (Room KMP) | The version of `AppDatabase` is always 1 before the first release, do not raise it when editing an entity; there are no migrations: the database stores only a copy of backend data, and `SchemaResetDriver` notices a change of schema by the fingerprint of the tables and recreates it (`fallbackToDestructiveMigration`). The schema is exported to `schemas/`. While the project is not released; before the release this rule is reconsidered. How the cache is built: `architecture/cache.md` § Cache |
| Settings and small values | `core:datastore` (`DataStorePrefs`) | `core:datastore` is only a key-value storage without the meaning of fields. What exactly is stored (for example, the language) is described by a model in `core:model`, mapping and access are in `core:data`; a feature reads only through a repository |
| Downloaded files | `FileDownloader` (`core:data`), directory from `CacheDirectoryProvider` (`core:platform`) | Only files; there is no data cache in memory or on disk next to Room |

- The size, position and mode of the Desktop window (`WindowGeometry` in `core:model`) go through
  `WindowStateRepository` (`core:domain`) → `core:data` → the shared DataStore (key `window_geometry`); there is no
  second DataStore file. This is the state of the platform window, not a user setting, so it is not in `UserSettings`.
  Only the mapping onto Compose/AWT stays in `desktopApp` (`WindowGeometryMapping.kt`): minimum size, a position off
  the screens, size and position are written only in `Floating` mode (leaving a maximized window returns to the last
  ones), the mode is written always. Read once synchronously before `application {}` (`runBlocking`), so that the
  window opens at the right size at once; on closing write synchronously, so that the last geometry is not lost.
- Android backup is turned off entirely: the session token lies in DataStore next to the settings, the database is a
  copy of the backend. `allowBackup="false"` on Android 12+ does not turn off the transfer to a new device, so all
  directories are excluded both in `data_extraction_rules.xml` (cloud and transfer) and in `backup_rules.xml`
  (Android 11 and lower). If data worth transferring appears (only settings), make a separate DataStore file without
  the token and `include` only it.
- Platform providers (`AndroidXxx` / `JvmXxx`) give the paths to files and the database; there are no paths like
  `/data/...` in `commonMain`. On Desktop everything lies in `~/.wallify`, and take the path only from
  `appDirectory()` (`core:common`, `jvmMain`): it closes the directory to other users of the computer, the token lies in it.
- User settings are `UserSettings` (`core:model`) through `UserSettingsRepository`; read the language and other fields
  from there, not from DataStore directly. Change them with a function of the saved value
  (`update { settings -> settings.copy(…) }`): the repository applies changes one after another. A ready object
  assembled from the screen state would overwrite a change that has not reached the screen yet.
- A saved value that cannot be read (broken JSON, unknown enum) is not an error: the data source returns the default
  value and writes to the log. A damaged DataStore file is replaced with an empty one (`corruptionHandler`). The root
  reads these streams at launch, and an exception in them would close the app.
- Request counters (`RequestStats`) lie in DataStore and are erased together with the session (`architecture/cache.md` § Cache, Cleanup). The
  request limit is taken only from the response headers of any endpoint: the backend sends in them the remainder of
  the whole key, already with the requests of other devices, so there is no separate request for the sake of the limit
  (the backend has no free endpoint). It is saved together with the time of the response
  (`RateLimit.receivedAtMillis`). The backend resets the limit at the start of every hour, and the repository does the
  same in `stats` (when reading the saved value and at the start of every hour), so `stats` is always up to date and
  the screen recalculates nothing; "—" only before the first response.
  The history by days (`RequestStats.daily`) is counted by the user's local day: "now" from `TimeProvider`, the time
  zone offset from `TimeZoneProvider` (`core:platform`), no date library is needed for this. Only the 31 latest days
  are stored (older ones are trimmed on write), the history has only days with requests;
  `RequestStatsRepository.lastDays` gives a series of exactly N days with zeros, it takes "today" at the moment of the
  call. A new field of a saved model has a default value, so that the earlier JSON can be read.

## Downloading files

`FileDownloader` (`core:data`): `getOrDownload(url, name)` returns the path to the file in the cache and does not
download it again.

- Parallel requests for one file wait for the first download.
- A file is written to a temporary path and moved atomically; an empty response is an error, not a file. The same goes
  for every file that is later found by its name, a copy in the user's folder too: a half of a file must never have the
  final name.
- The extension is determined by the URL (`formatFromUrl`); the file name is `name` brought to a safe form.
- `sizeOf(url)` learns the weight of a file with one headers request. The picture server is not part of the backend
  limit.
- The cache is cleared on sign-out. Copy a file that the system needs afterwards too (wallpaper on Desktop) into your
  own folder `appDirectory()` (`JvmWallpaperSetter`): the user can delete a photo from the downloads.
- Download a photo file only through `DownloadRepository`: it reports the download to the backend (`trackDownload`),
  its rules require this.
- A file goes to disk in chunks, do not keep it whole in memory.

Photos that the user downloads are managed by `DownloadRepository`: a queue of two files, progress, cancel, retry and
history in DataStore. Screens only show its `downloads` and call `start` / `retry` / `remove`, they do not create
downloads of their own. The root reports the end of each download (`results` in `RootGraphLogic`): the user can be on
any screen. Only a whole file is given to the user, through `PhotoFileStore` (`core:platform`): `Downloads/Wallify` on
a computer, the `Wallify` album in the gallery on Android. These files belong to the user: signing out of the account
erases the list, but not them. Before Android 10 the file lies in the folder of the app and its address comes from the
`FileProvider` of `core:platform`: a gallery address needs a read permission there, and the app asks for none.

`WallpaperRepository` sets the wallpaper in the app scope: a closed screen does not interrupt the setting. The screen
shows the stage from `change` (`WallpaperStage`), the root reports the result (`results`).
`DownloadRepository.getOriginal` takes the photo: first the saved original (by the list, then by the file name in the
folder), and only if there is none, a download into the same place. Do not download one photo a second time. A name
without a suffix is always the original, a smaller file has the quality in its name (`…-high.jpg`). Do not call
`WallpaperSetter` directly from features. The user decides which part of the photo is visible: `WallpaperPlacement`
carries for each screen its own `WallpaperCrop` in fractions of the sides (pixels are impossible: the frame shows a
reduced photo, while the original is set). The platform reads only this part from the file, do not take the whole
original into memory. The frame is given by `ZoomState(isFraming = true)`, the part by `visiblePart()`. The edge of the
frame can be beyond the photo: there the colors of its border continue, matte next to the photo and a flat fill
further, the layers dissolve into each other (`WallpaperLayer`). An enlarged copy and a reflection did not fit: a
second identical photo is visible. Space opens only above the photo, for the clock, while at the sides and at the
bottom it fits tight: at the side there are sky, forest and ground at once, and their colors stretch into stripes. The
exception is a vertical photo on a wide computer screen: by width only a narrow strip of it would remain. Space opens
not for every photo, only for one with a calm top (`WallpaperRepository.hasCalmTop`): over foliage and rocks the fill
looks like a patch, such a photo stays full screen. The threshold was picked on pictures (`PhotoTop.isCalm`), change it
only after comparing the selection on the same ones. The mock-up and the file take the layers from one place, otherwise
the screen will not have what the user chose.