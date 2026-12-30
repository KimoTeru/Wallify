# Old code: what not to copy

Some rules are younger than the code. Here is what the old code does differently, so that nobody takes it for a sample.

Related: `start/essentials.md`, `code/quality.md`.

**This file is temporary. Delete it without asking as soon as the table is empty.** The change that brings the last
place in line with the rules deletes this file too, together with every mention of it: `CLAUDE.md` (the paragraph "The
docs are newer than a part of the code" and the line `@docs/start/old-code.md`), `AGENTS.md`, `docs/README.md`,
`code/code-style.md` § Project style and ready utilities. The user has agreed to this in advance: do not ask, tell of it
in the report. Before that check by a search that the old way is really gone, do not trust the table alone.

## How to work with it

1. **New code follows the docs,** even if every file around it is written the old way. A neighboring file is a sample
   only for what is not in the table below.
2. **Changing an old file,** write by the rules what you add or rewrite. Do not restyle the rest: it is a change of its
   own, with its own commit.
3. **An old function you have to change anyway** and that is past its limit is split first, in a separate commit, then
   changed.
4. A line of the table is deleted, also without asking, in the same change that removes the last place that breaks the
   rule.

## The table

| In the old code | In new code | Rule |
|---|---|---|
| `Logic` takes shared repositories (`PhotoRepository`, `UserRepository`) in the constructor | It takes only `XxxScreenRepository` of its screen. A new source of data for an old screen: first give the screen its repository | `architecture/layers.md` § Repository of a screen |
| `ObserveUserSettingsUseCase`, `UpdateUserSettingsUseCase`, base classes `UseCase`, `SuspendUseCase`, `FlowUseCase` | No use cases: `UserSettingsRepository` through the repository of the screen | `architecture/layers.md` § Rules of the layers |
| `PhotoLogic` with 11 dependencies, `UserRepositoryImpl` with 13 | Up to 6, a part with a state is a `BaseComponentLogic` | `code/presentation.md` § Splitting a logic |
| `if (…) return` at the start of a function | A named condition around the action | `code/quality.md` § Explicit conditions |
| Functions over 25 lines, composables over 40, files over 300 | Within the limits | `code/quality.md` § Size and complexity |
| Classes, functions and properties without a comment | A comment on each: what it is and what for | `code/code-style.md` § Plain code |
| Private functions and constants in `DownloadsUi.kt`, `PhotoUi.kt`, `RootGraphUi.kt`, `SplashUi.kt` | Only the contract, the preview and the screen, the rest in `utils` | `code/presentation.md` § Shape of a screen |
| Theme aliases by the alphabet | A ladder: from the shortest line to the longest | `code/code-style.md` § Formatting |
| `.then(…)` in screens and components | `applyIf`, `applyIfNotNull` | `code/code-style.md` § Project style and ready utilities |
| `MainGraphContract.UiEvent.SelectTab` in the graphs | `MainUiEvent.SelectTab`, imported under this name | `code/presentation.md` § Rules, item 4 |
| `addListRetry`, `toggleOrientation`, `updateListImageQuality` copied in several logics | One place, everyone calls it | `code/code-style.md` § No repetition |
| Names like `melting`, `softened`, `wayFromOutside` | A usual verb and the usual name of the thing | `code/code-style.md` § Plain code |
| `DefaultPhotoComponent`, `DefaultFeedComponent` | `PhotoDefaultComponent`: the name of the screen goes first | `code/code-style.md` § Names |
| `isFiltersVisible`, `updateIsFiltersVisible`, `UiEvent.ChangeQuery`, flags like `transitions`, `presses` | `isVisibleFilters`, `updateIsVisibleFilters`, `UiEvent.UpdateQuery`, `isX` | `code/code-style.md` § Names |
| `prefs`, `prevKeyboardHeight`, `delayMs`, `list`, a caught `e` | `preferences`, `previousKeyboardHeight`, `delayMillis`, `photos`, `error` | `code/code-style.md` § Names |
| Module `core:storage` with one class | Nothing new goes there; platform code is in `core:platform` | `architecture/overview.md` § Dependency rules |

The sample of the new way is the example in the doc itself until the first screen is moved.