# Tests

What we check, with which test and how to write it. The commands to run are in `setup/commands.md`.

Related: `setup/commands.md`, `code/quality.md`, `code/di.md` § Tests.

## Which test for what

The smaller the test, the more tests of that kind: a failure in a small one shows the place at once. Write a big one for
what a small one cannot see.

| What | Test | Reference |
|---|---|---|
| Utility, mapper, layout calculation | ordinary, `commonTest` | `ResponseTest`, `PhotoColumnsTest` |
| API class: path, parameters, error parsing | `MockEngine` | `ApiEndpointsTest`, `NetworkClientTest` |
| Data source, cache, repository without a database | fakes, `commonTest` | `ListRemoteMediatorTest`, `UserSettingsRepositoryImplTest` |
| Repository over the database | a fake backend and a real database (`CacheTestEnvironment`), `jvmTest` | `UserRepositoryImplTest`, `SearchRepositoryImplTest` |
| Files on disk | the app folder is replaced (`TemporaryHome`), `jvmTest` | `FileDownloaderTest` |
| DAO query, database cleaning | a real database in memory, `jvmTest` | `CacheDatabaseCleanerTest` |
| `Logic` of a screen | repository fakes, `commonTest` | `RandomLogicTest` |
| Screen: press → event, states | a Compose UI test in memory, `feature:root` | `ProfileScreenTest` |
| Layout: windows, languages, themes, 200 % font | `ScreenLayoutTest`: text is not cut off | `ScreenLayoutTest` |
| Look of a screen: colors, spacing, fonts | a picture against the accepted one, Roborazzi | `ScreenshotTest` |
| Code from `androidMain` | Robolectric on the computer, `androidHostTest` | `AndroidManagersTest`, `AndroidWallpaperSetterTest` |
| Navigation, "back", tabs | the whole app on fakes | `AppNavigationTest`, `OverlayBackTest` |
| Whole functions on a phone: real presses, release build | UiAutomator, `:benchmark` | `EveryFunctionTest` |
| Blur, glass, window frame, system browser | the live app | § How an agent checks the app itself |

A must:

- **New `Logic`**: initial state, success, error, retry, navigation, a second press while working.
- **New repository**: success, network error, reading what was saved without network.
- **New mapper**: a full response and a response without the optional fields.
- **New screen**: a line in `ScreenLayoutTest`, a picture in `ScreenshotTest`, a press of every control and a line in
  the measurements (`code/performance.md` § Rules).
- **New screen**: a line in `ScreenBackgroundTest`: it covers the previous screen with any glass. Coverage does not see
  this: the line ran, but nobody checked what came out on the screen.
- **New function of a screen**: a scenario in `EveryFunctionTest`: a chain like the user's, with a return back, not a
  single press. It passes with every set of settings (`Look`). A new setting goes into `EverySettingTest` and into one of
  the sets. The data is fake: nothing goes to the network, the gallery or the wallpaper, so replace a new repository in
  `BenchmarkApplication` too. Run it with "UI test on a phone" in the `Gradle` folder, with the phone unlocked.
- **New code in `androidMain`**: a Robolectric test (§ Android on the computer).
- **New `XxxUi` over a domain enum**: "every value there and back".
- **Bug**: first a test that reproduces it.

We do not check: someone else's library, getters, Compose itself and private functions directly. Every line of our code
is run by at least one test (`koverHtmlReport -Pcoverage`), but do not write a test without a check of the result just
for the percentage. What even Robolectric cannot reach (the system share window on Desktop, how a photo looks in a real
gallery), move into a testable part, and name the rest in the report.

## Hard cases

Everyone checks the usual path, the rest breaks. For a new function go through the list and write a test for every line
that applies to it:

