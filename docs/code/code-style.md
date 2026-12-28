# Code style

Project style and ready utilities, user settings, formatting, names, coroutines, time, `expect`/`actual`. Applies to
all Kotlin code.

Related: `code/presentation.md`, `code/di.md`, `architecture/overview.md` § Platforms.

## Project style and ready utilities

New code must look like the code next to it: the same layer, the same shape, the same techniques.

1. Before an edit, read two or three neighboring files of the same layer (screen, repository, API class) and repeat
   their shape: order of members, names, local aliases, the way a result is handled.
2. Do not write your own version of something the project already has a utility for. First search `core/common` (`rg`
   by name and by meaning), then write your own code. Typical replacements:

   | Do not write | Write |
   |---|---|
   | `.map { … }.distinctUntilChanged()` | `.mapDistinctBy { … }` |
   | `combine(…) { … }.stateIn(…)` | `combineState(scope, …, initialValue) { … }` |
   | the pair `_uiState` + `uiState = _uiState.asStateFlow()` | `field` (§ Coroutines and threads) |
   | `try { … } catch (e: Exception)` around a request | `responseOf { … }`, `executeRequest { … }` |
   | `Dispatchers.IO` / `Main` | `AppDispatchers` |
   | `""`, `"/"`, `"_"`, `"; "` | `String.Empty`, `String.Slash`, `String.Underscore`, `String.SemicolonSpace` |

3. If there is no utility for a repeated technique, add it to `core:common` (with KDoc if the contract is not obvious)
   and use it instead of copying the technique from file to file. A module that needs it adds a dependency on
   `core:common`.
4. If a neighboring file breaks the rules from `docs/`, the doc wins; fix the neighboring file in a separate short
   change or report it.

## User settings

The user chooses many things (`UserSettings` in `core:model`), and any new code must respect that. Before an edit, go
through the fields of `UserSettings` and answer for each one: what will a user with a non-default choice see? Always
take the value ready-made: do not hardcode it and do not read the setting a second time in a screen.

| User's choice | Where new code takes it from | Do not write |
|---|---|---|
| Language | strings from `core:resources` in both languages (`code/resources.md`) | text in code |
| Theme | `AppTheme.color` (`design/foundations.md` § Choosing the theme) | your own color, `isSystemInDarkTheme()` in a screen |
| Speed of animations | `AppTheme.durationAnim`, zero means "instantly" (§ Speed of animations) | `tween(300)` |
| Kinds of motion | the flag from `AppTheme.motion`; ready animations check it themselves | motion without a flag |
| Haptics | `LocalHaptics`, a press vibrates by itself (§ Haptics) | a direct call to the motor |
| Glass and graphics | `glassSurface`, `softened`, `LocalGlassLook` (§ Glass, § Graphics by device power) | your own blur, `if` on the level |
| Feed layout and number of columns | `LocalPhotoGridMode`, `LocalPhotoGridColumns` | your own number of columns |
| Screen layout | `rememberWindowType()` (§ Adaptivity) | window width compared with a number |
| Picture quality | `forQuality` for a list, `forScreen` for a screen, `downloadImageQuality` for a file | the URL of a specific size |

- Logic that needs a setting subscribes to it (`ObserveUserSettingsUseCase`) and changes at once, without restarting
  the screen.
- A new setting is a field with a default value in `UserSettings`: settings saved earlier must still be readable. It
  takes effect on all screens it applies to, not only on the one where it was needed.
- Check more than the default values: both themes, matte and liquid glass, light graphics, animations "Off".

## Formatting

The project style is the style of screens and components we are used to: a recognizable shape of Ui, Contract, Logic
and local aliases of theme tokens (`design/foundations.md`). Write new code the same way and adjust to neighboring
files.

- The base is the official Kotlin style (`kotlin.code.style=official`), indent of 4 spaces, lines up to 120
  characters; `.editorconfig` in the root sets the same for the IDE.
