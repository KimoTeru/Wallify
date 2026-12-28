# Design system: tokens and components

How to lay out screens. The module is `core:design-system`; everything a screen needs is available through `AppTheme`.

Related: `code/presentation.md`, `code/resources.md`.

## Tokens

The app is wrapped in `AppTheme { … }` (the dark and light schemes follow the system theme). Inside it, values are read
through the `AppTheme` object:

| Token | What |
|---|---|
| `AppTheme.color` | Colors: `basic` (primary, background, error, white, black, dark, transparent, card, button), `text` (title, subtitle, common, fieldType, fieldHint, reversed, onReversed), `icons` (care, nav), `glass` (glass layers) |
| `AppTheme.typography` | Styles `h1`…`h8` and `caps` (micro labels, write the text with `.uppercase()`), each with `regular`, `medium`, `semiBold`, `bold`; the font is Plus Jakarta Sans from `core:resources` |
| `AppTheme.padding`, `corner`, `alpha`, `borderWidth`, `elevation`, `blur`, `scale`, `durationAnim`, `zIndex` | Universal scales: paddings, corner radii, opacities, borders, shadows, blur, scales, animation durations, layers |
| `AppTheme.size` | Sizes: the icon scale and the sizes of specific components (switch, checkbox, divider, indicators, sheet) |
| `AppTheme.gradient` | General-purpose gradients (darkening under text) |
| `AppTheme.ratio` | Narrow proportions: the share of the card width and the aspect ratios of images |

Two kinds of tokens:

- **Universal scales** (`padding`, `corner`, `alpha`, `borderWidth`, `elevation`, `blur`, `scale`, `durationAnim`,
  `zIndex`, the icon scale) are kept complete, even if some values are not used yet: they are the vocabulary of the
  project.
- **Narrow tokens** are for a specific screen or component (`ratio`, component sizes in `AppSizes`, special colors and
  gradients). Add them together with the first use and remove them when the use is gone. Every group of narrow tokens
  has a KDoc with an example next to it (reference: `AppRatios`).

An example of a narrow token:

```kotlin
val appRatio = AppTheme.ratio

AsyncImage(
    modifier = Modifier
        .fillMaxWidth(appRatio.card.width)
        .aspectRatio(appRatio.image.portrait),
    model = url,
    contentDescription = null
)
```

## Colors of the two themes

- "Night" is for AMOLED: the background is pure black (`#000000`), surfaces are neutral greys without a tint. A
  transparent black fill is invisible on such a background: take the `glass` colors for placeholders and panels.
- "Day" is not an inverted "Night". At night a light line and a white fill separate surfaces; in the day the tone does:
  a white card on a neutral gray background, the line almost invisible. In the day controls have no black fills.
- The accent is `basic.primary` and `basic.button.primary`: white at night, blue in the day. Only the main action and
  the selected item have it (`Solid` button, chip, navigation item, chart). Paint the selected item with
  `basic.primary`, not `text.title`: at night there is no difference, but in the day you would get a black element.
  Text on the accent is `text.reversed`.
- Do not paint a segmented switch with the accent: there are many of them on one screen. The thumb is
  `basic.button.segment`, the text on it is `text.onSegment`.
- A panel and a button over a photo are `glass.floating`, with a denser day tone: a dark photo makes thin white glass
  gray.
- `AppColorsTest` checks a new text or surface color: the contrast of small text is at least 4.5 in both themes.

## Speed of animations

The user chooses `AnimationSpeed`, and the root passes it to `AppTheme(animationFactor)`: all transitions of
`AppTheme.durationAnim` become shorter, longer or turn off. So take durations only from `durationAnim`, never as a
number. `large` and `largeExtra` are the tempo of infinite animations (loading); the choice does not affect them.

The user turns off kinds of motion one by one (`MotionSettings` → `AppTheme.motion`): screen transitions, appearance of
cards, response to a press, parallax. A new animation belongs to one of them and checks its flag; the ready
`entering`, `enteringBlock`, `EnteringItem`, `debouncedClickable`, `AppIcon` check it themselves. A new kind is a field
in `MotionSettings` and `AppMotion` and a `MotionUi` value; the switch appears in the settings by itself. With "Off"
all flags are cleared (`UserSettings.toAppMotion`).

The mark of the selected item in a row (dock, segments, switch) is
`Modifier.slidingDrop(rememberSlidingDrop(index), …)`: it stretches along the way like a drop. A number that changes
before your eyes is `RollingNumber`: only the changed digits roll.

## Haptics

`LocalHaptics.current.play(Haptic.…)`: `Press`, `Choice`, `Threshold`, `Success`, `Failure`. A press vibrates by
itself: `debouncedClickable` does it (a role other than `Button` gives `Choice`); do not call it a second time in
`onClick`. The root snackbar reports the result of an action. Mark a gesture threshold where it is crossed. The user
chooses the strength and the kinds (`HapticSettings`), `AppHaptics` checks them itself. A computer has no motor:
`isAvailable` is `false`, the settings section is hidden.

## Choosing the theme

The theme is "Night" and "Day" of the Crystalline palette; the user chooses `ThemeMode` (`System` / `Night` / `Day`) in
the settings, the value is stored in `UserSettings.themeMode`. `RootGraphLogic` subscribes to it and puts it into the
root state; the platform apps read `rootComponent.getUiState()` and wrap `RootGraphUi` in `AppTheme`, and do not know
`ThemeMode` themselves. `AppTheme` is the only global provider: the apps pass it the scheme (`isDarkTheme()` from
`ThemeModeUi.kt`), the language and the user's app-wide choices (`LocalPhotoGridMode`, `LocalPhotoGridColumns`,
`LocalWindowTypeOverride`, `LocalRefreshRequests`) from the root `UiState`. A new app-wide local is a parameter of
`AppTheme` and a line in its `CompositionLocalProvider`, not one more provider lower in the tree; nested providers are
only for a part of the tree (`LightAppTheme` / `DarkAppTheme`, `BlurHost`, `LocalNavigationPadding`). The apps take
values of the root state from `UiState` directly: do not create getter extensions on the component
(`RootGraphComponent.xxx() = getUiState().xxx`); a computation over a screen enum is a function in the `XxxUi` file.
The Android app additionally switches the color of the system bar icons (`enableEdgeToEdge` in `MainActivity`), because
the app theme may differ from the system one.

