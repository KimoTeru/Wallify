# `:feature:root`

Root graph: switches between splash, sign-in and tabs, opens screens on top of them and draws the shared snackbar.
The content of the screens themselves and the theme are not here: the apps set the theme around `RootGraphUi`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:root"]
    self --> screens["feature: splash, auth, main, feed,<br/>photo, profile, collections, downloads"]
    self --> presentation["core:presentation"]
    self --> ds["core:design-system"]
    self --> resources["core:resources"]
    self --> domain["core:domain"]
    self --> model["core:model"]
    self --> common["core:common"]
    self -.->|"tests"| testing["core:testing"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class apps,screens,presentation,ds ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    app["MainActivity, Desktop main"] -->|"creates"| component["RootGraphDefaultComponent"]
    ui["RootGraphUi"] -->|"UiEvent"| component
    component -->|"stack, uiState"| ui
    component --> logic["RootGraphLogic"]
    logic -->|"RootGraphNavigationEvent"| component
    component -->|"childStack"| children["screen components"]
    repos["core:domain repositories"] --> repository["RootGraphScreenRepository"]
    repository -->|"session, network, settings, action results"| logic
    logic --> notifier["NotifierManagerLogic"]
    ui --> snackbar["NotifierManagerUi"]
    ui --> commands["CommandHandler"]
    logic -->|"language"| locale["setAppLocale"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    class ui,component,logic self
    class app,children,notifier,snackbar,commands,locale ui
    class repos,repository domain
```

## Where to start

| Task | File |
|---|---|
| New screen on top of the tabs | [RootGraphDefaultComponent][component] |
| Session, language, offline, results of downloads and wallpaper | [RootGraphLogic][logic] |
| Transitions between screens | [RootAnimation](src/commonMain/kotlin/org/kimoteru/wallify/feature/root/presentation/ui/utils/RootAnimation.kt) |
| Root `UiState`, screen stack, the "back" command (the keys of the tabs are in `:feature:main`) | [RootGraphUi](src/commonMain/kotlin/org/kimoteru/wallify/feature/root/presentation/ui/RootGraphUi.kt) |
| Screen tests of all features | [jvmTest/screens](src/jvmTest/kotlin/org/kimoteru/wallify/feature/root/screens) |

[component]: src/commonMain/kotlin/org/kimoteru/wallify/feature/root/presentation/components/RootGraphDefaultComponent.kt
[logic]: src/commonMain/kotlin/org/kimoteru/wallify/feature/root/presentation/components/RootGraphLogic.kt

## Rules

- [navigation.md](../../docs/code/navigation.md) § Screen by session, § New screen in the graph, § Animations
- [presentation.md](../../docs/code/presentation.md) § Shape of a screen
- [testing.md](../../docs/code/testing.md) § Pictures of the screens