# Screen: Component / Logic / Contract / Ui

Shape of a screen and the rules of state. References: `feature/splash` (a simple screen), `feature/random` (a screen
with state), `feature/feed` (a paged list), `feature/photo` (a screen argument and a link in the browser),
`feature/root` (a graph with state).

Related: `code/navigation.md`, `code/di.md`, `design/foundations.md`, `architecture/layers.md`.

## Shape of a screen

```
feature/<name>/src/commonMain/kotlin/.../feature/<name>/
├── domain/XxxScreenRepository.kt                   what data the screen needs, interface
├── data/XxxScreenRepositoryImpl.kt                 joins the shared repositories, `internal`
├── presentation/components/XxxComponent.kt         XxxComponent, XxxLogic, XxxNavigationEvent interfaces
├── presentation/components/XxxDefaultComponent.kt  component implementation
├── presentation/ui/XxxUi.kt                        PreviewXxxUi, XxxArgs, XxxContract and composable XxxUi — nothing else
├── presentation/ui/utils/                          layout blocks, constants and helpers of the screen, all `internal`
└── XxxModule.kt                                    root class of the feature's Koin module (Logic is marked @Factory)
```

Reference for the layout: `feature/root`: component and logic in `presentation/components`, layout in
`presentation/ui`.

The `XxxUi.kt` file holds only the preview, the arguments of the screen (`code/navigation.md` § Screen arguments), the
contract and the screen itself. Everything else the screen needs lives in `presentation/ui/utils/` (package
`…presentation.ui.utils`): layout blocks (`FeedResults`, `ProfileGrid`), constants (`SPLASH_DURATION_MS`),
helpers. Everything top-level there is `internal`, a helper used inside one file may be `private`; only `XxxUi` and
`XxxArgs` leave the feature module. A type that is part of `UiState` or `UiEvent` (`ProfileContract.EditForm`) is part
of the contract: it is nested in `XxxContract` and stays public, it cannot be made `internal`.

**No extra functions in `XxxUi.kt`, not even a small `private` one.** The file is opened to see what the screen shows
and in what order; a title, a mapper or a constant after it gets in the way. `CollectionBar`, called only by
`CollectionUi`, still lies in `utils/CollectionBar.kt` and is `internal`. A block that is one ready component needs no
function at all (`code/code-style.md` § Plain code, item 9). The body of the screen stands in `XxxUi` itself: the
`Children` of a graph, the choice between loading, error and content (`code/code-style.md` § Plain code, item 7).

| Who uses the block | Where it lies |
|---|---|
| One screen, even once | `presentation/ui/utils/` of the feature, a file named after the block |
| Several screens, it draws only what it is given: text, numbers, lambdas | `core:design-system`, `ui/<name>/` |
| Several screens, and it knows a model of the app (`PhotoCardUi`) or has a logic of its own | `core:presentation`: the design system does not see models |

- A block moves up at the second feature that needs it, not before: until then it is a guess. Move it, do not copy it.
- On the way it loses what ties it to one screen: names (`CollectionBar` → `TitleBar`), texts and `UiEvent` become
  parameters.
- `utils` is not a store of everything: one block, one file, and its name says what is inside. No `DownloadsUtils.kt`.

| Part | Role | Knows about |
|---|---|---|
| `XxxComponent` (interface) | What Ui may ask of the screen: `getUiState()`, `obtainUiEvent(event)` | Contract |
| `XxxDefaultComponent` | Implementation: `ComponentContext`, gets `Logic` from Koin, listens to navigation events | Logic, Decompose |
| `XxxLogic` | Screen state (`uiState: StateFlow`), handling `UiEvent`, calls of its repository, `navigate(...)` | Contract, `XxxScreenRepository` |
| `XxxScreenRepository` | The data of this screen in one interface (`architecture/layers.md` § Repository of a screen) | `core:domain` |
| `XxxContract` | `UiState : BaseContract.UiState`, `UiEvent : BaseContract.UiEvent` | nothing |
| `XxxArgs` | What the screen is opened with, only if there is something to pass | nothing |
| `XxxUi` | Composable of the screen | only the `XxxComponent` interface and Contract |

