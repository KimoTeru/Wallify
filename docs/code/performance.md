# Performance

What speed we aim for, how to write a fast screen, what we measure it with and how we read the numbers.

Related: `code/testing.md`, `design/foundations.md` § Graphics by device power, `architecture/data.md` § Cache.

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
  goes under `remember` with keys.

**Lists**

- Every item has a `key` from the id and a `contentType` by kind: without a key an insert at the top redraws
  everything, without a type a card does not reuse the nodes of another card. Reference: `photoItems`.
- Do not build a screen as one list item: a header of a photo, a card and filters is built whole in one frame. Split it
  into items or postpone what is not visible at once.
- Do not put `composed { }` or `BoxWithConstraints` in a list card: each one gets its own composition.

**Pictures**

- Ask for the size you will show (`forQuality`, `forScreen`): extra pixels cost memory and decoding time.
- A picture below the screen is not loaded ahead by more than a page.

**Glass and blur** cost more than anything else in a frame: there is as much of them on screen as is visible, and on a
weak device none at all (`design/foundations.md` § Graphics by device power).

**Threads**

- No network, database, files or JSON parsing on the main thread: all of that is `dispatchers.io` in the repository
  (`architecture/data.md` § Pagination).
- At startup do only what the first screen needs. The rest is `Lazy`, `createdAtStart` in Koin only with the reason in a
  comment.

**Memory**

- A long-lived object does not hold a screen: a `@Singleton` has no screen `Context`, component or lambda from Ui.
- A cache always has a limit. A subscription lives in a scope that closes together with the screen.

Do not clean up type stability in advance and do not hand out `@Stable` just in case: first a measurement shows an
extra recomposition, then we fix that place.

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