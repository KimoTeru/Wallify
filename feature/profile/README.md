# `:feature:profile`

User profile with photos and collections: your own (the "Studio" tab, with editing and a way to upload a photo) or
someone else's. No network or database here: the data comes from `UserRepository`.

## Connections

```mermaid
flowchart LR
    root["feature:root"] --> self["feature:profile"]
    main["feature:main"] --> self
    apps["androidApp, desktopApp"] --> self
    self --> presentation["core:presentation"]
    self --> ds["core:design-system"]
    self --> resources["core:resources"]
    self --> domain["core:domain"]
    self --> model["core:model"]
    self --> common["core:common"]
    self -.->|tests| testing["core:testing"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class root,main,apps,presentation,ds ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    ui["ProfileUi"] --> grid["ProfileGrid"]
    grid --> header["ProfileHeader"]
    ui --> edit["ProfileNameFields, ProfileAboutFields"]
    ui -->|UiEvent| component["ProfileDefaultComponent"]
    component --> logic["ProfileLogic"]
    logic -.->|UiState, pages| ui
    logic -->|open photo, collection| component
    logic --> data["ProfileScreenRepository"]
    data --> users["UserRepository"]
    data --> settings["UserSettingsRepository"]
    logic -->|pages to cards| cards["cachedCards"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class logic self
    class ui,grid,header,edit,component,cards,data ui
    class users,settings domain
```

## Where to start

| Task | File |
|---|---|
| Own or someone else's profile (`ProfileArgs`), logic | [ProfileLogic.kt][component] |
| `UiState`, `UiEvent`, screen | [ProfileUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/profile/presentation/ui/ProfileUi.kt) |
| Profile header | [ProfileHeader.kt][header] |
| Grids of photos and collections | [ProfileGrids.kt][grids] |
| Profile editing | [ProfileEdit.kt][edit] |
| Logic behavior under test | [ProfileLogicTest.kt][test] |

[component]: src/commonMain/kotlin/org/kimoteru/wallify/feature/profile/presentation/components/ProfileLogic.kt
[header]: src/commonMain/kotlin/org/kimoteru/wallify/feature/profile/presentation/ui/utils/ProfileHeader.kt
[grids]: src/commonMain/kotlin/org/kimoteru/wallify/feature/profile/presentation/ui/utils/ProfileGrids.kt
[edit]: src/commonMain/kotlin/org/kimoteru/wallify/feature/profile/presentation/ui/utils/ProfileEdit.kt
[test]: src/commonTest/kotlin/org/kimoteru/wallify/feature/profile/presentation/components/ProfileLogicTest.kt

## Rules

- [Shape of a screen and state](../../docs/code/presentation.md#shape-of-a-screen)
- [Pagination](../../docs/architecture/cache.md#pagination)
- [Nested graph of tabs](../../docs/code/navigation.md#nested-graph-of-tabs)
- [Lists](../../docs/design/foundations.md#lists)