Creating the component and the logic:

```kotlin
override val logic: XxxLogic = retainedLogic { get<XxxLogic>() }
```

`retainedLogic` (base component) keeps the logic in `instanceKeeper`, like a ViewModel, and calls its `onCreate()`
once: when the logic is created, not for every recreated component. Do not write `instanceKeeper.getOrCreate`
directly.

## Rules

1. **Ui does not know about Logic and Koin.** The composable takes `modifier: Modifier = Modifier` as the first
   parameter and `component: XxxComponent` as the second. State is `component.getUiState()`, actions are
   `component::obtainUiEvent`.
2. **Logic does not know about Compose.** No `@Composable`, no `Color`, no `Dp`, no strings from resources: the state
   holds data and flags, Ui does the formatting and the texts.
3. State is one `UiState` (`data class`, immutable), updated through `MutableStateFlow.update { it.copy(…) }`.
   Declare `MutableStateFlow` through `field` (`code/code-style.md` § Coroutines and threads), not as a
   `_uiState` / `uiState` pair. Put `@Immutable` on every `UiState` and `ScreenUiState`, even if all fields are stable:
   one rule with no checking of field types.
   Every state field is changed by its own private method `updateXxx(value)` with one
   `uiState.update { it.copy(xxx = value) }` inside; do not write `it.copy(…)` at the call sites. Public `showXxx()` /
   `hideXxx()` are thin wrappers over it: `fun showDialog() = updateIsVisibleDialog(true)`. If fields must only change
   together, that is one method with a meaningful name. Lists of the screen's options (`Xxx.entries`, languages) are
   `UiState` fields with a default value, not local `val`s in the composable.
4. User actions are `UiEvent` (`sealed interface`, `data object` / `data class`). Do not add a method per action in
   Ui: there is one `obtainUiEvent`. At the call sites write `obtainEvent(UiEvent.SelectTheme(it))` with an import of
   `XxxContract.UiEvent`, not `XxxContract.UiEvent.SelectTheme(it)`. The same goes for every type of a contract
   (`UiState`, `Tab`, `EditForm`).

   The short name always means the contract of this very file. An event for another screen is imported under a name
   with that screen, so it is seen whose event it is:

   ```kotlin
   import org.kimoteru.wallify.feature.topics.presentation.ui.TopicsContract.UiEvent as TopicsUiEvent

   topics.component.obtainUiEvent(TopicsUiEvent.SelectTopic(slug))             // we write
   topics.component.obtainUiEvent(TopicsContract.UiEvent.SelectTopic(slug))    // we do not write
   ```

   The only event with a prefix is the shared one, `obtainBaseEvent(BaseContract.UiEvent.NavigateBack)`: it belongs to
   no screen.
5. One-time effects: navigation is `navigate(NavigationEvent)` of the logic; a message to the user is
   `NotifierManager` (without network a separate snackbar is already visible, the logic takes the text with
   `getString`); an action failure is `handleResponse` (§ Action failure); a system action (opening an address in the
   browser, app settings) the logic performs itself through a manager of `core:platform`: a link is
   `intentNavigator.openUrl(url)` (a field of the base logic), not `LocalUriHandler` in Ui. `ComponentEvent`
   (`sendComponentEvent` / `component.collectComponentEvents { … }`) is only for what cannot be done without Compose
   (focus, scroll, screen animation). Not a `StateFlow<Boolean>` with a manual reset.
6. Data comes only from the repository of the screen (`architecture/layers.md`). Errors are `Response`; the
   logic decides what to show and does not throw exceptions into Ui. The screen keeps a loading failure in `UiState`
   as `error: ResponseError?` (not `hasError: Boolean`); without content Ui draws `ErrorContentLayout(error, onRetry)`
   from it (`design/foundations.md` § No network), with content the failure goes to the snackbar (§ Action failure).
7. Data work runs on `dispatchers.io` inside the repository; `Logic` only launches it in
   `coroutineScope`.
