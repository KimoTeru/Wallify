# Layers

Who may call whom and where to put a new class. Applies to all code of `core:*` and `feature:*`.

Related: `architecture/overview.md`, `architecture/data.md`, `code/presentation.md`, `code/di.md`.

## Rules of the layers (CRITICAL)

1. **Feature and presentation never access repository implementations, the API, the database, DataStore or classes of
   `core:data` / `core:network` / `core:database` directly.** Only through the interfaces from `core:domain`.
2. **Interfaces** of shared repositories and services are in `core:domain`, **implementations** are in `core:data` (or
   in a platform module if it is a system service).
3. **Every screen with data has its own repository** (§ Repository of a screen). A `Logic` takes data only from it and
   never from the shared repositories of `core:domain`. There are no use cases: what they would join is joined there.
4. The result of an operation that can fail is `Response<T>` (`architecture/data.md` § Response). In presentation a
   one-off action uses `handleResponse` of the base logic (`code/presentation.md` § Action failure), loading into the
   screen state uses `.onSuccess` / `.onError` / `handleResponse` from `core:common`.
5. The screen state lives in `Logic` (`code/presentation.md`). Repositories and data managers hold no screen
   state of their own: they have only dependencies from the constructor and (repositories) data sources.
6. `core:model` models do not know about UI and network. Request and response models (`XxxRequest` / `XxxResponse`)
   are next to the API in `core:network`; the `toDomain()` / `toRequest()` mapper lies in the file of its model, there
   are no separate mapper files.
   If a value has a domain enum, the screen one is called `XxxUi`: `toDomain()` and `toPresentation()` lie in its
   file. The reference is `ContentFilter` and `ContentFilterUi`. The domain enum does not know about the screen one.
   The first parameter of `XxxUi` is its domain value (`internal val domain: Xxx`), a mapper is one line without
   listing the values and without `when`: `toDomain() = domain`,
   `toPresentation() = XxxUi.entries.first { it.domain == this }`.
   `domain` is `internal`: features cross between layers only through `toDomain()` / `toPresentation()`. Add a new
   variant only to the enum. The compiler will not catch a missing value (`first` will crash at runtime), so every
   `XxxUi` has a test "every value there and back" (the reference is `SettingsUiTest`). If the correspondence is not
   one to one (`PhotoColumnsUi`: `Auto` is `null`), write the mapper for your case.
   An `XxxUi` that a design system component draws lies in `core:design-system` next to it (`ResponseErrorTypeUi`):
   the design system does not see `core:presentation`.

## The chain

```
Ui (Compose)
  └─ Component          lifecycle and navigation
       └─ Logic         screen state, handling of UiEvent
            └─ XxxScreenRepository               data of this screen (the feature)
                 └─ Repository interface         (core:domain)
                      └─ Repository impl         (core:data)
                           ├─ RemoteDataSource   Api call + toDomain()      (core:data)
                           │    └─ Api           Ktor, answer → Response    (core:network)
                           ├─ Dao                Room                       (core:database)
                           ├─ Prefs              DataStore                  (core:datastore)
                           └─ Files              directory of downloaded files (core:platform)
```

Arrows go only down; nobody knows about the layer above itself.

## Repository of a screen

It tells in one interface what data the screen needs and hides where the data comes from.

```
feature/<name>/src/commonMain/kotlin/.../feature/<name>/
├── domain/XxxScreenRepository.kt      interface: what the screen needs, nothing more
├── data/XxxScreenRepositoryImpl.kt    takes shared repositories, joins and narrows them
└── presentation/                      XxxLogic knows only the interface
```

```kotlin
/** Data of the photo screen: the photo, its download and the collections of the signed-in user. */
interface PhotoScreenRepository {

    /** The collections the photo can be added to; empty while nobody is signed in. */
    val myCollections: Flow<List<PhotoCollection>>

    /** Starts the download in the quality the user has chosen in the settings. */
    suspend fun download(photo: Photo)
}

@Factory
internal class PhotoScreenRepositoryImpl(
    private val userRepository: UserRepository,
    private val downloadRepository: DownloadRepository,
    private val settingsRepository: UserSettingsRepository
) : PhotoScreenRepository
```