## No network

No network is a state, not an event, so do not show it in a modal window (as in Material and in the offline
guidelines): `RootGraphLogic` holds the `error_no_internet` snackbar while there is no network. Failures have no modal
windows at all. A failure with content on the screen is a snackbar with "Try again"; without content it is an error
layout over the whole content of the feature (`code/presentation.md` § Action failure).

1. Without content: `ErrorContentLayout(error, onRetry)` (`ui/layout`): the title and description from
   `networkErrorTitle(error)` / `networkErrorDescription(error)` (`ui/network`) and a "Try again" button. The title
   follows `ResponseErrorType`, the description has the HTTP code ("Error 404: …"), an error without a code is a network
   failure. The strings of the types are `title` / `description` of the screen `ResponseErrorTypeUi` (`ui/network`,
   `toPresentation()`); screens do not create their own error strings. A list error is `refreshError?.responseError`.
   An empty list is `ContentMessageLayout(title)`, the same design without a button; do not lay out a third variant.
2. With content: the root `GlassSnackbar` with the text `ResponseErrorTypeUi.description` and "Try again"
   (`handleResponse`, `showErrorWithRetry`, `RefreshErrorEffect`). The request limit is the same snackbar without a
   button. Ordinary messages (`showShort` / `showLong`, "no internet") are drawn by the same `GlassSnackbar` without a
   button: the project has one kind of snackbar.
3. Only the root knows the network state (like `NiaAppState.isOffline` in Now in Android): `RootGraphLogic` holds the
   "no internet" snackbar and, while there is no network, does not show the snackbars of screens. Do not pass the
   network into screens, neither by a local nor by a parameter; features do not subscribe to `ConnectivityRepository`.
   The user repeats a download without content with the "Try again" button.

## Desktop window title bar

There is no separate title bar: the app fills the whole window, and the window buttons lie over its corner. An empty
strip for three buttons would eat height on every screen. The place of the buttons is `LocalWindowCaption`
(`WindowCaption`: height, width at the start for the macOS buttons or the menu button of Windows and Linux, width at
the end for the window buttons of Windows and Linux), set by `desktopApp/AppWindow.kt` through `AppTheme`. Only what
stands in the very corner steps back. The title and the "Back" button are `rememberScreenPadding().startHeader`: they
go down below the window buttons and start on one line with the content; a title moved aside hangs apart from the chips
and text under it. A centered header (the feed search) is `centeredHeader`, on the level of the buttons: the room for
them is left on both sides, otherwise the center of the header is shifted from the center of the window. A narrow
Windows window has no width for this, and the header goes below the buttons. Rows under each other take the same
paddings and width, and a title over content narrower than the window takes the width of that content. Screens do not
read `LocalWindowCaption` and do not add a common top padding. A panel that covers the corner gives the screens
`withCoveredStart()`.

**The UI does not ask which system it is** (no `hostOs`, `os.name`, `isMac` in composables). `SystemFeatures` from
`core:platform` names how the systems differ for the window: a boolean property by meaning (`hasSystemFrame`,
`hasCommandKey`), not the system name. `RootGraphLogic` receives it in the constructor and puts it into the root
`UiState`; the window reads `uiState.hasSystemFrame` and passes it on as a parameter. The flag is needed already in the
initial state: the frame of a shown window cannot be changed. A system command without UI (wallpaper, showing a file in
a folder) checks the system itself inside `core:platform`.

With a system frame (macOS) the title bar is transparent (`apple.awt.transparentTitleBar`,
`apple.awt.fullWindowContent`), the text is hidden (`apple.awt.windowTitleVisible`), the system moves the window.
`apple.awt.windowAppearance` sets light or dark buttons by the theme scheme. Without it (Windows and Linux,
`undecorated`) `WindowFrame` draws the buttons and the edges for resizing (`resizeEdge`, `resizeCorner`), and the window
is moved by a top strip (`FloatingBarScreen` puts it under the header, as tall as the window buttons: photos below it
can be clicked) and by the panel title through `WindowCaption.dragModifier`. Take sizes from `AppTheme.size.window`.

## Glass

The look of the interface is "crystalline glass": translucent layers on a deep background, large corner radii. Surfaces
have no border: a light line around every card and panel reads as a frame, not as glass. Tone, blur and a soft shadow
separate a surface. The layer colors are `AppTheme.color.glass`.

**Corner radii** are one ladder (Material 3 steps) and a capsule; do not introduce intermediate values or sums of steps:

| What | Radius |
|---|---|
| Single line: button, chip, search, tabs, menu item | capsule: `CircleShape` (`GlassButton` has `large`, half of the height 48: text on two lines does not turn the button into an oval) |
| Floats over the screen: sheet, dialog, menu, panel over a photo, snackbar | `panel` (28) |
| Card, input field, choice option | `medium` (16) |
| Tile inside a card, loading placeholder | `small` (8) |
| Photo in a grid | no rounding: they are edge to edge |

The inner radius equals the outer one minus the padding, otherwise the arcs are not parallel and the corner looks alien
(Apple, concentric shapes): `panel` (28) − padding `mediumSpecial` (12) = `medium` (16). So the padding from a panel to
the cards in it is 12.

Clip a clickable element to its shape (`clip`, `glassSurface`) before `debouncedClickable`: the highlight under the
mouse and the finger paints the element up to its bounds, and without a shape it is square.

