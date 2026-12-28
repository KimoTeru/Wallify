# `:core:presentation`

The base of all screens: base Component / Logic classes, snackbars, action failures, shared UI blocks and `XxxUi`.
No screens of specific features and no calls to `core:data`, the network or the database here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> self["core:presentation"]
    apps["androidApp, desktopApp"] --> self
    testing["core:testing"] --> self
    self --> ds["core:design-system"]
    self --> resources["core:resources"]
    self --> platform["core:platform"]
    self --> model["core:model"]
    self --> common["core:common"]
    self -.->|"tests"| testing

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class features,apps,ds ui
    class model domain
    class resources,platform,common,testing base
```

## Inside

```mermaid
flowchart TB
    component["BaseDefaultComponentCore"] -->|"UiEvent"| logic["BaseLogicCore"]
    logic -->|"uiState, navigation"| component
    navigation["BaseNavigationDefaultComponentCore"] -->|"extends"| component
    logic -->|"Response with an error"| failure["resolveApiFailure"]
    logic -->|"text and retry"| notifier["NotifierManager"]
    impl["NotifierManagerImpl"] -->|"implements"| notifier
    root["RootGraphLogic (feature:root)"] -->|"listens to requests"| notifier
    root --> notifierLogic["NotifierManagerLogic"]
    notifierUi["NotifierManagerUi"] -->|"UiEvent through the root"| root
    logic --> intent["IntentNavigator (core:platform)"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class component,logic,navigation,failure,notifier,impl,notifierLogic,notifierUi self
    class root ui
    class intent base
```

## Where to start

| Task | File |
|---|---|
| New screen: what to extend, `handleResponse` | [base](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/base) |
| Error texts by status | [errors](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/errors) |
| Snackbars, sheet, permissions | [components](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/components) |
| Photo models and blocks | [photo](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/photo) |
| `XxxUi` of settings | [settings](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/settings) |
| Menu and keyboard commands | [commands](src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/commands) |

## Rules

- [presentation.md](../../docs/code/presentation.md) § Shape of a screen, § Action failure, § Shared blocks (`core:presentation`)
- [layers.md](../../docs/architecture/layers.md) § Rules of the layers (CRITICAL)
- [navigation.md](../../docs/code/navigation.md) § Rules, § Commands