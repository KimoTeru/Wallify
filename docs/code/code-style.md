# Code style

Project style and ready utilities, user settings, formatting, names, coroutines, time, `expect`/`actual`. Applies to
all Kotlin code.

Related: `code/presentation.md`, `code/di.md`, `architecture/overview.md` § Platforms.

## Project style and ready utilities

New code must look like the code next to it: the same layer, the same shape, the same techniques.

1. Before an edit, read two or three neighboring files of the same layer (screen, repository, API class) and repeat
   their shape: order of members, names, local aliases, the way a result is handled. A neighbor that breaks the docs is
   not a sample.
2. Do not write your own version of something the project already has a utility for. First search `core/common`,
   `ui/modifier` and the ready components of `core:design-system` (`design/foundations.md` § Ready components) with `rg`
   by name and by meaning, then write your own code. Typical replacements:

   | Do not write | Write |
   |---|---|
   | `.map { … }.distinctUntilChanged()` | `.mapDistinctBy { … }` |
   | `combine(…) { … }.stateIn(…)` | `combineState(scope, …, initialValue) { … }` |
   | the pair `_uiState` + `uiState = _uiState.asStateFlow()` | `field` (§ Coroutines and threads) |
   | `try { … } catch (error: Exception)` around a request | `responseOf { … }`, `executeRequest { … }` |
   | `Dispatchers.IO` / `Main` | `AppDispatchers` |
   | `""`, `"/"`, `"_"`, `"; "` | `String.Empty`, `String.Slash`, `String.Underscore`, `String.SemicolonSpace` |
   | `.then(if (isWide) Modifier.width(…) else Modifier)` | `.applyIf(isWide) { width(…) }` |
   | `.then(flightStart.modifier)`, `.then(size?.let { … } ?: Modifier)` | `.applyIfNotNull { flightStart.modifier }` |
   | `.then(when (value) { … })`, several checks of one value | `.applyIf(value) { current -> … }` |
   | the same with a composable modifier inside | `applyIfComposable`, `applyIfNotNullComposable` |

   A bare `.then(…)` is written only inside such utilities (`ui/modifier/ModifierExt.kt`), not in screens and
   components.
3. Do not repeat what the project already knows (§ No repetition).
4. If a neighboring file breaks the rules from `docs/`, the doc wins; fix the neighboring file in a separate short
   change or report it.

## No repetition

Every piece of knowledge lives in one place. This is about all code: logic, repositories, requests, conditions,
screens, tests, Gradle scripts, and about the docs.

**What repetition is.** Not the same lines but the same knowledge. The test: one thing about the app has changed, how
many places have to be changed? More than one is repetition, even if the places look different.

| Case | Repetition? |
|---|---|
| "The wallpaper is being set" is checked in three files | Yes: a new stage changes all three |
| Two functions do the same in different ways | Yes: keep one |
| A length is stored next to the start and the end it follows from | Yes: count it (`val progress get() = …`). It is stored only for speed, and then one class keeps it right |
| A comment retells the steps and the numbers of the code | Yes: write what it is for, not how it works |
| Two forms check that a title is not empty | No: today the rules are the same, tomorrow each has its own |
| 16 as a padding and 16 as a page size | No: two constants |

**What to do**

| What repeats | What it becomes |
|---|---|
| A question about an object, a condition over its fields | A property or a method of its class |
| A technique with someone else's type: strings, lists, flows | An extension |
| A chain of modifiers | An extension of `Modifier`, not `composed { }` |
| The same steps in several `Logic` | A method of the shared repository whose data it is; a function of the base logic only if every screen needs it |
| The same request, saving or error handling | A function of the data layer (`CacheLoader`, `executeRequest`) |
| A piece of a screen | A component with parameters |
| Setup of a test | A fake or a function with default parameters in `core:testing` |
| The same lines in `build.gradle.kts` | A convention plugin |

