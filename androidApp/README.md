# `:androidApp`

Android entry point: `Application` that starts Koin, the only `Activity` with the root component and the system splash.
No screens or business logic here.

## Connections

```mermaid
flowchart LR
    benchmark["benchmark"] -->|measures| self["androidApp"]
    self --> features["feature:*"]
    self --> presentation["core:presentation"]
    self --> ds["core:design-system"]
    self --> data["core:data, network, database, datastore, storage"]
    self --> platform["core:platform"]
    self -.->|benchmark, profile| testing["core:testing"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class features,presentation,ds ui
    class data data
    class benchmark,platform,testing base
```

## Inside

```mermaid
flowchart TB
    app["MainApplication"] -->|startKoin| koin["Koin graph"]
    activity["MainActivity"] -->|creates| root["RootGraphDefaultComponent"]
    activity -->|setContent| theme["AppTheme"]
    theme --> ui["RootGraphUi"]
    root -.->|theme, language, look| activity
    activity --> splash["keepSplashUntilContent"]
    activity -->|return link after sign-in| bus["AuthRedirectBus"]
    bench["BenchmarkApplication"] -->|extends| app
    bench -->|replaces repositories| koin
    bench --> demo["DemoData, DemoPictures"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class app,activity self
    class root,theme,ui,splash ui
    class koin,bus,bench,demo base
```

## Where to start

| Task | File |
|---|---|
| Window, theme, system bars, links | [MainActivity.kt](src/main/kotlin/org/kimoteru/wallify/MainActivity.kt) |
| Start of the dependency graph | [MainApplication.kt](src/main/kotlin/org/kimoteru/wallify/MainApplication.kt) |
| Splash | [SystemSplash.kt](src/main/kotlin/org/kimoteru/wallify/SystemSplash.kt) |
| Manifest: permissions, app link | [AndroidManifest.xml](src/main/AndroidManifest.xml) |
| Data for measurements and demonstration | [src/benchmark](src/benchmark) |
| Build configuration | [AndroidApplicationConventionPlugin.kt][plugin] |

[plugin]: ../build-logic/convention/src/main/kotlin/plugin/AndroidApplicationConventionPlugin.kt

## Rules

- [Dependency rules](../docs/architecture/overview.md#dependency-rules)
- [Start of Koin](../docs/code/di.md#start)
- [Baseline Profile](../docs/code/performance.md#baseline-profile)