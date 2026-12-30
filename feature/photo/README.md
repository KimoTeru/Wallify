# `:feature:photo`

Screen of one photo: details, the user's collections, download, wallpaper, "Share" and editing of your own photo.
No network, database or files here: only interfaces from `core:domain` and platform managers.

## Connections

```mermaid
flowchart LR
    root["feature:root"] --> self["feature:photo"]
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
    class root,apps,presentation,ds ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    component["PhotoDefaultComponent"] --> logic["PhotoLogic"]
    ui["PhotoUi"] -->|UiEvent| component
    logic -.->|UiState| ui
    logic -->|navigation| component
    ui --> content["PhotoSheetContent / PhotoBesidePanelContent"]
    ui --> setup["WallpaperSetup"]
    ui --> edit["PhotoEditOverlay"]
    content --> details["PhotoSummary, PhotoDetails"]
    logic --> small["WallpaperSetupLogic, PhotoEditLogic"]
    logic --> screen["PhotoScreenRepository"]
    screen --> photos["PhotoRepository"]
    screen --> downloads["DownloadRepository"]
    screen --> wallpaper["WallpaperRepository"]
    screen --> users["UserRepository, CollectionRepository, UserSettingsRepository"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class logic self
    class component,ui,content,setup,edit,details ui
    class photos,downloads,wallpaper,users domain
```

## Where to start

| Task | File |
|---|---|
| State, events | [PhotoLogic.kt][logic] |
| Where the data comes from | [PhotoScreenRepositoryImpl.kt][repository] |
| `UiState`, `UiEvent`, skeleton of the screen | [PhotoUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/photo/presentation/ui/PhotoUi.kt) |
| Photo information | [PhotoDetails.kt][details] |
| Setting wallpaper and cropping | [WallpaperSetup.kt][setup] |
| Logic behavior under test | [PhotoLogicTest.kt][test] |

[logic]: src/commonMain/kotlin/org/kimoteru/wallify/feature/photo/presentation/components/PhotoLogic.kt
[repository]: src/commonMain/kotlin/org/kimoteru/wallify/feature/photo/data/PhotoScreenRepositoryImpl.kt
[details]: src/commonMain/kotlin/org/kimoteru/wallify/feature/photo/presentation/ui/utils/PhotoDetails.kt
[setup]: src/commonMain/kotlin/org/kimoteru/wallify/feature/photo/presentation/ui/utils/WallpaperSetup.kt
[test]: src/commonTest/kotlin/org/kimoteru/wallify/feature/photo/presentation/components/PhotoLogicTest.kt

## Rules

- [Shape of a screen and state](../../docs/code/presentation.md#shape-of-a-screen)
- [Layers](../../docs/architecture/layers.md#rules-of-the-layers-critical)
- [Design system](../../docs/design/foundations.md#rules)
- [TDD](../../docs/code/testing.md#tdd)