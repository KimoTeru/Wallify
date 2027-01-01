# `:feature:main`

Tab graph of the signed-in user: the tab stack, the bottom dock or side rail and the transition between tabs. The
content of the tabs themselves and transitions on top of the navigation must not be here: `feature:root` opens a photo,
a collection and an author.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:main"]
    root["feature:root"] --> self
    self --> feed["feature:feed"]
    self --> topics["feature:topics"]
    self --> collections["feature:collections"]
    self --> random["feature:random"]
    self --> profile["feature:profile"]
    self --> settings["feature:settings"]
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
    class apps,root,feed,topics,collections,random,profile,settings,presentation,design ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    ui["MainGraphUi"] --> navigation["MainNavigation"]
    navigation --> dock["GlassDock"]
    navigation --> rail["MainRail"]
    ui -- "SelectTab" --> component["MainGraphDefaultComponent"]
    component --> logic["MainGraphLogic"]
    logic -- "SelectTab" --> component
    logic -- "selected tab" --> ui
    component -- "stack" --> tabs["tab components"]
    ui --> tabScreens["MainTabs"]
    tabScreens --> transition["rememberTabTransition"]
    transition --> shape["RevealShape"]
    component -- "openPhoto, openCollection, openProfile, openDownloads" --> rootComponent["RootGraphDefaultComponent"]
    ui --> commands["CommandHandler"]
    commands -- "SelectTab, OpenDownloads" --> component
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    class ui,navigation,dock,rail,component,logic,transition,shape,commands self
    class tabs,rootComponent ui
```

## Where to start

| Task | File |
|---|---|
| New tab, stack, "back" | [MainGraphDefaultComponent.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/main/presentation/components/MainGraphDefaultComponent.kt) |
| List of tabs, dock versus rail, keys and menu items | [MainGraphUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/main/presentation/ui/MainGraphUi.kt) |
| Selected tab and rail expansion | [MainGraphComponent.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/main/presentation/components/MainGraphComponent.kt) |
| Tab change animation | [TabTransition.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/main/presentation/ui/utils/TabTransition.kt) |
| Dock and rail | [ui/utils](src/commonMain/kotlin/org/kimoteru/wallify/feature/main/presentation/ui/utils) |

## Rules

- [code/navigation.md](../../docs/code/navigation.md) § Nested graph of tabs
- [code/navigation.md](../../docs/code/navigation.md) § Animations
- [design/adaptivity.md](../../docs/design/adaptivity.md)
- [design/glass.md](../../docs/design/glass.md)