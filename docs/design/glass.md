# Glass and blur

How glass surfaces, blurred backgrounds and overlays are drawn and what they cost.

Related: `design/foundations.md`, `code/performance.md`.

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
| Choice | `GlassChip` (the selected one is filled), `GlassSegmentedControl`, `GlassOption` (a picture over a label, two or three options in a row), `ColorSwatch` (a color sample; a photo color gives `sample()` and `secondSample()`), `GlassSwitchRow` (yes / no as a row with a switch) |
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

A panel that opens from a button unfolds out of it and folds back into it (reference: `GlassRail`). How, depends on the
glass:

- Matte glass does not change its size: the blur is rebuilt for every size and is lost on some frames. The panel is laid
  out whole, and only the visible part of it grows (`Modifier.openPanel`).
- Liquid glass is one piece for the button and the panel, and its size grows (`Modifier.growToPanel`). The rows are
  uncovered by the same `openPanel`. At the end the panel turns matte (`GlassLevel.Panel`), and the liquid piece is not
  drawn any more: under the dense tone it is not seen, but costs three times as much on every frame of a scroll.
- Rejected: `hazeGlassContainer`
  ([Haze containers](https://chrisbanes.github.io/haze/latest/effects/glass/containers/)). It melts separate pieces of
  glass into each other, but the button lies inside the panel, so there is nothing to see, and the open menu cost four
  times as much. Take it only for pieces that stand side by side.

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
   go from edge to edge of the window and under the navigation (`design/foundations.md` § Lists).
2. The navigation panels over a list, the dock and the rail, are `GlassLevel.Frosted`. Buttons, search, the collection
   name and panels over photos (including inside a pinned header, "back" on a photo) are `GlassLevel.Floating` (in
   `GlassButton`, `GlassChip`, `GlassIconButton`, `GlassSegmentedControl` it is the `level` parameter). Every effect
   over a scrolled list is recomputed on every frame, so only a few floating elements of a screen have real glass, not
   the list cards.
   Glass inside scrollable content takes its background from `GlassBackdrop(backdrop = { photo }) { panel }`
   (references: `PhotoSheetContent`, `ProfileHeader`), without it it stays a dense `glass.floating` tone.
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
   the thumb: `GlassActionButton` in the `action` parameter. On a phone it is over the dock, in a wide window it is in
   the corner, in line with the menu button (`ScreenPadding.actionBottom`). It does not hide but shrinks together with
   the dock (`LocalDockSqueeze`); the list under it ends with the `bottomUnderAction` padding.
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
     difference from `Balanced` is invisible. The blur of the screen under an overlay stays in the default mode: the
     screen is still, and the fast mode gains nothing there.
   - The source is `HazeInputSharing.Auto`: the top bar and the dock read one scrolled source, and Android renders it
     once for both effects, not once for each. On Desktop `Auto` behaves like `Never` (shared rendering is not reused
     there and would cost more). The API is experimental (`ExperimentalHazeApi`), opt in only in `ui/blur`.
   - An effect exists only while the surface is visible: the top bar glass is created when the list has moved, an
     overlay is created conditionally (`if (…) ScreenOverlay { … }`). A source without effects does not record a layer
     and costs nothing.
   - Blur only on a few small panels: the effect area is the main multiplier of the cost.
   - No progressive blur (`HazeProgressive`): an edge melts by a mask over an even blur (`fadingEdge`, reference:
     `headerGlass`). Under the title of a sheet the two look alike, but on Desktop the progressive one took nine times
     as long to draw.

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
`Modifier.blurContent`).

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