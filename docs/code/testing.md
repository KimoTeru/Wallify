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
| `Logic` of a screen | a fake of its `XxxScreenRepository`, `commonTest` | `RandomLogicTest` |
| Repository of a screen: joining, choosing, narrowing | fakes of the shared repositories, `commonTest` of the feature | — |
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
- **New screen**: a line in `ScreenLayoutTest`, pictures in `ScreenshotTest` (§ Pictures of the screens), a press of
  every control, a line in `ScreenBackgroundTest` (it covers the previous screen with any glass) and a line in the
  measurements (`code/performance.md` § Rules).
- **New function of a screen**: a scenario in `EveryFunctionTest`: a chain like the user's, with a return back, not a
  single press. It passes with every set of settings (`Look`). A new setting goes into `EverySettingTest` and into one of
  the sets. The data is fake: nothing goes to the network, the gallery or the wallpaper, so replace a new repository in
  `BenchmarkApplication` too. Run it with "UI test on a phone" in the `Gradle` folder, with the phone unlocked.
- **New code in `androidMain`**: a Robolectric test (§ Android on the computer).
- **New `XxxUi` over a domain enum**: "every value there and back".
- **Bug**: first a test that reproduces it.

We do not check: someone else's library, getters, Compose itself and private functions directly.

Coverage (`koverHtmlReport -Pcoverage`) shows what is not tested, it does not show that the rest is tested well. So the
goal is not a percentage: every decision has a test of each of its outcomes, and an uncovered line has a reason we can
name. Do not write a test without a check of the result just for the number.

What even Robolectric cannot reach (the system share window on Desktop, how a photo looks in a real gallery), move into
a testable part, and name the rest in the report.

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

## How to choose the cases

Do not think up examples, derive them. First write the list of cases in words, then the tests.

