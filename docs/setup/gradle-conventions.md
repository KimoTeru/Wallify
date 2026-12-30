# Gradle: convention plugins, versions, modules

How the build is set up and what to do when editing `*.gradle.kts`. Applies to the whole repository.

Related: `setup/commands.md`, `architecture/overview.md`.

## Rules

1. Library versions and coordinates only in `gradle/libs.versions.toml`. In module `build.gradle.kts` files only
   `libs.*` and `projects.*`; there are no strings like `"group:name:1.0"`.
2. Shared module configuration goes in `build-logic/convention` (the `wallify.*` plugins), not copy-pasted into modules.
   A module applies a plugin through `alias(libs.plugins.wallify.…)`.
3. `repositories {}` in modules is forbidden: repositories are declared in `settings.gradle.kts`, and the build fails on
   a foreign repository (`FAIL_ON_PROJECT_REPOS`).
4. Dependencies between modules use type-safe accessors: `projects.core.common`, `projects.core.designSystem`
   (a hyphen in a module name → camelCase), not `project(":core:common")`. The price is known and accepted: an added or
   renamed module recompiles all build scripts (12–30 seconds instead of 3).
5. Change the versions of Kotlin, Compose Multiplatform and AGP only together and only at the user's request.
6. The Android release build goes through R8 (`isMinifyEnabled`, `isShrinkResources` in `wallify.android.application`):
   without it Compose is noticeably slower. Measure smoothness and jank only on release. Our own R8 rules go in
   `androidApp/proguard-rules.pro` and only for what R8 reported (`missing_rules.txt`) or what crashed on release:
   libraries bring their own. The exception is `-assumenosideeffects` for `log` from `core:common`: it removes the log
   from release and is in the rules of both apps (`code/code-style.md` § Other). A rule is narrow (class and member, not
   `-keep class lib.** { *; }`): a wide `-keep` turns off optimization of the library. Before a new rule, check whether
   it is already in the library's jar (`META-INF/proguard`, `META-INF/com.android.tools`).
   The app is not published anywhere, so release is signed with the debug key (`wallify.android.application`): the APK
   installs as is, the build has no keystore of its own and no passwords. It will not install as an update over an APK
   built on another machine (which has its own `~/.android/debug.keystore`): remove the old one first.
7. Desktop is built through ProGuard by the `…Release…` tasks (`packageReleaseDmg`, `runRelease`); the rules are in
   `desktopApp/proguard-rules.pro` (`wallify.desktop.application`), names are not obfuscated. Library rules are not
   guaranteed to apply here, so the needed ones (ServiceLoader, JNI, serialization, protobuf DataStore) are copied into
   the file from the jars of the current versions: after updating a library, check its rules. Libraries are only shrunk,
   not optimized: optimization breaks their classes, and the app closes at startup. Tests and a successful build do not
   see this, so after changing rules or updating a library open `./gradlew :desktopApp:runReleaseDistributable`. The
   package name is `ProjectConfig.APP_NAME` (this is what the app is called in the system), the macOS identifier is
   `bundleID = APPLICATION_ID`. On Windows `menu = true` gives a Start menu entry, and `upgradeUuid`, derived from
   `APPLICATION_ID` (`UUID.nameUUIDFromBytes`), gives an update over the old version: if the id changes, Windows stops
   treating the new version as an update. On Linux `shortcut = true` gives an entry in the applications menu. Packages
   (DMG, MSI, DEB) are not signed: macOS and Windows signing needs paid certificates, and the app is not published. A
   DMG built on this same Mac opens without warnings; a downloaded one (from CI) is blocked by macOS on first launch:
   "System Settings → Privacy & Security → Open Anyway" or `xattr -dr com.apple.quarantine` on the `.app`.

8. Debug exists only for the Android app (running from Android Studio, previews) and for the Desktop `run` and `hotRun`
   tasks. KMP and JVM modules have one variant, and it is the one that goes into release: there is no
   `debugImplementation` or `BuildConfig.DEBUG` in them. `checkAll` and `buildRelease` do not build the debug variant:
   Lint checks release. Add a new check the same way, and after the change look at `./gradlew buildRelease --dry-run`:
   there are no `…Debug…` tasks there, except `stripReleaseDebugSymbols`.
9. A module or plugin does not read or configure another project (the rules of Gradle isolated projects).
   No `subprojects { … }`, `allprojects { … }`, `rootProject.layout`, `tasks` of another module. Shared things are
   configured by a `wallify.*` plugin inside the module itself, `isolated.rootProject.projectDirectory` gives the
   repository folder, refer to another module's task by path (`dependsOn(":androidApp:lintRelease")`). The mode itself
   is off: it takes 0.2 GB more memory and saves no time with our number of modules. After changing plugins, check that
   the build is ready for it: `./gradlew checkAll --dry-run -Dorg.gradle.isolated-projects=true`.
10. Do not add product flavors: the IDE sees only the selected variant, and sync takes longer. If a second version of
    the app is needed, make a separate app module on top of the shared ones.
11. Build memory matters more than build speed: the computer has 16 GB. Increase the heap, the number of threads and
    parallelism in `gradle.properties` only with a measurement of the memory peak of a full build, not because a guide
    advises it.

