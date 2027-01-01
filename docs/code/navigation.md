# Navigation: Decompose

How the screen stack and transitions are built. References: `feature/root` (graph) and `feature/splash` (screen).

Related: `code/presentation.md`, `code/di.md`.

## Rules

1. Navigation is Decompose `StackNavigation` inside the graph component. A graph inherits
   `BaseNavigationDefaultComponent` (or `…Core` if the graph has its own state, like the root).
2. The screen configuration is `@Serializable sealed interface Config : BaseNavigationConfig` inside the graph
   component; `data object` for screens without arguments, `data class Photo(val args: PhotoArgs)` with arguments
   (§ Screen arguments).
3. `child(config, componentContext)` creates the child component and passes it **navigation callbacks**
   (`navigateNext = { … }`), not a reference to the graph. A screen does not know where it goes next. The component is
   created right in the branch of its `Config`: all the transitions of a screen are seen in one place, and none of them
   belongs to a neighbor.
4. `Logic` starts a transition through `navigate(NavigationEvent)`; the component catches the event in
   `obtainNavigateEvent` and calls the graph's `navigate(config)` / `navigateClearBackStack(config)`.
5. Navigation events are `sealed interface XxxNavigationEvent : BaseNavigationEvent`, one per screen/graph.
6. The button "back" of a screen and its own back handler send one event, `BaseContract.UiEvent.NavigateBack`. What it
   does is decided by the `Logic` in `obtainBaseEvent` (`FeedLogic` closes the search first), not by the Ui. In the
   graph back is `onBackClicked()`; an empty stack closes the app through the `finishApp` callback that the platform
   gives (Android: `finishAffinity`, Desktop: `exitApplication`).
7. The platform creates the root component once, and it gets `componentContext` from Decompose
   (Android: `defaultComponentContext()`, Desktop: `DefaultComponentContext(LifecycleRegistry)` +
   `LifecycleController`). Desktop creates it on the UI thread (`runOnUiThread`).
8. Decompose handles the system "back" button on Android (`handleBackButton = true`); your own handlers go through
   `PlatformBackHandler` (on Desktop "back" is the Esc key and the `Back` command, § Commands). A sheet and a dialog of
   the screen (`GlassOverlay`) close on "back" first: inside the content use `PlatformBackHandler(onBack = close)`.
9. A screen that closes itself after a request (deleted, saved) is removed from the stack by its own `Config`, not by
   `onBackClicked()`: while the answer was on its way the user may have opened another screen, and "back" would close
   that one.

## Screen arguments

A screen that is opened with data has one type for it, `XxxArgs`, and this type goes whole from the graph to the logic.
A new argument is then a new field, not a change of five signatures.

```kotlin
@Serializable
data class PhotoArgs(val photoId: String, val card: PhotoCardUi? = null)      // PhotoUi.kt, above the contract

data class Photo(val args: PhotoArgs) : Config                                // graph
navigate(Config.Photo(PhotoArgs(photoId = card.id, card = card)))
PhotoDefaultComponent(componentContext = context, args = config.args, …)

retainedLogic { get<PhotoLogic> { parametersOf(args) } }                      // PhotoDefaultComponent
class PhotoLogic(@InjectedParam private val args: PhotoArgs, …)               // PhotoLogic
```

| The screen | Its arguments |
|---|---|
| Opens in one way | `@Serializable data class XxxArgs(…)` |
| Opens in several ways that exclude each other | `@Serializable sealed interface XxxArgs`, one element per way: `ProfileArgs.CurrentUser`, `ProfileArgs.Username(username)` |
| Can be opened without them | default values in `XxxArgs`, the component has `args: FeedArgs = FeedArgs()` |
| Has nothing to pass | no `XxxArgs`, `data object` in `Config` |

- Only the graph builds `XxxArgs`: a callback of a screen gives plain data (`openPhoto(card)`), because a screen does
  not know which one opens next.
- A field is an id, a string, a number or an enum, not a model: the arguments are saved with the stack, and the screen
  takes its data from the database by the id. One exception: what is drawn until the database answers comes as a small
  `@Serializable` Ui model with a default of `null` (`PhotoArgs.card`), the logic puts it into the first `UiState`.
- `XxxUi` has two parameters, `modifier` and `component`. Data for a screen never goes past the component as a third one
  (`openedCard = …`): it is a field of `XxxArgs`.
- `navigate(config)` returns to a screen that is already in the stack by comparing whole configs. When a field besides
  the id may differ, the graph looks for the open screen by the id (`openPhoto` in `RootGraphDefaultComponent`).
