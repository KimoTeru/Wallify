# `:core:common`

Shared base of all layers: the result type `Response`, dispatchers, pagination, flow utilities and extensions.
There are no dependencies on other `core` modules, no business models and no UI here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> common
    ui["core: presentation, design-system"] --> common
    domain["core:domain"] --> common
    data["core: data, network, database, datastore, storage"] --> common
    base["core: platform, testing"] --> common
    common["core:common"] --> coroutines["kotlinx.coroutines"]
    common --> paging["androidx.paging"]
    common --> libs["kotlinx.serialization, Kermit"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class common self
    class features,ui ui
    class data data
    class domain domain
    class base,coroutines,paging,libs base
```

## Inside

There is no single flow: this is a set of independent utilities.

| Folder in `.../core/common/` | What is in it |
|---|---|
| `response/` | `Response`, `ResponseError`, `Resource`, `DetailedResponse`, `ResponseException` |
| `dispatcher/` | `AppDispatchers` and its implementation (`core:platform` provides it in Koin) |
| `paging/` | `createPager` and `ResponsePagingSource` for lists without a database, Paging extensions |
| `flow/` | combining `Flow` / `StateFlow`, one-time events |
| `extensions/`, `functional/`, `constants/`, `base/` | type extensions, small functions and constants |
| `log/` | `log`: the shared log output |
| `files/` (`jvmMain`) | `appDirectory`: the directory of the Desktop app |

## Where to start

| Task | File |
|---|---|
| Handle the result of an operation | [Response.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/common/response/Response.kt) |
| Loading state for a screen | [Resource.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/common/response/Resource.kt) |
| Paged list without a cache | [Pagers.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/common/paging/Pagers.kt) |
| Find a ready extension | [extensions/](src/commonMain/kotlin/org/kimoteru/wallify/core/common/extensions) |
| Dispatchers | [AppDispatchers.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/common/dispatcher/AppDispatchers.kt) |

## Rules

- [data.md § Response](../../docs/architecture/data.md#response)
- [code-style.md § Project style and ready utilities](../../docs/code/code-style.md#project-style-and-ready-utilities)
- [code-style.md § Coroutines and threads](../../docs/code/code-style.md#coroutines-and-threads)