## Convention plugins

| Plugin | What it is for |
|---|---|
| `wallify.kmp.library` | KMP library: Android (KMP-library) and JVM targets, `namespace` from the module path without hyphens (`:core:design-system` → `org.kimoteru.wallify.core.designsystem`), `commonTest` with `kotlin-test` |
| `wallify.compose` | Compose Multiplatform and the compiler plugin, basic Compose dependencies |
| `wallify.feature` | `kmp.library` + `compose` + serialization + Decompose, Koin and its compiler plugin, `common`, `model`, `domain`, `design-system`, `resources`, `presentation`; `commonTest` with `core:testing` and `kotlinx-coroutines-test`, `jvmTest` with the native Compose library (without it `getString` in a logic test fails) |
| `wallify.api.config` | Generates `ApiBuildConfig` (two mandatory backend keys `API_ACCESS_KEY`, `API_SECRET_KEY`) from `local.properties` or the environment; without the keys Gradle Sync already fails; applied in `core:network` |
| `wallify.android.application` | Android app: SDK, Compose, Koin graph |
| `wallify.desktop.application` | Desktop app: JVM, window, packages, Koin graph |
| `wallify.android.benchmark` | The `benchmark` module: `com.android.test`, Macrobenchmark on top of `androidApp` |

Both apps get the Koin graph from `applyAppGraph()` (`build-logic/.../AppGraph.kt`): the compiler plugin, `koin-core`,
`koin-annotations` and dependencies on all modules with bindings.

The code is in folders right under `build-logic/convention/src/main/kotlin`, the package is
`org.kimoteru.wallify.buildlogic.<folder>`:

| Folder | What is in it |
|---|---|
| `plugin/` | The convention plugins themselves (`*ConventionPlugin`); their classes are listed in `convention/build.gradle.kts` |
| `task/` | Gradle tasks (`GenerateApiConfigTask`) |
| `config/` | Build constants (`ProjectConfig`, `PluginIds`) |
| `extension/` | Extensions on `Project` and `DependencyHandler` (version catalog, `localSecret`, `implementation`) |
| `graph/` | The module graph of the apps (`AppGraph.kt`, `graphProjects`) |

A new plugin goes in `plugin/`, registered in `gradlePlugin { … }` with the full class name.

A broken dependency in a plugin breaks all modules at once: when you edit a plugin, reread whom it affects.

## New module

1. A folder `core/<name>` or `feature/<name>` with a `build.gradle.kts` that applies `wallify.kmp.library` (for a
   feature, `wallify.feature`) and has only module dependencies.
2. `include(":core:<name>")` in `settings.gradle.kts`.
3. Sources in `src/commonMain/kotlin/org/kimoteru/wallify/core/<name>/` (for a feature, `.../feature/<name>/`);
   platform ones in `androidMain` / `jvmMain`.
4. A root Koin class `XxxModule` (`@Module @Configuration @ComponentScan`) and the module in the `graphProjects` list in
   `build-logic/.../AppGraph.kt`, otherwise the graph will not see it (`code/di.md`).
5. A line in the graph of `architecture/overview.md`, if the module is new in meaning.
6. A `README.md` of the module with graphs of its connections and structure (`docs/README.md` § Where the documentation
   lives, reference: `core/data/README.md`).

## api and implementation

- If a type from a dependency is visible in the public API of a module (parameter, return value, supertype), declare the
  dependency as `api`. Otherwise the consumer gets `Cannot access class …`.
- This is done, for example, for coroutines in `core:common`, `core:common` in `core:domain`, `okio` in `core:platform`,
  `androidx.datastore` in `core:datastore`, Room, `room-paging`, `paging-common` and `core:model` in `core:database`
  (`PagingSource` in the DAOs, models in entities and mappers), Ktor client, `core:common` and `core:model` in
  `core:network`, `paging-common` in `core:common`, `paging-compose` in `core:design-system`, `core:platform` in
  `core:presentation` (`intentNavigator` of the base logic).
- Everything else is `implementation`.
- A dependency that a library finds only at runtime (Coil takes its network loader through `ServiceLoader`:
  `coil-network-ktor` and the `ktor-client-okhttp` engine) does not belong to the code of a module where it is used
  indirectly, and is added in the apps (`androidApp`, `desktopApp`), not in `core:design-system`.

## Compose Resources

- All resources are in one module, `core:resources`, in `src/commonMain/composeResources/`. Its `build.gradle.kts`
  contains `compose.resources { publicResClass = true }`, so `Res` is public.
- `core:resources` has `kotlin { android { androidResources.enable = true } }` turned on: without it the
  `com.android.kotlin.multiplatform.library` plugin does not put Compose resources into the app, and on Android the very
  first `stringResource` fails with `MissingResourceException`. Every KMP module that has `composeResources` needs this
  (we have one such module).
- The package of the `Res` class is set by the `wallify.compose` plugin: `<module namespace>.generated.resources`, for
  `core:resources` it is `org.kimoteru.wallify.core.resources.generated.resources`. Other modules do not need the
  `compose.resources` block.
- A module that needs resources adds `projects.core.resources`; features get it from `wallify.feature`
  (`code/resources.md`).