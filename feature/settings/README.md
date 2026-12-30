# `:feature:settings`

Settings tab: account and sign-out, look and behavior of the app, request statistics. A choice is only saved: the apps
apply the theme from the state of the root graph, and the root graph itself notices the sign-out.

## Connections

```mermaid
flowchart LR
    main["feature:main"] --> self["feature:settings"]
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
    class main,apps,presentation,ds ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    ui["SettingsUi"] --> list["SettingsList"]
    list --> sections["*Section"]
    ui -->|UiEvent| component["SettingsDefaultComponent"]
    component --> logic["SettingsLogic"]
    logic -.->|UiState| ui
    logic -->|open downloads| component
    logic -->|data| repo["SettingsScreenRepository"]
    repo -->|settings| saved["UserSettingsRepository"]
    repo -->|account, sign-out| account["UserRepository, AuthRepository"]
    repo --> stats["RequestStatsRepository"]
    logic -->|device capabilities| features["SystemFeatures"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class logic self
    class ui,list,sections,component ui
    class repo,saved,account,stats domain
    class features base
```

## Where to start

| Task | File |
|---|---|
| New setting: event and saving | [SettingsComponent.kt][component] |
| `UiState`, `UiEvent`, screen | [SettingsUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/settings/presentation/ui/SettingsUi.kt) |
| Order and set of sections | [SettingsList.kt][list] |
| Layout of sections | [SettingsSections.kt][sections], `PhotoSections.kt`, `RequestsSection.kt` |
| Logic behavior under test | [SettingsLogicTest.kt][test] |

[component]: src/commonMain/kotlin/org/kimoteru/wallify/feature/settings/presentation/components/SettingsComponent.kt
[list]: src/commonMain/kotlin/org/kimoteru/wallify/feature/settings/presentation/ui/utils/SettingsList.kt
[sections]: src/commonMain/kotlin/org/kimoteru/wallify/feature/settings/presentation/ui/utils/SettingsSections.kt
[test]: src/commonTest/kotlin/org/kimoteru/wallify/feature/settings/presentation/components/SettingsLogicTest.kt

## Rules

- [User settings](../../docs/code/code-style.md#user-settings)
- [Shape of a screen and state](../../docs/code/presentation.md#shape-of-a-screen)
- [Domain enum and `XxxUi`](../../docs/architecture/layers.md#rules-of-the-layers-critical)