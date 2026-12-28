# Code quality

A must-read doc for any code change: order of work, clean architecture, principles and the check before handing over.
How to format code is in `code/code-style.md`, which pattern to choose in `code/patterns.md`, how to write tests in
`code/testing.md`.

Related: `architecture/layers.md`, `code/patterns.md`, `code/testing.md`, `setup/commands.md`.

## Order of work

Write code last. The steps are a must for a new feature, a new class and a bug fix. For a change of one or two lines
steps 1, 4 and 6 are enough.

1. **Understand.** Read the docs for the task, two or three neighboring files of the same layer and every caller of the
   code that changes. Find what already exists: a utility, a component, a reference class.
2. **Propose a solution and wait for the answer.** If there is more than one reasonable way, show the user two or three
   options before any code: what comes out, what we pay, what is affected, which one we recommend and why. You must ask
   when the decision is expensive to change: a new module or dependency, the database schema, a layer boundary,
   navigation, the look of a screen, an API permission. One obvious way: name it in one sentence and do it.
3. **Test.** A failing test first, for both the logic and the behavior of the screen (`code/testing.md` § TDD). Code
   only after it.
4. **Code.** The minimum that solves the task, in the style of the neighboring files.
5. **Check.** Read your diff against § Before handing over, run the checks (`setup/commands.md`).
6. **Report.** What changed, which command checked it and with what result, what was not checked. Do not write "done"
   without a check that was run: the user cannot see the difference between "it built" and "it should build".