8. Lifecycle: override `onCreate/onStart/onResume/onPause/onStop` in `Logic` (subscriptions, network monitoring),
   unsubscribe in the symmetric method. Do not write your own subscriptions on `Component`. `Logic` is a retained
   instance, the analogue of a ViewModel: it survives recreation of the component (rotation), while the component and
   its lifecycle are created anew. So `onCreate()` is the `init` of the logic: the `retainedLogic` factory calls it,
   once when the instance is created, while `onStart/onResume/onPause/onStop` follow the cycle of the current
   component. Subscriptions and requests for the whole life of the logic go in `onCreate()` in `coroutineScope` (it is
   cancelled in `InstanceKeeper.onDestroy`); what is tied to the screen being visible goes in `onStart/onStop`.
   `onLifecycleDestroy()` is also called on rotation: do not do the final cleanup in it.
   Write subscriptions to flows right in the body of `onCreate()`, expanded: one `coroutineScope.launch { … }`, inside
   it a separate `launch { … }` for every subscription, and in that one `observeXxx()…collect { … }` (reference:
   `RootGraphLogic.onCreate`). Do not write `override fun onCreate() = observeXxx()` or a subscription in a separate
   private function: everything the screen is subscribed to must be visible in one place. One-time calls (`load()`) go
   after this block.

   ```kotlin
   override fun onCreate() {
       coroutineScope.launch {
           launch {
               observeUserSettings()
                   .mapDistinctBy { settings -> settings.listImageQuality }
                   .collect { quality ->
                       updateListImageQuality(quality)
                   }
           }
       }

       load()
   }
   ```

   In a subscription and in an event handler call `updateXxx(…)` too: do not write `uiState.update` directly in
   `collect { … }`, in a `when` branch or in a lambda (`onRetry`). A change that is not a value but derived from the
   current one (a counter, adding to a set) is a method with a meaningful name: `addPendingCollection(id)`.
9. The base aliases (`BaseDefaultComponent`, `BaseLogic`, `BaseComponent`) fit when a graph or screen has no
   `ComponentEvent` and no state of its own; otherwise take `…Core` with explicit types (like `feature:root`).
10. For a list with loading more `Logic` holds `Flow<PagingData<T>>.cachedForScreen(coroutineScope)`
    (`architecture/cache.md` § Pagination). The component interface gives the flow to Ui
    (`val photos: Flow<PagingData<Photo>>`), not `UiState`; take the query the list depends on from the state:
    `uiState.mapDistinctBy { … }.flatMapLatest { … }.cachedForScreen(…)`. `cachedForScreen` is the last operator: after
    any other one (`combine`, `map`) the flow is no longer a `SharedFlow`, the first frame of a reopened screen is
    empty, and the grid loses its scroll position. Ready cards for the image quality are `cachedCards`. If a screen has
    several lists (tabs), call `collectAsLazyPagingItems()` inside the composable of its tab, so that invisible lists
    do not load.

## Splitting a logic

A `Logic` with more than 6 dependencies or 300 lines does several jobs. Ask of each part:

| The part | Where it goes |
|---|---|
| Remembers something between presses: an open panel, a form, a choice | A small logic, `BaseComponentLogic`; the screen's `Logic` holds it and joins the states with `combineState`. References: `NotifierManagerLogic`, `DefaultBottomSheetLogic` |
| Joins data and remembers nothing | A method of the screen's repository |
| Is one call of the repository | It stays: there is nothing to take out |
| Answers a question about an object | A property of that object: `download.isActive` |

- The small logic has a contract of its own, `UiState` and `UiEvent`. The screen's `UiEvent` carries its event in one
  element, its state is one field of the screen's `UiState`.
- One screen uses it: it lies next to the screen's logic, in `presentation/components`. A second screen needs it: it
  moves to `core:presentation`.
- It is tested alone, the test of the screen checks only that they are joined.

## Action failure

A failure is shown by one rule for the whole project, the choice depends on whether the screen has content:

