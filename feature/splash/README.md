# `:feature:splash`

Splash screen at launch: the letter of the icon, the same as on the splash of the system. It is erased
stroke by stroke, then the app moves on. Data loading and the decision where to go after the splash must not
be here.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:splash"]
    root["feature:root"] --> self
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
    class apps,root,presentation,design ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    rootUi["RootGraphUi"] --> ui["SplashUi"]
    ui --> mark["SplashMark"]
    ui -- "EndAnimation" --> component["SplashDefaultComponent"]
    component --> logic["SplashLogic"]
    logic -- "Next" --> component
    component -- "navigateNext" --> rootComponent["RootGraphDefaultComponent"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    class ui,mark,component,logic self
    class rootUi,rootComponent ui
```

## Where to start

| Task | File |
|---|---|
| What is on the screen | [SplashUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/splash/presentation/ui/SplashUi.kt) |
| Drawing of the letter, its animation and duration | [SplashMark.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/splash/presentation/ui/utils/SplashMark.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [code/presentation.md](../../docs/code/presentation.md) § Shape of a screen
- [design/foundations.md](../../docs/design/foundations.md) § Speed of animations
- [code/performance.md](../../docs/code/performance.md)