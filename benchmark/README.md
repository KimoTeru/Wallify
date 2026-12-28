# `:benchmark`

Checks of the Android app on a real phone from the outside: speed measurements, recording of the Baseline Profile and a
pass over the functions and settings. It does not get into the app and does not call app code.

## Connections

```mermaid
flowchart LR
    self["benchmark"] -->|targetProjectPath| app["androidApp"]
    self --> libs["Macrobenchmark, UI Automator"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class app ui
    class libs base
```

## Inside

```mermaid
flowchart TB
    startup["StartupBenchmark"] --> scope["control, press, flingList"]
    frames["ScreenBenchmark"] -->|path to the screen| screen["Screen"]
    profile["BaselineProfileGenerator"] --> screen
    frames --> scope
    profile --> scope
    screen --> scope
    functions["EveryFunctionTest"] -->|set of settings| look["Look"]
    functions --> phone["Phone"]
    settings["EverySettingTest"] --> phone
    phone -->|button labels| word["Word"]
    scope --> app["app on the phone"]
    phone --> app
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class startup,frames,profile,functions,settings self
    class app ui
    class scope,screen,look,phone,word base
```

`AwakeRule` is in each of the five top classes: it keeps the phone from freezing the test process.

## Where to start

| Task | File |
|---|---|
| Add a screen to measurements and profile | [Screen.kt](src/main/kotlin/org/kimoteru/wallify/benchmark/Screen.kt) |
| Measure startup or frames | [src/benchmark](src/benchmark/kotlin/org/kimoteru/wallify/benchmark) |
| Check functions and settings | [functions](src/benchmark/kotlin/org/kimoteru/wallify/benchmark/functions) |
| Rewrite the Baseline Profile | [BaselineProfileGenerator.kt][generator] |

[generator]: src/profile/kotlin/org/kimoteru/wallify/benchmark/BaselineProfileGenerator.kt

## Rules

- [What we measure with](../docs/code/performance.md#what-we-measure-with) and [running](../docs/code/performance.md#running)
- [Baseline Profile](../docs/code/performance.md#baseline-profile)
- [How to read the results](../docs/code/performance.md#how-to-read-the-results)