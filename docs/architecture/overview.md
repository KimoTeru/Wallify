# Architecture: modules and platforms

Where things lie and which module depends on which. What each layer is and who calls whom: `architecture/layers.md`.

Related: `setup/gradle-conventions.md`, `architecture/data.md`.

## Modules

| Module | Role |
|---|---|
| `androidApp`, `desktopApp` | Platform entry points: window or `Application`, Koin start (`@KoinApplication`), creation of the root component. `applyAppGraph()` in `build-logic` gives them the list of graph modules |
| `benchmark` | Speed measurements of the Android app on a phone from outside (`code/performance.md`); does not get into the apps |
| `feature:root` | Root graph: splash, sign-in, photo and another user's profile on top of the tabs, snackbars; `RootGraphUi(component)` is the root screen, the apps set the theme around it |
| `feature:main` | Graph of the tabs of the signed-in user: feed, collections, random, studio, settings |
| `feature:splash`, `feature:auth` | Screens; `feature:auth` is the sign-in screen, shown while there is no session |
| `feature:feed`, `feature:topics`, `feature:random`, `feature:profile`, `feature:settings` | Tabs of the main navigation; `feature:profile` also opens above the navigation as another user's profile |
| `feature:photo` | Photo details: EXIF, statistics, the user's collections, downloading |
| `feature:downloads` | List of downloads: progress, cancel, retry, opening a file |
| `feature:collections` | Tab of the service collections with creating your own; the screen of one collection, which the root opens on top of the navigation |
| `core:presentation` | Base classes of a screen, shared UI blocks with logic (sheet, request error message, notifications, permissions) |
| `core:design-system` | Theme, tokens, components without business logic |
| `core:resources` | The only place for resources: strings (by area), fonts, pictures; public `Res` |
| `core:domain` | Interfaces of the shared repositories; the repositories of the screens are built on them |
| `core:data` | Repository implementations, session, file downloading |
| `core:model` | Pure `@Serializable` models |
| `core:network` | Ktor client, `Response` wrapper of requests, API classes, request and response models with mappers into domain models, network monitoring |
| `core:database`, `core:datastore`, `core:storage` | Room (data cache), DataStore, directory for downloaded files |
| `core:testing` | Repository fakes and ready data: for tests and the demo builds `benchmark` and `profile` in `androidApp`, does not get into the release (`code/testing.md` § Shared fakes and data) |
| `core:platform` | `expect`/`actual`: dispatchers, time, language, clipboard, system link navigation, the "Share" menu (`ShareManager`), picture cache, wallpaper, saving downloaded photos, system capabilities for the window (`SystemFeatures`) |
| `core:common` | No dependencies on other `core`: `Response`, `AppDispatchers`, pagination, extensions, flow utilities |

## Dependency graph

An arrow goes from a module to the one it depends on. Every `core` module may depend on `core:common` (not drawn).
Feature modules get `common`, `model`, `domain`, `presentation`, `design-system`, `resources` from the
`wallify.feature` plugin.

```mermaid
flowchart TB
    subgraph apps["Apps"]
        androidApp
        desktopApp
    end

    subgraph features["Features"]
        root["feature:root"]
        main["feature:main"]
        splash["feature:splash"]
        auth["feature:auth"]
        photo["feature:photo, downloads"]
        profile["feature:profile"]
        collections["feature:collections"]
        feed["feature:feed"]
        tabs["feature:topics,<br/>random, settings"]
    end

    subgraph ui["UI"]
        presentation["core:presentation"]
        designSystem["core:design-system"]
        resources["core:resources"]
    end

    subgraph business["Business"]
        domain["core:domain"]
        data["core:data"]
        model["core:model"]
    end

    subgraph infra["Infrastructure"]
        network["core:network"]
        database["core:database"]
        datastore["core:datastore"]
        storage["core:storage"]
        platform["core:platform"]
    end

    common["core:common"]

    apps --> features
    apps --> data
    apps --> platform
    apps --> presentation
    apps --> domain
    apps --> designSystem
    root --> feed
    root --> splash
    root --> auth
    root --> photo
    root --> profile
    root --> main
    root --> collections
    main --> collections
    main --> profile
    main --> feed
    main --> tabs
    features --> presentation
    features --> domain
    presentation --> designSystem
    presentation --> resources
    presentation --> model
    designSystem --> resources
    features --> resources
    presentation --> platform
    domain --> model
    data --> domain
    data --> network
    network --> model
    database --> model
    data --> database
    data --> datastore
    data --> storage
    data --> platform
    platform --> model
    infra -.-> common
    business -.-> common
    ui -.-> common
```