- **End of file.** A file ends right after the last character of the code: no empty lines, no indent below. Do not add
  a final newline (`insert_final_newline = false`). This rule applies to every file: Kotlin, Gradle, Markdown, XML,
  TOML, JSON.
- **Trailing comma.** Never put a comma after the last element: neither in declarations (`data class` fields, function
  and constructor parameters, `enum` entries) nor in calls. `.editorconfig` sets the same
  (`ij_kotlin_allow_trailing_comma = false`, `…_on_call_site = false`), so Reformat Code removes it and detekt
  complains about it.
- **Order of members.** Class (logic, repository, module): dependencies and `by lazy` → state (`uiState`) → lifecycle
  (`onCreate`, `onResume`, …) → public entry points (`obtainUiEvent`, `load`) → private functions. A type that the
  class refers to (`sealed interface XxxNavigationEvent`, `Destination`) goes after the class, in the same file. Ui
  file: `@Preview` → screen arguments (`@Serializable`) → Contract → `XxxUi` → private composables of the blocks.
- **`when` over types.** If the branches are types from a `sealed` hierarchy (`class`, `data class`, `data object`),
  always write `is`: `is UiEvent.Close -> …`, `is Child.Home -> …`. Without `is` only values: `enum` and constants
  (`BlurLevel.Small -> …`).
- **Empty lines.** One empty line between class members and between blocks of logic; never two in a row. No empty lines
  at the start and end of the body of a function, lambda or `when`; one empty line is allowed after the header of a
  class or interface.
- **Imports.** One flat alphabetical list, no empty lines between groups, no wildcard imports and no unused ones.
- **Reformat Code.** Before handing the work over, the user may run Reformat Code with Optimize imports over the project
  in the IDE: the formatter rules are in `.editorconfig` (turn on "Enable EditorConfig support" in the Code Style
  settings). Reformat does not remove the final newline: that file rule (see above) is followed while editing.
- Theme tokens in a composable body only through local aliases at the start of the function:
  `val appColor = AppTheme.color`, `val appPadding = AppTheme.padding`, `val appTypography = AppTheme.typography`, and
  then `style = appTypography.h5.semiBold`. A direct `AppTheme.typography` / `AppTheme.color` is allowed only in
  default parameter values in a signature and in `@Preview` (`design/foundations.md` § Rules).
- The event callback of a component is a local `val obtainEvent = component::obtainUiEvent`.
- Take string constants of one or two characters (`""`, `"/"`, `"_"`, `"; "`) from `String.Companion` in
  `core:common/.../extensions/StringExt.kt`: `String.Empty`, `String.Slash`, `String.Underscore`,
  `joinToString(String.SemicolonSpace)`. If the constant you need is missing, add it there instead of writing a
  literal.
- A comment answers "why" and does not retell the code. KDoc goes on public classes and functions whose contract is not
  obvious (what comes in, what is returned, when it is an error).
- Do not leave commented-out code or a `TODO` without a reason.

## Names

| What | How |
|---|---|
| Packages | `org.kimoteru.wallify.core.<module>`, `org.kimoteru.wallify.feature.<name>`; no hyphens or underscores |
| Screen | `XxxComponent` (interface), `XxxDefaultComponent`, `XxxLogic`, `XxxContract`, `XxxUi`, `XxxNavigationEvent` |
| Repository | interface `XxxRepository` in `domain`, implementation `XxxRepositoryImpl` in `data` |
| Use case | verb + `UseCase`: `ObserveUserSettingsUseCase` |
| Koin module | the root class `XxxModule` of the module (`@Module @Configuration @ComponentScan`) |
| Platform implementations | `AndroidXxx`, `JvmXxx`; files `Xxx.android.kt`, `Xxx.jvm.kt` |
| Boolean | `isX`, `hasX`, `canX` |

- One file holds one main class; small related types (contract, events) may live next to it.
- States and events are a `sealed interface` / `data class`, not a set of `Boolean` flags.

## Coroutines and threads

