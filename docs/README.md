# Project docs for working with the code

The rules of Wallify that are in force. Claude Code attaches the index itself through `CLAUDE.md`, the docs by topic are
not loaded automatically: find the rows for the task in "What to read when" and read those docs before you touch the
code.

## What goes into the docs

Only rules: how to write code and what not to do, with a short "why" if it is not obvious. An example is one line or a
link to a reference class.

The docs, the README files and the comments in the code are written in English.

Do not write:

- how a particular feature works (scenarios, which screens show what): the code shows it;
- lists of what is in the code (lists of screens, icons, keys, contents of Koin modules, library versions);
- history ("it used to be…"): it is in git.

The exception is `start/`: it explains the project to a person, so it may walk through one scenario.
How to write is in `writing-docs.md`.

A new rule goes into the doc where the topic lives; if there is no such section, one or two lines into the closest one.
A rule that concerns one feature and will not repeat anywhere else is not a rule.

## Where the documentation lives

All documentation is in `docs/`. The root keeps only the entry points that tools look for exactly there: `README.md`
(overview for people), `CLAUDE.md` (the always loaded rules for the agent) and `AGENTS.md` (a pointer to them). The
detailed rules are here; they are not copied into the root files.

The exception is the `README.md` inside every module: a map, not rules. It has two mermaid graphs (what the module is
connected to and how the calls go inside), the files to start with, and links to the rules here. The graphs are mermaid,
not pictures: AI reads them as text. Draw the main path, not every class; there are no versions, numbers or lists of
screens there, they go stale. When you change a dependency of a module or a class from a graph, fix its README in the
same change; create a new module with one right away, the reference is `core/data/README.md`.

## Layout

```
docs/
├── README.md                     ← this index
├── writing-docs.md               ← how to write the docs
├── start/
│   ├── first-half-hour.md        ← route for a newcomer: run, read, open the code
│   ├── essentials.md             ← ten rules on one page, always loaded
│   ├── old-code.md               ← what the old code does differently and must not be copied, always loaded
│   └── one-action.md             ← the path of one press through all layers
├── setup/
│   ├── commands.md               ← who runs what, commands, how to read the result of a build
│   ├── gradle-conventions.md     ← build-logic, version catalog, api/implementation, new module
│   ├── config-and-secrets.md     ← local.properties, ApiBuildConfig, environment variables
│   ├── troubleshooting.md        ← what goes wrong in a build, a run and tests
│   └── release.md                ← order of a release, updating libraries and their licenses, commercial release
├── architecture/
│   ├── overview.md               ← modules, dependency graph, platforms
│   ├── layers.md                 ← layers and who may call whom
│   ├── decisions.md              ← what was chosen, why and what was rejected
│   ├── data.md                   ← Response, network, session, database, DataStore, downloading files
│   └── cache.md                  ← cache in Room, ages of data, paged lists
├── code/
│   ├── quality.md                ← mandatory: order of work, clean architecture, principles, readable and testable code, checking
│   ├── patterns.md               ← which pattern solves which problem and its reference in the project
│   ├── testing.md                ← which test checks what, how to write, TDD, run before handing over
│   ├── performance.md            ← speed budget, how to write a fast screen, measurements, Baseline Profile, profiler
│   ├── code-style.md             ← project style, utilities, user settings, formatting, names, coroutines, time, expect/actual
│   ├── di.md                     ← Koin Annotations: @Module, @Factory/@Singleton, how to plug in a feature
│   ├── navigation.md             ← Decompose: stack, Config, navigation events
│   ├── presentation.md           ← Component / Logic / Contract / Ui, state, events
│   └── resources.md              ← strings, Compose Resources, icons
└── design/
    ├── adaptivity.md             ← window sizes, tablets, computers, the window title bar
    ├── glass.md                  ← glass surfaces, blur, overlays, their cost
    └── foundations.md            ← AppTheme tokens, ready components of the design system
```