- The logic reads `args.photoId` in place, without a copy in a field of its own.
- `args` is not `null`: `parametersOf` does not tell a missing value from `null`. An optional field has a default.
- Callbacks (`navigateBack`, `openPhoto`) are separate parameters of the component: a lambda cannot be saved.
- An argument that can change (a username) is only the way to open the screen. What the screen shows and asks for next
  follows the data, not the argument.

## Screen by session

Which screen to show, the main navigation or sign-in, is decided not by the screen itself but by the root logic
(`RootGraphLogic`): after the splash it subscribes to `AuthRepository.isSignedIn` and on every value sends the
navigation event `Main` (there is a session) or `Auth` (there is none); the graph answers with
`navigateClearBackStack`. So sign-in, sign-out and an expired session (`SessionExpired`) lead to the right screen by
themselves. The sign-in and sign-out screens do not navigate anywhere themselves: they change the session, and the
graph reacts.
The graph's reaction is idempotent: `Main` resets the stack only if `Splash` or `Auth` is active (we do not touch a
photo and a profile over the tabs), `Auth` if the active one is not `Auth`. The subscription to the session is created
in the logic's `onCreate()` once (`code/presentation.md` § Rules, item 8), otherwise every screen rotation would
repeat it and reset the stack.
The splash reports the end by calling `logic.onSplashFinished()`; if the app is restored not on the splash, the graph
calls it itself on creation.

## New screen in the graph

1. A feature modeled on `splash` (`code/presentation.md`).
2. If the screen is opened with data, its `XxxArgs` (§ Screen arguments).
3. In the graph's `Config` a new element, in `Child` a new `class`, in `child(...)` a branch that creates the component
   with all its transitions.
4. In the Ui of the graph (`RootGraphUi`, for a tab `MainGraphUi`) a call of `XxxUi` in the `when` over `Child`.
5. The transition: an event in the logic → `obtainNavigateEvent` → `navigate(...)`.
6. The graph's dependency on the feature module is in the graph's `build.gradle.kts`; add the feature module to
   `graphProjects` (`code/di.md`).

## Nested graph of tabs

The main navigation of a signed-in user is a separate graph `feature:main` (`MainGraphDefaultComponent`) with its own
stack of tabs. The root depends on it and puts the tabs as one child of the stack; the tabs themselves do not depend
on the root.

1. Switching a tab is `navigation.bringToFront(config)`: tabs stay in the stack and keep their state (instances and
   `SaveableStateHolder` in `Children`); choosing the active tab again does nothing. The tab stack has
   `handleBackButton = false`: the history of switches must not be the "back" history. The system "back" is the graph's
   own `BackCallback`: from any tab except the start one (`Feed`) it leads to it, on the start one it is disabled, and
   "back" goes further to the root (the photo closes, otherwise the app finishes). Take the selected tab from the
   active child of the stack (`stack.subscribeAsState()`), do not keep it in state: otherwise "back" gets it out of
   sync. Everything about the tabs is in `feature:main`, the root does not know the type `Tab`: the commands of the
   tabs, of the search and of the downloads are in the `CommandHandler` of `MainGraphUi`. So they work only while the
   tabs are on the screen: over a photo its own commands are available, a tab is opened after "back". The events of the
   root itself are only about the session, `Main` and `Auth`.
2. A tab screen knows nothing about the root: transitions outward (open a photo, a collection, a profile) go through
   callbacks that the tab graph gets from the root and passes to its children (`openPhoto`, `openCollection`). A photo,
   a collection and another user's profile sit in the root stack over the whole navigation (`Config.Photo`,
   `Config.Collection`, `Config.Profile`, `Config.Search`), they have a back button. A collection
   opens as one screen wherever you came from: we do not show it inside another screen.
3. One screen may live in two places: `feature:profile` is the "Studio" tab (`ProfileArgs.CurrentUser`, without a back
   button) and another user's profile in the root (`ProfileArgs.Username`, `navigateBack` is set); `feature:feed` is
   the feed tab and the search by tag in the root (`FeedArgs`). The difference is in the arguments of the screen
   (§ Screen arguments).
4. The tabs window adapts (`GlassDock` / `GlassRail`, `design/glass.md` § Glass).

## Commands

