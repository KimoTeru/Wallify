# Adaptivity: windows, tablets, computers

How a screen changes with the size of the window and how to check it.

Related: `design/foundations.md` § Pixel perfect, `code/testing.md`.

## Adaptivity

**The main device is the phone**, the computer is second. First design and check a screen for `Compact`: controls at
the bottom for one hand, touch from 48 dp, Android gestures (swipe down closes a sheet). Measure performance on a phone:
120 Hz is about 8 ms per frame, so blur is only on panels (`design/glass.md` § Glass), and animation and
scroll values are read when drawing. A wide window gets more content, not a stretched phone. Check a new component against the recommendations of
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

### Window sizes

The boundaries are those of [Android](https://developer.android.com/develop/ui/compose/layouts/adaptive/use-window-size-classes);
the numbers stay in `WindowType.kt`, screens take the ready answer.

| Window | Size | What changes |
|---|---|---|
| `Compact` | width under 600 dp | One column, the dock at the bottom, overlays are sheets |
| `Medium` | 600–839 dp | More columns of cards, the rail, overlays are dialogs |
| `Expanded` | from 840 dp | A second pane beside the content where there is something to put into it |
| Wide (`rememberIsWideWindow`) | from 1200 dp | Text screens in two columns |
| Short (`rememberIsShortWindow`) | height under 480 dp | The header in one row, no second pane one under another |

- A size is a share of the room or a minimum with a maximum (`weight`, `widthIn(max = …)`), not a number for one phone.
- The order and the meaning of the blocks are the same in every window: they move apart, not disappear. What is hidden
  in a narrow window is reachable by one press.
- A panel beside the content is open at first and can be put away when the content is what the user came for (reference:
  `SidePanelState` of the photo). In a short window, a phone on its side, it is hidden at first. Its button
  stands at the edge of the panel, slides to the edge of the window with it and brings it back; the content takes the
  free room and stands in the middle. What the user has pressed is kept over the rule.
- Check at both sides of every boundary (599 and 600, 839 and 840, 1199 and 1200), at 320 dp and in the largest window.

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
  `SettingsList`).

### Checking adaptivity

The bar is the "Adaptive optimized" level of the
[Android guidelines](https://developer.android.com/docs/quality-guidelines/adaptive-app-quality). A new or changed
screen passes all of this:

- **The window size, not the device.** The window chooses the layout: a tablet in split screen and a narrow Desktop
  window are `Compact`. Screens have no "is this a phone" or "is this Desktop" checks.
- **Every size, upright and on its side:** a phone, the smallest phone (320 dp), a tablet, a computer and a large
  monitor. All of them are in `TestWindow`: `ScreenLayoutTest` has a class per window, and a test of a new control goes
  over `TestWindow.entries` (reference: `PhotoPanelScreenTest`).
- **The room is used.** A wide window has more columns or a second pane, not a stretched card and not empty margins.
  A line of text is not wider than `panel.contentMaxWidth`.
- **State survives a window change:** scroll, typed text, the open tab and dialog. `Logic` or `rememberSaveable` holds
  the state, and different layouts do not create the screen anew. A position the user has chosen (a frame, a shift) is
  kept in shares of the size, not in pixels: in a window of another size pixels mean another place.
- **Cross the boundaries in both directions,** slowly and abruptly: no jump, blink or lost scroll.
- **Mouse and keyboard:** the wheel scrolls, hover is visible, Esc closes the top layer, focus moves in order.
- **200 % font** and both languages: text wraps instead of being cut off.
- **Do not lock the orientation:** the manifest has no `screenOrientation`, `resizeableActivity="false"` or aspect ratio
  limits ([what to do and what not](https://developer.android.com/develop/adaptive-apps/guides/adaptive-dos-and-donts)).

### Android system bars

Under the status bar and the navigation bar the content fades with a gradient (`SystemBarsGradient`), so that the icons
read on any photo. `BlurHost` draws it once; screens do not add their own backings, and the system backing is turned off
in `MainActivity`.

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