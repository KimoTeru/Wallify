# Performance

What speed we aim for, how to write a fast screen, what we measure it with and how we read the numbers.

Related: `code/testing.md`, `design/glass.md` § Graphics by device power, `architecture/cache.md` § Cache.

## Budget

| What | Target | Limit: we do not release like this |
|---|---|---|
| Cold start to the first frame | 500 ms | 1 s |
| Cold start to the first photos from the database | 1 s | 2 s |
| Work on a frame, P50 | half of the frame deadline: 4 ms at 120 Hz, 8 ms at 60 Hz | the whole deadline |
| Frame lateness (`frameOverrunMs`), P95 | 0 or less | 8 ms |
| The longest frame when a screen opens | 16 ms | 50 ms |

- The targets are ours, for an inexpensive phone. Google Play counts as bad something much worse: cold start from 5 s,
  warm from 2 s, hot from 1 s, and a frozen frame from 700 ms
  ([Android vitals](https://support.google.com/googleplay/android-developer/answer/9844486)). Reaching those limits
  means losing the place in store search.
- Going past the limit is a bug: fix it before the next feature, not "later".
- The order of repair: the app does not answer (ANR, over 5 s), then frozen frames (over 700 ms), then slow frames that
  can be repeated, then the start, then the rest
  ([Slow rendering](https://developer.android.com/topic/performance/vitals/render)).

## First things first

Most of the speed is in the design, not in tricks:

1. **Do less.** What is not on the screen is not loaded, not computed and not drawn.
2. **Do it once.** The answer that does not change is kept: in the database, in `UiState`, under `remember`.
3. **Do it elsewhere.** Network, files, database and parsing are not on the main thread.
4. **Do it later.** What the first frame does not need waits for it.
5. Only then make the work itself faster, and only by a measurement.

## How to write a fast screen

A frame in Compose has three steps: composition, layout, drawing. The later a state is read, the less work there is:
a read during drawing does not touch the first two steps
([Best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices)).

**State**

- Read a value that changes every frame (scroll, animation, finger) in a lambda: `graphicsLayer { }`,
  `offset { }`, `drawBehind { }`. Pass `() -> Float` down, not `Float`. Reference: `ScrollGlassBar`.
- When a frequent value needs a rare answer ("is the list scrolled?"), use `remember { derivedStateOf { … } }`. For a
  simple comparison, from Compose 1.13 `computedStateOf` is cheaper: it does not keep the previous result.
- Do not write during composition to a state that was read in that same composition: that is endless recomposition.
- Heavy work (sorting, formatting, parsing) goes in `Logic` before `UiState`, not in a composable body. What stays in Ui
  goes under `remember` with keys. A key is cheap to compare: an id, not a whole list. For a cheap expression
  `remember` costs more than it saves.
- A composable is skipped when its parameters are the same: an unstable one is compared by reference, a stable one by
  `equals` ([strong skipping](https://developer.android.com/develop/ui/compose/performance/stability/strongskipping)). So
  a new list or a new `copy()` with the same content on every pass costs a recomposition. Lambdas are remembered by the
  compiler, `remember { { … } }` around them is not needed any more.
- A `CompositionLocal` that changes while the app is used is `compositionLocalOf`: only its readers recompose.
  `staticCompositionLocalOf` recomposes everything inside the provider and is for what almost never changes (the theme,
  spacing) ([CompositionLocal](https://developer.android.com/develop/ui/compose/compositionlocal)).

**Lists**

- Every item has a `key` from the id and a `contentType` by kind: without a key an insert at the top redraws
  everything, without a type a card does not reuse the nodes of another card. Reference: `photoItems`.
- Do not build a screen as one list item: a header of a photo, a card and filters is built whole in one frame. Split it
  into items or postpone what is not visible at once.
- Do not put `composed { }` or `BoxWithConstraints` in a list card: each one gets its own composition.
- A key is an id that can be saved (`String`, `Long`), not an index and not `hashCode()`. A position is taken from
  `itemsIndexed`, not from `list.indexOf(item)`: that looks through the list for every card.
- One `item { }` has one root element. A placeholder has the size of the card: a card that grows after loading makes the
  list load more than fits and jump.
- No scrollable inside a scrollable of the same direction. Up to ten fixed items are a `Column`, not a lazy list.
- What is the same for all cards (a local, a string from resources) is read once above the list and passed in.

**Pictures**

- Ask for the size you will show (`forQuality`, `forScreen`): extra pixels cost memory and decoding time.
- A picture below the screen is not loaded ahead by more than a page.

**Glass and blur** cost more than anything else in a frame: there is as much of them on screen as is visible, and on a
weak device none at all (`design/glass.md` § Graphics by device power).

**Threads**

- No network, database, files or JSON parsing on the main thread: all of that is `dispatchers.io` in the repository
  (`architecture/cache.md` § Pagination).
- At startup do only what the first screen needs: no reading of files, no decoding of pictures, no request on the way
  to the first frame. The rest is `Lazy`, `createdAtStart` in Koin only with the reason in a
  comment.

**Database** ([SQLite performance](https://developer.android.com/topic/performance/sqlite-performance-best-practices))

- What belongs to one event is written in one transaction. Every separate write wakes all the lists that read the
  table: three writes for a page mean three reloads.
- A column in `WHERE`, `ORDER BY` or a join has an index, and the index has the same collation as the query: a search
  with `COLLATE NOCASE` does not use an ordinary index. In doubt look at `EXPLAIN QUERY PLAN`: `SCAN` means the whole
  table is read. An index slows the writes, so one that no query uses is removed.
- A list reads only the columns a card shows. A limit and a count are in SQL (`LIMIT`, `COUNT`), not over a loaded list.
- A query that is observed runs again on any change of its tables: `distinctUntilChanged` after it, and a row that has
  not changed is not written (`CacheStore`).

**Network**

- A request is made only if the saved answer is old. The limit is 50 an hour, so an extra request is a mistake, not a
  trifle (`architecture/cache.md` § Cache).
- Independent requests go together, not one after another. A request whose answer nobody waits for is cancelled together
  with its scope.

**Memory**

- A picture in memory is width × height × 4 bytes, whatever its file weighs: 6000 × 4000 takes 96 MB, for a screen
  1440 wide 5 MB are enough. Decode at the size of the place, never the original.
- A long-lived object does not hold a screen: a `@Singleton` has no screen `Context`, component or lambda from Ui.
- A cache always has a limit. A subscription lives in a scope that closes together with the screen.

Do not clean up type stability in advance and do not hand out `@Stable` just in case: first a measurement shows an
extra recomposition, then we fix that place.

## Signs of a slow place

| What is seen | Where to look first |
|---|---|
| A jerk when a screen opens | Everything is composed in one frame: split the screen into items, postpone what is below |
| Jerks on every scroll | A scroll value read in composition, blur over the list, a card with heavy work |
| The list blinks or jumps by itself | Several writes to the table one after another, a key that changes |
| The longer it works, the slower | A list, a cache or a subscription that only grows |
| The first start is slow, the next are not | The Baseline Profile is old |
| A slider or typing lags | Every step changes something at the top of the tree: a local, the whole `UiState` |

Recomposition counts in Layout Inspector show where to look, they do not prove that it is slow: prove it by a
measurement.

## What we measure with

| What | Tool | Where it lives |
|---|---|---|
| Android: app startup, frames of each screen on open and scroll | [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview) | module `:benchmark` |
| Desktop: the first frame of a screen and a frame of its scroll | [kotlinx-benchmark](https://github.com/Kotlin/kotlinx-benchmark) (JMH) | `feature/root/src/jvmBenchmark` |

Benchmarks live apart from tests: they are not part of `allTests` and fail nothing, they are run when there is a reason.

## Running

```
./gradlew :feature:root:jvmBenchmarkBenchmark              # Desktop, all screens
./gradlew :benchmark:connectedBenchmarkAndroidTest         # Android, the phone is connected and unlocked
```

- The Desktop report is in `feature/root/build/reports/benchmarks/`, the Android one in `benchmark/build/outputs/`
  (numbers in JSON and traces that open in Android Studio).
- Measure only what you change: one screen takes a minute, all of them ten. To the Android command add
  `-Pandroid.testInstrumentationRunnerArguments.class=org.kimoteru.wallify.benchmark.StartupBenchmark`, for a screen
  `….ScreenBenchmark#openAndFling[Profile]`.
- On Android a separate `benchmark` build is installed: release code with the package name `….measured` and data from
  `core:testing`. It does not touch the user's app, their sign-in or the request limit.
- During a measurement do not touch the phone; it is charged more than a quarter and not hot. No other build is running
  on the computer: it changes the numbers several times over.
- Compare only measurements from one device, before the change and after. Emulator numbers say nothing about a phone.

## Baseline Profile

A [Baseline Profile](https://developer.android.com/topic/performance/baselineprofiles/overview) is mandatory: it is a
list of code that Android compiles at install, so that the first start and the first scroll are not slower than the
following ones. It helps weak phones the most. The file is
`androidApp/src/release/baselineProfiles/baseline-prof.txt`, written by `BaselineProfileGenerator`, do not edit it by
hand. Do not put it in `main`: the build that records it would take the old profile for executed code.

```
./gradlew :benchmark:connectedProfileAndroidTest       # walk the screens on the phone and record the profile
```

- Record it again before a release, after a new screen and after a Compose update. A screen gets into the profile
  together with a line in `Screen` of the `:benchmark` module.
- Put the new file from `benchmark/build/outputs/` in place of the old one and measure startup before and after: do not
  accept a profile that sped up neither cold nor warm start. Recording takes about seven minutes.
- It is recorded by the `profile` build: the same one as for benchmarks, but with real class names. With shortened names
  the profile would describe what is not in the release.

## Profiler

Start a change made for speed from the profiler, not from a guess: Android Studio → View → Tool Windows → Profiler.

- Look at the process `org.kimoteru.wallify.measured`: a debug build is several times slower and points at the wrong
  places.
- Live load: View Live Telemetry; a long frame: Capture System Activities; memory growth: Analyze Memory Usage.
- Do not attach the profiler during a measurement: it loads the phone itself.
- Each measurement leaves a `*.perfetto-trace`. [ui.perfetto.dev](https://ui.perfetto.dev) opens it right in the
  browser, without sending the file.

## How to read the results

- `timeToInitialDisplayMs` is up to the first frame, `timeToFullDisplayMs` up to the first photos of the feed.
- `frameDurationCpuMs` is the work on one frame. A 120 Hz screen has 8.3 ms per frame, a 60 Hz one 16.7 ms.
- `frameOverrunMs` is how late a frame was; above zero is jank. Look at P95 and P99: the average frame is almost always
  fine.
- Desktop: `firstFrame` and `scrollFrame` are the average time in milliseconds, the `Error` next to it is the spread. A
  difference smaller than the spread means nothing.
- On Desktop only CPU work is measured: composition, layout, drawing. The GPU, blur and picture loading are not in the
  numbers, they are seen on a phone.

## Rules

- A new screen means a line in the Desktop `ScreenBenchmark` and in `Screen` of the `:benchmark` module: both the
  benchmark and the profile take it from there.
- A flagship hides slowness. Numbers from it are the upper bound; decide about speed by an inexpensive phone.
- Order of a change: measurement → trace → one cause → change → measurement. Do not measure two changes at once: it is
  unclear which one helped.
- A change that gave no difference larger than the spread does not stay: it got more complex, not faster.
- Measure both builds with the same test and in turns: before, after, before, after. If the test itself changed, the old
  number is no longer valid: a one-second pause in it once looked like a startup speedup of a third.
- A benchmark checks what it measures: a list that did not scroll fails it (`check` in the Desktop `ScreenBenchmark`).
- A change made for speed starts with a measurement before and ends with a measurement after, both numbers go in the
  report.

## Before handing over a screen

- [ ] Nothing that changes every frame is read in composition.
- [ ] Lists have keys and `contentType`, the placeholder is as large as the card.
- [ ] Pictures are asked for at the size of their place.
- [ ] No work with files, the network or the database on the main thread.
- [ ] One action writes to the database once and makes no request that could be skipped.
- [ ] Subscriptions end together with the screen.
- [ ] The screen is in both benchmarks, and the numbers are within the budget on an inexpensive phone.

## Sources

- Compose: [performance](https://developer.android.com/develop/ui/compose/performance),
  [phases](https://developer.android.com/develop/ui/compose/performance/phases),
  [stability](https://developer.android.com/develop/ui/compose/performance/stability),
  [lists](https://developer.android.com/develop/ui/compose/lists),
  [tools](https://developer.android.com/develop/ui/compose/performance/tooling).
- App: [start time](https://developer.android.com/topic/performance/vitals/launch-time),
  [measuring](https://developer.android.com/topic/performance/measuring-performance),
  [large bitmaps](https://developer.android.com/topic/performance/graphics/load-bitmap),
  [async queries in Room](https://developer.android.com/training/data-storage/room/async-queries).