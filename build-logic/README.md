# `build-logic`

Included build with convention plugins: all shared build configuration of the modules. No app code here, dependency
versions are taken from `gradle/libs.versions.toml`.

## Connections

Which plugin is applied by which modules and which plugins apply each other.

```mermaid
flowchart LR
    core["core:*"] --> kmp["wallify.kmp.library"]
    coreUi["core:design-system, presentation, resources"] --> compose["wallify.compose"]
    network["core:network"] --> api["wallify.api.config"]
    features["feature:*"] --> feature["wallify.feature"]
    android["androidApp"] --> androidPlugin["wallify.android.application"]
    desktop["desktopApp"] --> desktopPlugin["wallify.desktop.application"]
    bench["benchmark"] --> benchPlugin["wallify.android.benchmark"]
    feature --> kmp
    feature --> compose
    desktopPlugin --> compose
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class kmp,compose,api,feature,androidPlugin,desktopPlugin,benchPlugin self
    class coreUi,features,android,desktop ui
    class network data
    class core,bench base
```

## Inside

```mermaid
flowchart TB
    feature["FeatureConventionPlugin"] --> kmp["KmpLibraryConventionPlugin"]
    feature --> compose["ComposeConventionPlugin"]
    android["AndroidApplicationConventionPlugin"] --> appGraph["applyAppGraph"]
    desktop["DesktopApplicationConventionPlugin"] --> appGraph
    desktop --> compose
    api["ApiConfigConventionPlugin"] -->|localSecret| local["local.properties or environment"]
    api --> task["GenerateApiConfigTask"]
    kmp --> config["ProjectConfig"]
    android --> config
    desktop --> config
    bench["AndroidBenchmarkConventionPlugin"] --> config
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class feature,kmp,compose,android,desktop,api,bench self
    class appGraph,local,task,config base
```

## Where to start

| Task | File |
|---|---|
| New module with Koin bindings: add it to the app graph | [AppGraph.kt][graph] |
| SDK, app version, id, build types | [ProjectConfig.kt][config] |
| Common dependencies of features | [FeatureConventionPlugin.kt][feature] |
| Backend keys in code | [ApiConfigConventionPlugin.kt][api] |
| Register a new plugin | [build.gradle.kts](convention/build.gradle.kts) |

[graph]: convention/src/main/kotlin/graph/AppGraph.kt
[config]: convention/src/main/kotlin/config/ProjectConfig.kt
[feature]: convention/src/main/kotlin/plugin/FeatureConventionPlugin.kt
[api]: convention/src/main/kotlin/plugin/ApiConfigConventionPlugin.kt

## Rules

- [Convention plugins](../docs/setup/gradle-conventions.md#convention-plugins)
- [New module](../docs/setup/gradle-conventions.md#new-module)
- [Where the key values come from](../docs/setup/config-and-secrets.md#where-the-values-come-from)