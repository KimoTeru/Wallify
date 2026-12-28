# `:core:model`

Domain models of the app: pure data and enums that all layers speak in.
There must be no UI, API response models, Room entities or dependencies on other modules here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> model
    ui["core:presentation"] --> model
    domain["core:domain"] --> model
    data["core: data, network, database"] --> model
    base["core: platform, testing"] --> model
    model["core:model"] --> serialization["kotlinx.serialization"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class model self
    class features,ui ui
    class data data
    class domain domain
    class base,serialization base
```

## Inside

There is no flow, only data.

| Folder in `.../core/model/` | What is in it |
|---|---|
| `photo/` | `Photo`, links and EXIF, picture quality, parameters of search, random photos and editing |
| `collection/`, `topic/`, `user/` | collection, topic, user |
| `auth/` | how the return from the browser after sign-in ended |
| `settings/` | `UserSettings` and the app language |
| `download/`, `wallpaper/` | photo download; setting the wallpaper, cropping and layers |
| `stats/` | photo and user statistics, counting of requests and the rate limit |
| `window/` | Desktop window geometry |

## Where to start

| Task | File |
|---|---|
| Photo field | [Photo.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/model/photo/Photo.kt) |
| Parameters of search and random photos | [PhotoQuery.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/model/photo/PhotoQuery.kt) |
| New user setting | [UserSettings.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/model/settings/UserSettings.kt) |
| Wallpaper | [wallpaper/](src/commonMain/kotlin/org/kimoteru/wallify/core/model/wallpaper) |

## Rules

- [layers.md § Rules of the layers](../../docs/architecture/layers.md#rules-of-the-layers-critical): models and their mappers
- [data.md § Network](../../docs/architecture/data.md#network): domain model versus response model
- [code-style.md § User settings](../../docs/code/code-style.md#user-settings)