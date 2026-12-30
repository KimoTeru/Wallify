# Checks and running

What we run, in what order and how we read the result. Which tests to write: `code/testing.md`.

Related: `code/testing.md`, `setup/gradle-conventions.md`.

## Who runs what

The agent runs the build and tests itself. If the user asked not to build, it does not run them, checks by reading and
says plainly in the report that the change was not built. It stops a running build at once on request.

The user runs the app; the agent watches Desktop through MCP Hot Reload (below). Android is checked on the user's device
or emulator.

## Checking by reading

Faster than a build and mandatory before it:

- Every import from the project (`org.kimoteru.wallify.*`) points to an existing class or function.
- A module that imports a class from another module has `projects.*` on it in `build.gradle.kts` (feature modules get
  `common`, `model`, `domain`, `design-system`, `presentation` from the `wallify.feature` plugin).
- Types visible in the public API of a module are exposed through `api`, otherwise the consumer gets
  `Cannot access class …` (`setup/gradle-conventions.md` § api and implementation).
- A new dependency is in `gradle/libs.versions.toml`, a new module is in `settings.gradle.kts` and `graphProjects`.
- No references to deleted classes and resources; string keys match in both languages.

Edit code only with file editing tools. Scripts for reading and checking are allowed, scripts that change code are not.

## Commands

```
./gradlew :<module>:jvmTest             # tests of one module
./gradlew allTests                      # tests of all modules
./gradlew koverHtmlReport -Pcoverage    # test coverage, report in build/reports/kover/html
./gradlew detekt                        # Kotlin and Compose errors, formatting; a few seconds
./gradlew :androidApp:lintRelease       # Android Lint of the app and all modules
./gradlew :androidApp:assembleDebug     # Android
./gradlew :desktopApp:compileKotlin     # Desktop (macOS and Windows) without running
./gradlew :desktopApp:run               # run Desktop
./gradlew :desktopApp:hotRun --auto     # Desktop with hot reload
./gradlew checkAll                      # style, Lint, tests, pictures of the screens (if recorded)
./gradlew buildRelease                  # the same, then the release APK and the Desktop installer for the current OS
```

CI (`.github/workflows/check.yml`) runs `detekt allTests` on every pull request and push to `dev` and `master`, on
macOS with made-up keys; it does not compare pictures and does not run Android Lint.

Android Studio creates the app run configurations (`androidApp`, `desktopApp`) itself. Our own commands are in `.run/`,
in the run list these are folders (`folderName`): `Android` and `Desktop` are build variants and installation, `Gradle`
is checks and release. Do not put service tasks there.

- Android variants: `debug` is for development, `benchmark` is a demo with fake data, installed next to the app,
  `release` is what the user gets; it replaces `debug` on the device. `profile` is needed only for benchmarks.
- `install…` tasks install the build on all connected devices at once and do not open it. apksim holds one app, so
  close it before installing the demo.
- From scratch, as after the first install: `App from scratch` on the phone, `apksim from scratch` in apksim: an open
  apksim refuses to erase data, so `scripts/apksim-clean.sh` restarts it. Both erase the account sign-in and the app
  settings: the agent runs them only on request.
- `Release APK`, `Release bundle` and `Installer` build without checks, for yourself. Hand out only `Build release`.

- `buildRelease` puts files in `build/release/` only after `checkAll`: if a test failed, there is no new build, and the
  previous one stays in the folder. `-PskipTests` builds without checks; do not give such a build to anyone.

- During development, run only the tests of what you changed or added. A full run (`checkAll`) is a separate launch; in
  a release build it is mandatory (`code/testing.md` § Run before handing over).
- Take the result from the `BUILD SUCCESSFUL` / `BUILD FAILED` line and the exit code of Gradle itself. After `| tail`
  or `; tail` the exit code belongs to `tail`: a build that did not start looks successful.
- Java comes from Android Studio (JetBrains 25): the build, tests and launch run on it
  (`gradle/gradle-daemon-jvm.properties`), and without `JAVA_HOME` `gradlew` and `gradlew.bat` find it themselves. Those
  lines in the scripts are ours: `./gradlew wrapper` erases them, restore them after updating Gradle. If the Java
  version in Android Studio changed, run `./gradlew updateDaemonJvm --jvm-version=<version> --jvm-vendor=jetbrains`.
- `Unable to locate a Java Runtime`: Android Studio is not installed in the usual folder; set `JAVA_HOME` to its `jbr`.
- Fix compilation errors starting from the first one: the rest are often its consequence.
- After build changes the IDE needs a Gradle sync. If after it Gradle complains about a module that does not exist,
  check `settings.gradle.kts` and `.idea/gradle.xml` (`.idea` is not in git).
- `allTests` and `buildRelease` are root tasks. `buildRelease` builds the release APK and the Desktop installer and
  copies them to `build/release/` as `Wallify-<version>.<apk|dmg|msi|deb>` (tasks `copyReleaseApk` and
  `copyReleaseInstaller` in the convention plugins of the apps). Do not move the standard AGP and Compose outputs: the
  IDE looks for them. Take the APK from the Artifacts API (`SingleArtifact.APK`), not by the path `build/outputs`: AGP
  links the copy to the build itself. The installer is built only for the OS the task runs on: DMG on macOS, MSI on
  Windows, DEB on Linux.
