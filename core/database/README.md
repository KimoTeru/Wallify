# `:core:database`

Room database, the cache of backend data: entities, DAOs and database creation on Android and Desktop.
There must be no network requests and no decisions about data freshness here: that is `core:data`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> database
    data["core:data"] --> database
    database["core:database"] --> model["core:model"]
    database --> common["core:common"]
    database --> room["Room, SQLite, Paging"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class database self
    class apps ui
    class data data
    class model domain
    class common,room base
```

## Inside

```mermaid
flowchart TB
    module["DatabaseModule"]
    builder["DatabaseBuilder"]
    reset["SchemaResetDriver"]
    db["AppDatabase"]
    dao["PhotoDao, UserDao and others"]
    list["ListDao"]
    entity["XxxEntity"]
    converters["DatabaseConverters"]
    cache["CacheStore (core:data)"]

    module -->|"build"| builder
    builder --> reset
    builder --> db
    db --> dao
    db --> list
    cache -->|"toEntity()"| entity
    cache --> dao
    cache --> list
    dao --> entity
    db --> converters

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class module,builder,reset,db,dao,list,entity,converters self
    class cache data
```

`ListDao` stores the order and age of lists separately from the items themselves.

## Where to start

| Task | File |
|---|---|
| New table | [AppDatabase.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/database/AppDatabase.kt) |
| Entity fields and mappers | [entity/](src/commonMain/kotlin/org/kimoteru/wallify/core/database/entity) |
| Queries | [dao/](src/commonMain/kotlin/org/kimoteru/wallify/core/database/dao) |
| Database creation, schema change | [builder/](src/commonMain/kotlin/org/kimoteru/wallify/core/database/builder) |
| Clearing a new table | [CacheDatabaseCleaner.kt][cleaner] |

[cleaner]: ../data/src/commonMain/kotlin/org/kimoteru/wallify/core/data/cache/CacheDatabaseCleaner.kt

## Rules

- [data.md § Storage](../../docs/architecture/data.md#storage): database version and migrations
- [cache.md § Cache](../../docs/architecture/cache.md#cache)
- [layers.md § What goes where](../../docs/architecture/layers.md#what-goes-where)