## What to read when

| Task / signal | Docs |
|---|---|
| **Any code edit** (mandatory, together with the rows below) | `code/quality.md` |
| New class, interface or base type, refactoring, choosing between solutions | `code/patterns.md`, `code/quality.md` § Order of work, § Classes and objects |
| Review of your own or someone else's code | `code/quality.md` § Before handing over |
| The project is new to you: where to start | `start/first-half-hour.md`, `start/essentials.md`, `start/one-action.md` |
| Replacing a library or an approach, "why is it done this way" | `architecture/decisions.md` |
| A build, a run or a test fails for an unclear reason | `setup/troubleshooting.md` |
| Writing or changing a doc, a module README | `writing-docs.md`, § What goes into the docs |
| Release, version number, updating or adding a library, license of a library, publishing | `setup/release.md` |
| Commit, pull request description, branch name | `code/quality.md` § Commits and pull requests |
| Check the app live: tap, look, walk through a scenario on Desktop or Android | `code/testing.md` § How an agent checks the app itself |
| What to run and how, "how to build", result of a build | `setup/commands.md` |
| detekt, ktlint, Android Lint: a finding, a rule, the baseline | `setup/commands.md` § Static analysis |
| New logic without UI (utility, mapper, data source, repository, `Logic`), bug fix, test | `code/testing.md` § How to choose the cases, § How to write, § Quality of a test |
| Speed: measure a screen or the start, jank, benchmark, Baseline Profile, profiler, a change for speed, release | `code/performance.md` |
| Code in `androidMain`, Robolectric; the look of a screen changed, picture of a screen, Roborazzi | `code/testing.md` § Android on the computer, § Pictures of the screens |
| New module, dependency, version, an edit of `*.gradle.kts` / `libs.versions.toml` / `settings.gradle.kts` | `setup/gradle-conventions.md` |
| Run the Android app without a phone: `apksim` | `setup/commands.md` § Android without a phone |
| Code map: who calls a function, what an edit will touch, `graphify` | `setup/commands.md` § Code map |
| Backend address, keys, `local.properties`, `ApiBuildConfig` | `setup/config-and-secrets.md` |
| New endpoint, response / request model, API class, data source, mapper, repository over the backend | `architecture/data.md` § Network, § Photo backend, `architecture/layers.md` |
| Opening a module for the first time: what it is for, what it is connected to, which file to start with | the `README.md` of that module |
| Where things are, which module depends on which, platform code | `architecture/overview.md` |
| Where to put a class: repository, model, shared rule; who may call whom | `architecture/layers.md` |
| API request, request error, `Response`, headers, user token | `architecture/data.md` § Response, § Network, § Session |
| Room, DataStore, the directory for downloaded files | `architecture/data.md` § Storage |
| Cache of backend data, offline, clearing data on sign-out, new Room table | `architecture/cache.md` § Cache |
| Downloading a file by a link, downloads of the user (`DownloadRepository`) | `architecture/data.md` § Downloading files |
| Paged list, `LazyColumn` / grid with loading more | `architecture/cache.md` § Pagination, `design/foundations.md` § Lists |
| New screen or feature | `code/presentation.md`, `code/navigation.md`, `code/di.md`, `design/foundations.md`, `code/testing.md`, `code/performance.md` |
| Screen state, events, error dialog, snackbar | `code/presentation.md` |
| New `Koin` module, registering a dependency | `code/di.md` |
| Moving between screens, back, root graph | `code/navigation.md` |
| Interface string, icon, picture | `code/resources.md` |
| Hotkey, menu item on macOS or Windows (`AppCommand`) | `code/navigation.md` § Commands |
| App language, choosing the language, new translation | `code/resources.md` § Strings, § Language |
| Colors, fonts, paddings, a ready button / dialog / shimmer | `design/foundations.md` |
| Layout by a mockup, spacing, text metrics, states of a component, comparing with the mockup | `design/foundations.md` § Pixel perfect |
| Adaptivity: tablet, desktop window, resizing the window, rail instead of the bottom bar | `design/adaptivity.md` |
| Blur: a dialog or sheet with a blurred background instead of dimming, `Haze` | `design/glass.md` § Blur |
| Glass surface, button, chip, dock / rail / drawer, filter sheet or dialog, screen paddings under floating navigation, photo grid | `design/glass.md`, `design/foundations.md` § Lists |
| Tabs of the main navigation, photo and profile over them, screen argument | `code/navigation.md` § Nested graph of tabs |
| The user's choice of theme (`ThemeMode`) | `design/foundations.md` § Choosing the theme |
| Vibration (`Haptic`, `LocalHaptics`) | `design/foundations.md` § Haptics |
| User settings (`UserSettings`): what any new code must take into account, new setting | `code/code-style.md` § User settings |
| How the code must read: comments, names, shape of a function (mandatory for new code) | `code/code-style.md` § Plain code, `code/quality.md` § Explicit conditions |
| The same code or condition in a second place, extracting a function, a new extension | `code/code-style.md` § No repetition |
| Project style, ready utilities of `core:common`, coroutines, dispatchers, time, names, `expect`/`actual` | `code/code-style.md` |

