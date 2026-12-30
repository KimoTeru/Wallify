# `:feature:topics`

Topics tab: a row of topics on top and the photos of the selected topic with filters below it. There must be no network
or database calls here: only interfaces from `core:domain`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:topics"]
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
    mainComponent["MainGraphDefaultComponent"] -- "SelectTopic from the feed" --> component["TopicsDefaultComponent"]
    ui["TopicsUi"] --> bar["TopicsBar"]
    bar --> chips["TopicChips"]
    ui --> content["TopicsContent"] --> grid["TopicGrid"]
    ui --> effects["TopicsEffects"]
    ui -- "UiEvent" --> component
    component --> logic["TopicsLogic"]
    logic -- "UiState, PagingData" --> ui
    logic -- "topics, photos, picture quality" --> repository["TopicsScreenRepository"]
    repository --> topics["TopicRepository"]
    repository --> settings["UserSettingsRepository"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class ui,bar,chips,content,effects,grid,component,logic,repository self
    class mainComponent ui
    class topics,settings domain
```

## Where to start

| Task | File |
|---|---|
| Topic selection, filters, loading | [TopicsComponent.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/topics/presentation/components/TopicsComponent.kt) |
| Contract, loading and error states | [TopicsUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/topics/presentation/ui/TopicsUi.kt) |
| Header and row of topics | [TopicsBar.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/topics/presentation/ui/utils/TopicsBar.kt) |
| Grid of the topic's photos | [TopicGrid.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/topics/presentation/ui/utils/TopicGrid.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [code/presentation.md](../../docs/code/presentation.md) § Ui skeleton
- [architecture/cache.md](../../docs/architecture/cache.md) § Pagination
- [design/foundations.md](../../docs/design/foundations.md) § Lists