1. **Groups**
   ([equivalence partitioning](https://en.wikipedia.org/wiki/Equivalence_partitioning)). Split the input into groups
   that the code treats in the same way, the wrong ones too, and take one value from each: a photo is upright, wide,
   square, without a size. A second value of the same group checks nothing new. A small closed set (an `enum`) is
   checked whole.
2. **Borders** ([boundary values](https://en.wikipedia.org/wiki/Boundary-value_analysis)). Errors live there: take the
   border itself and the nearest value on each side. For a page of 30: 0, 1, 29, 30, 31. For a period: a moment before
   the end, the end, a moment after it.
3. **Conditions.** For `isSaving && isValid` one test per part that turns the answer over. Three and more conditions that
   affect each other: a [decision table](https://en.wikipedia.org/wiki/Decision_table), a rule per column, and a test
   per rule; what does not matter for a rule is not varied.
4. **State × event** ([state transition table](https://en.wikipedia.org/wiki/State_transition_table)). For a `Logic`
   states are in the rows, events in the columns, the next state in the cell. An empty cell is a question "what if":
   delete while saving, refresh while loading, an answer after leaving the screen. A forbidden pair is tested too:
   nothing happens.
5. **Every step may fail.** An operation of three steps has three tests of a failure, and each checks what is left after
   it: no half of a file, no row in the database, no flag that stays on.
6. **Order of answers.** Two requests are on the way, the second answers first: the late answer does not replace the new
   one. A `CompletableDeferred` in the fake sets the order.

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

[Roborazzi](https://github.com/takahirom/roborazzi) is a must for every screen: `ScreenshotTest` (the usual look) and
`StateScreenshotTest` (loading, empty, error) compare the screen with the accepted picture from
`feature/root/src/jvmTest/screenshots`. Desktop draws it, no phone is needed.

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
- A screen has pictures of its usual look on a phone, a tablet and a desktop, and in both themes on the phone. Loading,
  empty and error are one picture each, on the phone, in one theme. Do not record every combination: many pictures
  change at once, and nobody looks at them any more.
- The states of a design system component (selected, disabled, a 200 % font) are pictures of the component, not of a
  screen with it.
- Glass and blur are not on the pictures (`GlassMaterial.Plain`), look at them live.

## How to write

**Shape**

- **Place.** `commonTest` of the module; `jvmTest` only if a platform API is needed.
- **Name** is a phrase about behavior, the situation and the result: `tokenRejectedByBackendEndsTheSession`. The name of
  a failed test says what broke. It is in camelCase: names with spaces in backticks run on Android only from version 11.
  "And" that joins two results is two tests.
- **Three parts** (Arrange, Act, Assert, the same as Given, When, Then): what was, what was done, what came out,
  separated by an empty line. One action: a second one after the check is a second test. A walk through the app is the
  exception, it is a scenario.
- **Short.** Up to 25 lines, usually 5–10. Setup longer than the check: a function with default parameters or a fake is
  missing, or the class does too much.
- **No logic**: no `if`, `when` and formulas in a test, otherwise the test needs a test. A loop only goes over all
  values (`enum`, windows, languages), and the failure names the value it stopped at.
- **Independent and repeatable.** No network, real time (`TimeProvider`), files of the installed app, shared state or
  order of running. The result is the same on any computer.

**Check**

- **Behavior, not structure.** Check the state, the event and what went to the repository. Rewrote the class inside: the
  test does not change.
- **An exact check.** The whole object or list, not "not null" and not only its size. Several `assert` are fine when
  they are about one result.
- **The expected value is written by hand.** `assertEquals("1 h 5 min", …)`, not the same formula as in the code: a
  formula copied into the test repeats its error.
- **Everything that matters is in the test.** The value the check depends on is seen in it, not in a helper or in
  `SampleData`. Repeating two lines is better than hiding them.

**Data and stand-ins**

- **Fakes, not mocks.** There are no mock libraries. Fakes of repositories, dispatchers and managers are shared, in the
  module `core:testing` (§ Shared fakes and data); write your own fake only for what one module sees (`FakeListDao`). A
  fake is passed into the constructor and behaves by the contract of the interface: saved, so the next request returns
  it.
- **A fake can lie.** It answers as we think the backend does. The answers in tests are written by the documentation of
  the backend; when it changes, or a strange error comes from a real one, compare them with a real answer by hand (the
  limit is 50 requests an hour).
- **Data.** A function with default parameters (`user(id = "u1")`) from `core:testing`: the test shows only what
  matters.
- **The network** (`MockEngine`) answers by the path of the request, not by its number in a row, and an unknown path
  fails the test: a wrong address does not get a good answer.
- **The database** is a real one in memory, on the JVM with the bundled SQLite, not on Robolectric. From the first
  release every new version of the schema has a test of the migration.

**Coroutines and flows**

- `runTest`; the logic and the test share one `StandardTestDispatcher`; after an event, `runCurrent()`; background
  subscriptions go in `backgroundScope`. Do not write `Thread.sleep` or `delay` to wait.
- `StateFlow` is checked through `value`, `PagingData` through the requests that went to the repository, and in the
  tests of the repository itself through `shownItems()` (`CacheTestEnvironment.kt`).
- A flow from `stateIn(WhileSubscribed)` does not work without a collector: start one in `backgroundScope` before the
  action.

**Screens and messages**

- A screen gets a stand-in component with a ready `UiState`; find an element by text or description, as a user does
  (`press("Try again")`). There is one helper, `ScreenTest.kt`. `compose-uiTest` is connected only to tests.
- The protection from a double press goes by the real clock: `forgetLastPress()` from `core:testing` resets it before a
  press (inside `press`).
- A failed action is checked together with the retry: `notifierManager.awaitShown().onAction` presses "Try again"
  (`CollectionLogicsTest`).
- The text of a snackbar is read from resources in another thread: wait with `awaitShown()`, do not check right away.

**Speed.** Test classes run in several processes at once (`maxParallelForks` in `wallify.kmp.library`), the tests of one
class in turn: cut a slow class into parts. Screens are drawn with `GlassMaterial.Plain` (`screenTest`): the processor
computes the blur, and it took nine tenths of the time. Turn glass on only where you check glass itself.

## Quality of a test

A test is code like any other: the same rules of names, size and repetition, the same review. It is judged by four
measures. A test that fails one of the first two is worth nothing, however good the rest is.

| Measure | The question | How to check |
|---|---|---|
| Catches errors | Does it fail when the code is broken? | Break the condition, remove a line, change `<` to `<=`, run it, put it back. Still green: the check is weak |
| Survives refactoring | Does it stay green when only the structure changed? | Rename a private function, join two classes: nothing in the test changes |
| Answers fast | Is it run all the time? | A test of logic takes milliseconds. A slow one is there only if a small one cannot see the same |
| Easy to keep | Is it understood at once and cheap to change? | A stranger tells from the test alone what is checked and what broke |

Fast and thorough pull in different directions: a test of the whole app catches more and is slower. So there are many
small ones and a few big ones (§ Which test for what), not one kind for everything.

**A good failure** names the case, the expected and the received value, and leads to the place without a debugger. Look
at the failure once while the test is red: that is what the next person will see.

**Signs of a bad test,** rewrite it:

| Sign | What is wrong |
|---|---|
| There is no check, it passes with an empty function, or the expected value is taken from the same code | It checks nothing |
| It calls many functions and checks each a little | Several tests in one, the first failure hides the rest |
| Several tests check the same thing | One is enough, the rest only cost time |
| Common setup makes what this test does not use | The case is hidden: make only what is needed |
| It compares `toString()` or a whole text where one value matters | It fails on every change of the format |
| It fails after a refactoring that changed no behavior | It checks how the class is built |
| It needs a wait "just in case" | Time or a thread is not under control |
| It fails every other time or only together with others | One of five: shared state, a wait instead of a condition, a real service, the real clock, something not closed |
| It has to be read together with three helpers | The case is hidden |
| Its failure says only `expected true` | Compare values, not a `Boolean`, or add a message |

**The whole set** is good when a green run is enough to release:

- An error found by a person or by a user means a missing test: which one should have caught it?
- An unstable test is repaired first. When red may mean nothing, nobody believes red any more.
- The set is fast enough to be run without thinking.
- A test is deleted when the behavior is gone or another test checks the same. A test that is only in the way is
  rewritten. Both with the user's consent (§ Run before handing over).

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
behavior: utilities, mappers, API classes, data sources, repositories, `Logic`, `XxxUi`, navigation and the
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
   languages and three window widths (`design/adaptivity.md` § Checking adaptivity).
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
- Software Engineering at Google: [Unit Testing](https://abseil.io/resources/swe-book/html/ch12.html) and
  [Test Doubles](https://abseil.io/resources/swe-book/html/ch13.html): one behavior, the whole case in the test, state
  instead of calls, a contract for a fake.
- [The Practical Test Pyramid](https://martinfowler.com/articles/practical-test-pyramid.html): three parts of a test,
  what not to test.
- [Testing Kotlin flows](https://developer.android.com/kotlin/flow/test): `StateFlow` and collectors in a test.
- [Unit testing best practices](https://learn.microsoft.com/en-us/dotnet/core/testing/unit-testing-best-practices):
  three parts, no logic, one action, the qualities of a test.
- Fowler: [Test Coverage](https://martinfowler.com/bliki/TestCoverage.html) and
  [Non-determinism in tests](https://martinfowler.com/articles/nonDeterminism.html): what coverage tells, why a test
  fails every other time.
- [Screenshot testing](https://developer.android.com/training/testing/ui-tests/screenshot): few pictures, not every
  combination.
- [Test a Room database](https://developer.android.com/training/data-storage/room/testing-db) and
  [Ktor: testing a client](https://ktor.io/docs/client-testing.html): a real database in memory, `MockEngine`.
- [The four pillars of a good unit test](https://livebook.manning.com/book/unit-testing/chapter-4), V. Khorikov, and
  [Test Desiderata](https://testdesiderata.com/), K. Beck: by what a test is judged.
- [Test smells](https://testsmells.org/pages/testsmells.html): signs of a bad test.
- [Mutation testing](https://en.wikipedia.org/wiki/Mutation_testing): break the code and see whether a test notices.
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