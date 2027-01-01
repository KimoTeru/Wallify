# `:core:platform`

Everything system-level behind common interfaces: threads, time, clipboard, links, sign-in in the browser, wallpaper,
photo files, the directory for downloaded files, the locale of the app. No UI, business rules or backend calls here.

## Connections

```mermaid
flowchart LR
    data["core:data"] --> self["core:platform"]
    presentation["core:presentation"] --> self
    testing["core:testing"] --> self
    apps["androidApp, desktopApp"] --> self
    self --> model["core:model"]
    self --> common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class data data
    class presentation,apps ui
    class model domain
    class common,testing base
```

## Inside

The common path: the interface is in `commonMain`, the implementation is `Android…` / `Jvm…`, the consumer takes the
interface from Koin.

```mermaid
flowchart TB
    system["DesktopSystemModule (jvmMain)"] -->|"java.awt.Desktop"| intent
    auth["AuthRepositoryImpl"] --> browser["AuthBrowser"]
    downloads["DownloadRepositoryImpl"] --> store["PhotoFileStore"]
    downloader["FileDownloader"] --> directory["CacheDirectoryProvider"]
    wallpaper["WallpaperRepositoryImpl"] --> setter["WallpaperSetter"]
    wallpaper --> top["PhotoTopReader"]
    logic["BaseLogicCore"] --> intent["IntentNavigator"]
    photo["PhotoComponent"] --> share["ShareManager, ClipboardManager"]
    photo --> clock["DeviceClock"]
    clock --> time["TimeProvider, TimeZoneProvider"]
    setter -->|"Desktop"| commands["SystemCommands"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    class system,browser,store,setter,top,intent,share,clock,time,commands,directory self
    class auth,downloads,downloader,wallpaper data
    class logic,photo ui
```

## Where to start

| Task | File |
|---|---|
| Threads, shared `CoroutineScope` | [PlatformModule](src/commonMain/kotlin/org/kimoteru/wallify/core/platform/PlatformModule.kt) |
| Add or change a system manager | [managers](src/commonMain/kotlin/org/kimoteru/wallify/core/platform/managers) |
| Time and device clock | [time](src/commonMain/kotlin/org/kimoteru/wallify/core/platform/time) |
| Locale of the strings read by a logic | [locale](src/commonMain/kotlin/org/kimoteru/wallify/core/platform/locale) |
| Android implementations | [androidMain](src/androidMain/kotlin/org/kimoteru/wallify/core/platform) |
| Desktop implementations (macOS, Windows) | [jvmMain](src/jvmMain/kotlin/org/kimoteru/wallify/core/platform) |

## Rules

- [overview.md](../../docs/architecture/overview.md) § Platforms
- [layers.md](../../docs/architecture/layers.md) § What goes where
- [code-style.md](../../docs/code/code-style.md) § expect / actual, § Coroutines and threads, § Time