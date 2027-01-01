# Patterns

Which pattern solves which problem and how it looks in this project. Read before you create a new class, interface or
base type.

Related: `code/quality.md`, `architecture/layers.md`, `code/presentation.md`.

## How to choose

1. The problem first, then the pattern. You cannot name the problem in one sentence: no pattern is needed.
2. A Kotlin tool matters more than a scheme from a book: a lambda instead of an interface with one method, `sealed`
   instead of a hierarchy of states, named arguments instead of a builder, `by` instead of a wrapper by hand.
3. Something similar is already solved in the project: take the same form (column "Reference"), do not add a second way
   next to it.
4. The pattern is not in the project yet or it adds a layer: propose it to the user first (`code/quality.md` § Order of
   work).
5. Put the pattern name into the class name when it helps (`HttpClientFactory`); do not write `XxxManager` and
   `XxxHelper` without meaning.

## Architectural

| Pattern | When | Reference |
|---|---|---|
| Shared repository | One kind of data for the whole app | `CollectionRepository` and `CollectionRepositoryImpl` |
| Repository of a screen (a facade) | Every `Logic` with data | `XxxScreenRepository` (`architecture/layers.md` § Repository of a screen) |
| Data source | One source: API, DataStore | `PhotoRemoteDataSource`, `DataStoreUserSettingsDataSource` |
| One-way flow (MVI) | Every screen: `UiEvent` → `Logic` → `UiState` | `feature/random` |
| Dependency injection | Every class with dependencies, through the constructor (`code/di.md`) | `PhotoLogic` |
| Mapper | A layer boundary; an extension function in the model file | `XxxResponse.toDomain()`, `XxxEntity.toDomain()` |
| Single source of truth | Backend data: the network writes to the database, the screen reads the database | `CacheLoader`, `ListRemoteMediator` |
| Result instead of an exception | An operation that can fail | `Response`, `ApiFailure` |

## Creational

| Pattern | When | How we do it |
|---|---|---|
| Factory method | Creation needs rules or a name | function `of` in a `companion object`: `ResponseErrorType.of` |
| Factory | An object is assembled from several dependencies or in different kinds | `HttpClientFactory` (`create`, `createPlain`) |
| Abstract factory | A family of objects depends on the platform | an interface and platform classes: `DatabaseBuilder` |
| Builder | Many steps or a nested structure | named arguments with default values; for nesting, the library DSL (`HttpClient { … }`), `buildList`. Do not write your own `Builder` class for a model |
| Singleton | One instance per app | `@Singleton` of Koin. `object` only without state (`EndpointTemplates`) |
| Prototype | A changed copy | `data class` and `copy()` |

## Structural

| Pattern | When | How we do it |
|---|---|---|
| Adapter | Someone else's or a platform API under your own interface | `AuthBrowser`: `AndroidAuthBrowser`, `JvmAuthBrowser` |
| Facade | Hide several sources behind a simple call | a repository; `handleResponse` of the base logic |
| Decorator | Add behavior without changing the class | `OpenEndPagingSource` around the Room source; a `Modifier` chain |
| Composite | A tree of parts of the same kind | A composable with a `content` slot |
| Proxy | Postpone an expensive object | `by lazy`, `Lazy<T>` in the constructor |
| Flyweight | One immutable object for everyone | `AppIcons`, theme tokens |
| Bridge | Two independent axes of change | two parameters instead of inheritance: `GlassLevel` and the glass material |
| Wrapper type | Two objects of one type get mixed up in the graph | `DownloadHttpClient` |

## Behavioral

| Pattern | When | How we do it |
|---|---|---|
| Observer | Data changes over time | `StateFlow`, a `Flow` from Room; `CurrentUserSync` |
| State | States exclude each other | `sealed interface`: `Resource`, `ApiFailure` |
| Strategy | The caller chooses the algorithm | a lambda parameter (`fetch`, `toDomain` in `CacheLoader.pager`) or an `enum` with a function (`forQuality`) |
| Command | An action is passed as data | `UiEvent`; `onAction` in `NotifierModel` |
| Template method | A shared order of steps, one step differs | the `Base…` classes of screens. A new base class only after a discussion |
| Chain of responsibility | A request passes through independent handlers | Ktor plugins (`plugin/` in `core:network`) |
| Mediator | Participants must not know about each other | the navigation graph: a screen calls a callback and does not know where the transition leads |
| Memento | Restore state | `rememberSaveable` with a `Saver` (`rememberPhotoGridState`), a serializable `Config` |
| Iterator | Traversal without knowing the structure | `Flow`, `PagingData`, Kotlin sequences |
| Visitor | Different actions over a closed set of types | `when` over `sealed` without `else` |
| Interpreter | Your own expression language | not used |

## What we do not do

- An interface with a single implementation inside one module. It is needed at a layer boundary, for platforms or for a
  fake in a test.
- A `BaseXxx` for the sake of two shared lines: extract a function.
- An `isXxxMode` flag that changes half of a function: these are two functions.
- A catch-all `Utils` class and a `Manager` for every case.
- An event bus for the whole app: a connection is visible only through a callback, a flow or a repository.
- A service locator (`KoinPlatform.getKoin().get()`) outside `main()`.

## Sources

- [Patterns catalog](https://refactoring.guru/design-patterns/catalog): the problem and the scheme of each pattern.
- [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html): factory functions, default values,
  `sealed`.