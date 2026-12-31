# `:feature:feed`

Feed with a showcase of topics and collections, and search for photos, collections and authors with filters. The same
screen opens on top of the navigation as search by tag. There must be no network or database calls here: only
interfaces from `core:domain`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:feed"]
    root["feature:root"] --> self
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
    class apps,root,main,presentation,design ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    ui["FeedUi"] --> home["FeedHome"]
    ui --> results["FeedResults, ResultsGrid"]
    ui --> filters["FeedFiltersLayer"]
    ui -- "UiEvent" --> component["FeedDefaultComponent"]
    component --> logic["FeedLogic"]
    logic -- "UiState, PagingData" --> ui
    logic --> screen["FeedScreenRepository"]
    screen -- "feed" --> photos["PhotoRepository"]
    screen -- "search" --> search["SearchRepository"]
    screen -- "topic tiles" --> topics["TopicRepository"]
    screen -- "collection tiles" --> collections["CollectionRepository"]
    screen -- "picture quality" --> settings["UserSettingsRepository"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class ui,home,results,filters,component,logic,screen self
    class photos,search,topics,collections,settings domain
```

## Where to start

| Task | File |
|---|---|
| Search, filters | [FeedLogic.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/presentation/components/FeedLogic.kt) |
| Where the lists come from | [FeedScreenRepositoryImpl.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/data/FeedScreenRepositoryImpl.kt) |
| Contract and skeleton of the screen | [FeedUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/presentation/ui/FeedUi.kt) |
| Showcase above the feed | [FeedHome.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/presentation/ui/utils/FeedHome.kt) |
| Results of the search | [FeedResults.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/presentation/ui/utils/FeedResults.kt) |
| Filters sheet | [FeedFilters.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/feed/presentation/ui/utils/FeedFilters.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [code/presentation.md](../../docs/code/presentation.md) § Ui skeleton
- [architecture/cache.md](../../docs/architecture/cache.md) § Pagination
- [design/foundations.md](../../docs/design/foundations.md) § Lists
- [code/performance.md](../../docs/code/performance.md)