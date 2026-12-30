# `:feature:collections`

Two screens: the tab with the service's collections and creation of your own, and a single collection (photos, related
ones, editing and deletion). There must be no network or database calls here: only interfaces from `core:domain`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:collections"]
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
    listUi["CollectionsUi"] -- "UiEvent" --> listComponent["CollectionsDefaultComponent"]
    listComponent --> listLogic["CollectionsLogic"]
    itemUi["CollectionUi"] -- "UiEvent" --> itemComponent["CollectionDefaultComponent"]
    itemComponent --> itemLogic["CollectionLogic"]
    listUi --> form["CollectionFormOverlay"]
    itemUi --> form
    itemUi --> blocks["CollectionBar, CollectionGrid"]
    listLogic --> listData["CollectionsScreenRepository"]
    itemLogic --> itemData["CollectionScreenRepository"]
    listData -- "list, creation" --> repository["CollectionRepository"]
    itemData -- "collection, photos, edit, deletion" --> repository
    itemData -- "who is signed in" --> user["UserRepository"]
    listData --> prefs["UserSettingsRepository"]
    itemData --> prefs
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class listUi,listComponent,listLogic,itemUi,itemComponent,itemLogic,form,blocks,listData,itemData self
    class repository,user,prefs domain
```

## Where to start

| Task | File |
|---|---|
| Collection list and creation | [CollectionsLogic.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/collections/presentation/components/CollectionsLogic.kt) |
| Single collection: loading, editing, deletion | [CollectionLogic.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/collections/presentation/components/CollectionLogic.kt) |
| Header and grid of a single collection | [CollectionBlocks.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/collections/presentation/ui/utils/CollectionBlocks.kt) |
| Form fields and their validation | [CollectionForm.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/collections/presentation/ui/CollectionForm.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [architecture/cache.md](../../docs/architecture/cache.md) § Cache
- [architecture/cache.md](../../docs/architecture/cache.md) § Pagination
- [code/presentation.md](../../docs/code/presentation.md) § Action failure
- [design/foundations.md](../../docs/design/foundations.md) § Lists