The computer's menu and keys are built from one list, `AppCommand` (`core:presentation`, `commands`): the macOS menu
bar, the menu button in the corner of the Windows and Linux window (`CommandMenu`), key handling and the card in the
settings. The keys are apart from the commands, in a table for each system, `MacKeyMapping` and `WindowsKeyMapping`: the
common part is pressed with Cmd on macOS and with Ctrl elsewhere, and what a system does its own way (`Cmd+[` and
`Alt+←`, `Ctrl+Cmd+F` and `F11`) stands in its table. Compose does the same with the keys of a text field, and so do
[Zed](https://zed.dev/docs/key-bindings) and
[VS Code](https://code.visualstudio.com/api/references/contribution-points#contributes.keybindings).

- A key is the first letter of the verb (Download is `D`, Install the wallpaper is `I`, Open is `O`), unless people know
  another one from other programs
  ([macOS](https://support.apple.com/102650),
  [Windows](https://support.microsoft.com/en-us/windows/keyboard-shortcuts-in-windows-dcc61a57-8ff0-cffe-9796-cb9706c75eec),
  [Chrome](https://support.google.com/chrome/answer/157179)). One more key for a command is one more line of the table;
  the menus show the first.
- A new command is an `AppCommand` value, a line in the table of the keys (`KeyMappingTest` checks it) and a line
  `on(command) { … }` in the `CommandHandler` of the screen that performs it, with the same event as the button.
- A screen has one `CommandHandler { … }` with all its commands, not a call per command. A command that is not available
  now is not added: a plain `if` with the button's condition around `on(…)`; the menu item becomes inactive by itself.

  ```kotlin
  CommandHandler {
      if (uiState.photo != null) {
          on(AppCommand.Download) { obtainEvent(UiEvent.Download) }
          on(AppCommand.Share) { obtainEvent(UiEvent.Share) }
      }
  }
  ```
- A command that both a screen and the whole app have (search, "back") is run by the screen: the last opened one goes
  first. So the `CommandHandler` of a graph (`RootGraphUi`, `MainGraphUi`) stands before its screens.
- A command on a screen that is still opening is `AppCommands.runWhenOpened`.
- Only the window catches keys (`AppWindow.kt`), screens do not subscribe to them. A Russian keyboard layout needs
  nothing: with Cmd or Ctrl held the system reports the Latin key.

## Animations

The root stack transition is `screenTransition` (`feature:root`): the new screen slides in from the right and fades
in, "back" goes the other way. Only the layers of the two screens change (`graphicsLayer`). Durations come from
`AppTheme.durationAnim`, disabled transitions (`AppTheme.motion.isEnabledTransitions`) are a duration of 0, not another
animation: otherwise the screen is built anew.

The photo screen opens with a flight (`photoTransition`, `PhotoFlight` in `core:presentation`): the photo grows out
of the tapped card and returns into it, the rest fades in around it. A screen with a list grows around this card
together with the photo, and the neighboring cards move off past the edges (`growListAroundCard`): one layer moves, the
list is not laid out again. We do not use Compose shared elements: they lay out both screens twice on every pass,
together with the list.

- The card a photo opens from is `PhotoCard(card)`; custom layout takes `rememberPhotoFlightStart(card.id)`: `modifier`
  on the card, `begin()` before `onClick`. Without this the photo opens with the usual transition.
- On the photo screen the picture is marked with `photoFlight()`, the panel and the buttons under it with
  `showAfterPhotoFlight()`. `photoFlight()` sits on the whole photo, in its aspect ratio; the flight mask crops it to the
  window. A photo cropped by its own `ContentScale.Crop` would not match the card at the start of the flight, and the
  picture would be swapped before your eyes.
- Do not draw the background of such a screen yourself: `blurSource()` puts it and fades it in by `LocalScreenCover`;
  other elements that must fade in together with the background take `screenCover()`.

A full-screen layer inside a screen (setting the wallpaper, `SetupMotion`): the mockups slide in from the sides to the
center and slide apart back, the background fades in through `LocalScreenCover`. The layer leaves the screen state only
after the closing animation. Change modes inside with one movement through `updateTransition`: the content is laid out
once, only layers move (`ScreensPlace`).

A tab (`rememberTabTransition` in `feature:main`) expands from the place of the last tap, each has its own reveal shape
(`Tab.revealShape()`; a new tab needs one too). The transition only clips the new screen (`clipPath`) and slightly
pushes the old one apart, but does not change transparency: the tab is the source of the dock's blur, and Haze blurs
the source without the transparency of the layers around it, so a fade would show both tabs under the dock
(`design/glass.md` § Blur). Every screen of the root stack has its own `BlurHost`, so transparency is fine
there.