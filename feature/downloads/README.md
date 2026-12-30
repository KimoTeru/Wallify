# `:feature:downloads`

Screen with the list of downloads: shows them and manages them. The downloads themselves and file handling are not
here: they belong to the app and are available through `DownloadRepository`.

## Connections

```mermaid
flowchart LR
    root["feature:root"] --> self["feature:downloads"]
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
    ui["DownloadsUi"] --> list["DownloadsList"] --> card["DownloadCard"]
    ui -->|UiEvent| component["DownloadsDefaultComponent"]
    component --> logic["DownloadsLogic"]
    logic -.->|UiState| ui
    logic -->|open photo| component
    logic -->|actions| screenRepo["DownloadsScreenRepository"]
    screenRepo -.->|flow of downloads| logic
    screenRepo --> repo["DownloadRepository"]
    logic -->|file is missing| notifier["NotifierManager"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class logic self
    class ui,list,card,component,notifier ui
    class screenRepo,repo domain
```

## Where to start

| Task | File |
|---|---|
| Actions on the list and logic | [DownloadsComponent.kt][component] |
| `UiState`, `UiEvent`, screen | [DownloadsUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/downloads/presentation/ui/DownloadsUi.kt) |
| Card of one download | [DownloadCard.kt][card] |
| Logic behavior under test | [DownloadsLogicTest.kt][test] |

[component]: src/commonMain/kotlin/org/kimoteru/wallify/feature/downloads/presentation/components/DownloadsComponent.kt
[card]: src/commonMain/kotlin/org/kimoteru/wallify/feature/downloads/presentation/ui/utils/DownloadCard.kt
[test]: src/commonTest/kotlin/org/kimoteru/wallify/feature/downloads/presentation/components/DownloadsLogicTest.kt

## Rules

- [Shape of a screen and state](../../docs/code/presentation.md#shape-of-a-screen)
- [Downloading files](../../docs/architecture/data.md#downloading-files)
- [Lists](../../docs/design/foundations.md#lists)