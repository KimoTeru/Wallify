# Layers

Who may call whom and where to put a new class. Applies to all code of `core:*` and `feature:*`.

Related: `architecture/overview.md`, `architecture/data.md`, `code/presentation.md`, `code/di.md`.

## Rules of the layers (CRITICAL)

1. **Feature and presentation never access repository implementations, the API, the database, DataStore or classes of
   `core:data` / `core:network` / `core:database` directly.** Only through interfaces and use cases from `core:domain`.
2. **Interfaces** of repositories and services are in `core:domain`, **implementations** are in `core:data` (or in a
   platform module if it is a system service).
3. **A use case** is one responsibility, one public `invoke`, base classes in `core:domain/.../usecase` (`UseCase`,
   `SuspendUseCase`, `FlowUseCase`). Create one when the logic is needed by several screens or it is not a single call
   of a repository. A one-line wrapper around a repository is not a use case.
4. The result of an operation that can fail is `Response<T>` (`architecture/data.md` § Response). In presentation a
   one-off action uses `handleResponse` of the base logic (`code/presentation.md` § Action failure), loading into the
   screen state uses `.onSuccess` / `.onError` / `handleResponse` from `core:common`.
5. The screen state lives in `Logic` (`code/presentation.md`). Repositories, use cases and data managers hold no screen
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
            └─ UseCase* / Repository interface   (core:domain)
                 └─ Repository impl              (core:data)
                      ├─ RemoteDataSource  Api call + toDomain()       (core:data)
                      │    └─ Api  Ktor, answer → Response             (core:network)
                      ├─ Dao        Room                            (core:database)
                      ├─ Prefs      DataStore                       (core:datastore)
                      └─ Files      directory of downloaded files   (core:storage)
```

Arrows go only down; nobody knows about the layer above itself.

## What goes where

| Class | Where |
|---|---|
| Repository interface (any, including `SessionRepository`, `ConnectivityRepository`) | `core/domain/.../repository/` |
| Use case | `core/domain/.../usecase/<area>/` |
| A choice over a model that only screens need (photo address by quality: `PhotoUrls.forQuality`) | extension function in `core/presentation/.../<area>/` (`photo/PhotoUrlsExt.kt`); `core:model` stays data, `core:domain` has only interfaces and use cases |
| Background loading of data and its state (the signed-in user, failure of loading it) | the repository of this data itself: the implementation loads it on its own (`UserRepositoryImpl` + its part `CurrentUserSync`) and gives the status in the interface (`currentUserLoadError` / `retryCurrentUserLoad()`); there is no external synchronizer that pokes the repository, and no "manager" interface in the domain |
| Repository implementation (`XxxRepositoryImpl`) | `core/data/.../repository/` |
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
`download`, `session`); the exception is repositories: interfaces lie in `core/domain/.../repository/`,
implementations in `core/data/.../repository/`. Names: `code/code-style.md` § Names.