Do not fix what you notice along the way (someone else's bug, extra code) in the same change. Name it in the report.

Record a decision whose reason is not visible from the code in the doc of that topic, in one or two lines: what we
chose, why and what we rejected (reference: the compromise with `PagingData`, `architecture/data.md` § Pagination).
There is no separate decision log.

## Clean architecture

Follow it fully: dependencies point only inward, to `core:domain`. Who calls whom is in `architecture/layers.md`.

| Rule | Why | Violation |
|---|---|---|
| `core:domain` and `core:model` know nothing about UI, network, database, Koin or the platform | The rules of the app survive a change of library | an import of Ktor, Room or Compose in the domain |
| A feature sees the interface from `core:domain`, not the implementation | The implementation changes and is replaced in a test | an import of `core.data` in `feature:*` |
| Each layer has its own model: `XxxResponse`, `XxxEntity`, domain, `XxxUi` | A backend field or a column does not break a screen | `XxxResponse` in `Logic` |
| One source of truth: the screen reads the database, the network only writes to it | Screens do not diverge, the app works without network | an API response straight into `UiState` |
| Data flows one way: state down, events up | State changes in one place | `mutableStateOf` with data in Ui |
| `Logic` or the domain makes the decision, Ui only shows it | A test checks the decision without a screen | an `if` on a business condition in a composable |

A compromise with these rules is possible only after the user's answer and is recorded in a doc.

## Principles

A principle is an argument for a decision, not a goal in itself. When two principles disagree, the simpler code wins.

| Principle | What it means here | Sign of a violation |
|---|---|---|
| **S**: single responsibility | A class has one reason to change; a function does one thing | "and" in the name, a function over 60 lines, a composable over 100 |
| **O**: open for extension | A new variant is a new `enum` or `sealed` element, the compiler shows the places | `else` in a `when` over your own `sealed` |
| **L**: substitution | A fake and both platform implementations behave by the contract of the interface | `error("not supported")` in an implementation |
| **I**: narrow interfaces | An interface per data area (`TopicRepository`), not one for the whole app | the caller does not need half of the methods |
| **D**: depend on an abstraction | Dependencies come into the constructor as interfaces | `get()` or creating a repository inside a class |
| **KISS** | The simplest thing that solves the task and reads at first sight | you have to open three files to read one line |
| **DRY** | One piece of knowledge lives in one place. Extract similar code on the third repeat | one rule in two `when` |
| **YAGNI** | Add a parameter, a layer and a setting together with the first consumer | "will be useful later" |
| Composition over inheritance | Build behavior from classes and lambdas; the only base classes are the screen's `Base…` | a third level of `abstract class` |
| Explicit over implicit | The dependency, the error and the moment of loading are visible in the signature | a global `object` with state |

DRY is about knowledge, not about similar lines: do not join with flags two screens that happen to match. Duplicating is
cheaper than untangling a wrong abstraction.

Do not delete ready code that nothing references yet unless asked: the user keeps it for the next features. YAGNI is
about new code.

## Readable and testable code

Code is read many times more often than it is written, so write for the reader: a person who sees the file for the first
time understands it without the author. And code that is hard to check with a test is almost always built badly: the
test is the first one to find it inconvenient.

**To make it easy to check**

| We write | We do not write | Why |
|---|---|---|
| Dependencies come into the constructor | `getInstance()`, `KoinPlatform.getKoin()`, creating a repository inside | A test passes a fake, and the signature shows what the class depends on |
| State lives in a class instance | a `var` at the top level of a file, an `object` with a mutable field | Global state ties everything to everything: tests affect each other, the order of running decides the result |
| A constructor only remembers | a request, reading a file, starting a coroutine in `init` | The object is also created where this work is not needed; it belongs in `onCreate()` or `start()` |
| A decision is a pure function: data in, answer out | a calculation mixed with network, database and drawing | One line checks a pure function. Reference: `wallpaperCommands`, `revealCommand` |
| Time, randomness and dispatchers as a parameter (`TimeProvider`, `AppDispatchers`) | `System.currentTimeMillis()`, `Random` inside | A test sets the moment itself and does not wait |
| The platform behind a narrow interface | an AWT or Android call in the middle of the logic | Everything around it is checked on the computer |

**To make it easy to read**

- A function has one level of detail: either the order of steps or one step. It reads top to bottom, like a text.
- Cut off the case that does not fit at the start (`if (…) return`), so the main path stays without nesting. Deeper than
  three levels: extract a function. A composable has no early exit (`code/code-style.md` § Other).
- A name answers "what is it", not "what type is it": `savedPhotos`, not `photoList`. Call one concept by one word in
  the whole project. Shorten only what is commonly accepted (`id`, `url`).
- Pass a `Boolean` by name in a call: `showCard(isWide = true)`. A number with a meaning is a named constant.
- Split a tricky expression and name the parts. A line that has to be deciphered is longer than two clear ones.
- A comment is needed where the reason is not visible from the code: a system limitation, a rejected option, a
  non-obvious order.
- Mutable is the exception: `val`, `List`, `copy()`. A `var` lives in the smallest possible scope.
- Open to the outside only what is needed: `private`, then `internal`, and only then `public`. Public is hard to change
  later.

**How big companies do it**

Rules on which their open guides agree and which are not above:

| Rule | Why | From |
|---|---|---|
| Handle an error once: either solve it on the spot or pass it up. Logging it and throwing it further is twice | Otherwise one error appears in the log three times, and it is unclear who is responsible for it | Uber |
| Give out only the read-only (`List`, `StateFlow`), keep the mutable inside | Outside code cannot change the state around the rules of the class | Uber, JetBrains |
| Catch a wrong argument at the entry: `require` for an argument, `check` for state, with a text saying what is wrong | The crash is next to the cause, not three calls later | JetBrains |
| Instead of a `Boolean` parameter that picks a mode, an `enum` or two functions | `load(true)` says nothing, and a third mode breaks every call | JetBrains |
| Moving code and new behavior are different commits; the test goes in one commit with the code | In a big move you cannot see the line that changes behavior | Google |
| Retrying a request lives in one layer, do not retry a 4xx response. A reason to retry is a press or the network coming back (reference: `CurrentUserSync`); a retry by timer only with a growing pause and a limit | Retries in every layer multiply: three each in five layers give 243 requests instead of one | Amazon |
| The main branch is always ready to release, a decision with options is written down before the code | A fix can be released any day | Microsoft |

**A test is read too.** It tells the whole case: the values that matter for the check are visible in the test itself,
not hidden in a helper. A few repeats in tests are better than a shared helper that has to be figured out.

`.claude/hooks/check-rules.sh` catches a global `var`. There is one exception, `ClickDebounce`: the last press is shared
by the whole app by its meaning.

## Before handing over

Read your own diff as someone else's:

- [ ] The given task is solved, there are no extra changes.
- [ ] The code is in the right module and layer (§ Clean architecture).
- [ ] A ready utility or component is used, not written again.
- [ ] It cannot be made simpler: every parameter, interface and layer has a consumer.
- [ ] A pattern answers a problem from `code/patterns.md`, it was not added for the sake of order.
- [ ] Loading, emptiness, error and no network are handled; no error is swallowed, coroutine cancellation is passed on.
- [ ] Names say what it is; a comment says why it is so; a newcomer understands the file without the author.
- [ ] Every decision is checked by a test without network, screen or phone (§ Readable and testable code).
- [ ] The test checks behavior and fails if the code is broken (`code/testing.md`).
- [ ] Android code is checked on Robolectric, the look of a screen on Roborazzi (`code/testing.md`).
- [ ] Before a release the Baseline Profile is recorded and the speed of the screens is measured
      (`code/performance.md`).
- [ ] The screen is checked in a narrow, medium and wide window (`design/foundations.md` § Adaptivity), in both themes
      and with a 200 % font.
- [ ] Every user choice from `UserSettings` is taken into account (`code/code-style.md` § User settings).
- [ ] There are no keys or tokens in code, logs or tests.
- [ ] Strings exist in both languages, everything pressable has a name for the screen reader.
- [ ] There are no extra requests to the backend: the limit is 50 an hour.
- [ ] The docs are updated if a rule changed.

In someone else's code look at the structure and behavior first, style last. A review comment names what will break and
when; mark a matter of taste as optional.

## Sources

- [Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html): the dependency
  rule.
- [Recommendations for Android architecture](https://developer.android.com/topic/architecture/recommendations): layers,
  repositories, one-way data flow. We apply the advice about `ViewModel` to `Logic`.
- [What to look for in a code review](https://google.github.io/eng-practices/review/reviewer/looking-for.html): order of
  checking and overcomplication.
- [Software Engineering at Google, Unit Testing](https://abseil.io/resources/swe-book/html/ch12.html): tests of behavior
  through the public entry, a clear test matters more than no repeats.
- [Uber Style Guide](https://github.com/uber-go/guide/blob/master/style.md): global state, an error is handled once,
  less nesting. The language is different, the rules are common.
- [Google: Small CLs](https://google.github.io/eng-practices/review/developer/small-cls.html): size of a change, moves
  separately, the test together with the code.
- [Microsoft: Engineering Fundamentals](https://microsoft.github.io/code-with-engineering-playbook/engineering-fundamentals-checklist/):
  what a project should have: checks on every pull request, a branch ready to release, decisions written down.
- [Amazon: Timeouts, retries, and backoff](https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter):
  retrying requests.
- [Kotlin: Readability](https://kotlinlang.org/docs/api-guidelines-readability.html) and
  [Predictability](https://kotlinlang.org/docs/api-guidelines-predictability.html): parameters, mutable state, argument
  checks.
- [Kotlin: Testability](https://kotlinlang.org/docs/api-guidelines-testability.html): no global state, the clock as a
  parameter.
- [Google Testing Blog: how to write untestable code](https://testing.googleblog.com/2008/08/by-miko-hevery-so-you-decided-to.html):
  work in a constructor, singletons and global state.
- [Yagni](https://martinfowler.com/bliki/Yagni.html): the price of code "for the future".
- [Architecture Decision Record](https://www.martinfowler.com/bliki/ArchitectureDecisionRecord.html): why to write down
  rejected options.
- [Best practices for Claude Code](https://code.claude.com/docs/en/best-practices): a check that the agent runs itself.

## Commits and pull requests

- A message is in English, in the imperative mood: what changes for the app (`Keep the proportions of a very
  narrow photo`). One topic, one commit.
- A pull request is one topic. The guideline is up to 400 changed lines without resources: more cannot be read
  attentively.
- Do not mention AI anywhere: not in commit messages, not in pull request descriptions, not in branch names, not in code
  comments. Do not add tool signatures like `Co-Authored-By` and `Generated with`.
- Commit after the mandatory tests are green (`code/testing.md` § Run before handing over). The user does `git push`.