- Dispatchers only through `AppDispatchers` from `core:common`; do not use `Dispatchers.IO`, `Dispatchers.Main`
  directly, so that the code can be tested.
- No `GlobalScope`. The scope of screen logic is the `coroutineScope` of the base class; background work of the app
  uses the shared `CoroutineScope` from Koin.
- In `catch (e: Exception)` inside `suspend` code, rethrow `CancellationException` (`responseOf`, `executeRequest`
  already do this).
- Public state is a `StateFlow` (read-only), the `MutableStateFlow` is hidden. Do not write the pair "private
  `_uiState` + public `uiState = _uiState.asStateFlow()`": use an explicit backing field through `field`:

  ```kotlin
  override val uiState: StateFlow<UiState>
      field = MutableStateFlow(UiState())
  ```

  Outside, the property is a `StateFlow`; inside the class it is smart cast to `MutableStateFlow`:
  `uiState.update { … }`, `uiState.value = …`. Reference: `DecomposeLifecycle.lifecycleOwner()` in
  `core/presentation/.../ComponentContextExt.kt`. The rule applies to all pairs "the mutable type is hidden, the
  read-only one is exposed" where the first is a subtype of the second. If it is not a subtype (the exposed value is
  built by a transformation), keep the pair.
- One-time events (navigation, snackbar) use `StateEventFlow` and `StateEventFlowWithContent` from `core:common`, not
  `StateFlow<Boolean>`.
- To combine flows into state use `combineState(scope, f1, f2, initialValue) { … }` from `core:common`.

## Time

- "Now" comes from `TimeProvider` of `core:platform` or from `kotlin.time.Clock`; there is no
  `System.currentTimeMillis()` in `commonMain`.
- Working with dates and time zones takes a separate library (the project has none now): add it on request, through the
  version catalog. The local day without it is the zone offset from `TimeZoneProvider` (`core:platform`) applied to
  "now" from `TimeProvider`; `java.util.TimeZone` only in its implementations. The clock and date on the screen
  ("today") come from `DeviceClock` (`core:platform`): local time, day of the week, 12 or 24 hours as the system is
  set, `minutes()` updates once a minute.

## expect / actual

- `expect` is a minimal interface of a platform capability; the logic on top of it stays in `commonMain`.
- For services prefer an interface in `commonMain` + implementations in `androidMain`/`jvmMain` marked `@Singleton`
  (`code/di.md`); use `expect class` for path providers and builders (database, DataStore).
- Platform code does not pull in UI: no `Context` or `Activity` in the public API of a shared module.

## Other

- Keep the public API of a module minimal: implementation details are `internal` by default.
- String constants go in an `object`/`private const val`, no "magic" strings in code.
- `@Suppress` only on the exact spot and with the reason in a comment.
- An error is not lost: every `catch` and `runCatching` returns a `Response`, writes a `log` or explains in a comment
  why the failure does not matter. No empty `catch`.
- New code compiles without compiler warnings.
- A composable that is inlined in place (`forEach`, `Row { }`) has no early `return@…`: it breaks Compose groups, and
  the screen crashes on the next recomposition. Write a plain `if`.
- To log use `log(tag) { "…" }` or `log { "…" }` (tag `Wallify`) from `core:common` (`log/Log.kt`); inside it is
  Kermit: Logcat with a tag on Android, the console on Desktop. Do not use `println`, `android.util.Log` or Kermit
  directly: `println` goes to Logcat under the tag `System.out`, and a filter by tag does not see it. Under the hood is
  Kermit's global `Logger`, without DI and without configuration. There are no `log` calls in release: R8 and ProGuard
  remove them together with the message (`-assumenosideeffects` in the `proguard-rules.pro` of both apps), so there are
  no debug/release checks in code. This means `log { … }` only builds a string, with no side effects. The tag is a
  constant (`private const val`). Requests to the backend are one line per response under the tag `WallifyApi` in
  `RequestStatsPlugin` (method, path with parameters, status, remaining limit): all requests of a screen are visible
  with one filter, do not add a second request log.