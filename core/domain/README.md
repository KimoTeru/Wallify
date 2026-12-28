# `:core:domain`

The contract between screens and data: repository interfaces and use cases.
There must be no repository implementations, network, database, UI or Koin registration here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> domain
    desktop["desktopApp"] --> domain
    data["core:data"] --> domain
    testing["core:testing"] --> domain
    domain["core:domain"] --> model["core:model"]
    domain --> common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class domain self
    class features,desktop ui
    class data data
    class model domain
    class testing,common base
```

## Inside

```mermaid
flowchart TB
    logic["Screen logic (feature:*)"]
    observe["ObserveUserSettingsUseCase"]
    update["UpdateUserSettingsUseCase"]
    settings["UserSettingsRepository"]
    photo["PhotoRepository"]
    user["UserRepository"]
    download["DownloadRepository"]
    impl["XxxRepositoryImpl (core:data)"]

    logic --> observe
    logic --> update
    observe --> settings
    update --> settings
    logic -->|"single call"| photo
    logic --> user
    logic --> download
    impl -.->|"implements"| settings
    impl -.->|"implements"| photo
    impl -.->|"implements"| user
    impl -.->|"implements"| download

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class observe,update,settings,photo,user,download self
    class logic ui
    class impl data
```

## Where to start

| Task | File |
|---|---|
| What the data layer can do | [repository/](src/commonMain/kotlin/org/kimoteru/wallify/core/domain/repository) |
| New use case | [usecase/](src/commonMain/kotlin/org/kimoteru/wallify/core/domain/usecase) |
| Reference use case | [UpdateUserSettingsUseCase.kt][update-use-case] |
| Where a use case gets into Koin | [DataModule.kt](../data/src/commonMain/kotlin/org/kimoteru/wallify/core/data/DataModule.kt) |

[update-use-case]: src/commonMain/kotlin/org/kimoteru/wallify/core/domain/usecase/settings/UpdateUserSettingsUseCase.kt

## Rules

- [layers.md § Rules of the layers](../../docs/architecture/layers.md#rules-of-the-layers-critical)
- [layers.md § What goes where](../../docs/architecture/layers.md#what-goes-where)
- [overview.md § Dependency rules](../../docs/architecture/overview.md#dependency-rules)