- The Desktop installer needs a full JDK: the Java from Android Studio has no `jpackage`. Gradle itself finds or
  downloads Azul 25 (`DesktopApplicationConventionPlugin`), and this same Java goes inside the app. It is needed for
  nothing else. Keep the version the same as in Android Studio and change them together. The installer is built with
  AppCDS (`AotMode.AppCdsAuto`): on the first close the app writes a class archive and starts faster from then on.
  Measure startup speed on the second launch.
- The project JDK in Android Studio (Project Structure → SDK) is `jbr-25`, its own. Do not choose the Gradle JDK
  separately: Android Studio takes it from `gradle/gradle-daemon-jvm.properties`.

## Static analysis

**detekt** looks for common Kotlin and Compose mistakes (Compose Rules) and checks formatting (ktlint, configured by
`.editorconfig`) over the sources of the whole repository, without compiling. Configuration: the root
`build.gradle.kts` and `config/detekt/detekt.yml`, report: `build/reports/detekt/detekt.html`.

- A new finding fails the task. Fix the code; turn a rule off only if it argues with a project rule, and write the
  reason next to it in `detekt.yml`.
- `config/detekt/baseline.xml` holds old findings. Do not add new ones there; when you fix an old one, remove its line.
- Change the versions of detekt and Compose Rules together, by the compatibility table (link in `libs.versions.toml`).
  The 2.0 alpha is used: stable 1.23 does not read Kotlin 2.4 syntax.
- Layer boundaries are not checked separately: a feature does not depend on `core:data`, and an extra import will not
  compile.

**Android Lint** looks for platform mistakes: calls to an API newer than `minSdk`, unused resources, reading an animated
value outside a lambda. Configuration: `AndroidApplicationConventionPlugin`; report:
`androidApp/build/reports/lint-results-release.html`.

- Any warning fails the task. Silence a false one with `@SuppressLint` on the spot, with the reason in a comment.
- Modules are checked through the app and only with the `com.android.lint` plugin: `KmpLibraryConventionPlugin` applies
  it.

## MCP Hot Reload

- `.mcp.json` in the root connects the Compose Hot Reload MCP server: Claude Code runs the task
  `:desktopApp:hotMcpServer` itself. The task comes with the Compose Multiplatform plugin (Hot Reload 1.2.0+), there is
  no separate dependency.
- The config has the full task path: the short `hotMcpServer` would also match `hotMcpServerJvm` of the KMP modules with
  Compose, and Gradle would start several servers.
- The user runs the app (`./gradlew :desktopApp:hotRun --auto`). The server waits for it and connects by itself; through
  it the agent sees the Desktop screen (screenshot, semantics tree, UI errors, logs) and checks its change after reload.
- The server works only with Desktop: it does not show the Android layout.

## Android without a phone: apksim

The user's computer has `apksim` (Homebrew). If the command is missing, suggest installing it:
`brew install --cask aglose/apksim/apksim`. The user removed Google's Android CLI (`android`): do not suggest it.

**[apksim](https://github.com/aglose/apksim)** runs our APK right on the Mac, without a phone or an emulator. Checked on
version 0.107.0: the demo build opens in a second to a second and a half, glass is drawn, taps and reading the screen
through `adb` work.

```
./gradlew :androidApp:assembleBenchmark
apksim --headless --no-network --adb 5599 androidApp/build/outputs/apk/benchmark/androidApp-benchmark.apk
adb connect localhost:5599                                 # from here on adb -s localhost:5599 …
```

- Use it to look at an Android screen and walk through a scenario when the phone is busy or locked. To show the window
  to the user, use `--window front` instead of `--headless`: without both parameters apksim waits in the menu bar, and
  the screen is not visible. A clean start is `--fresh`; close your own process at the end.
- Run the demo build `benchmark`: its data is fake, the sign-in and the request limit are not spent.
- It does not replace a phone: speed, haptics, the manufacturer's shell, the real gallery are only on a device. Where it
  behaves differently, the phone is right.
- `EveryFunctionTest` and `EverySettingTest` do not pass on it yet: `pm clear` does not reset settings, and the result
  of the run breaks off with an `UnsupportedEncodingException: UTF_8` error. Run them on a phone.
- In Android Studio it is the device `apksim phone`: Run opens it if it is closed, and installs the new build into an
  open one, the app data stays. Debug and Apply Changes do not work. If the device is gone or the window is not visible,
  set it up again:
  ```
  apksim config set wallify --window front
  apksim avd install --config wallify androidApp/build/outputs/apk/debug/androidApp-debug.apk
  ```
- `apksim serve` and `apksim beam` open the app to other people: only at the user's request.

## Code map (Graphify)

- `.mcp.json` connects `graphify-local`, the free open-source Graphify (Apache 2.0). It works on your own computer,
  without an account, keys or AI: the code is not sent anywhere. Only `uv` is needed, it downloads the tool itself on
  the first launch.
- The map (`graphify-out/`) is built when the server starts, in a few seconds, and is not in git. After large changes in
  the same session update it yourself:
  ```
  uvx --from "graphifyy[mcp]==0.9.137" graphify update .
  ```
- Ask it who calls a function, what a change will affect (`affected`) and how two classes are connected. It does not
  parse all of the new Kotlin syntax: double-check "not found" with a code search.
- The map does not look for errors in pull requests. `/code-review <PR number>` in Claude Code checks them; we do not
  use cloud Graphify.
- The version is pinned in `.mcp.json` and here: change them together.