# First half hour in the project

A route for a person who opens Wallify for the first time. After it you know where things are and can change a screen.

Related: `start/essentials.md`, `start/one-action.md`, `setup/troubleshooting.md`.

## 1. Run it (10 minutes)

1. Get your own keys and put them into `local.properties`: the root `README.md` § Clone and configure. Without them no
   Gradle task works.
2. Run Desktop, it is the fastest way to see the app: `./gradlew :desktopApp:run`.
3. No keys of your own for the backend, or no wish to spend its limit: the Android demo build with made-up data
   (`setup/commands.md` § Android without a phone). The project still asks for both values at the build.

## 2. Look around (10 minutes)

Read in this order, the rest only when a task needs it:

| Read | What you get |
|---|---|
| `start/essentials.md` | Ten rules that are never broken |
| `architecture/overview.md` § Modules | What each module is for |
| `start/one-action.md` | How the layers work together, on one press |
| `architecture/layers.md` § The chain | Who may call whom |

## 3. Open the code (10 minutes)

`feature/random` is the smallest full screen. Open its files in this order:

1. `RandomUi.kt`: at the top is the contract, `UiState` and `UiEvent`: everything the screen can show and everything
   the user can do. Below is the layout.
2. `RandomComponent.kt`: `RandomLogic` turns an event into a new state.
3. `DefaultRandomComponent.kt`: where the screen goes next, it tells the graph and does not know the way itself.
4. `RandomLogicTest.kt`: how all this is checked without a screen and a network.

Every other feature has the same four parts. A module you open for the first time has a `README.md` with a map.

## First change

Take something you can see: a text, a spacing, the order of blocks. Before it read the rows of "What to read when" in
`docs/README.md`, after it run the test of what you changed and `./gradlew detekt` (`code/testing.md` § Run before
handing over).