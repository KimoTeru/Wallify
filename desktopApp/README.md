# `:desktopApp`

macOS and Windows entry point: start of Koin, the window, its geometry, frame, menu and keyboard shortcuts.
No screens or business logic here.

## Connections

```mermaid
flowchart LR
    self["desktopApp"] --> features["feature:*"]
    self --> presentation["core:presentation"]
    self --> ds["core:design-system"]
    self --> resources["core:resources"]
    self --> domain["core:domain"]
    self --> data["core:data, network, database, datastore, storage"]
    self --> platform["core:platform"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class features,presentation,ds ui
    class data data
    class domain domain
    class resources,platform base
```

## Inside

```mermaid
flowchart TB
    main["main()"] -->|startKoin| koin["DesktopApp: Koin graph"]
    main -->|creates| root["RootGraphDefaultComponent"]
    main -->|reads geometry| repo["WindowStateRepository"]
    main --> window["AppWindow"]
    window --> ui["RootGraphUi"]
    window -->|saves| saver["WindowGeometrySaver"]
    saver --> repo
    window -->|keys| keys["KeyMapping"]
    window --> commands["SystemMenuBar"]
    window -->|without system frame| frame["WindowFrame"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class main,window self
    class root,ui,commands,frame ui
    class repo domain
    class koin,saver,keys base
```

## Where to start

| Task | File |
|---|---|
| App launch | [Main.kt](src/main/kotlin/org/kimoteru/wallify/Main.kt) |
| Window, its commands, theme, minimum size | [AppWindow.kt](src/main/kotlin/org/kimoteru/wallify/AppWindow.kt) |
| Keyboard shortcuts | [KeyMapping.kt](../core/presentation/src/commonMain/kotlin/org/kimoteru/wallify/core/presentation/commands/KeyMapping.kt) |
| Menu bar of the system | [SystemMenuBar.kt](src/main/kotlin/org/kimoteru/wallify/SystemMenuBar.kt) |
| Custom window frame | [WindowFrame.kt](src/main/kotlin/org/kimoteru/wallify/WindowFrame.kt) |
| Installers and build | [DesktopApplicationConventionPlugin.kt][plugin] |

[plugin]: ../build-logic/convention/src/main/kotlin/plugin/DesktopApplicationConventionPlugin.kt

## Rules

- [Desktop window title bar](../docs/design/adaptivity.md#desktop-window-title-bar)
- [Commands](../docs/code/navigation.md#commands)
- [Start of Koin](../docs/code/di.md#start)
- [Platforms](../docs/architecture/overview.md#platforms)