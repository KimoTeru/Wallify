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
chose, why and what we rejected (reference: the compromise with `PagingData`, `architecture/cache.md` § Pagination).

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
| **S**: single responsibility | A class has one reason to change; a function does one thing | "and" in the name, a function past its limit (§ Size and complexity) |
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
- A function starts with what it does, not with the reason to leave (§ Explicit conditions). Deeper than two levels:
  extract a function with a name.
- A piece of code whose purpose is seen only after reading how it works becomes a function named by the purpose, even
  if it is two lines long. The limits of length are in § Size and complexity.
- A function name is a verb that tells of its effect: `sorted()` gives a new list, `sort()` changes this one. What
  answers a question changes nothing; what changes something does not look like a question.
- `if` for two cases, `when` for three and more, both as an expression when they give a value.
- One scope function (`let`, `also`, `run`, `apply`) in an expression. A chain like `?.takeIf { }?.let { } ?: …` is an
  `if` written as a riddle: write the `if`. An action does not hide in `also`.
- A name answers "what is it", not "what type is it": `savedPhotos`, not `photoList`. Call one concept by one word in
  the whole project. Shorten only what is commonly accepted (`id`, `url`).
- A better name has been found: rename at once and everywhere, together with the docs and the tests. The length of a
  name follows its scope: `index` is enough inside a short loop, a public function needs its full meaning.
- Work and the handling of its failure are apart. The main path reads without `try`: a call that can throw stands at the
  border of the layer in `responseOf { … }`, and the failure is handled in one place after it.
- The text of an error tells what was being done and why it failed: `"The folder cannot be created: $folder"`, not
  `"Error"`. No tokens, keys or data of the user in it.
- Pass a `Boolean` by name in a call: `showCard(isWide = true)`. A number with a meaning is a named constant.
- Split a tricky expression and name the parts. A line that has to be deciphered is longer than two clear ones.
- The name tells what the code does, a comment is only for a reason that is not visible: a system limitation, a
  rejected option, a non-obvious order (`code/code-style.md` § Plain code).
- A function that changes the state through `update { … }` has a body in braces, not `=`; one that only passes the call
  on stays one line through `=` (`code/code-style.md` § Plain code).
- Mutable is the exception: `val`, `List`, `copy()`. A `var` lives in the smallest possible scope.
- Open to the outside only what is needed: `private`, then `internal`, and only then `public`. Public is hard to change
  later.

### Size and complexity

Lines of the body are counted without empty lines and comments. The limit is where a function must be split, not the
size to aim at: a usual function here has 3–10 lines.

| What | Limit | What to do past it |
|---|---|---|
| Function | 25 lines | Name the steps and make each a function; the first one becomes the list of them |
| Composable | 60 lines | Extract a block with a name of its own: a header, a card, a row of buttons. Below the limit a small block stays in place (`code/code-style.md` § Plain code, item 7) |
| `when` over events or screens | one line per branch | The work of a branch goes into a function (`obtainUiEvent`); `child` of a graph is an exception, see below |
| Parameters of a function | 4 | Group what always goes together into a `data class`. A composable is not limited, but a block with more than 8 gets one state |
| Dependencies in a constructor | 6 | The class does several jobs: split it: a part of a screen with a state of its own is a `BaseComponentLogic` (`code/presentation.md` § Splitting a logic) |
| Nesting (`if`, `when`, `for`, `try`) | 2 levels | Extract the inner part |
| Parts in a condition | 3, named (§ Explicit conditions) | Split it into two named values |
| Paths through a function (cyclomatic complexity) | 10; a flat `when` is one | Split by cases |
| Local variables | 7, without the aliases of the theme | A part of them belongs to a step of its own |
| File | 300 lines | Move a block or a type into its own file |

- **One function does one thing.** The check: its name without "and" tells everything it does. It either calculates an
  answer or changes something, not both.
- **One level of detail.** Steps with names do not stand next to raw work with bytes, indexes or pixels.
- **The caller is above, the called is below:** the file reads from the general to the details.
- **Split by meaning.** `loadPart1` / `loadPart2` or a function with ten parameters is worse than a long one. If no good
  name comes, the border is in the wrong place. Parts that are understood only together, by jumping between them, stay
  together.
- **Join what changes together.** Two similar pieces that change for different reasons stay apart: copying is cheaper
  than a wrong abstraction.
- **The input does not change:** a function gives a new value, it does not write into its argument.
- **Exceptions** are data in the shape of code: tables of icons and sizes, mappers with a line per field, the
  `combine` overloads. A comment on the function says so.
- **`onCreate` of a `Logic` has no limit of lines:** all subscriptions of a screen are seen in one place
  (`code/presentation.md` § Rules, item 8). It holds only subscriptions; what a subscription does with a value is a
  function. The `onCreate` of an activity is a usual function.