| What | How |
|---|---|
| Surface | `Modifier.glassSurface(level, shape, edges)`; `GlassLevel`: `Sub` (sunken panels), `Standard` (cards), `Elevated` (raised elements), `Floating` (buttons, search and panels over photos) and `Frosted` (dock and menu button) are real glass, `Panel` (expanded menu, photo details: several lines of text over a photo) is always matte and denser, whatever material the user chose: that much text cannot be read on transparent glass, `Sheet` (sheets and dialogs: tone only, the background under them is already blurred), `Solid` (opaque). The line is `edges` (`GlassEdge`), none by default: set it only when a surface has to be cut off from the neighboring one. A container with content is `GlassCard` |
| Buttons | `GlassButton` (`Glass`, `Solid` for the main action, `Ghost`, `Danger` for the irreversible one), `GlassIconButton`. The button itself shows a long action: `progress` is `ButtonProgress.Share` (the share is known) or `Endless`, `stage` is the stage key, the label changes with animation by it. The icon lives separately: while it is the same, its motion does not start over. A short wait before the first bytes is not a stage but `Share(0f)`, otherwise the button blinks. Letters under the fill change color along its edge, the place for "100%" is taken at once. A number that changes in place (percent, megabytes) always uses a style with `tabularNumbers()`: in the font "0" is almost twice as wide as "1", and the text jumps. The label names the current stage, and the button does not dim (reference: `WallpaperButton` in `PhotoActions.kt`). A round `GlassIconButton` shows the same `progress` as a ring along the edge. A screen has one main `Solid` button, the other actions are a row of `GlassIconButton` with labels under it (`PhotoActions`). One press shows one progress: if an action includes another one (the wallpaper is downloaded first), the second button stays calm |
| Choice | `GlassChip` (the selected one is filled), `GlassSegmentedControl`, `GlassOption` (a picture over a label, two or three options in a row), `ColorSwatch` (a color sample; for photo colors `PhotoColorSwatch`), `GlassSwitchRow` (yes / no as a row with a switch) |
| Search | `GlassSearchField`: submit by the search key, a clear cross |
| Form input | `GlassTextField`: a label above the field, a sunken panel (`GlassLevel.Sub`); `maxLines > 1` is a multiline field. The form lies in a `GlassOverlay` |
| Navigation | `GlassDock` (phone: icons, the backing under the selected one flows like a drop, `rememberSlidingDrop`), `GlassRail` (tablet and large window: at rest one round button at the bottom left, under the mouse or on a press a panel with names appears above it; the panel is open while the mouse is on it, and one opened with a finger closes on a choice, a press outside and a scroll: `Modifier.onPressOrScroll`, which does not take the press away from a photo; while the panel is appearing its rows cannot be pressed, otherwise a click on the button would hit the row under the mouse); the full-height column `GlassDrawer` is in the design system, but the tabs do not use it: it takes room from photos; items are `GlassNavItem`, an own row of the panel is `GlassDrawerItem` |
| Snackbar | `GlassSnackbar(message, imageUrl, actionLabel, onAction)`; `imageUrl` is a photo preview with a check mark, only for a finished action. Opaque glass (`GlassLevel.Solid`, there is no blur above the root), not wider than `dialogMaxWidth`, the button is a `Solid` `GlassButton`. Screens do not call it: only the root `NotifierManagerUi` draws it (`code/presentation.md` § Shared blocks (`core:presentation`)) |
| Sheet / dialog | `GlassOverlay(isSheet, title, onDismiss, footer) { close -> … }`: a sheet on `Compact`, a dialog on the others. The screen puts it in `ScreenOverlay { … }`: the `BlurHost` of the root screen draws it over the whole screen, the dock too, and blurs everything under it once, while the panel itself is only a tone (`GlassLevel.Sheet`) without its own blur. The sheet floats above the system bar and the keyboard and closes on a swipe down, also on content scrolled to the top. The content scrolls by itself, no own `verticalScroll` inside is needed: it goes under the title, is blurred there with the glass the user chose and fades out (`headerGlass`), the `footer` buttons are always visible. The title is centered, `null` (default) means only the handle; the handle also closes the sheet on a press, a dialog has a cross |
| Confirmation | `ConfirmOverlay(isSheet, title, description, confirmText, onConfirm, onDismiss)` from `core:presentation`, before what cannot be undone. Do not use `DefaultDialog` in new screens |
| Form | `FormOverlay(isSheet, title, isSaveEnabled, onSave, onDismiss) { fields }` from `core:presentation`: the title and "Save" are always visible, the fields (`GlassTextField`) scroll. Put it in `ScreenOverlay` |
| Dock that shrinks with scrolling | `rememberDockScroll()`: the navigation host attaches its `nestedScroll` to the screen container and passes `squeeze` to `GlassDock`. The dock gets smaller following the finger but never leaves the screen: you see where you are, and any tab is one touch away. Released halfway, it goes to the nearest size; switching a tab opens it (`expand()`). Do not make a tab smaller than 48 dp: it cannot be hit. The share is stored in `DockScroll` itself, not in `UiState`, and is read only during layout and drawing: it changes on every frame. Content that fits on the screen does not shrink the dock. Screens know nothing about navigation |
| Numbers | `GlassStat` (value and label), `Sparkline` (a series chart without axes), `ShareBar` (a share bar 0…1), `BarChart` (columns of a series relative to the maximum, the last one highlighted, edge and maximum labels as parameters, one `contentDescription` for accessibility) |
| Photo | `PhotoCard` (a photo without rounding; the author name is visible only in list mode, in the mosaic it is in `contentDescription`), `PhotoGridLayout` (columns by window width), `PagingPhotoGrid<T>` (a paged grid with all states), `UserAvatar`; the arrangement (`PhotoGridMode`: mosaic, grid, list) and the number of columns come from `LocalPhotoGridMode` and `LocalPhotoGridColumns`, the root sets them by the user settings, the screen does not choose them; the arrangement choice is drawn by `PhotoLayoutCard` (a miniature of the layout instead of a text switch). The user's choice applies to the feed; "Curated", "Random" and the profile always show a grid of equal cards: they pass `mode = PhotoGridMode.Grid` to `PagingPhotoGrid` / `PhotoGridLayout` / `PhotoGridShimmer` and to `PhotoCard` / `PhotoCardPlaceholder` (by default `mode` is the root value), they do not provide the local again |

The user tunes the glass: the material (`GlassMode`) and transparency, blur, refraction, glints (`GlassSettings`,
0–100 %, 50 is as drawn; glints are 0 by default: it is a light line along the edge). Only Liquid has refraction and
glints. The root builds a `GlassLook` from this and provides it through `LocalGlassLook`. `Liquid` is Liquid Glass
(`haze-glass`): the photo under the glass is softly blurred and refracted at the edges. `Frosted` is matte: the photo
is blurred, the colors under the glass are more saturated, otherwise the blur mixes them into a gray film. A screen
does not check the material: `glassSurface` draws both kinds. A number that sets the look of the glass goes through
`GlassLook` (`tone`, `blurRadius`, `scaled`), otherwise the slider does not affect it. The shape is only
`RoundedCornerShape` (or `CircleShape`), refraction does not support any other. The Liquid optics is
`GlassOptics.clear`: Haze took it from the clear glass of iOS, which Apple recommends for buttons over photos
(`regular` is for panels with text, it is more matte). `edgeOutline`, `rimHighlight` and `edgeShadow` are zero: they
are what draws the border. Do not remove `edgeSoftness`: without it steps are visible on the arcs. Below Android 13
Haze draws a simplified look itself.