## Hard rule

When you refer to a rule, give the doc and the section (`code/di.md` § Features). If a behavior is described neither
here nor in `CLAUDE.md`, there is no rule yet: ask the user, do not make one up. A rule has changed: the doc where it is
described is updated in the same change.

## How the docs reach any model

The agent reads the docs not by choice but by force.

1. `CLAUDE.md` is loaded by itself and attaches this index, the ten main rules (`start/essentials.md`) and the list of
   what not to copy from the old code (`start/old-code.md`), so they are always in context, including for subagents.
2. The hook `.claude/hooks/require-docs.sh` (`PreToolUse`, `.claude/settings.json`) blocks `Write`, `Edit` and other
   edits of project files until `Read` has been called in the session on at least one doc from `docs/` other than this
   index, and for a `.kt` file on `code/quality.md` too. Every subagent has its own marker, it reads the docs itself.
3. The hook `.claude/hooks/check-rules.sh` (`PostToolUse`) after every edit checks the file for what a script can see:
   the final newline, `android.*` / `java.*` in `commonMain`, `Dispatchers.*`, `System.currentTimeMillis`,
   star imports, `onCreate() = …`, lines longer than 120 characters, in features `Color(0x…)`, `TextStyle(`, `N.dp`,
   `instanceKeeper.getOrCreate`, in modules `repositories {}`, global `var`, a bare `if (…) return`, `!!`, the pair
   `_state` / `state`, `.then(`, a use case, shared repositories in a `Logic`, extra functions in `XxxUi.kt`, long names
   of events. `check-shape.pl` finds functions and files past their limit, declarations without a comment and theme
   aliases that are not a ladder. Only what is new against `HEAD` is reported, old code is silent. A new rule that can be checked by a search is added there too.
4. `AGENTS.md` is a pointer for other agents (Codex, Copilot): it requires reading this index as the first action, they
   have no hooks.

A rule about the docs is changed in all these places at once.

## Glossary

- **Feature** — a `feature:<name>` module with its own screen and `Koin` module.
- **Component** — the Decompose component of a screen: holds the lifecycle and navigation, delegates to the logic
  (`code/presentation.md`).
- **Logic** — a class with the state of a screen (`StateFlow`) and the business calls; survives recreation through
  `instanceKeeper`.
- **Contract** — `UiState` and `UiEvent` of a screen, lies next to the `Ui`.
- **Ui** — the composable of a screen, receives only the component.
- **Response** — the only result type of a data operation (`Success` / `Error`) from `core:common`.
- **Root graph** — `feature:root`: the top level stack, snackbars about a request failure and about no network. The tabs
  of a signed-in user are a separate feature `feature:main`.