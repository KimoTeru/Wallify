# CLAUDE.md — Wallify

A Kotlin Multiplatform app on Compose Multiplatform for three platforms: Android, macOS and Windows. The architecture,
modules, patterns and design system are described in `docs/`. The index of the docs is attached at the end of this file:
in the "What to read when" table find the rows for the task and read those docs before you touch the code.

**This is mandatory for every model.** Before the first edit: `Read` the docs for the task and write the line
`Docs: <list of the files read>`. In Claude Code the hook `.claude/hooks/require-docs.sh` blocks edits while no doc
for the task has been read in the session (the index itself does not count), and `.claude/hooks/check-rules.sh` checks
the file after every edit for violations of the rules below and returns them: fix them in the same turn. If you do not
remember what a doc says, reread it instead of guessing: a rule that is not in the docs is not made up, ask the user.

**The docs are newer than a part of the code.** Where they disagree, the docs are right, even if every neighboring file
is written the old way. What not to copy is listed in `docs/start/old-code.md`, it is attached at the end of this file
together with the ten main rules.

## How to work

1. Load the docs for the task: build and dependencies → `setup/`, where things are and who calls whom →
   `architecture/`, how to write code → `code/`, layout and tokens → `design/`.
2. Every code edit follows `code/quality.md`, the hook wants it read before the first edit of a `.kt` file: understand,
   offer options and wait for the answer if the decision is expensive to change, then test, code, check, honest report.
   Clean architecture is followed in full.
3. The agent runs the tests itself, before handing over only the ones it changed or added (`code/testing.md` § Run
   before handing over). If the user asked not to build, do not run them and say plainly that the change was not built.
4. Write code by hand, editing the files. Do not use scripts (python, sed, awk, shell loops) to move, generate or
   replace code in bulk.
5. A failing test first, then the code, both for logic and for the behavior of a screen (`code/testing.md` § TDD).
6. A rule is neither in the docs nor here: ask, do not make it up. A rule has changed: in the same change update the
   doc where it is described (`docs/**`), not this file.

## Rules that always apply

1. Talk to the user in Russian.
2. Platforms: Android, macOS and Windows; the last two are one Desktop (JVM) target. A change must work on all three,
   name an unchecked platform in the report. Only multiplatform APIs in `commonMain`: no `android.*`, `java.*`,
   `javax.*`; platform code is `expect`/`actual` in `core:platform` or in the `androidMain`/`jvmMain` of the module
   (`architecture/overview.md` § Platforms).
3. Layers: feature → `presentation`, `domain`, `design-system`; a feature does not reach into the network, the database
   or the storage. A `Logic` takes data only from the repository of its screen, `XxxScreenRepository` in the feature;
   that one takes it from the interfaces of `core:domain`, implemented in `core:data`. There are no use cases
   (`architecture/layers.md` § Repository of a screen).
4. The result of a data operation is `Response<T>` from `core:common`, there is no second result type
   (`architecture/data.md` § Response).
5. DI is Koin Annotations: `@Factory` for screen logic, `@Singleton` for repositories and managers; every module has
   its own root `@Module @Configuration @ComponentScan` class (`code/di.md`).
6. A screen is the set Component / Logic / Contract / Ui; the logic knows nothing about Compose, the Ui knows nothing
   about the Logic. `XxxUi.kt` holds only the contract, the preview and the screen, its blocks lie in `ui/utils`
   (`code/presentation.md`).
7. Design system: take colors, fonts, paddings and sizes only from `AppTheme`; screens have no `Color(0x…)`,
   `TextStyle(...)` or `N.dp` made up on the spot. A direct `AppTheme.…` only in default parameter values in a
   signature; in a composable body use the locals `val appColor = AppTheme.color`,
   `val appTypography = AppTheme.typography` and `style = appTypography.h5.semiBold` (`design/foundations.md`). The
   locals go as a ladder, from the shortest line to the longest.
8. Do not hardcode interface strings in new screens: Compose Resources in `core:resources` (`code/resources.md`).
9. End of file: every file ends right after its last character, with no empty lines or indent below and no final
   newline (`code/code-style.md` § Formatting).
10. Threads and time: `AppDispatchers` instead of `Dispatchers.*`, `TimeProvider` or `kotlin.time.Clock` instead of
    the system clock (`code/code-style.md`).
11. Dependency versions only in `gradle/libs.versions.toml`, build configuration in the convention plugins of
    `build-logic`, `repositories {}` in modules is forbidden (`setup/gradle-conventions.md`).
12. Do not commit backend keys: `local.properties` or environment variables (`setup/config-and-secrets.md`).
    The backend address is public and built into `apiNetworkConfig`.
13. The name of the backend (Unsplash) and its address are allowed in `core:network`, the README and the attribution
    strings in `core:resources`. Everything specific to the backend (address, headers, parameter names, request and
    response formats) lives in `core:network`: `apiNetworkConfig`, API classes, request and response models. The rest
    of the code does not depend on a particular backend (`architecture/data.md` § Network).
14. The shape of code: a function up to 25 lines, a composable up to 40, up to 4 parameters and 2 levels of nesting; a
    condition has a name and stands around its action, no bare `if (…) return`; every class, function and property has
    a comment that tells what it is and what for (`code/quality.md`, `code/code-style.md` § Plain code).
15. No repetition: look for a ready utility or component first, one piece of knowledge lives in one place. `applyIf` and
    `applyIfNotNull` instead of `.then(…)` (`code/code-style.md` § No repetition).

If a more specific rule in a doc contradicts a rule above, the doc is right: it has the reasoning.

## The main rules, the old code and the index of the docs

@docs/start/essentials.md

@docs/start/old-code.md

@docs/README.md