Do not animate the size of glass: the blur is rebuilt for every size and is lost on some frames, and the shape turns
square on the way. A panel that opens from a button is a second glass of constant size, it appears by the opacity and
scale of a layer (reference: `GlassRail`).

Several lines of text over a photo are `GlassLevel.Panel`, not `Floating`, and the secondary text there is
`text.common`: `text.subtitle` is meant for the screen background and gets lost on a light photo.

Keep the glass transparent: the `glass.liquid` fill is almost zero, `GlassLook.dimming` gives readability: at night
light areas of a photo fade, in the day dark ones lighten, just enough for icons and bold text to read (3:1) over a
white photo at night and a black one in the day. The last half of the transparency slider removes that too. So on
glass write only `text.title` in bold: the accent color and muted text get lost on a photo showing through, and the
selected item is marked by a backing.

Rules:

1. Only the tab navigation (`feature:main`) draws the dock and the rail. It puts the room taken by the floating element
   into `LocalNavigationPadding`; a screen takes paddings through `rememberScreenPadding()` (`startHeader`, `list(gap)`,
   `full`), so that the list goes under the dock instead of ending above it, and does not count the system bars and the
   camera cutout itself. The start edge with the cutout is part of `LocalNavigationPadding`, the end one is added by
   `rememberScreenPadding()`: `start` and `end` can differ, do not write
   `PaddingValues(horizontal = screenPadding.start)`.
   The horizontal edge of text, dock and rail is `AppTheme.padding.medium` (16 dp). Photos do not keep this edge: they
   go from edge to edge of the window and under the navigation (§ Lists).
2. The navigation panels over a list, the dock and the rail, are `GlassLevel.Frosted`. Buttons, search, the collection
   name and panels over photos (including inside a pinned header, "back" on a photo) are `GlassLevel.Floating` (in
   `GlassButton`, `GlassChip`, `GlassIconButton`, `GlassSegmentedControl` it is the `level` parameter). Every effect
   over a scrolled list is recomputed on every frame, so only a few floating elements of a screen have real glass, not
   the list cards.
   Glass inside scrollable content takes its background from `GlassBackdrop(backdrop = { photo }) { panel }`
   (references: `PhotoCompactContent`, `ProfileHeader`), without it it stays a dense `glass.floating` tone.
   Do not stretch headers and forms on a wide window: limit them to `AppTheme.size.panel.contentMaxWidth` and center
   them (reference: the feed search, `FeedBar`).
   A list with a panel floating over it (title, chips, search) starts below it and goes under it when scrolled: build
   screens through one `FloatingBarScreen(scrolledPx, isBarPinned, bar)`: the screen puts its title or button into
   `bar` and passes how far the list is scrolled as a lambda (`{ scroll.value }` or `{ gridState.scrolledPx() }`).
   Do not read the scroll value in composition: it changes on every frame, and the whole screen would recompose on
   every pixel; `FloatingBarScreen` reads the lambda only when drawing (`graphicsLayer`).
   A header of glass buttons (feed, collection, photo) is pinned, `isBarPinned = true`: it has no common background,
   each of its parts is its own `Floating` glass. A header with a title (settings, topics, collections, random) is
   `isBarPinned = false`: it hides on scrolling down and returns on the first move up from any place in the list
   (`BarScroll`). Over photos it lies on matte glass (`ScrollGlassBar`), at the top of the list there is no glass:
   text without glass never stays over a photo.
   The header holds the title and the list filters. The main action of a list (create, refresh) is at the bottom, under
   the thumb: `GlassActionButton` in the `action` parameter. It does not hide but shrinks together with the dock
   (`LocalDockSqueeze`); the list under it ends with the `bottomUnderAction` padding.
   `FloatingBarScreen` marks its content as the blur source itself. The dock shrinks on scrolling down. A screen does
   not care about this: the `nestedScroll` of the tab host does it; the profile only marks its grid with
   `blurSource()`.
   Do not keep the size of one element that the layout of another depends on (top bar height → list padding) in state
   from `onSizeChanged`: it arrives a frame later, the first frame of the screen is laid out without it, and the screen
   jumps on every opening. Measure such a size in the same pass: `SubcomposeLayout`, like `Scaffold`
   (`FloatingBarScreen` does so). A size needed only for drawing is taken in `graphicsLayer` / `drawBehind` (`size`).
3. The color of the main button and the text on it are `basic.button.primary` and `text.reversed`: in the night scheme
   the button is white, in the day one it is dark, so do not write white or black text on it.
4. Do not stretch a dialog or a sheet over the whole window: a dialog is not wider than
   `AppTheme.size.panel.dialogMaxWidth` (560 dp), a sheet `sheetMaxWidth` (640 dp), on a wide window they are centered
   (as in Material 3). A new dialog or sheet takes these tokens, not `fillMaxWidth()`.
5. A screen does not introduce a color that is not in the tokens. The photo color samples are `AppTheme.color.photo`:
   show a color in `ColorSwatch` with them, but do not paint the interface with them. What can be shown as a sample is
   not listed in words.

## Adaptivity

**The main device is the phone**, the computer is second. First design and check a screen for `Compact`: controls at
the bottom for one hand, touch from 48 dp, Android gestures (swipe down closes a sheet). Measure performance on a phone:
120 Hz is about 8 ms per frame, so blur is only on panels (§ Glass), and animation and scroll values are read when
drawing. A wide window gets more content, not a stretched phone. Check a new component against the recommendations of
Material 3 and Apple; if they disagree, take the Android behavior.

A screen adapts to the window size (phone, tablet, desktop window) with the Material 3 Adaptive libraries by Google,
JetBrains port for Compose Multiplatform. They are connected in `core:design-system` as `api`, with one version in the
catalog (`material3Adaptive`):

| Artifact | What for |
|---|---|
| `adaptive` | `currentWindowAdaptiveInfo()`: the window size class and the fold position |
| `adaptive-layout` | Ready layouts: `ListDetailPaneScaffold`, `SupportingPaneScaffold` |
| `adaptive-navigation` | A pane navigator for these layouts |
| `material3-adaptive-navigation-suite` | `NavigationSuiteScaffold`: bottom bar, rail or drawer by window size |

