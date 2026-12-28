# AGENTS.md

The rules for agents are in `CLAUDE.md`, the detailed docs are in `docs/` (start with `docs/README.md`).

**Mandatory for every model and every agent (subagents too):** before the first edit, read `docs/README.md` with the
`Read` tool, find the rows for the task in "What to read when" and read those docs. Before the first edit write the line
`Docs: <list of the files read>`.

The app is built for three platforms: Android, macOS and Windows (the last two are one Desktop, JVM, target). A change
must work on all three (`docs/architecture/overview.md` § Platforms).

Then read `docs/start/essentials.md` (ten main rules) and `docs/start/old-code.md` (what the old code does differently).
**The docs are newer than a part of the code: where they disagree, the docs are right.** Do not repeat the old way
because the neighboring files are written so.

In short: every code edit follows `docs/code/quality.md`, offer expensive decisions to the user first, run the tests
before handing over (`docs/setup/commands.md`), write code by hand, talk to the user in Russian.