- **One per `Logic`,** not per module: a module with two screens has two. A screen without data (`SplashLogic`,
  `MainGraphLogic`) has none.
- **The name** is the screen and `ScreenRepository`: `PhotoRepository` and `CollectionRepository` are already the shared
  ones.
- **It depends only on the interfaces of `core:domain`,** never on `core:data`, the network or the database, and not on
  the repository of another screen. The borders between modules do not change.
- **It joins, chooses and narrows:** the photo quality from the settings, the collections of the one who is signed in.
  The methods are named by the needs of the screen (`myCollections`), not by the source.
- **It does not keep state** (that is the `Logic`), does not switch threads (the shared repository does) and does not
  cache.
- **A method that only passes the call on is fine here:** the interface has to be whole. It has no logic, so it has no
  test of its own.
- The same joining is needed by a second screen: it moves down, into the shared repository whose data it is.
- System actions (`ShareManager`, `ClipboardManager`, `DeviceClock`) stay in the `Logic`: they are not data.

## What goes where

| Class | Where |
|---|---|
| Repository of a screen: interface and implementation | `feature/<name>/.../domain/` and `.../data/` (§ Repository of a screen) |
| Shared repository interface (any, including `SessionRepository`, `ConnectivityRepository`) | `core/domain/.../repository/` |
| A choice over a model that only screens need (photo address by quality: `PhotoUrls.forQuality`) | extension function in `core/presentation/.../<area>/` (`photo/PhotoUrlsExt.kt`); `core:model` stays data, `core:domain` has only interfaces |
| Background loading of data and its state (the signed-in user, failure of loading it) | the repository of this data itself: the implementation loads it on its own (`UserRepositoryImpl` + its part `SignedInUser` with `CurrentUserSync`) and gives the status in the interface (`currentUserLoadError` / `retryCurrentUserLoad()`); there is no external synchronizer that pokes the repository, and no "manager" interface in the domain |
| Shared repository implementation (`XxxRepositoryImpl`) | `core/data/.../repository/` |
| Data source | `core/data/.../<area>/` (for example, `settings/`) |
| Remote source (`XxxRemoteDataSource` + `Impl`, maps the API response into domain models) | `core/data/.../remote/` |
| Data service without a repository (session synchronization, file downloading) | `core/data/.../<area>/` (`session/`, `download/`) |
| API class (requests), `XxxRequest`, `XxxResponse` | `core/network/.../api/`, `.../model/request/`, `.../model/response/<area>/` |
| Domain model | `core/model` |
| Screen properties for an enum | Domain enum in `core/model`, screen `XxxUi` in `core/presentation`, `toDomain()` / `toPresentation()` mapper in the `XxxUi` file. The reference is `ContentFilter` and `ContentFilterUi` |
| Room entity and DAO (`toEntity()` / `toDomain()` mappers are in the entity file) | `core/database/.../entity/` and `core/database/.../dao/` (`AppDatabase` and `DatabaseModule` are in the package root; converters are in `converter/`) |
| Loading with a cache in Room: `CacheLoader` (paged lists), `ListRemoteMediator`, `refreshableFlow`, `CacheStore`, list keys, database cleanup | `core/data/.../cache/` |
| Platform manager (clipboard, language, links) | interface in `core/platform/commonMain`, implementations in `androidMain` / `jvmMain` |
| Shared stateful logic for several screens (notifications, request error message) | `core/presentation/.../components/units/<name>/` |

## Packages inside a module

`org.kimoteru.wallify.core.<module>` and `org.kimoteru.wallify.feature.<name>`; inside, by area (`settings`, `config`,
`download`, `session`); the exception is shared repositories: interfaces lie in `core/domain/.../repository/`,
implementations in `core/data/.../repository/`. Names: `code/code-style.md` § Names.