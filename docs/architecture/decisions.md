# Decisions and their reasons

What was chosen, why and what was rejected. Read it before proposing to replace something big.

Related: `architecture/overview.md`, `code/patterns.md`.

## How to keep it

- An entry is for a decision that is expensive to change: a library, a module boundary, the way data flows. Small ones
  stay in the doc of their topic.
- An entry has four parts: what we chose, why, what we rejected, what we pay for it.
- The reason is a real one. It is not known: write "not written down" and ask, do not make up a good-looking one.
- A decision has changed: the entry is rewritten, the old one is in git.

## Data

| Decision | Why | Rejected | The price |
|---|---|---|---|
| Room is the single source of truth, the network only writes into it | Saved photos are shown at once and offline; screens do not disagree; the demo key gives 50 requests an hour | Giving the answer of the backend straight to the screen | A mediator, ages of lists and cleaning (`architecture/cache.md` § Cache) |
| One result type, `Response<T>`; an expected failure is a value | It cannot be skipped, and a forgotten `catch` does not crash the logic; the type of an error does not depend on the backend | Exceptions between the layers | Paging has no other channel, so there it is `ResponseException` |
| `PagingData` in the interfaces of `core:domain` | An own page type would repeat it, and `cachedIn` and the Ui need `PagingData` anyway | An own domain page | The domain knows one AndroidX library |
| Everything about the backend is in `core:network` | The rest of the code does not depend on a particular service | Unsplash names in models and screens | A mapper for every answer |

## Interface

| Decision | Why | Rejected | The price |
|---|---|---|---|
| A photo opens with an own flight (`PhotoFlight`) | Only one layer moves, the list is not laid out again | Shared elements of Compose: they lay out both screens twice on every pass | Own code to support |
| Glass only on a few panels over photos | Every effect over a scrolled list is computed on each frame | Glass on every card | Cards look simpler than panels |
| The language changes by recomposition | The scroll and the state of the screens stay | `key(language)`: it builds the content anew, and the interface jumps | An own locale local |
| No condition exits at the start of a function | An explicit condition around the action reads easier than a list of exits | Guard clauses, the common advice | We go against a popular habit (`code/quality.md` § Explicit conditions) |
| A comment on everything | It tells what a part is and what it is for | "The code explains itself", the common advice | A comment changes together with the code |

## Build and security

| Decision | Why | Rejected | The price |
|---|---|---|---|
| Without the keys the project does not sync | A newcomer sees at once what is missing | An empty string instead of a key | Even tests need the two values |
| Koin builds and checks the graph with its compiler plugin | Checked at compile time | KSP for Koin | The Kotlin version waits for the plugin |
| Accepted pictures of screens are not in git | Another system smooths letters differently and shows false differences | Pictures in the repository | A fresh copy has nothing to compare with |
| Backups are turned off | The session token lies next to the settings, and the database is a copy of the backend | — | Settings do not move to a new phone |
| The secret key is in the app | A study project without a server | An own proxy, needed for a public release | The key can be extracted (`setup/config-and-secrets.md`) |

## The project as a whole

The reasons in "Why" are the author's own; "Also speaks for it" is found in the sources and in the code.

| Decision | Why | Also speaks for it | Rejected | The price |
|---|---|---|---|---|
| Decompose for navigation and the lifecycle | The author likes to work with it, and when it was chosen the library was more mature than the navigation of Compose before Navigation 3 | The way between screens is ordinary Kotlin outside the Ui, the logic is tested without a screen, "back" and state keeping are the same on Android and on a computer | Navigation of Compose with `ViewModel`. Today it works on our platforms too, but moving to it means rewriting every component and gives nothing new | Own base classes, a root component created by hand on the UI thread, a less common library to learn |
| A module for every feature | Wallify is a base project: other work grows from its structure, so the borders are set for growth, not for today's size | The compiler keeps the border, not an agreement: a feature does not see `core:data`, features do not see each other | One module with packages: enough for an app of this size, as the guide of Android says | More build files, kept the same by the plugins of `build-logic`; every feature repeats the same skeleton |
| `core` modules as in Now in Android, the sample app of Google: `data`, `domain`, `model`, `network`, `database`, `datastore`, `common`, `testing`, `design-system`, and `presentation` in place of its `ui` | A known layout: who has seen that project finds everything here at once | Room and DataStore are different technologies with their own setup; only `core:data` needs to see both | One `core:storage` for the database and the settings; `api` and `impl` halves of every feature: features here do not see each other anyway, `root` and `main` join them | `core:datastore` is a very small module. `core:platform` and `core:resources` have no pair there: they are here because of several platforms |
| Every screen has its own repository, there are no use cases | The author works this way: a screen has one source of data, and its interface shows at once what the screen needs | A `Logic` keeps few dependencies and is tested with one fake. Google calls use cases [optional](https://developer.android.com/topic/architecture/domain-layer). The dependencies still point inward: a feature sees only the interfaces | A `Logic` over shared repositories, as in Now in Android: less code, but up to 6 repositories in one constructor. Use cases: a class for every call | Two files for every screen, and some methods only pass the call on |
| Android, macOS and Windows, without iOS | Publishing for iOS is paid (99 USD a year). Without the paid account an app runs only on one's own devices, and the signature lasts 7 days: there is nobody to give it to | The main function is setting a wallpaper, and iOS gives an app no public way to do it | An iOS version, though Compose Multiplatform is stable there | The shared code is not checked on iOS; adding it needs a Mac with Xcode and `iosMain` for every `expect` |
| The MITNC-1.1 license | Everyone may use, change and sell the code as under MIT, except the companies that its Section 2 describes: those that train general AI models on public works and restrict them in the named ways | Rights to text and data mining are reserved (`LICENSE`) | MIT: it has no such exception | It is not an open source license by the OSI definition; the text is new and long, and how it works in court is unknown |

Sources: Decompose [overview](https://arkivanov.github.io/Decompose/) and
[component](https://arkivanov.github.io/Decompose/component/overview/),
[navigation in Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-navigation.html),
[Guide to modularization](https://developer.android.com/topic/modularization),
[modules of Now in Android](https://github.com/android/nowinandroid/tree/main/core) and
[why they are so](https://github.com/android/nowinandroid/blob/main/docs/ModularizationLearningJourney.md),
[supported platforms](https://kotlinlang.org/docs/multiplatform/supported-platforms.html),
[Apple: choosing a membership](https://developer.apple.com/support/compare-memberships), wallpaper on iOS: answers of
engineers of Apple [in 2024](https://developer.apple.com/forums/thread/765870) and
[earlier](https://developer.apple.com/forums/thread/110679).