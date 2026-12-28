# `:core:storage`

The directory files are downloaded into: its own on each platform. No downloading itself, database or settings here.

## Connections

```mermaid
flowchart LR
    data["core:data"] --> self["core:storage"]
    apps["androidApp, desktopApp"] --> self
    self --> common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class data data
    class apps ui
    class common base
```

## Inside

```mermaid
flowchart TB
    downloader["FileDownloader (core:data)"] -->|"directory()"| expect["expect CacheDirectoryProvider"]
    module["StorageModule"] -.->|"scans"| expect
    expect --> android["actual, Android"]
    expect --> jvm["actual, Desktop"]
    android --> cache["app cache"]
    jvm -->|"appDirectory()"| common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class module,expect,android,jvm self
    class downloader data
    class cache,common base
```

## Where to start

| Task | File |
|---|---|
| What the module exposes | [CacheDirectoryProvider](src/commonMain/kotlin/org/kimoteru/wallify/core/storage/CacheDirectoryProvider.kt) |
| Where files are on Android | [actual Android](src/androidMain/kotlin/org/kimoteru/wallify/core/storage/CacheDirectoryProvider.android.kt) |
| Where files are on Desktop | [actual Desktop](src/jvmMain/kotlin/org/kimoteru/wallify/core/storage/CacheDirectoryProvider.jvm.kt) |
| Registration in Koin | [StorageModule](src/commonMain/kotlin/org/kimoteru/wallify/core/storage/StorageModule.kt) |

## Rules

- [data.md](../../docs/architecture/data.md) § Storage, § Downloading files
- [code-style.md](../../docs/code/code-style.md) § expect / actual