| Case | Reference |
|---|---|
| Empty, one element, a very long name, fields without values | `ScreenBackgroundTest`, `ScreenLayoutTest` |
| No network, server error, request limit, broken response | `NetworkClientTest`, `ExecuteRequest` |
| No disk space, file deleted, the system refused | `AndroidPhotoFileStoreTest`, `WallpaperCommandsTest` |
| A second press right away, a press while loading | `EveryFunctionTest`, `Logic` tests |
| Middle of a transition: both screens are visible, the transition is interrupted by another | `ScreenBackgroundTest`, `AppTransitionTest` |
| Left and came back: a tab, a minimized app, a restart | `AppTransitionTest`, `EveryFunctionTest` |
| Every value of a setting and a setting chosen just now | `EverySettingTest`, `AppTransitionTest` |
| Any order of presses | `anyOrderOfPressesLeadsBackHome` |
| Another language, theme, 200 % font, window size, kind of glass | `ScreenLayoutTest`, `ScreenshotTest` |
| Another time zone and time format | `AndroidManagersTest`, `DesktopManagersTest` |

Found an error that is not in the list: first a test, then the fix, then a new line here.

## Android on the computer

[Robolectric](https://robolectric.org) is a must for code from `androidMain`: it runs it on the computer, without a
phone or an emulator.

- The tests are in `src/androidHostTest` of the module. `wallify.kmp.library` turns them on itself when the folder
  exists; `allTests` runs them, separately: `./gradlew :<module>:testAndroidHostTest`.
- Common tests are not repeated there: they have already passed on the JVM.
- The Android version is in `robolectric.properties`; `@Config(sdk = [28])` checks the branch for old Android.
- Check what went to the system (`shadowOf(context).nextStartedActivity`, the picture in `WallpaperManager`), not that
  the code did not crash.
- The first run downloads an Android image, about a minute.

## Pictures of the screens

[Roborazzi](https://github.com/takahirom/roborazzi) is a must for every screen: `ScreenshotTest` compares the screen
with the accepted picture from `feature/root/src/jvmTest/screenshots`. Desktop draws it, no phone is needed.

```
./gradlew :feature:root:verifyRoborazziJvm      # compare; differences are in build/outputs/roborazzi
./gradlew :feature:root:recordRoborazziJvm --tests "*ScreenshotTest*"      # accept the new look
```

- An ordinary `jvmTest` does not compare pictures: only `verifyRoborazziJvm` turns the comparison on.
- Changed the look on purpose: record the pictures again and look at every changed one with your own eyes. A difference
  whose reason we do not know is an error, not a reason to record again.
- The pictures are not in git (`.gitignore`), they are only on your own computer: on another system letters are smoothed
  differently, and the comparison would show false differences. In a fresh copy of the project there is nothing to
  compare with: `checkAll` and `buildRelease` skip the comparison with a warning. To compare, record the pictures on the
  code before the change.
- Glass and blur are not on the pictures (`GlassMaterial.Plain`), look at them live.

## How to write

- **Place.** `commonTest` of the module; `jvmTest` only if a platform API is needed.
- **Name** is a phrase about behavior: `tokenRejectedByBackendEndsTheSession`. The name of a failed test says what
  broke.
- **One scenario.** Setup, action and check are separated by an empty line. No conditions in the check; a loop only to
  go over all values (`enum`, windows, languages).
- **Behavior, not structure.** Check the state, the event and what went to the repository. Rewrote the class inside: the
  test does not change.
- **Fakes, not mocks.** There are no mock libraries. Fakes of repositories, dispatchers and managers are shared, in the
  module `core:testing` (§ Shared fakes and data); write your own fake only for what one module sees (`FakeListDao`). A
  fake is passed into the constructor and behaves by the contract of the interface: saved, so the next request returns
  it.
- **Data.** A function with default parameters (`user(id = "u1")`) from `core:testing`: the test shows only what
  matters.
- **Coroutines.** `runTest`; the logic and the test share one `StandardTestDispatcher`; after an event, `runCurrent()`;
  background subscriptions go in `backgroundScope`. Do not write `Thread.sleep` or `delay` to wait. The double press
  protection goes by the real clock: `forgetLastPress()` from `core:testing` resets it before a press (inside `press`).
- **`StateFlow`** is checked through `value`, `PagingData` through the requests that went to the repository, and in the
  tests of the repository itself through `shownItems()` (`CacheTestEnvironment.kt`).
- **Action failure.** Check the retry too: `notifierManager.awaitShown().onAction` presses "Try again"
  (`CollectionLogicsTest`).
- **Snackbar text** is read from resources in another thread: wait with `awaitShown()`, do not check right away.
- **Speed.** Test classes run in several processes at once (`maxParallelForks` in `wallify.kmp.library`), the tests of
  one class in turn: cut a slow class into parts. Screens are drawn with `GlassMaterial.Plain` (`screenTest`): the
  processor computes the blur, and it took nine tenths of the time. Turn glass on only where you check glass itself.
- **Independence.** No network, real time (`TimeProvider`), files of the installed app, shared state or order of
  running.
- **A screen** gets a stand-in component with a ready `UiState`; find an element by text or description, as a user does
  (`press("Try again")`). There is one helper, `ScreenTest.kt`. `compose-uiTest` is connected only to tests.

A test is useful if it fails on broken code. In doubt: break the condition, run it, put it back. A test that passed the
first time and has never failed has proved nothing yet.

## Shared fakes and data

`core:testing` replaces the network, the database and the account in tests and in the agent's checks: do not call the
backend for a test, the limit is 50 requests an hour. Features get the module in `commonTest` from `wallify.feature`; do
not connect it in `commonMain`.

- `SampleData` is a small photo service in memory: users, photos of all orientations, collections, topics, statistics,
  settings where not a single value is the default. The parts are consistent with each other and cover the edges (a
  photo without optional fields, a private collection). Everything is made up: do not put real tokens, email or
  responses of your own account there.
- `photo()`, `user()`, `collection()`, `topic()`: one model where only what the test needs is set.
- A `FakeXxxRepository` without setup answers from `SampleData` and remembers changes. A test puts its own answer
  (loading, error) into an override field (`photo.value = Resource.Error(…)`, `saveAnswer = { … }`) and reads the
  requests from lists (`queries`, `updates`).
- A new method of an interface goes into the fake right away, with a contract check in `FakeRepositoriesTest`. A new
  value or field of a model goes into `SampleData`.

## TDD

Test first, then code: do not write code that has no failed test for it. The rule applies to everything that has
behavior: utilities, mappers, API classes, data sources, repositories, use cases, `Logic`, `XxxUi`, navigation and the
screen (press → event, what is visible in each state). A bug fix starts with a test that reproduces it.

Without a test first: only what is checked by eye or by the build: the look (spacing, colors, the shape of an
animation), resources, Koin modules, Gradle. Still write a test for such code, but after.

The cycle for one behavior:

1. **Red.** One test. The class does not exist yet: a stub with the signature and `TODO()`, so that the test fails on
   the check, not on compilation. Run only it:
   ```
   ./gradlew :core:data:jvmTest --tests "org.kimoteru.wallify.core.data.session.SessionExpiryHandlerTest"
   ```
   It passed right away or failed for another reason: the test does not check the new behavior, rewrite it.
2. **Green.** The minimum code with which the test passes, nothing more.
3. **Refactoring.** Clean the code and the test while the tests are green, then `./gradlew :<module>:jvmTest`.

The next behavior is a new round. The user asked not to build: still write the test first, and say in the report that it
was not run.

## How an agent checks the app itself

Green tests do not show that the screen looks and works as it should. The agent checks a change that the user can see
itself and asks the user to look only at what it could not reach. Take the first way from the top that answers the
question:

| Question | Way |
|---|---|
| Press, state, transition | A UI test in memory (`press`, `control`): fast and stays in the project |
| How a component or screen looks | A picture without a window: a temporary `jvmTest` with `ImageComposeScene`, look at the picture, delete the test. Pictures from the network will not load in it |
| Live Desktop: glass, blur, animation, window resizing | MCP Hot Reload: screenshot, semantics tree, errors, logs (`setup/commands.md` § MCP Hot Reload) |
| Live Android: gestures, system bars, keyboard, rotation | A device or an emulator through a mobile MCP or `adb`: list of elements, press, screenshot, Logcat |
| Live Android, but there is no phone, it is busy or locked | `apksim` with a demo build (`setup/commands.md` § Android without a phone) |
| Window frame, dragging, system browser | Controlling the computer screen, only with the user's permission |
| The same scenario on Android many times | [Maestro](https://docs.maestro.dev/get-started/maestro-mcp): a scenario in YAML, the agent writes and runs it through MCP. Not connected in the project: propose it first |

Look at everything made of glass in both materials (`GlassMaterial.Frosted` and `Liquid`), by day and by night:
different Haze effects draw them. Look at an animation frame by frame (`mainClock.autoAdvance = false`), not at the last
frame.

Order of checking the live app:

1. Name the scenario: what to open, what to press, what should happen.
2. Find an element by text or description, not by coordinates. It cannot be found: it has no name, and that is an
   accessibility error, not a reason to add a `testTag`.
3. After each step read the screen again: the list of elements for text and state, a screenshot for the look.
4. Go through what was touched: the main path, error, emptiness, "back", both themes, both kinds of glass, both
   languages and three window widths (`design/foundations.md` § Checking adaptivity).
5. Look at the logs: an error may not have reached the screen.
6. Pin a found bug with a test, then fix it.

Limits:

- Actions that change the account (create or delete a collection, save the profile, sign out) only with the user's
  consent to that action. The user types the password.
- The backend limit is 50 requests an hour for everyone. Before a walkthrough look at what is left in the settings, do
  not refresh lists without need.
- A tool is not connected, there is no device, the screen is locked: write exactly that in the report. Do not pass off a
  check on Desktop as a check on Android.
- The report has the steps, what you saw and a screenshot, not "everything works".

## Run before handing over

1. While working: the test you are changing.
2. Before handing over and committing: only what you changed or added: the tests of the changed and new classes, not all
   tests of the module, and `detekt`:
   ```
   ./gradlew :core:common:jvmTest --tests '*ResponseTest' detekt --continue
   ```
   `androidMain` changed: the test of that class in `:<module>:testAndroidHostTest`; the look of a screen: the picture of
   that screen (`:feature:root:verifyRoborazziJvm --tests …`). The build changed (`*.gradle.kts`, `build-logic`, R8 and
   ProGuard rules): it has no tests, run the task it changes. The full run finds breakage in the rest of the code.
3. The full run is a separate Gradle launch, not needed for every change. The user starts it, and the agent on the
   user's request:
   ```
   ./gradlew checkAll :androidApp:assembleDebug :desktopApp:compileKotlin --continue
   ```
   In a release build it is a must: `buildRelease` runs `checkAll` itself (`setup/release.md`).
4. Fix a failed test, do not turn it off: `@Ignore`, a weakened check and a deleted test only with the user's consent. A
   test fails every other time: that is a bug in the test or in the code, look for the cause, do not rerun.
5. The report has the command, the Gradle result, the number of tests and that the full run was not started, if it was
   not.

## Sources

- [Testing strategies](https://developer.android.com/training/testing/fundamentals/strategies): the pyramid and the size
  of tests.
- [What to test](https://developer.android.com/training/testing/fundamentals/what-to-test): edge cases, network errors,
  broken data, a full disk, recreation in the middle of work.
- [Core app quality](https://developer.android.com/docs/quality-guidelines/core-app-quality): what the app must
  withstand: returning, rotation, dark theme, "back".
- [Property-based testing](https://kotest.io/docs/proptest/property-based-testing.html): checking a rule on random data
  instead of one example.
- [Use test doubles](https://developer.android.com/training/testing/fundamentals/test-doubles): fakes and mocks.
- [Testing in Now in Android](https://www.github.com/android/nowinandroid/wiki/Testing-strategy-and-how-to-test):
  fakes instead of mocks, checking by window sizes and a 200 % font.
- [Test your Compose layout](https://developer.android.com/develop/ui/compose/testing): finding elements and waiting.
- [Maestro and Jetpack Compose](https://docs.maestro.dev/get-started/supported-platform/android/jetpack): searching by
  text and description instead of `testTag`.
- [Android skills](https://github.com/android/skills): official skills for an agent, including `testing-setup`.
- [Coroutines best practices](https://developer.android.com/kotlin/coroutines/coroutines-best-practices): dispatchers in
  tests.