For simple branching there is `rememberWindowType()` (`Compact` / `Medium` / `Expanded`) from `ui/adaptive`. Show the
layout choice only where the device can reach `Expanded` (`rememberCanUseExpandedLayout()`: Desktop always, Android
from tablet width, a phone never). The user can force the screen layout in the settings (`ScreenLayout`): the root puts
it into `LocalWindowTypeOverride`, and `rememberWindowType()` takes it into account, so branch only through it, without
reading the window size directly. When the choice changes (but not at startup) the Desktop window takes the typical
width of that layout itself (`AppTheme.size.window`): the app takes `screenLayout.windowType` and `isSettingsLoaded`
from the root `UiState`. The minimum window width and height (`minWidth`, `minHeight`) are there too: the Desktop
window cannot be made smaller. With forced Medium and Expanded the minimum width grows to `mediumMinWidth` and
`expandedMinWidth`: the rail needs room, otherwise the screen content shrinks to a few characters per line. Do not
write raw `WindowSizeClass` and width numbers in screens: if a new boundary is needed, extend `WindowType`.
The rail stands at the start of the window and steps back from the camera cutout (`WindowInsets.safeDrawing`, Start
side): in landscape the camera is on the edge where the status bar was in portrait. A short window (height below the
medium boundary, `rememberIsShortWindow()`) keeps the header in one compact row: a large title and a second row do not
fit there.

### Resizing the window

Between boundaries the layout follows the window edge at once, animation turns on only at the boundary itself: another
number of columns, one pane instead of two. Do not animate every pixel: the cards would lag behind the edge by a frame.

- The shape of the layout changes: `Modifier.fadeOnChange(key)` (`ui/animation/compose`) outside the branching, not
  inside a branch.
- The frame is drawn together with the new window size (Metal on macOS, DirectX on Windows): Skiko system properties in
  the Desktop `main` turn this on before the window is shown. It works only while the content fills the whole window,
  so do not add stripes and paddings around the root.
- Navigation panels appear through `AnimatedVisibility` and leave at once (`ExitTransition.None`), so that the screen
  takes the room in the same frame.
- Read the window width in `derivedStateOf`, give out only the result (the number of columns): otherwise the screen
  recomposes on every pixel. Reference: `rememberPhotoColumns`: on a large window there are as many columns as cards of
  `photoGrid.minCardWidth` fit, unless the user chose the number.
- A screen with text on a full window splits into two columns by `rememberIsWideWindow()` (reference:
  `SettingsColumns`).

### Checking adaptivity