- **`child` of a graph has no limit of lines:** every screen is created in its own branch together with all its
  transitions, without `photoChild` beside it (`code/navigation.md` § Rules, item 3).

detekt still allows 100 lines (`LongMethod`): its limit goes down together with the old code. Until then the limit of
the table is checked by the author and the reviewer.

The numbers are an agreement of the project, there is no single standard: detekt has 60 lines, 5 parameters and a
complexity of 14 by default, Google asks to think about splitting after about 40 lines, Refactoring Guru after 10.

### Classes and objects

A class has one of these roles. Two roles in one class are two classes.

| Role | What it does | Example |
|---|---|---|
| Data | Holds values and answers questions about them; knows no one | `PhotoDownload` |
| Decision | Turns an event or data into a new state | `RandomLogic` |
| Access | Gets and saves, does not know what the screen does with it | `PhotoRepositoryImpl` |
| Border | Speaks with the platform or a library behind an interface | `AndroidWallpaperSetter` |

- **Cohesion.** The methods of a class use the same fields. The fields fall into groups that never meet in one method:
  these are several classes. The first sign is a long constructor.
- **Tell, do not ask.** A question about an object is answered by the object. `download.isActive` is written once in
  `PhotoDownload`; `status == Waiting || status == Running` in three screens is one rule in three copies, and one of
  them will be forgotten.
- **Do not reach through objects.** `photo.user.profileImage.small` ties the caller to three classes. The nearest one
  gives what is needed, or the caller gets the ready value (`AvatarUi`). Reading fields of a plain response in its
  mapper is fine.
- **An object is right from its birth.** What it must have is in the constructor; a wrong value is stopped by `require`
  in `init`; a rule of creation is a function next to the class (`PhotoDownload.idOf`). There is no `init()` to call
  later and no half-filled object.
- **A class or a function.** No state and no dependencies: a function is enough. A class with one method and no fields
  is a function in disguise. An `object` with a set of helpers is a file with functions.
- **An interface** is needed at the border of a layer, for a platform or for a fake in a test. One implementation in the
  same module and no fake: take the class itself (`code/patterns.md` § What we do not do).
- **Inheritance** is for "is a kind of", with the shared part really shared: a `sealed` family, the `Base…` of screens.
  To reuse code take a field or a function. A child that turns off a part of its parent must not be a child.
- **An extension function** adds what can be told from the outside (a mapper, a format). It needs the insides of the
  class: it is a method. It serves one screen: it lies in `utils` of that
  screen, not in `XxxUi.kt`.

### Types and data

| We write | We do not write | Why |
|---|---|---|
| `sealed interface` for cases that exclude each other, every case with its own fields | several flags and `null` fields that must agree with each other | A combination that cannot happen cannot be written |
| `Duration`, `Dp`; where the type is a plain number, the unit in the name: `waitMillis`, `sizeBytes` | `timeout: Long`, `size: Int` | Seconds are not taken for milliseconds |
| A small `data class` with named fields | `Pair`, `Triple` past the function they were made in | `first` and `second` say nothing |
| Arguments of the same type by name: `addPhoto(collectionId = …, photoId = …)` | two strings in a row | The compiler does not see that they are swapped |
| `null` only for "there is none" | `null` as "take the default value" or "an error happened" | One `null` has one meaning; a default stands in the signature, an error is a `Response` |
| `filter`, `map`, `associateBy` | a loop that fills a mutable list | One step has one name; a loop stays where there is an effect or an early end |

- A `Boolean` is named by the positive: `isEnabled`, not `isNotDisabled`. `!isNotDisabled` cannot be read.
- `it` is for a lambda of one short line. In a nested or a longer one the parameter has a name: `photo -> …`.
- One piece of state is changed in one place: a `var` with a mutable list inside has two, and one of them is forgotten.
- What is opened is closed by the same function (`use { }`, `withLock { }`, `try` / `finally`), it is not left to the
  caller.

### Explicit conditions

The reader must see from the condition itself when the action happens, without knowing the API in it and without
turning a negation over in the head.

| We write | We do not write | Why |
|---|---|---|
| `if (hasListeners) flow.tryEmit(Unit)` | `if (flow.subscriptionCount.value == 0) return` as the first line | The condition stands next to the action it allows; an exit at the top hides both |
| `val hasListeners = flow.subscriptionCount.value > 0` | a number or a field of a library right in the `if`, when its meaning has to be guessed | The name says what the value means, not how it is got |
| `if (canSave) save(form)` with `val canSave = !isSaving && form.isValid` | `if (isSaving \|\| !form.isValid) return` | A positive condition reads at once, a sum of negations has to be solved |
| `return if (isEmpty) Offset.Zero else moved()`, `when` for three cases and more | `if (…) return a`, `if (…) return b`, `return c` | All the answers of the function are seen side by side |
| `val isNew = register(id)`, then `if (isNew) start(id)` | `if (!register(id)) return` | A condition only asks; what changes the state is a step of its own |