- **there is content** (a photo is open, a list is shown, a form is filled in): the root's snackbar `GlassSnackbar`:
  a text by the error type with the code and a "Try again" button that repeats the same action. This covers one-time
  actions (download, add to a collection, save the profile, sign in, reset the statistics), an update that failed over
  data already shown (shuffle, list refresh), and a failure to load the signed-in user in the root;
- **there is no content**: `ErrorContentLayout(error, onRetry)` over the whole content of the feature
  (`design/foundations.md` § No network).

We repeat nothing on our own: no automatic retries on 5xx, no retry when the network returns, no waiting dialog. A
retry happens only by the user's button.

1. The logic performs a one-time action through `handleResponse<T, XxxApiError>(request = { … }, onSuccess,
   onTypedError, onError, onRetry)` of the base logic, and without its own statuses through
   `handleResponseDefault(request, onSuccess, onError, onRetry)`. Do not write `.onError { … }` and `handleResponse`
   from `core:common` for actions: their failure is handled the same way on all screens.
2. An action's own statuses are an enum of the area in `core/presentation/.../errors/` (`CollectionApiError`,
   `ProfileApiError`, `AuthApiError`) that implements `ApiError(code, message: StringResource?)`; the lookup is
   `Int.toApiError<T>()`. Take codes only from the backend documentation. A status from the enum shows `message` in a
   snackbar without retry (`null`: the screen shows it itself) and goes to `onTypedError`. Only sign-in puts 401 into
   an enum: there is no session there yet.
3. `resolveApiFailure` decides the rest by `ResponseErrorType`: the request limit is a snackbar without a button (a
   retry would fail the same way at once and spend the quota); it is checked before the enum, the backend sends it
   as 403. 401 is nothing: the data layer has already cleared the session (`architecture/data.md` § Session), the root
   shows sign-in. The rest, including 5xx and an error without a code, is a snackbar with a text by type and the code
   and "Try again". Without network the root does not show the screens' snackbars: its snackbar about the internet is
   visible.
4. "Try again" without `onRetry` repeats the same `request` with the same callbacks. If there is state around the call
   (an indicator, `isDownloading`, an "in progress" mark), pass `onRetry = { download() }`: the retry goes the same way
   as the tap. `onError(error)` receives every failure after handling, for the screen's own state; it is better to
   remove the indicator after the call, it is `suspend` and returns when it completes.
5. Your own display of a failure with retry (loading failed over data already shown) is `showErrorWithRetry(error)
   { … }` of the base logic: the same rules for the limit and the network.
6. A refresh of a paged list that failed over items already shown is seen only on the screen: `loadState` and `retry()`
   belong to `LazyPagingItems`. So a screen with such a list has `UiEvent.RefreshFailed(error, onRetry)` in its own
   contract, sends it from a `LaunchedEffect(refreshError)` next to the list, and the logic answers with
   `showErrorWithRetry(event.error) { event.onRetry() }`. This is the only event with a lambda: the logic cannot repeat
   the refresh itself, and nothing else keeps the lambda after the snackbar. The base contract and the base component
   know nothing about lists. While the list stays failed, the snackbar comes again on return to the screen. Rejected:
   the retry kept in `UiState`, and a way to the snackbar through the root.
7. A snackbar with retry does not outlive the screen: the retry is launched in the logic's `coroutineScope`, and on
   `onDestroy` the logic closes its snackbar (`NotifierManager.dismiss`). A retry from an already closed screen would
   not run anyway: the scope is cancelled.
8. A loading failure without content (`Resource.Error`, `ResponseException` of an empty list) does not go through
   `handleResponse`: the screen keeps it in state and draws `ErrorContentLayout` (rule 6 of the "Rules" section).

## Ui skeleton

```kotlin
@Preview
@Composable
fun PreviewXxxUi() {
    AppTheme {
        XxxUi(
            modifier = Modifier.background(AppTheme.color.basic.background),
            component = object : XxxComponent {
                @Composable
                override fun getUiState(): XxxContract.UiState = XxxContract.UiState()
            }
        )
    }
}

/** The xxx screen: what the user sees and does here, in one sentence. */
@Composable
fun XxxUi(
    modifier: Modifier = Modifier,
    component: XxxComponent
) {
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding

    val uiState = component.getUiState()
    val obtainEvent = component::obtainUiEvent

    // layout from AppTheme tokens, blocks from `utils`
}
```

