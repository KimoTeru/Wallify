# `:feature:random`

Tab of random photos: one set with filters and a "shuffle" button, without paged loading. Storing the set must not be
here: the repository behind an interface from `core:domain` does that.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:random"]
    main["feature:main"] --> self
    self --> presentation["core:presentation"]
    self --> design["core:design-system"]
    self --> resources["core:resources"]
    self --> domain["core:domain"]
    self --> model["core:model"]
    self --> common["core:common"]
    self -. tests .-> testing["core:testing"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class apps,main,presentation,design ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    ui["RandomUi"] --> bar["RandomBar"]
    ui --> content["RandomContent"] --> grid["RandomGrid"]
    ui -- "Shuffle, filters" --> component["RandomDefaultComponent"]
    component --> logic["RandomLogic"]
    logic -- "UiState" --> ui
    logic -- "photos, picture quality" --> repository["RandomScreenRepository"]
    repository --> photos["PhotoRepository"]
    repository --> settings["UserSettingsRepository"]
    logic -- "OpenPhoto" --> component
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class ui,bar,content,grid,component,logic,repository self
    class photos,settings domain
```

## Where to start

| Task | File |
|---|---|
| Loading the set, filters, errors | [RandomComponent.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/random/presentation/components/RandomComponent.kt) |
| Contract and states of the screen | [RandomUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/random/presentation/ui/RandomUi.kt) |
| Photo grid | [RandomGrid.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/random/presentation/ui/utils/RandomGrid.kt) |
| Header and filter chips | [RandomBar.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/random/presentation/ui/utils/RandomBar.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [code/presentation.md](../../docs/code/presentation.md) § Ui skeleton
- [architecture/cache.md](../../docs/architecture/cache.md) § Cache
- [design/foundations.md](../../docs/design/foundations.md) § Lists