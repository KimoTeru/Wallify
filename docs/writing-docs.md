# How to write the docs

What belongs in the docs is in `docs/README.md` § What goes into the docs. Here is how to write it so that it is read.

Related: `docs/README.md`, `code/code-style.md` § Plain code.

## Shape of a file

1. The first line under the title says in one sentence what the file is about. Then `Related:` with two or three links.
2. The main thing goes first, details and rare cases later. A reader who stops after one screen has the most important.
3. One file, one topic. Longer than 400 lines: split by topic, not in halves, and leave no copy in the old place.
4. Headings name the subject ("Window sizes"), so that a search finds them. A heading is a link target: renaming it
   means fixing every `§` that points to it.

## Shape of a rule

- One rule, one item. First what to do, then a short reason. "Do not use X" without a replacement is not a rule: say
  what to use.
- A choice between several things is a table, an order of steps is a numbered list, a relation of parts is a mermaid
  graph, the rest is short text.
- An example shows the difference: we write / we do not write. It is taken from this project and is as short as
  possible. A long one is a link to a class.
- Numbers instead of words: "up to 25 lines", not "short".

## Language

- Plain English, short sentences, the usual words. A term is explained where it first appears or in the glossary.
- Speak to the reader: "take the color from the tokens", not "the color should be taken".
- No history ("now", "recently", "it used to be"), no praise ("powerful", "elegant"), no promises ("soon").

## Links

- To a rule: the file and the section, `code/di.md` § Rules. To code: the name of a class, not a line number, lines
  move.
- A rule lives in one place, everywhere else is a link to it. Two copies will disagree.
- After moving a section search for its name in the whole repository: the docs, the module READMEs, `CLAUDE.md`, the
  hooks and the comments in the code.

## When to change

- A rule, a dependency of a module or a class from a graph has changed: the doc changes in the same change.
- A question was asked twice: the answer belongs in the docs, usually in `setup/troubleshooting.md`.
- A rule that nobody follows is either checked by a tool or removed.