- Two parts joined by `&&` or `||` and more get a name; a name is a `Boolean` with `is`, `has`, `can`.
- A plain question stays as it is: `if (photo == null)`, `if (values.isEmpty())`, `if (!isEnabled)`. A name that only
  repeats it is noise. A check needed for a smart cast or for Lint (`SDK_INT`) stays in the `if` too.
- Naming must not change when a value is read: a state read while drawing stays there, a call that must not run for
  nothing stays after `&&`.
- `val photo = state.photo ?: return` is allowed: it gives a value that the rest needs. If nothing uses the value, it is
  the same hidden exit.
- A wrong argument is still stopped at the entry by `require` / `check`: it is an error, not a branch.
- An exit from the middle of a loop or a long search is allowed when without it the code is longer.

The common advice of guard clauses (Fowler, § Sources) is rejected for this project on purpose: here an explicit
condition around the action is read more easily than a list of exits.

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
- [ ] Functions, parameters, nesting and files are within the limits (§ Size and complexity).
- [ ] No function starts with a bare `if (…) return`; every compound condition has a name (§ Explicit conditions).
- [ ] A newcomer understands the file from its names; the comments that are left explain a reason and are still true.
- [ ] Every decision is checked by a test without network, screen or phone (§ Readable and testable code).
- [ ] The test checks behavior and fails if the code is broken (`code/testing.md`).
- [ ] Android code is checked on Robolectric, the look of a screen on Roborazzi (`code/testing.md`).
- [ ] Before a release the Baseline Profile is recorded and the speed of the screens is measured
      (`code/performance.md`).
- [ ] The screen is checked in a narrow, medium and wide window (`design/adaptivity.md` § Adaptivity), in both themes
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
- [Kotlin: Coding conventions](https://kotlinlang.org/docs/coding-conventions.html): `if` and `when` as an expression,
  a function name says what it does.
- Fowler: [Decompose Conditional](https://refactoring.com/catalog/decomposeConditional.html) and
  [Extract Variable](https://refactoring.com/catalog/extractVariable.html): a condition gets a name.
  [Guard Clauses](https://refactoring.com/catalog/replaceNestedConditionalWithGuardClauses.html) is the opposite advice
  we do not follow.
- [How to write clean and beautiful code](https://habr.com/ru/companies/ruvds/articles/347610/) (in Russian): names,
  small functions, few comments, errors with their context.
- [Clean code, a series by QIWI](https://habr.com/ru/companies/qiwi/articles/726436) and
  [Kotlin best practices](https://habr.com/ru/post/546452) (in Russian): names, arguments, open and close together,
  parameters of nested lambdas.
- [Effective Kotlin: Limit mutability](https://kt.academy/article/ek-mutability): one place where a state changes.
- [AHA Programming](https://kentcdodds.com/blog/aha-programming) and
  [Cognitive load](https://github.com/zakirullin/cognitive-load/): when not to split and not to abstract.
- [detekt: complexity](https://detekt.dev/docs/rules/complexity),
  [Google C++ Style Guide](https://google.github.io/styleguide/cppguide.html),
  [Linux kernel coding style](https://www.kernel.org/doc/html/latest/process/coding-style.html), Refactoring Guru:
  [Long Method](https://refactoring.guru/smells/long-method),
  [Long Parameter List](https://refactoring.guru/smells/long-parameter-list): limits of size, parameters, nesting and
  local variables.
- Fowler: [Function Length](https://martinfowler.com/bliki/FunctionLength.html): split by purpose, not by lines;
  [Command Query Separation](https://martinfowler.com/bliki/CommandQuerySeparation.html): a question changes nothing.
- Fowler: [Tell, Don't Ask](https://martinfowler.com/bliki/TellDontAsk.html); Refactoring Guru:
  [Message Chains](https://refactoring.guru/smells/message-chains),
  [Feature Envy](https://refactoring.guru/smells/feature-envy),
  [Large Class](https://refactoring.guru/smells/large-class): who owns a rule and when a class is split.
- Fowler: [Flag Argument](https://martinfowler.com/bliki/FlagArgument.html): two functions instead of a `Boolean` that
  picks a mode.
- [Effective Kotlin: Design for readability](https://kt.academy/article/ek-readability): a plain `if` instead of a clever
  chain.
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