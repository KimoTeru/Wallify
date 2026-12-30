# Essentials: ten rules on one page

What holds the project together. Each rule is one line; the reason and the details are by the link. If this page and
the linked doc disagree, the doc is right.

Related: `code/quality.md`, `start/first-half-hour.md`.

| # | Rule | Details |
|---|---|---|
| 1 | A screen takes data only from its own repository, `XxxScreenRepository`, and that one only from `core:domain`: no network, no database | `architecture/layers.md` |
| 2 | The screen reads the database, the network only writes into it | `architecture/cache.md` § Cache |
| 3 | An operation that may fail returns `Response`, an error is shown to the user or explained | `architecture/data.md` § Response |
| 4 | A screen is Component, Logic, Contract, Ui. The Logic decides, the Ui draws | `code/presentation.md` |
| 5 | A condition has a name and stands next to its action, no bare `if (…) return` | `code/quality.md` § Explicit conditions |
| 6 | A function does one thing, up to 25 lines; a composable up to 60 | `code/quality.md` § Size and complexity |
| 7 | The name tells what the code does, a comment only why; a change of state (`update { … }`) has a body in braces, not `=` | `code/code-style.md` § Plain code |
| 8 | Colors, sizes and fonts only from `AppTheme`, texts only from resources, in both languages | `design/foundations.md`, `code/resources.md` |
| 9 | A screen works in every window size, in both themes, with a 200 % font | `design/adaptivity.md` |
| 10 | A failing test first, then the code. A bug starts with a test that repeats it | `code/testing.md` |

Before writing anything look for a ready solution in the project (`code/code-style.md` § Project style and ready
utilities) and keep every piece of knowledge in one place (`code/code-style.md` § No repetition).

Three things to remember always: the backend gives 50 requests an hour, the app lives on Android, macOS and Windows,
keys and tokens never get into git and logs.