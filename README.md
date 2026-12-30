<div align="center">

<img src="docs/images/header.svg" alt="Wallify — wallpapers for Android, macOS and Windows" width="100%">

A photo browser and wallpaper app for Android, macOS and Windows, built with Kotlin and Compose Multiplatform.

[![Kotlin][kotlin-badge]][kotlin]
[![Compose Multiplatform][compose-badge]][compose]
[![Android][android-badge]](#requirements)
[![Desktop][desktop-badge]](#run)
[![License][license-badge]](#license)

<b><a href="#features">Features</a></b> &nbsp;·&nbsp;
<b><a href="#getting-started">Getting Started</a></b> &nbsp;·&nbsp;
<b><a href="#tech-stack">Tech Stack</a></b> &nbsp;·&nbsp;
<b><a href="#architecture">Architecture</a></b> &nbsp;·&nbsp;
<b><a href="#documentation">Documentation</a></b>

<br>

<img src="docs/images/showcase.webp" alt="The feed in a wide window, the details of a photo and the choice of a wallpaper on phones" width="100%">

<sub>Real screens of the app with demo data. The wallpapers on them were drawn for this page.</sub>

</div>

> [!NOTE]
> Wallify is a portfolio project and is not affiliated with or endorsed by Unsplash. To run it, register your own
> application at [unsplash.com/developers](https://unsplash.com/developers), use your own keys and follow the
> [Unsplash API Guidelines](https://help.unsplash.com/en/articles/2511245-unsplash-api-guidelines).

## Features

You sign in with an Unsplash account in the system browser; everything below is available after that.

<table>
<tr>
<td width="33%" valign="top">
<img src="docs/images/icons/feed.svg" alt="" width="44"><br>
<b>All photos</b><br>
Editorial feed with the photo of the day. Search for photos and authors, filter by orientation and color.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/curated.svg" alt="" width="44"><br>
<b>Curated</b><br>
Topics picked by editors, each with its own photos and filters.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/collections.svg" alt="" width="44"><br>
<b>Collections</b><br>
Browse collections; create, edit and delete your own.
</td>
</tr>
<tr>
<td width="33%" valign="top">
<img src="docs/images/icons/random.svg" alt="" width="44"><br>
<b>Random</b><br>
A new set of photos at every press.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/photo.svg" alt="" width="44"><br>
<b>Photo details</b><br>
Camera data, statistics and tags. Share, download, add to your collections, edit your own photos.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/wallpaper.svg" alt="" width="44"><br>
<b>Wallpaper</b><br>
Frame a photo for the home and the lock screen and set it. Where the system forbids the lock screen, the app leads to its settings.
</td>
</tr>
<tr>
<td width="33%" valign="top">
<img src="docs/images/icons/downloads.svg" alt="" width="44"><br>
<b>Downloads</b><br>
Progress, cancel, retry and open the downloaded files.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/studio.svg" alt="" width="44"><br>
<b>Studio</b><br>
Your photos, collections and profile, and the profiles of other photographers.
</td>
<td width="33%" valign="top">
<img src="docs/images/icons/settings.svg" alt="" width="44"><br>
<b>Settings</b><br>
Theme, glass and motion, layouts, English and Russian, image quality, request statistics.
</td>
</tr>
</table>

### Screens

<table>
<tr>
<td align="center" width="25%"><img src="docs/images/screen-feed.webp" alt="The feed with the photo of the day, topics, colors and collections" width="100%"><br><b>Feed</b></td>
<td align="center" width="25%"><img src="docs/images/screen-photo.webp" alt="A photo with its author and actions" width="100%"><br><b>Photo</b></td>
<td align="center" width="25%"><img src="docs/images/screen-wallpaper.webp" alt="Framing a photo for the lock screen and the home screen" width="100%"><br><b>Wallpaper</b></td>
<td align="center" width="25%"><img src="docs/images/screen-studio.webp" alt="The profile with numbers and photos" width="100%"><br><b>Studio</b></td>
</tr>
</table>

### Night and day

Crystalline glass over the photos in two themes. How transparent, blurred and lively it is, the user decides.

<img src="docs/images/day-night.webp" alt="The feed, the collections and the settings, one half in the night theme and the other in the day theme" width="100%">

The navigation adapts to the window: a floating dock on phones, a round button with a menu on tablets and desktops.

## Getting Started

### Requirements

- Android Studio, installed in its default folder.
- Java: nothing to install. The project uses the Java 25 bundled with Android Studio, and `./gradlew` finds it by itself
  when `JAVA_HOME` is not set. If your Android Studio brings another version, Gradle downloads Java 25. See
  [Java](#java) to set `JAVA_HOME` yourself.
- Android SDK with platform 37.1, also for Desktop builds. The IDE writes `sdk.dir` to `local.properties`; without
  an IDE, add `sdk.dir` yourself or set `ANDROID_HOME`.
- Internet access for the first build.
- Your own Unsplash application (access key and secret key). The [demo build](#demo-build) does without one.

### Java

Point `JAVA_HOME` to the Java of Android Studio if it is installed in another folder, or if `JAVA_HOME` already names an
old Java:

```bash
# macOS; add the line to ~/.zshrc to keep it
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

```bat
:: Windows; open a new terminal afterwards
setx JAVA_HOME "%ProgramFiles%\Android\Android Studio\jbr"
```

Android Studio needs no setup: it takes the version from `gradle/gradle-daemon-jvm.properties`. `./gradlew --version`
shows what is used. Only the desktop installer needs a full JDK, Azul Zulu 25 (the Java of Android Studio has no
`jpackage`); Gradle downloads it when you build one.

### Clone and configure

```bash
git clone https://github.com/KimoTeru/Wallify.git
cd Wallify
cp local.properties.example local.properties      # macOS, Linux
```

```bat
copy local.properties.example local.properties    &:: Windows
```

Fill in both values. If `local.properties` already exists, add the two lines to it instead of copying over it.

```properties
API_ACCESS_KEY=your-access-key
API_SECRET_KEY=your-secret-key
```

Environment variables with the same names work too. The keys never go into version control.

> [!IMPORTANT]
> Without both keys the project intentionally does not sync or build: every Gradle task fails, tests included, with a
> message naming the missing values.

For sign-in to work, add both redirect URIs to your application on unsplash.com, one per line:

```
wallify://oauth/callback
http://127.0.0.1:38721/oauth/callback
```

The first one is for Android, the second one for Desktop. Details:
[`docs/setup/config-and-secrets.md`](docs/setup/config-and-secrets.md).

A new Unsplash application is in demo mode and allows 50 requests per hour.

### Run

Open the project in the IDE, let Gradle sync and start `androidApp` or `desktopApp`. Or use a terminal:

| Task | macOS, Linux | Windows |
|---|---|---|
| Install on an Android device | `./gradlew :androidApp:installDebug` | `gradlew.bat :androidApp:installDebug` |
| Build a debug APK | `./gradlew :androidApp:assembleDebug` | `gradlew.bat :androidApp:assembleDebug` |
| Run Desktop | `./gradlew :desktopApp:run` | `gradlew.bat :desktopApp:run` |
| Desktop with hot reload | `./gradlew :desktopApp:hotRun --auto` | `gradlew.bat :desktopApp:hotRun --auto` |

### Demo build

The Android build `benchmark` shows the app with made-up data: it is already signed in, and it needs no Unsplash
account. It installs next to the usual app. The build still wants both keys, so give it made-up ones; the other
requirements stay. There is no ready APK to download.

```bash
# macOS, Linux
API_ACCESS_KEY=demo API_SECRET_KEY=demo ./gradlew :androidApp:assembleBenchmark
```

```bat
:: Windows (Command Prompt)
set API_ACCESS_KEY=demo
set API_SECRET_KEY=demo
gradlew.bat :androidApp:assembleBenchmark
```

The APK is `androidApp/build/outputs/apk/benchmark/androidApp-benchmark.apk`. Keys in `local.properties` take
precedence over these variables and get into the APK: before you hand it to someone, remove them from the file.

### Test and release

| Task | macOS, Linux | Windows |
|---|---|---|
| All tests | `./gradlew allTests` | `gradlew.bat allTests` |
| detekt, Android Lint, tests | `./gradlew checkAll` | `gradlew.bat checkAll` |
| Checks, then APK and installer | `./gradlew buildRelease` | `gradlew.bat buildRelease` |

`checkAll` also compares screenshots of the screens when you have recorded them on your computer
([`docs/code/testing.md`](docs/code/testing.md)); they are not in git. `buildRelease` puts the APK and the installer
for the current OS (DMG or MSI) into `build/release/`. The same tasks are in the run configurations of the IDE.

## Troubleshooting

| Message or symptom | What to do |
|---|---|
| `Unable to locate a Java Runtime` | Set `JAVA_HOME` to the Java of Android Studio: [Java](#java) |
| `Missing required backend keys` | Set both keys in `local.properties` or the environment, then sync again |
| `SDK location not found` | Add `sdk.dir` to `local.properties` or set `ANDROID_HOME` |
| Out of memory, the computer swaps | See below |

`gradle.properties` is tuned for a 16 GB computer. With less memory, set `org.gradle.workers.max=1` in
`~/.gradle/gradle.properties`, which overrides the project file.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.4 |
| UI | Compose Multiplatform + Material 3, Material 3 Adaptive |
| DI | Koin Annotations (compiler plugin) |
| Navigation | Decompose |
| Networking | Ktor |
| Backend | [Unsplash API](https://unsplash.com/documentation) |
| Database | Room (multiplatform) + bundled SQLite |
| Settings | DataStore Preferences |
| Images | Coil 3 |
| Blur | Haze |
| Pagination | AndroidX Paging (multiplatform) |
| Async | Kotlin Coroutines + Flow |
| Build | Gradle convention plugins (`build-logic`) |

Library versions live in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Architecture

<details>
<summary><b>Project structure</b></summary>

```
Wallify/
├── androidApp/          # Android entry point
├── desktopApp/          # Desktop entry point (macOS and Windows, one JVM target)
├── benchmark/           # Speed measurements of the Android app on a device
├── core/
│   ├── common/          # Response, AppDispatchers, pagination, utilities
│   ├── model/           # Pure @Serializable models
│   ├── domain/          # Repository interfaces
│   ├── data/            # Repository implementations, session, file downloader
│   ├── network/         # Ktor client, API classes, network monitor
│   ├── database/        # Room
│   ├── datastore/       # DataStore
│   ├── platform/        # expect/actual platform services
│   ├── presentation/    # Base screen classes, shared UI blocks with logic
│   ├── design-system/   # Theme, tokens, UI components
│   ├── resources/       # Strings, fonts and images
│   └── testing/         # Fakes and sample data for tests
├── feature/
│   ├── root/            # Top-level navigation graph, snackbars
│   ├── splash/          # Splash screen
│   ├── auth/            # Sign-in screen
│   ├── main/            # Tabs of the signed-in user
│   ├── feed/            # Photo feed with search and filters
│   ├── topics/          # Curated topics
│   ├── collections/     # Collections and a single collection
│   ├── random/          # Random photos
│   ├── photo/           # Photo details
│   ├── downloads/       # Downloaded files
│   ├── profile/         # Photographer profiles and your studio
│   └── settings/        # Settings
└── build-logic/         # Convention plugins
```

</details>

An arrow points from a module to what it depends on. Screens never reach the network, the database or the storage:
they see only the interfaces of `core:domain`, and `core:data` implements them.

<img src="docs/images/architecture.svg" alt="Module graph: Apps depend on Features and core:data; Features on core:presentation and core:domain; core:presentation on core:design-system; core:data on core:domain, core:network, core:database and core:datastore; core:domain, core:network and core:database on core:model." width="100%">

The full graph and its rules are in [`docs/architecture/overview.md`](docs/architecture/overview.md).

### Design decisions

- **The database is the single source of truth.** Screens read Room, the network only writes into it. Saved photos
  appear at once and stay available offline, and a list is asked for again only when it is older than its lifetime:
  the demo key allows 50 requests an hour.
- **One result type.** Every data operation returns `Response<T>`; failures are told apart by their type, not by the
  codes of a particular backend. Everything specific to the backend lives in `core:network`.
- **A failure never hides content.** With something on screen it goes to a snackbar with a repeat, without it the
  message takes the place of the content.
- **Blur only where it is seen.** The top bar, the dock and the sheets blur what is under them; cards and buttons use
  a plain translucent tone, because every effect over a scrolling list is computed again on each frame.

## Documentation

| File | Purpose |
|---|---|
| [`docs/start/first-half-hour.md`](docs/start/first-half-hour.md) | New here? Run it, look around, open the first screen |
| [`docs/README.md`](docs/README.md) | Index of the rules: what to read for which task |
| `README.md` in every module, such as [`core/data`](core/data/README.md) | Graphs: what it is connected to, how it works inside, where to start |
| [`CLAUDE.md`](CLAUDE.md) | Short always-on rules for AI agents |
| [`AGENTS.md`](AGENTS.md) | Pointer for agents that read `AGENTS.md` |

## Known Limitations

- iOS targets are not enabled. Linux is not a target platform.
- The secret key is built into the application. For a public release move requests that need it behind your own proxy
  ([`docs/setup/config-and-secrets.md`](docs/setup/config-and-secrets.md)).
- The session token is stored unencrypted in the app's private storage: the sandbox on Android, `~/.wallify` on Desktop,
  which only the owner of the account on the computer can open.
- The release APK is signed with the debug key of the computer that built it, and the desktop installers are not
  signed.

## License

[MIT + No Capture License (MITNC-1.1)](LICENSE): free to use, copy, change, distribute and sell for everyone except the
parties its Section 2 excludes. It is a source-available license, not an open source one. Versions published before it
stay under the MIT License.

[kotlin]: https://kotlinlang.org
[compose]: https://www.jetbrains.com/compose-multiplatform/
[kotlin-badge]: https://img.shields.io/badge/Kotlin-2.4.21-6A5CFF?logo=kotlin&logoColor=white&style=flat-square&labelColor=14141f
[compose-badge]: https://img.shields.io/badge/Compose_Multiplatform-1.13.0-80B2FF?logo=jetpackcompose&logoColor=white&style=flat-square&labelColor=14141f
[android-badge]: https://img.shields.io/badge/Android-7.0%2B_(API_24)-A78BFA?logo=android&logoColor=white&style=flat-square&labelColor=14141f
[desktop-badge]: https://img.shields.io/badge/Desktop-macOS_%7C_Windows-FF7AB6?style=flat-square&labelColor=14141f
[license-badge]: https://img.shields.io/badge/License-MITNC--1.1-FFC063?style=flat-square&labelColor=14141f