The bar is the "Adaptive optimized" level of the
[Android guidelines](https://developer.android.com/docs/quality-guidelines/adaptive-app-quality). A new or changed
screen passes all of this:

- **The window size, not the device.** The window chooses the layout: a tablet in split screen and a narrow Desktop
  window are `Compact`. Screens have no "is this a phone" or "is this Desktop" checks.
- **Three widths and a low window:** `Compact`, `Medium`, `Expanded` and a phone on its side (`rememberIsShortWindow`).
  All four are in `ScreenLayoutTest`.
- **The room is used.** A wide window has more columns or a second pane, not a stretched card and not empty margins.
  A line of text is not wider than `panel.contentMaxWidth`.
- **State survives a window change:** scroll, typed text, the open tab and dialog. `Logic` or `rememberSaveable` holds
  the state, and different layouts do not create the screen anew.
- **Cross the boundaries in both directions,** slowly and abruptly: no jump, blink or lost scroll.
- **Mouse and keyboard:** the wheel scrolls, hover is visible, Esc closes the top layer, focus moves in order.
- **200 % font** and both languages: text wraps instead of being cut off.
- **Do not lock the orientation:** the manifest has no `screenOrientation`, `resizeableActivity="false"` or aspect ratio
  limits ([what to do and what not](https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts)).

### Android system bars

Under the status bar and the navigation bar the content fades with a gradient (`SystemBarsGradient`), so that the icons
read on any photo. `BlurHost` draws it once; screens do not add their own backings, and the system backing is turned off
in `MainActivity`.

## Photo images

The user chooses the picture quality: three choices in `UserSettings` (`listImageQuality`, `detailImageQuality`,
`downloadImageQuality`). `ImageQuality.Original` is only for downloading: on the screen it is a huge file with no
visible difference. The address by quality is two functions from `core:presentation` (`photo`):
`PhotoUrls.forQuality(quality)` for a card and `PhotoUrls.forScreen(quality)` for a full-screen photo, one step larger,
otherwise it is stretched and blurry; screens do not read the fields `urls.regular` and others. On Desktop
`SmoothImageDecoder` (`installDesktopImageLoader`) downscales pictures: the Coil decoder takes the nearest pixel and
gives grain.

1. Quality is data of the screen, not the environment of the tree: the screen `Logic` takes it from
   `ObserveUserSettingsUseCase` and chooses the addresses itself (`forQuality`). Do not create a `CompositionLocal` for
   it: that is for what any descendant may need (theme, grid layout), while quality is needed by a few screens and would
   make their dependencies implicit
   ([CompositionLocal](https://developer.android.com/develop/ui/compose/compositionlocal)).
   The Ui receives a ready model and `forQuality`, color parsing, ratios and initials it does not compute:
   - a list card is `PhotoCardUi` (`core:presentation`, `photo.toCardUi(imageUrl, lowImageUrl, withAuthor)`): the logic
     returns `Flow<PagingData<PhotoCardUi>>` from `cachedCards(scope, quality) { … }` (`core:presentation`), the Ui
     draws `PhotoCard(card = card, onClick)`;
   - an avatar is `AvatarUi` (`user.toAvatarUi(imageUrl)` with a picture of the needed size), the Ui is
     `UserAvatar(avatar = …)`;
   - a picture of one screen (addresses, color `colorArgb`, ratios) and strings like `@jane • Oslo` (`handle()`,
     `profileSubtitle()`) are fields of `UiState`, which the logic rebuilds together with the data and the quality.
   Design system components (`PhotoCard`, `UserAvatar`, `ProgressiveAsyncImage`) accept ready values
   (`aspectRatio`, `colorArgb` / `color`, `initials`): they have no string parsing and no `remember` over data.
2. Show a photo with `ProgressiveAsyncImage` (`ui/image`; `PhotoCard` already does this): the photo color, then the
   smallest version (`ImageQuality.Low`), then the chosen one slowly (`durationAnim.medium`) appears on top. The lower
   one stays opaque to the end and only then goes away: two translucent layers would flash the background color, so do
   not use Coil's `crossfade` here. The small one is not loaded if it matches the chosen one or a picture of this photo
   already exists: one shown here before the address changed, or one in the Coil memory. On the photo screen
   `placeholderKey` is the address of the same picture from the list, and `photoKey` is the photo id: in another
   response the backend gives the same photo other addresses ([Coil recipes](https://coil-kt.github.io/coil/recipes)).
3. Coil takes the picture size from the view; do not set `Size.ORIGINAL` and `size(...)` in requests.

## Blur

The glass of panels and the blurred background instead of darkening under dialogs and sheets are done by the Haze
library (`haze`, `haze-blur` and `haze-glass`, one version in the catalog). All its code lives in
`core:design-system/.../ui/blur`; outside this package do not use `hazeSource`, `hazeBlur`, `hazeGlass` and
`rememberHazeState`.

| What | What for |
|---|---|
| `BlurHost` | The blur state and the place for screen overlays. One per screen of the root stack (`RootGraphUi`): the screen's `ScreenOverlay` is drawn here, over the whole screen, the dock too. The host itself is not a source. Each screen has its own host, otherwise during a transition the sheet of the leaving screen would blur the arriving one |
| `Modifier.blurSource()` | Marks the screen content under the panels: a list or a column. `FloatingBarScreen` does it itself, the profile on its grid. Puts the screen background under the content: without it the gaps between photos are transparent for the glass, and a sharp line shows through a panel |
| `GlassLevel.Frosted` | The glass of the dock and the rail: `frostedBackdrop` or `liquidBackdrop` inside `glassSurface`, by the user's choice (§ Glass) |
| `Modifier.blurBackdrop(level, alpha)` | Draws a blurred copy of the screen under an overlay. `alpha` 0…1 for appearing and disappearing |
| `BlurLevel` | `Small` / `Medium` / `Large`, the values come from `AppTheme.blur` |

Rules:

1. Blur what floats over photos (dock or menu button, search and buttons over a photo), the background of a dialog and
   of a sheet. List cards, labels and chips have no blur of their own (§ Glass).
2. The source and the effect are siblings, not ancestor and descendant: an effect inside a source does not see it (of
   the ancestor sources Haze draws only those with a lower `zIndex`). So the source is the content under the panels, not
   the whole screen: the top bar is a sibling of the content in `FloatingBarScreen`, the dock is a sibling of the tab
   screens in `MainGraphUi`, overlays are in the `BlurHost` over everything. A screen overlay goes through
   `ScreenOverlay { … }` and is not drawn inside the screen. One source per screen; a nested one only through
   `GlassBackdrop`, it has its own state. The content of `FloatingBarScreen` does not see the screen's blur state, so
   glass in it does not try to blur itself.
   While one tab replaces another there are two sources. The glass of a screen takes only its own (`LocalBlurKey`),
   otherwise other screens' photos are visible under the header; the dock without a key takes both.
   A source is blurred without the opacity and transformations of the layers around it (`graphicsLayer`, transition
   animation): do not fade in and out screens that can be under one panel at the same time. That is why the tabs under
   the dock are replaced by clipping, not by opacity (`code/navigation.md` § Animations), otherwise the dock blur shows
   the leaving tab until the end of the transition ([Haze #1368](https://github.com/chrisbanes/haze/issues/1368)).
3. Do not write darkening with a `Color.Black.copy(alpha = …)` scrim under a dialog or sheet: use `blurBackdrop`.
4. Choose the blur strength by the `BlurLevel`, do not write radii and tint colors in screens. A new look is a new level
   in `ui/blur`.
5. Without `BlurHost` (previews, tests) and where the platform cannot blur (Android 11 and below) `blurBackdrop` draws a
   translucent dark scrim itself.
6. The blur style is set only in `ui/blur` (`frostedBackdrop`, `blurBackdrop`): an opaque backing of the background
   color (`backgroundColor`), no noise (`noiseFactor(0f)`), a tone on top. The backing is needed because the blur source
   lies over the screen background: without it the blurred copy is translucent, and the sharp content shows through as
   a "ghost".
7. Performance ([Haze performance](https://chrisbanes.github.io/haze/latest/performance/)):
   - Do not read the scroll value in composition (§ Glass, rule 2): recomposing the screen on every frame costs more
     than any blur.
   - Panel glass is `HazePerformanceMode.Performance`: a panel is redrawn on every scroll frame, and at its radius the
     difference from `Balanced` is invisible. Overlays stay in the default mode: they are over a still screen.
   - The source is `HazeInputSharing.Auto`: the top bar and the dock read one scrolled source, and Android renders it
     once for both effects, not once for each. On Desktop `Auto` behaves like `Never` (shared rendering is not reused
     there and would cost more). The API is experimental (`ExperimentalHazeApi`), opt in only in `ui/blur`.
   - An effect exists only while the surface is visible: the top bar glass is created when the list has moved, an
     overlay is created conditionally (`if (…) ScreenOverlay { … }`). A source without effects does not record a layer
     and costs nothing.
   - Blur only on a few small panels: the effect area is the main multiplier of the cost.
   - Progressive blur (`HazeProgressive`) is only on the title of a sheet and a dialog (`headerGlass`): it costs more
     than the ordinary one, and the area under a title is small. Elsewhere use `mask` or `alpha` for fading.

### Graphics by device power

Glass and blur are drawn anew on every scroll frame, so a slow phone does not have them. `SystemFeatures.deviceTier`
(`core:platform`) puts a device into `Low`, `Mid` or `High`; a computer is always `High`. First look at the
[Android performance class](https://developer.android.com/topic/performance/performance-class), without it at
`isLowRamDevice`, memory, cores and frequency (`DeviceSpecs.tier()`). Do not use the `core-performance` library: the
class is in `Build.VERSION`, and most fast phones are not listed in it even with the library.

| Level | Glass | Motion |
|---|---|---|
| `Low` | `GlassMaterial.Plain`: a dense tone without blur, refraction and shadow; darkening under a sheet | no card cascade and parallax |
| `Mid` | matte, whatever glass the user chose | all |
| `High` | the user's choice | all |

The user's choice (`GraphicsMode`) is more important than the device. `Logic` computes the level
(`UserSettings.drawnTier`), the design system receives a ready `GlassLook` and `AppMotion`: do not write `if` by level
in screens. A new expensive effect checks `GlassMaterial.Plain` or `AppMotion` and turns itself off there (reference:
`Modifier.softened`).

An example of a screen sheet:

```kotlin
if (uiState.isFiltersVisible) {
    ScreenOverlay {
        GlassOverlay(
            isSheet = isSheet,
            title = stringResource(Res.string.feed_filters_title),
            onDismiss = { obtainEvent(UiEvent.HideFilters) },
            footer = { close -> /* buttons that are always visible */ }
        ) { close ->
            // content: scrolls by itself
        }
    }
}
```

## Rules

1. Screens have no `Color(0x…)`, `TextStyle(fontSize = …)`, `FontWeight`, bare `N.dp` and `N.sp`. If the needed value
   is not in the tokens, add a token in `design-system/.../theme/compositions` (one place for all screens), not a local
   constant. Take the corner radius from the ladder in § Glass, do not write sums of `AppTheme.corner` steps.
2. **Direct `AppTheme.…` is only in the default parameter values in a composable signature** (there are no local
   variables there yet): `titleStyle: TextStyle = AppTheme.typography.h5.semiBold`. In the body of a composable take the
   tokens in full form through local `val`s at the start of the function and write through them:

   ```kotlin
   val appColor = AppTheme.color
   val appPadding = AppTheme.padding
   val appTypography = AppTheme.typography

   Text(
       text = title,
       style = appTypography.h5.semiBold,
       color = appColor.text.title
   )
   ```

   Names of the local values: `appColor`, `appTypography`, `appPadding`, `appCorner`, `appSize`, `appAlpha`,
   `appElevation`; take only the needed ones. `@Preview` is an exception: it has no other values and may write
   `AppTheme.color…` directly. Change a style color with `withColor`, a color's opacity with `withAlpha`
   (`AppThemeExt.kt`).
3. Multiples of paddings are `Dp` extensions (`half`, `times2`, …) from `designsystem.extensions`, not manual math.
4. If there is a ready component, use it instead of laying it out again (the list is below). If there is no suitable
   one, a new component is added to `design-system/.../ui/<name>/` without business logic: data and lambdas as input.
5. The modifier is the first parameter of a composable: `modifier: Modifier = Modifier`, applied to the root element;
   required parameters come after it and are called by name.
6. Clicks on buttons and cards are `debouncedClickable` (protection from double presses), not `clickable`.
   A clickable element tells the screen reader its role (`role = Role.Button`, a navigation tab `Role.Tab`, a choice
   option `Role.RadioButton`), a selectable one also `semantics { selected = … }`. A button without text has a
   `contentDescription` from resources (`GlassIconButton` requires it as a parameter), an icon next to text has `null`.
   The press area of an icon button is `AppTheme.size.control.iconButton` (48 dp): on a phone a smaller one cannot be
   hit, even if the drawing itself is smaller. On a computer everything pressed with the mouse is reachable from the
   keyboard, and the focus is visible.
7. Animations are turned on by the theme flag (`animEnabled`); durations are `AppTheme.durationAnim`. The `label` of an
   animation is a constant string: a label that changes together with the value stops the animation. Motion must not
   recompose anything: read the animated value in `graphicsLayer`, `layout` or when drawing, not in composition,
   otherwise a frame does not fit into the 8 ms of a 120 Hz screen. Ready: the press response is inside
   `debouncedClickable` (the content shrinks, the photo in a card grows: `PRESSED_CARD_SCALE`), do not write your own
   press; a list card is `EnteringItem` (a cascade on the first show: step 40 ms, the whole wave no longer than 320 ms;
   do not animate the place: on a window change the cards would lag behind the edge; in place of placeholders cards
   stand at once, otherwise an empty background flashes between them); a block of an ordinary screen is
   `Modifier.enteringBlock(order)`; charts grow from zero (`rememberGrowth`); loading at the top and bottom of a list is
   the aperture (`RefreshIndicator`, `AppendIndicator`).
8. Design system modifiers are without `composed {}`: it adds to every element (every grid card) its own composition
   with `remember` and hinders skipping
   ([Custom modifiers](https://developer.android.com/develop/ui/compose/custom-modifiers)). Write a chain of ordinary
   modifiers (`debouncedClickable`: `clickable(interactionSource = null, indication = PressIndication(…))`), and state,
   if needed, is held by the composable owner. Drawing with objects (`Brush`, `Path`, a shape outline) is in
   `drawWithCache`: the objects are built once per size, not on every frame; read the animated value in
   `onDrawWithContent` (references: `ShimmerBox`, `glassSurface`). Objects that depend only on the theme (a border
   brush) are `remember` keyed by tokens.

## Ready components

What to look for in `core:design-system/.../ui/` before laying out your own:

- blur of panels and overlay backgrounds (`blur`: `BlurHost`, `blurSource`, `blurBackdrop`; panel glass is
  `GlassLevel.Frosted`);
- glass components (`glass`: surfaces, buttons, chips, search, dock / rail / drawer, overlay, `GlassStat`,
  `ScreenPadding`), photo card and grid (`photo`), avatar (`avatar`), chart (`chart`);
- buttons (`button`), input fields (`edit_text`), switches and checkboxes (`switch`, `checkbox`), tabs (`tab_row`),
  value selection (`selection`);
- cards (`card`), dividers (`divider`), badge (`badge`), bottom bar (`bottom_bar`), top bar (`top_bar`:
  `DefaultTopBar`), dialogs (`dialog`: `DefaultDialog`, `DefaultDescriptionDialog`);
- indicators and loaders (`indicator`, `full_screen_loader`), skeleton placeholder (`shimmer`: `ShimmerBox`), the
  aperture of list refresh and append (`pull_to_refresh`: `rememberRefreshIndicator`, `AppendIndicator`);
- images (`image`), icons (`icon`: `AppIcons`, `iconContainer`), shadows (`shadow`), modifiers and animations
  (`modifier`, `animation`, `compose`), layouts (`layout`: error and empty state over the whole content:
  `ErrorContentLayout`, `ContentMessageLayout`);
- snackbar (`glass`: `GlassSnackbar`, only the root draws it), error text by type (`network`: `networkErrorTitle`,
  `networkErrorDescription`);
- clicks (`click`), texts with links (`text`), info blocks (`info`).

## Lists

- A paged list is `collectAsLazyPagingItems()` in the Ui and `pagingItemsWithInsert` inside `LazyColumn` /
  `LazyVerticalStaggeredGrid` (`ui/paging`): the item key is `paging.keyAt(index) { it.id }`, the type is `contentType`
  (an item and a placeholder have different types: the grid reuses card nodes for a card), inserting a banner at the
  needed index is `PagingListInsert` / `PagingStaggeredInsert`.
- List states are `LazyPagingItems` extensions: `isRefreshing`, `isAppending`, `refreshError`, `appendError`,
  `isEmpty`; a retry after an error is `paging.retry()`.
- Photos and covers are one mosaic from edge to edge of the window: a `photoGrid.spacing` gap both ways, no rounding and
  side margins. It has no empty space: an incomplete row of tiles divides the whole width. Only text keeps paddings: the
  grid header is `Modifier.mosaicHeaderPadding(contentPadding)`, a grid of cards with text is `isEdgeToEdge = false`.
  A header made of a photo starts at the top edge of the window, under the floating search or button:
  `HeaderPhotoGrid(isHeaderEdgeToEdge = true)` (references: `FeedHome`, `ProfileHeader`). Text over a photo is on the
  `gradient.blackOverlayGradient` gradient or on a `GlassLevel.Floating` panel. Mosaic tiles are `TopicTile`,
  `CollectionTile`, `PhotoColorTile` (`core:presentation`), their sizes are `size.showcase`.
- A photo list is `PagingPhotoGrid` (all states inside). For a grid with a header use `HeaderPhotoGrid` from
  `core:presentation`: the header stays the same element while the list under it is loading, empty or replaced; cards
  are added by `photoItems`, `collectionItems` and `statusItems` (references: `feature:profile`, `feature:topics`).
- The filters of a photo list are `PhotoFilterChips` chips in the header, they act at once. Do not put a filter where it
  disappears together with an empty list: the choice could not be undone. Many filters (search) are a sheet with a
  draft and an "Apply" button.
- A list refresh error: while there are no items, `ErrorContentLayout` in place of the list (`PagingPhotoGrid` does it
  itself); over shown items the list stays, and the failure goes to a snackbar with "Try again": `PagingPhotoGrid` does
  it itself by the parameters `refreshRetries`, `onRefreshError` and `onRefreshRetried`, your own list connects
  `RefreshErrorEffect(paging, retryLists, onChange, onRetried)` (`ui/paging`, without its own state)
  (`code/presentation.md` § Action failure).
  Compute a text from resources (`stringResource`) before the `LazyStaggeredGridScope` lambda: it is not composable.
- While a list is loading, show `ShimmerBox`, not an empty screen. The shimmer light is one for the whole window:
  placeholders take it by their place and the frame time, so do not start your own loading animation next to it.
- The grid scroll state is `rememberPhotoGridState(keys…)`: the keys hold everything that replaces the whole list
  (theme, query and filters, tab, a new set). A new list opens at the top, the same one after rotation at the same
  place.
- The grid never jumps anywhere by itself. A background refresh by TTL does not scroll to the top: the user is already
  browsing, and pull-to-refresh starts at the top anyway.
- The grid takes cards from `rememberKnownItems(paging)` (`ui/paging`), not from `paging` directly: after every write to
  the database the list is read again, and far items become `null` for a while. `KnownItems` remembers those already
  shown, otherwise they would be replaced by placeholders of another height and the mosaic would shift.
  `PagingPhotoGrid` does it itself.
- A card scrolled to only fades in. The cascading rise is for the first show of a list: on the go it looks like a jump.
- A screen of many sections is a `LazyColumn`, not `verticalScroll` (reference: `SettingsList`): all sections at once
  hold up the first frame of the tab. A section that arrives later stands in the list empty from the start, otherwise
  it will appear above the screen.
- A row that scrolls sideways goes from edge to edge of the window, and the screen margins are inside the scroll
  (reference: `PhotoFilterChips`), otherwise its content is cut off in the middle of the background.
- Draw a `null` item of a list from Room as `PhotoCardPlaceholder`, do not skip it: an item of zero height puts hundreds
  of placeholders into the visible area and pulls the loading of the whole list. `PagingPhotoGrid` does it itself.
- A list with backend data refreshes by the pull-to-refresh gesture, and `RefreshIndicator` (`ui/pull_to_refresh`) shows
  the refresh: the first item of the grid with a lens aperture (`Shutter`, color `basic.primary`). It opens and turns
  following the finger, "clicks" at the threshold (you can release), spins while any refresh is running (manual or by
  the age of the list), and folds up when it is over. The gesture is an own `NestedScrollConnection` over `PullTracker`
  (logic without Compose): touch is released by a fling, the wheel and trackpad of Desktop have no end of gesture, so
  there the pull is released when no new scroll arrives within `durationAnim.smallExtra` (`isPullReleasedOnIdle`);
  animations are `AppTheme.durationAnim`, for screen readers it has the description `common_refreshing`.
  `PagingPhotoGrid` connects it itself; in your own grid use
  `PhotoGridLayout(refreshIndicator = rememberRefreshIndicator(isRefreshing, onRefresh))`. It is always the first item
  of the grid with zero height, so `PhotoGridLayout` with it reduces the top padding by the grid step (an empty item
  also gets a gap after it, and a lazy item cannot have a negative height). On Desktop the list is also refreshed by
  the F5 and Cmd/Ctrl+R keys: the window creates `rememberRefreshRequests()`, passes it to `AppTheme(refreshRequests)`
  and calls `request()` on the keys; the list does not subscribe itself, `rememberRefreshIndicator` holds the
  subscription. Without keys (Android) the parameter is `null`.
- System paddings and the keyboard are `WindowInsets`, not constants. `GlassOverlay` takes the keyboard under an overlay
  into account itself: the content shrinks to the room above it, so a long form inside scrolls
  (`weight(1f, fill = false)` and `verticalScroll`). On Android `MainActivity` has `adjustResize` for this.