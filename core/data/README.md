# `:core:data`

Implementations of the repositories from `core:domain`: cache in Room, session, file downloads, wallpaper.
There must be no UI and no backend details (address, headers, request parameters) here.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> data
    data["core:data"] --> domain["core:domain"]
    data --> model["core:model"]
    data --> network["core:network"]
    data --> database["core:database"]
    data --> datastore["core:datastore"]
    data --> platform["core:platform"]
    data --> common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class data self
    class apps ui
    class network,database,datastore,storage data
    class domain,model domain
    class platform,common base
```

## Inside

The main path, using photos as the example: the screen reads only Room, the network updates it.

```mermaid
flowchart TB
    repo["PhotoRepositoryImpl"]
    loader["CacheLoader"]
    mediator["ListRemoteMediator"]
    remote["PhotoRemoteDataSource"]
    api["PhotosApi (core:network)"]
    store["CacheStore"]
    dao["PhotoDao (core:database)"]
    download["DownloadRepositoryImpl"]
    files["FileDownloader"]
    session["SessionDataCleaner"]
    cleaner["CacheDatabaseCleaner"]
    changes["AccountChanges"]
    saved["SavedUserData"]

    repo -->|"pager"| loader
    loader --> mediator
    mediator -->|"page, via fetch"| remote
    mediator -->|"save, via saveItems"| store
    repo -->|"one photo"| remote
    remote --> api
    store --> dao
    repo -->|"reads Flow"| dao
    download --> remote
    download --> files
    repo -->|"change"| changes
    session -->|"sign-out: cancel"| changes
    session -->|"then wipe"| saved
    saved --> cleaner
    cleaner --> dao

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class repo,loader,mediator,remote,store,download,files,session,cleaner,changes,saved self
    class api,dao data
```

## Where to start

| Task | File |
|---|---|
| Repository with a cache (reference) | [PhotoRepositoryImpl.kt][photo-repository] |
| Cache: lists, single items, freshness | [cache/](src/commonMain/kotlin/org/kimoteru/wallify/core/data/cache) |
| Sign-in, sign-out, expired session | [session/](src/commonMain/kotlin/org/kimoteru/wallify/core/data/session) |
| The user's downloads | [DownloadRepositoryImpl.kt][download-repository] |
| New request to the backend | [remote/](src/commonMain/kotlin/org/kimoteru/wallify/core/data/remote) |

[photo-repository]: src/commonMain/kotlin/org/kimoteru/wallify/core/data/repository/PhotoRepositoryImpl.kt
[download-repository]: src/commonMain/kotlin/org/kimoteru/wallify/core/data/repository/DownloadRepositoryImpl.kt

## Rules

- [cache.md § Cache](../../docs/architecture/cache.md#cache)
- [data.md § Session](../../docs/architecture/data.md#session)
- [cache.md § Pagination](../../docs/architecture/cache.md#pagination)
- [data.md § Downloading files](../../docs/architecture/data.md#downloading-files)