- **When.** A rule of the app has one place from the start, a second copy is already an error. For a technique two
  copies are still fine: look for a ready utility once more. At the third one extract it and replace all the copies in
  the same change.
- **Where.** As close as possible: `private` in the file, then `internal` in the module, and `core:common` or
  `ui/modifier` only when a second module needs it. An extension of our own class lies next to that class. No files and
  classes named `Utils`: a name says what is inside.
- **What it looks like.** Its name tells the purpose, the call reads easier than the lines it replaces. It does not? Put
  the lines back.
- **A wrong shared function.** The sign: for each new caller it gets one more parameter or `if`. Do not add another one:
  put the code back into the callers, delete in each what it does not need, and look again at what is really shared.
- **The order of importance** (Kent Beck): the code works and is tested, it is clear, it has no repetition, it has
  nothing extra. Clear comes before short: do not join copies at the price of a riddle.
- Joining the copies is a change of its own, apart from new behavior. In old code do it when the file is changed
  anyway.

Sources: [DRY, The Pragmatic Programmer](https://media.pragprog.com/titles/tpp20/dry.pdf),
[Beck Design Rules](https://martinfowler.com/bliki/BeckDesignRules.html),
[The Wrong Abstraction](https://sandimetz.com/blog/2016/1/20/the-wrong-abstraction),
[Goodbye, Clean Code](https://overreacted.io/goodbye-clean-code/),
[Duplicate Code](https://refactoring.guru/smells/duplicate-code),
[Kotlin: extension functions](https://kotlinlang.org/docs/coding-conventions.html#extension-functions),
[Compose: custom modifiers](https://developer.android.com/develop/ui/compose/custom-modifiers).

## Plain code

The code is read like a list of actions, and the names tell what each part does.

1. **The name speaks, not the comment.** By default a class, a function and a property have no comment. A comment that
   says what the name, the type and the body already say is deleted:

   ```kotlin
   /** Keeps the download the button follows. */
   private fun updateDownload(download: PhotoDownload?)
   ```

   - A comment is needed to understand the name: rename, then delete the comment.
   - A comment stays only for what a name cannot hold: a reason, a limit of the system or the backend, an order that
     must not change, a rejected option, a unit or a formula, a non-obvious `null` or error in a contract. One or two
     lines, about "why", not "what".
   - The code has changed: its comment changes in the same edit. A wrong comment is worse than none.
2. **Plain names.** A function starts with a usual verb: `update`, `show`, `hide`, `navigate`, `open`, `close`, `load`,
   `refresh`, `observe`, `save`, `send`, `delete`. Then goes the thing by its usual name: `updateSelectedTab`,
   `refreshPhotos`. No metaphors: a name the reader has to unravel is replaced by what the function does. Which verb
   for which action: § Names.
3. **One event, one line, one function.** `is UiEvent.Delete -> deleteCollection()`. A branch of two steps opens braces
   and stays in place, a longer one becomes a function.
4. **A function is a list of steps,** each step is a call with a name:

   ```kotlin
   override fun onResume() {
       refreshProfile()
       refreshPhotos()
   }
   ```

5. **A change of state has a body in braces.** A function that changes the state through `update { … }` is not written
   through `=`, even if it is one line long. Such functions stand in a row in a `Logic`:

   ```kotlin
   private fun updateIsSaving(isSaving: Boolean) {
       uiState.update { it.copy(isSaving = isSaving) }
   }
   ```

   Not `private fun updateIsSaving(isSaving: Boolean) = uiState.update { … }`: the lambda and the signature on one
   line are hard to read. A function that only passes the call on stays one line through `=`:
   `override fun update(node: AnimatedIconNode) = node.update(icon, tint, isActive, isLooping)`.
6. **States are told apart by `when { … }`** with a full set of steps in every branch, even if a step repeats: each
   case is read by itself, without looking into the neighboring one.
7. **A screen is one tree from top to bottom.** Every modifier is on its own line, arguments are named. A block of up
   to 16 lines that is called once stays in place: the screen is read whole, without jumps. It becomes a function when it
   is used twice, has a state of its own, keeps a value that changes every frame away from its caller, or the caller is
   past its limit (`code/quality.md` § Size and complexity). An effect is not a reason: `LaunchedEffect` and
   `CommandHandler` stand in the screen they work for, not in a `TopicsEffects` called once. The body of the screen is
   not a block either, however long: the `Children` of a graph, the choice between loading, error and content stand in
   `XxxUi` itself while it is within its limit, not in `MainTabs` or `RandomContent`.
8. **Plain means first of all, not everywhere.** A step that needs a formula (glass, zoom, flight of a photo) is hidden
   in a function with a plain name, so the caller stays plain.
9. **No empty wrapper.** A function or a class that only passes a call on is deleted, the caller calls the target
   itself: the reader opens one place less. The test: put the body in place of the call; if the line reads as well as
   before, the wrapper is extra.

   | Extra | Stays |
   |---|---|
   | A `private` function called once whose body is one call with the same arguments | A step with a name: several lines, a formula, a condition, a chain that has to be deciphered |
   | A middle link: `a()` only calls `b()`, `b()` only calls `c()` | A border: an `override`, a repository of a screen, a Koin function, a mapper, a DAO |
   | A class or an interface around one function, with no state, no second implementation and no fake | A branch of `obtainUiEvent` that takes something from the state; `updateXxx` of a state field (`code/presentation.md` § Rules, item 3) |
   | A small composable called once: `DialogCloseButton` around one `IconClose` | The cases of item 7 |
   | An overload that nobody calls differently | A ready utility or component kept for the next features (`code/quality.md` § Principles) |

10. **No `val` for one use.** A value that is used once and is clear from its expression stands where it is used:
    `text = stringResource(if (isLock) Res.string.wallpaper_lock else Res.string.wallpaper_home)`, not a `label` ten
    lines above. A `val` stays when it is used twice, or when it is needed: a name for a condition of several parts or
    for a formula, `?: return`, a smart cast, a value that must be read before something changes or outside a lambda
    (a `@Composable` call, a state read while drawing), a line over 120 characters without it.
11. **The default is the usual value.** A parameter gets as its default what most of the callers need, and a call names
    only what differs: no argument equal to the default, no `isX = true` in every second call. A parameter that every
    caller gives the same value is not a parameter, the value goes inside. A default whose silent use would be an error
    (a request without a limit, a deletion) is not given at all.
12. **A value is a parameter, not a lambda.** `ReportContentShown(isShown = isSettled)`, not
    `ReportContentShown { isSettled }`, and never a lambda with a constant (`{ true }`). A lambda that returns a value
    stays only where the value is read later than the call: on every frame while drawing (`scrolledPx`, `progress`), or
    in a class that asks it again (`nowMillis`).
13. **One call instead of a row of the same calls.** Three and more calls in a row that differ only in data are one call
    that takes everything (`CommandHandler { on(…) }`) or a loop over an `enum` that holds the data (its label, its
    side). The same group of arguments or callbacks in several screens is one type and one callback. The shared one must
    read easier than the row and have no flags (§ No repetition). A line that already says everything stays whole where
    it is, even if it repeats: a transition in a graph (`openProfile = { username -> navigate(Config.Profile(…)) }`), the
    arguments of `AppTheme` in the window of each platform. A function or a wrapper around it only hides what it does.
14. **No `Box` only to place one component.** To place, limit or pad a single component use its own `modifier`. A `Box`
    is for several elements over each other, or when it is something itself: the circle under an icon, the area of a
    press, the viewport of a zoom. In the middle of a wide window with a limited width:

    ```kotlin
    DefaultTopBar(
        modifier = Modifier
            .fillMaxWidth()                 // takes the whole width
            .wrapContentWidth()             // lets the content be narrower and centers it
            .widthIn(max = maxWidth)        // the limit itself
    )
    ```

    In a corner or at an edge it is `fillMaxSize().wrapContentSize(Alignment.BottomCenter)`, in a cell of a `Row`
    `weight(1f).wrapContentWidth()`. The order matters: every modifier changes the limits for the next one. Inside a
    `Column` or a `LazyColumn` `horizontalAlignment` of the parent does the same. Source:
    [Constraints and modifier order](https://developer.android.com/develop/ui/compose/layouts/constraints-modifiers).

Plain is not careless: no `!!`, no empty `onError = { }`, no commented-out code, no double empty lines, no files of
a thousand lines.

## User settings

The user chooses many things (`UserSettings` in `core:model`), and any new code must respect that. Before an edit, go
through the fields of `UserSettings` and answer for each one: what will a user with a non-default choice see? Always
take the value ready-made: do not hardcode it and do not read the setting a second time in a screen.

| User's choice | Where new code takes it from | Do not write |
|---|---|---|
| Language | strings from `core:resources` in both languages (`code/resources.md`) | text in code |
| Theme | `AppTheme.color` (`design/foundations.md` § Choosing the theme) | your own color, `isSystemInDarkTheme()` in a screen |
| Speed of animations | `AppTheme.durationAnim`, zero means "instantly" (`design/foundations.md` § Speed of animations) | `tween(300)` |
| Kinds of motion | the flag from `AppTheme.motion`; ready animations check it themselves | motion without a flag |
| Haptics | `LocalHaptics`, a press vibrates by itself (`design/foundations.md` § Haptics) | a direct call to the motor |
| Glass and graphics | `glassSurface`, `blurContent`, `LocalGlassLook` (`design/glass.md`) | your own blur, `if` on the level |
| Feed layout and number of columns | `LocalPhotoGridMode`, `LocalPhotoGridColumns` | your own number of columns |
| Screen layout | `rememberWindowType()` (`design/adaptivity.md`) | window width compared with a number |
| Picture quality | `forQuality` for a list, `forScreen` for a screen, `downloadImageQuality` for a file | the URL of a specific size |

- Logic that needs a setting subscribes to it (`UserSettingsRepository.observe()` through the repository of its screen) and changes at once, without restarting
  the screen.
- A new setting is a field with a default value in `UserSettings`: settings saved earlier must still be readable. It
  takes effect on all screens it applies to, not only on the one where it was needed. A value removed from an `enum`
  of the settings is read as the default of its field, the other settings stay (`DataModule.json`).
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
  file: `@Preview` → `XxxArgs` (`code/navigation.md` § Screen arguments) → Contract → `XxxUi`, and nothing after it: the
  blocks lie in `utils` (`code/presentation.md` § Shape of a screen).
- **`when` over types.** If the branches are types from a `sealed` hierarchy (`class`, `data class`, `data object`),
  always write `is`: `is UiEvent.Close -> …`, `is Child.Home -> …`. Without `is` only values: `enum` and constants
  (`BlurLevel.Small -> …`).
- **What an element always has is its property**, not a `when (this)` in an extension beside it: `Child(val tab: Tab)`,
  `Tab.command`. A `when` is for actions and for what the type must not know about (`Tab` knows no `Config`).
- **Empty lines.** One empty line between class members and between blocks of logic; never two in a row. No empty lines
  at the start and end of the body of a function, lambda or `when`; one empty line is allowed after the header of a
  class or interface. The exception is a list of elements or fields, see the next item.
- **Elements of a `sealed` type** (`Child`, `UiEvent`, `XxxNavigationEvent`) **and fields of a constructor** (`UiState`,
  any `data class`) are a list: each one is on one line, with no empty lines between them and none after the header.
  Reference: `MainGraphComponent`.

  ```kotlin
  sealed class Child(val tab: Tab) : BaseNavigationComponentCore.BaseNavigationChild {        // we write
      class Feed(val component: FeedComponent) : Child(Tab.Feed)
      class Topics(val component: TopicsComponent) : Child(Tab.Topics)
  }

  sealed class Child(val tab: Tab) : BaseNavigationComponentCore.BaseNavigationChild {        // we do not write

      class Feed(
          val component: FeedComponent
      ) : Child(Tab.Feed)

      class Topics(
          val component: TopicsComponent
      ) : Child(Tab.Topics)
  }
  ```

  A `sealed interface` is the usual choice; a `sealed class` only when all the elements share a value, as `tab` here.

  The parameters of an element go on lines of their own only when it is longer than 120 characters. An element with
  an annotation or a comment (`@Serializable` in `Config`) keeps an empty line before it, unless it is the first one:
  detekt requires it. An element with a body keeps an empty line around it. In `UiState` a field with a comment has no
  empty line before it either (reference: `MainGraphContract.UiState`). It stays in the models of `core` where every
  field has a comment or an annotation (`UserSettings`, `@SerialName` in a response): there it separates the pairs.
- **Braces of a coroutine.** The body of `collect { … }` and `collectLatest { … }` is always on a line of its own, and a
  `launch { … }` with another lambda inside opens every brace: what is listened to and what is done with it stand on
  different lines. Only a `launch` with one plain call stays in a line: `coroutineScope.launch { sendChanges(changes) }`.
  Short lambdas of tests are not touched.

  ```kotlin
  launch {                                                                          // we write
      repository.downloadResults.collect { result ->
          showDownloadResult(result)
      }
  }

  launch { repository.downloadResults.collect { result -> showDownloadResult(result) } }    // we do not write
  ```
- **Imports.** One flat alphabetical list, no empty lines between groups, no wildcard imports and no unused ones.
- **Reformat Code.** Before handing the work over, the user may run Reformat Code with Optimize imports over the project
  in the IDE: the formatter rules are in `.editorconfig` (turn on "Enable EditorConfig support" in the Code Style
  settings). Reformat does not remove the final newline: that file rule (see above) is followed while editing.
- Theme tokens in a composable body only through local aliases at the start of the function:
  `val appColor = AppTheme.color`, `val appPadding = AppTheme.padding`, `val appTypography = AppTheme.typography`, and
  then `style = appTypography.h5.semiBold`. A direct `AppTheme.typography` / `AppTheme.color` is allowed only in
  default parameter values in a signature and in `@Preview` (`design/foundations.md` § Rules).
- **Ladder.** Only in Ui: the aliases of theme tokens at the start of a composable go from the shortest line to the
  longest, lines of the same length by the alphabet:

  ```kotlin
  val appSize = AppTheme.size
  val appColor = AppTheme.color
  val appPadding = AppTheme.padding
  val appTypography = AppTheme.typography
  ```

  The block holds only these aliases, an empty line separates it from the rest. Other `val`s keep the order of their
  meaning, and outside Ui (`Logic`, repositories, models) the rule does not apply.
- The event callback of a component is a local `val obtainEvent = component::obtainUiEvent`, of the base events
  `val obtainBaseEvent = component::obtainBaseEvent`. Only the reference is kept in a `val`, the lambda stands in the
  argument: `onBack = { obtainBaseEvent(BaseContract.UiEvent.NavigateBack) }`, not
  `val navigateBack = { component.obtainBaseEvent(…) }`. A button that may be absent is
  `onBack = runIfOrNull(hasResults) { { obtainBaseEvent(…) } }`.
- Take string constants of one or two characters (`""`, `"/"`, `"_"`, `"; "`) from `String.Companion` in
  `core:common/.../extensions/StringExt.kt`: `String.Empty`, `String.Slash`, `String.Underscore`,
  `joinToString(String.SemicolonSpace)`. If the constant you need is missing, add it there instead of writing a
  literal.
- Do not leave commented-out code or a `TODO` without a reason.

## Names

| What | How |
|---|---|
| Packages | `org.kimoteru.wallify.core.<module>`, `org.kimoteru.wallify.feature.<name>`; no hyphens or underscores |
| Screen | `XxxComponent` (interface), `XxxDefaultComponent`, `XxxLogic`, `XxxArgs`, `XxxContract`, `XxxUi`, `XxxNavigationEvent` |
| Shared repository | interface `XxxRepository` in `core:domain`, implementation `XxxRepositoryImpl` in `core:data` |
| Repository of a screen | `XxxScreenRepository` in `domain` of the feature, `XxxScreenRepositoryImpl` in its `data` |
| Koin module | the root class `XxxModule` of the module (`@Module @Configuration @ComponentScan`) |
| Platform implementations | `AndroidXxx`, `JvmXxx`; files `Xxx.android.kt`, `Xxx.jvm.kt` |
| Boolean | `isX`, `hasX`, `canX`; whether a part is seen is `isVisibleX`: `isVisibleDialog`, `isVisibleFilters` |

A function is a verb and the thing, and the same action has the same verb in every screen:

| What it does | Name | Example |
|---|---|---|
| Changes one field of the state | `updateX`, a flag `updateIsX` | `updateSelectedTab`, `updateIsVisibleDialog` |
| Opens and closes a dialog, a sheet, a menu | `showX`, `hideX`; the dialog of the screen itself `showDialog`, `closeDialog` | `showFilters`, `hideFilters` |
| Goes to another screen | `navigateX`, back is `navigateBack` | `navigateCollection` |
| Opens what is outside the app | `openX` | `openAppSettings` |
| Listens to a flow for as long as the screen lives | `observeX` | `observeDownloads` |
| Asks the backend and writes into the database | `refreshX` | `refreshPhotos` |
| Returns a value once; returns a flow | `getX`; `getXFlow` | `getPhoto`, `getPhotoFlow` |
| Changes data | `createX`, `saveX`, `deleteX`, `addX`, `removeX` | `deleteCollection` |
| Turns one type into another | `toX` | `toEntity` |

A variable, a property and a parameter are a noun: what lies there, not how it was got.

| What | Name | Example |
|---|---|---|
| Object of a class | the name of the class, shortened only if nothing is lost | `photoRepository: PhotoRepository` |
| Repository of the screen in its `Logic` | `repository`: there is only one | `private val repository: PhotoScreenRepository` |
| A small logic inside a logic | `xLogic` | `wallpaperLogic` |
| State and events of a screen in Ui | `uiState`, `obtainEvent` | `val uiState = component.getUiState()` |
| Tokens of the theme in Ui | `app` and the token | `appColor`, `appPadding` |
| One and many | `photo`, `photos`; not `photoList`, not `list` | `collections` |
| `Map` | what is found by what | `photosById` |
| Identifier, number of things, position | `xId`, `xCount`, `xIndex` | `photoId`, `photosCount`, `selectedTabIndex` |
| Which one is chosen, was before, will be | `selectedX`, `previousX`, `newX` | `selectedTopic` |
| A number with a unit | the unit is the last word | `durationMillis`, `sizeBytes`, `widthPx` |
| A moment in time | `xAt` | `updatedAt` |
| Flow, coroutine | `xFlow`, `xJob` | `settingsFlow`, `searchJob` |
| Constant | `UPPER_CASE` with a unit if it has one | `SEARCH_DELAY_MILLIS`, `NAME_MAX_LENGTH` |

- **A lambda parameter has a name** if the lambda is longer than one line or lies inside another one:
  `photos.forEach { photo -> … }`. `it` is left for one short line: `photos.map { it.id }`.
- **One letter** is only for coordinates (`x`, `y`) and type parameters (`T`). A caught error is `error`, not `e`.
- **No abbreviations:** `description`, `preferences`, `previousHeight`, not `desc`, `prefs`, `prevHeight`. Usual ones
  stay: `id`, `url`, `uri`, `px`, `dp`.
- **The type is not in the name:** `name`, not `nameString`. The exception is a `Flow`, a `Job` and a `Logic`: they are
  used differently from the value itself.
- **The class is not repeated in its field:** `photo.width`, not `photo.photoWidth`.
- **A flag says yes, not no:** `isEnabled`, not `isNotEnabled` or `isDisabled`: `!isDisabled` is read twice.
- **One thing has one name** all the way from the repository to Ui: `photoId` does not become `id`, then `key`.
- **An event is a command** and is called like the function it starts: `UiEvent.ShowFilters` → `showFilters()`,
  `UiEvent.SelectTab(tab)` → `selectTab(tab)`. Not `OnFiltersClick` and not `TabSelected`.
- **A callback of a composable** is `on` and the action: `onClick`, `onDismiss`, `onItemClick`.
- **The name is whole and says what the thing is:** `selectedCollectionId`, not `selId` or `current`. A list is a plural
  (`photos`), a function that takes a part of a screen names it (`updatePhotoTitle`, not `update`).
- **No word that says nothing:** `data`, `info`, `item`, `process`, `handle`, `Helper`, `Utils` alone. `Manager` is only
  for a part with a state of its own that several screens share.
- **No image instead of a meaning:** `hops`, `breath`, `melting` make the reader guess. A drawing function says what is
  drawn or changed: `drawWallpaperEdge`, `scaleByProgress`.
- One file holds one main class; small related types (contract, events) may live next to it.
- States and events are a `sealed interface` / `data class`, not a set of `Boolean` flags.

Sources: [Kotlin: property names](https://kotlinlang.org/docs/coding-conventions.html#property-names),
[Kotlin: choose good names](https://kotlinlang.org/docs/coding-conventions.html#choose-good-names),
[Compose: component API guidelines](https://android.googlesource.com/platform/frameworks/support/+/androidx-main/compose/docs/compose-component-api-guidelines.md).

## Coroutines and threads

- Dispatchers only through `AppDispatchers` from `core:common`; do not use `Dispatchers.IO`, `Dispatchers.Main`
  directly, so that the code can be tested.
- No `GlobalScope`. The scope of screen logic is the `coroutineScope` of the base class; background work of the app
  uses the shared `CoroutineScope` from Koin.
- A change on the backend together with its write to the database runs in the scope of the app, the screen only waits
  for it: a screen closed in between would cancel the write, and the database would keep what the backend no longer has.
  In `core:data` this is `AccountChanges.await`: the end of the session cancels such changes before the data is erased.
- In `catch (error: Exception)` inside `suspend` code, rethrow `CancellationException` (`responseOf`, `executeRequest`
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

- No `expect class`: it is in Beta. A platform capability is a minimal interface in `commonMain` + `AndroidXxx` /
  `JvmXxx` in `androidMain` / `jvmMain` marked `@Singleton` (`code/di.md`), path providers and builders included.
  The logic on top of it stays in `commonMain`.
- `expect fun` and `expect val` are fine. The only `expect` type is the constructor object that Room requires
  (`AppDatabaseConstructor`).
- Platform code does not pull in UI: no `Context` or `Activity` in the public API of a shared module.

## Other

- Keep the public API of a module minimal: implementation details are `internal` by default.
- String constants go in an `object`/`private const val`, no "magic" strings in code.
- `@Suppress` only on the exact spot and with the reason in a comment.
- An error is not lost: every `catch` and `runCatching` returns a `Response`, writes a `log` or explains in a comment
  why the failure does not matter. No empty `catch`.
- New code compiles without compiler warnings.
- No experimental, beta or deprecated API where a stable one does the same: it changes with any update of the library. A
  warning is fixed by the stable API, not by `@OptIn`, `@Suppress` or a compiler flag. Nothing stable exists
  (`flatMapLatest`, `RemoteMediator`, the UI tests of Compose): `@OptIn` on the exact class or function, not on the
  module.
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