## Dependency rules

1. `core:common`, `core:model` depend on nothing (except libraries). `core:model` is only data, without logic and UI.
2. `core:domain` depends on `core:model` and `core:common`, does not know about `core:data`, network, database or UI.
   `core:presentation` depends on `core:model`: `XxxUi` is mapped into the domain enum next to itself (`toDomain()`,
   back `toPresentation()`). `core:model` does not know about UI.
3. Implementations (`core:data`) know about `domain` and the infrastructure; there is no reverse dependency.
   `core:presentation` gives `core:platform` to features through `api`: the feature logic calls a system action
   (`intentNavigator` of the base logic) itself, without the Ui.
   `core:network` depends on `core:model`: an API response model is mapped into a domain one next to itself
   (`toDomain()`), `core:model` does not know about the network. Likewise `core:database` depends on `core:model`: a
   Room entity is mapped into a domain model and back next to itself (`toEntity()` / `toDomain()`), `core:model` does
   not know about the database.
4. Feature modules do not depend on each other, except two graphs: `feature:main` assembles the tabs, `feature:root`
   assembles splash, sign-in, `feature:main` and everything that opens on top of the tabs (photo, downloads,
   collection, another user's profile, feed).
   `core:design-system` takes from `core:resources` the theme font and the shared texts of its components (states of
   the photo list); there is no reverse dependency.
5. The apps depend on all modules with Koin bindings (the list is in `build-logic`, `applyAppGraph()`) in order to
   assemble the graph; in code the apps use only `feature:root`, `design-system` (theme), `core:resources` (strings)
   and `core:domain` (`WindowStateRepository` for the Desktop window geometry, `data.md` § Storage).
6. A new dependency that adds an arrow against this graph is a reason to stop and ask.
7. A new module is created when at least one is true: it hides something the others must not see, two modules or more
   use it, it has a heavy technology of its own (code generation, a native library), or it is a screen: a feature is
   always a module. Otherwise it is a package in an existing one (`architecture/decisions.md` § The project as a whole).

## Platforms

- The app is built for three platforms: Android, macOS and Windows. macOS and Windows are one Desktop (JVM) target,
  their differences (window frame, menu, wallpaper, system settings) are resolved at run time inside `jvmMain`. There
  are no iOS targets; do not add them without a request. The build can also make a DEB for Linux, but it is not a
  target platform: do nothing separately for it.
- A new capability works on all three. Where the system does not provide it, the screen says so directly or leads to
  the system settings (the reference is `LockScreenWallpaper`). Write in the report and in the pull request what has
  not been checked on which platform: an installer is built only for the OS on which the task is run
  (`setup/commands.md`).
- In `commonMain` only multiplatform APIs: `kotlin.*`, `kotlinx.*`, Compose Multiplatform, Ktor, Room KMP, Koin. No
  `android.*`, `java.*`, `javax.*`.
- A platform implementation is `expect`/`actual` in one module: the interface or `expect` in `commonMain`, the
  implementations in `androidMain` and `jvmMain`. Such code is in `core:platform`, `core:storage`, `core:datastore`,
  `core:database`, `core:network`, `core:design-system` (app language, wide layout flag) and `core:presentation`
  (`PlatformBackHandler`). `core:common` has only `jvmMain`: the directory of the Desktop app (`appDirectory`), shared
  by the database, DataStore and downloaded files. A new platform part in another module is allowed if the module
  itself needs it; the list above is then extended.
- The exception is `take_permission` in `core:presentation`: it exists only in `androidMain`, on Desktop there are no
  permissions and no counterpart is needed (`code/presentation.md` § Shared blocks (`core:presentation`)).
- If `androidMain` and `jvmMain` need the same JVM code, a small duplication is acceptable for now; create a shared
  intermediate source set only on request.
- Do not leave `TODO` or `return null` instead of an implementation on one of the platforms.