- Every Ui has a `@Preview` named `PreviewXxxUi` above the Ui itself: the theme + a fake component with `UiState()`
  (`androidx.compose.ui.tooling.preview.Preview`, the dependency comes from `wallify.compose`). The same plugin puts
  the `ui-tooling` preview renderer into the module's `androidRuntimeClasspath`: an Android-KMP library has no debug
  variant, and without the renderer Android Studio does not show the module's preview.
- The contract is `object XxxContract` (or `interface`) in the Ui file; mark `UiState` with `@Immutable`.
- `LaunchedEffect(Unit)` is for one-time effects of the screen (for example, the animation of the splash); the key
  is what really restarts the effect. Every value the effect reads is a key, or goes through `rememberUpdatedState` if
  its change must not restart it: otherwise the effect works with an old value
  ([Side-effects](https://developer.android.com/develop/ui/compose/side-effects)). A lambda is a key by default:
  `LaunchedEffect(refreshError, obtainEvent)`. `rememberUpdatedState` is only for a restart that would break something: a
  wait or an animation that must not start over (`SplashMark`), an observer that must not be added twice
  (`LifecycleHandler`).
- A block gets only what it draws, a value and a lambda. The whole `UiState` goes only to the top blocks of a screen
  ([State hoisting](https://developer.android.com/develop/ui/compose/state-hoisting)).
- One component solves one problem. A variant with another look or behavior is a function of its own over a shared
  base (`GlassButton`, `GlassIconButton`), not one more flag. What only decorates an element is a `Modifier`
  ([Component guidelines](https://github.com/androidx/androidx/blob/androidx-main/compose/docs/compose-component-api-guidelines.md)).
- The `modifier` of a component goes to its root element, once and first in the chain. Children do not get it, and the
  component does not fix its own width: the caller decides
  ([Always provide a Modifier](https://chrisbanes.me/posts/always-provide-a-modifier/)).
- Collect one-time events of the component that need Compose with `collectComponentEvents { … }` /
  `collectAsEffect`; Ui does not perform system actions (§ Rules, item 5).
- Every meaningful layout block is a separate composable that knows nothing about the component: it takes data and
  lambdas.
- Do not store handler lambdas and slots in a `val` inside a composable
  (`val onRetry: () -> Unit = { … }`, `val screens: @Composable (Modifier) -> Unit`): write the lambda right
  in the call argument, move repeated layout into a composable of its own in `utils`.
- Call dialogs, sheets and overlays (`ScreenOverlay`, `GlassOverlay`, `DefaultDescriptionDialog`, `XxxManagerUi`) at
  the top level of the `XxxUi` function, after the main container of the screen, not inside it. This way they do not
  get the container's background and paddings and do not depend on its size. The screen's sheets and dialogs go
  through `ScreenOverlay`: the `BlurHost` of the root screen draws them next to the blur source
  (`design/glass.md` § Blur).
- Do not make decisions in Ui: what to choose, what to show, whether an action is available is a `UiState` field or
  the handling of a `UiEvent` in the logic. Ui reports a fact (`FirstTopicShown(slug)`, `ToggleColor(color)`), the
  logic decides what to do with it; Ui is left with layout, texts from resources and mapping the state to component
  parameters.
- No `LaunchedEffect` that sends a value of `UiState` back to the logic as an event: the logic knows it already and
  subscribes to its source in `onCreate()`. An effect with an event is only for what is known to Compose alone: the
  `loadState` of a paged list, the end of an animation.
- `CompositionLocal` is only for what any descendant of the subtree needs and has a good default value
  ([CompositionLocal](https://developer.android.com/develop/ui/compose/compositionlocal)): theme tokens, the user's
  app-wide choice from the root (`LocalPhotoGridMode`, `LocalWindowTypeOverride`), the environment
  (`LocalNavigationPadding`) and design system infrastructure (`LocalOverlayHost`). The object
  behind a local comes from its `rememberXxx()` in place: `LocalPhotoFlight provides rememberPhotoFlight()`. What one
  or two components need is passed as a parameter (`mode`, `onRetry`), and a link with scroll through inversion of
  control (`nestedScroll` on the owner's container). A screen does not provide a local again to change the behavior of one
  component: it passes a parameter. The theme (`AppTheme`) is the exception: like `MaterialTheme`, it explicitly
  provides all of its tokens, so that a nested theme resets outer overrides and does not depend on the locals'
  default values.
- Do not read values that change every frame (scroll, animation) in the body of a composable: pass them as a lambda
  and read them in `graphicsLayer` / `drawBehind` / `offset { }`, otherwise the whole screen recomposes every frame.
- The logic prepares the data for drawing: image addresses by quality, color, aspect ratios, initials, strings made
  of several fields (`@jane • Oslo`) are `UiState` fields or models of list items (`PhotoCardUi`, `AvatarUi`,
  `design/foundations.md` § Photo images). Do not compute them in Ui and do not create `remember` over data:
  `remember` in Ui is only for the state of the layout itself (animation, measurement, controller), and what is
  derived from data is `UiState` from the logic. This way a list item gets a model and does not capture `uiState`:
  with strong skipping, a lambda that captured `uiState` is created anew on any change of it (a character in search,
  in a form), and all visible cards recompose. For the same reason do not copy a paged list in composition
  (`itemSnapshotList`): one item is `paging.peek(index)`.
- `remember` holds an object with a name and a purpose, never a makeshift one. An identity is
  `currentCompositeKeyHashCode`, not `remember { Any() }`. A memory of the previous value is the state of a class or of a
  `Modifier.Node` (`Modifier.fadeOnChange`), not `remember { arrayOf(key) }`. What a
  remembered object works with is in its constructor and is its key (`rememberSaveable(scrolledPx, …)` of `BarScroll`):
  a field is not assigned in the body of a composable.

## Shared blocks (`core:presentation`)

| Block | How to use |
|---|---|
| `NotifierManager` | `showShort(text)` / `showLong(text)`; ready for a photo: `showDone(text, imageUrl)`; with a button: `showWithAction(text, actionLabel, imageUrl, onAction)`, returns the snackbar for `dismiss(model)`. The root screen draws the snackbar, always `GlassSnackbar`; the button closes it and calls `onAction`. A failure text by error type with the code is `showError(error)` (`extensions/ResponseErrorExt.kt`, `ResponseError.errorMessage()`), with retry `showErrorWithRetry` of the base logic; screens use `handleResponse` for actions (§ Action failure). While there is no network the root does not show the screens' snackbars and holds `error_no_internet` itself. Only `RootGraphLogic` reads the network |
| Sheet (`DefaultBottomSheet…`) | A component with its own logic; open it through its logic |
| Permissions (`take_permission`, Android) | Only `androidMain`; Desktop has no equivalent |
| Screen properties for an enum | A domain enum in `core:model`, a screen `XxxUi` in `core:presentation` (the label and other screen properties). The link is `toDomain()` / `toPresentation()` in the `XxxUi` file, in one line through `val domain` (`architecture/layers.md`). Reference: `ContentFilter` and `ContentFilterUi`. A feature does not write its own function on a domain enum |

- A new block with shared logic and state goes to `core/presentation/.../components/units/<name>/` in the `domain` /
  `data` / `presentation` layers; mark the block's classes with Koin annotations, no separate module is needed:
  `PresentationModule` already scans the package.
- The root screen (`feature:root`) is subscribed to `NotifierManager` and `ConnectivityRepository`; features must not
  subscribe to them on their own.
- In `RootGraphUi` `NotifierManagerUi` is called after the `Box` that holds the screen stack (`Children`), not inside
  it: the snackbar is an overlay over the whole root, and the stack's background or paddings do not affect it.