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
   (`handleResponse`, `showErrorWithRetry`). The request limit is the same snackbar without a
   button. Ordinary messages (`showShort` / `showLong`, "no internet") are drawn by the same `GlassSnackbar` without a
   button: the project has one kind of snackbar.
3. Only the root knows the network state (like `NiaAppState.isOffline` in Now in Android): `RootGraphLogic` holds the
   "no internet" snackbar and, while there is no network, does not show the snackbars of screens. Do not pass the
   network into screens, neither by a local nor by a parameter; features do not subscribe to `ConnectivityRepository`.
   The user repeats a download without content with the "Try again" button.

## Pixel perfect

A screen matches its mockup to 1 dp, and its colors, radii and text styles match exactly. Without a mockup the accepted
picture of the screen is the reference (`code/testing.md` § Pictures of the screens).

**Sizes and spacing**

- The grid is 4 dp: spacing, heights and icons are multiples of 4, large blocks of 8. Out of the grid are only lines and
  gaps up to 3 dp and an optical correction; such a token has a comment with the reason.
- The mockup has a value that is not in the tokens: first look for a mistake in the mockup and take the nearest step.
  A new token is for a value that repeats or is meant.
- The space between elements belongs to the container (`Arrangement.spacedBy`, `contentPadding`), not to the element: a
  component has no outer margins, otherwise they add up in another place.
- One line of the screen has one start: the title, the chips and the text under them stand on the same edge.
- Only `start` / `end`, never left and right.
- A height with text inside is a minimum (`heightIn(min = …)`), not a fixed number: the text grows with the font.

**Text**

- In a mockup the distance is measured from the box of the line, not from the letters. By default Compose cuts the free
  space over the first line and under the last one, so a block is lower than in the mockup.
  `LineHeightStyle(alignment = Center, trim = None)` returns it; it is set once, in `AppTypography`, not on a screen
  ([Style paragraph](https://developer.android.com/develop/ui/compose/text/style-paragraph)).
- Check a style by four values: size, line height, weight, letter spacing. A different line height moves everything
  below.
- A text has a plan for a long string: how many lines, an ellipsis or a wrap.

**Pixels**

- A size in `dp` may give half a pixel (3 dp on a density of 1.5): the edge is blurred. In own `layout` and drawing
  round to whole pixels (`roundToPx`), and round the edges, not the width: gaps do not appear between neighbors.
- What is centered has the same parity as its container: a 24 icon in 48, not in 47.
- A shape that looks shifted though its numbers are right (a triangle, an arrow) is corrected in the icon itself, not
  by an `offset` on a screen.

**States.** A component is ready when all of its states are drawn:

| Element | States |
|---|---|
| Pressable | rest, hover, focus from the keyboard, pressed, disabled |
| Choice | the same, selected and not |
| Button with an action | the same, working (`ButtonProgress`) |
| Input field | empty with a hint, focused, filled, error, disabled |
| Screen, list | loading, content, empty, error without content, error over content, next page is loading, next page failed |
| Text and picture | the shortest and the longest text, no picture, a very wide and a very tall photo |

A state changes the color, the tone or the scale of a layer, not the size: neighbors do not move.

**Comparing with the mockup**

1. The same window size, language, theme and font 100 %, and the same data as in the mockup.
2. Lay the picture of the screen over the mockup at 50 % opacity, or look at their difference.
3. Go in order: the edges of large blocks, spacing, text, radii, colors, icons. The first mismatch from the top often
   causes the rest.
4. Repeat for the other theme and for every width that has its own mockup. Between them the rules of
   `design/adaptivity.md` decide, not the mockup.
5. Accept the picture (`recordRoborazziJvm`), so that the match is not lost later.

## Photo images

The user chooses the picture quality: three choices in `UserSettings` (`listImageQuality`, `detailImageQuality`,
`downloadImageQuality`). `ImageQuality.Original` is only for downloading: on the screen it is a huge file with no
visible difference. The address by quality is two functions from `core:presentation` (`photo`):
`PhotoUrls.forQuality(quality)` for a card and `PhotoUrls.forScreen(quality)` for a full-screen photo, one step larger,
otherwise it is stretched and blurry; screens do not read the fields `urls.regular` and others. On Desktop
`SmoothImageDecoder` (`installDesktopImageLoader`) downscales pictures: the Coil decoder takes the nearest pixel and
gives grain.

1. Quality is data of the screen, not the environment of the tree: the screen `Logic` takes it from
   the settings through its repository and chooses the addresses itself (`forQuality`). Do not create a `CompositionLocal` for
   it: that is for what any descendant may need (theme, grid layout), while quality is needed by a few screens and would
   make their dependencies implicit
   ([CompositionLocal](https://developer.android.com/develop/ui/compose/compositionlocal)).
   The Ui receives a ready model and `forQuality`, color parsing, ratios and initials it does not compute:
   - a list card is `PhotoCardUi` (`core:presentation`, `photo.toCardUi(quality, withAuthor)`): the logic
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

## Rules

1. Screens have no `Color(0x…)`, `TextStyle(fontSize = …)`, `FontWeight`, bare `N.dp` and `N.sp`. If the needed value
   is not in the tokens, add a token in `design-system/.../theme/compositions` (one place for all screens), not a local
   constant. Take the corner radius from the ladder in `design/glass.md` § Glass, do not write sums of
   `AppTheme.corner` steps.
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
- images (`image`), icons (`theme/icon`: `IconClose` and others; `icon`: `iconContainer`, `iconState`), shadows
  (`shadow`), modifiers and animations (`modifier`, `animation`, `compose`), layouts (`layout`: error and empty state
  over the whole content: `ErrorContentLayout`, `ContentMessageLayout`);
- snackbar (`glass`: `GlassSnackbar`, only the root draws it), error text by type (`network`: `networkErrorTitle`,
  `networkErrorDescription`);
- clicks (`click`), texts with links (`text`), info blocks (`info`).

## Lists

- A paged list is `collectAsLazyPagingItems()` in the Ui and `pagingItemsWithInsert` inside `LazyColumn` /
  `LazyVerticalStaggeredGrid` (`ui/paging`): the item key is `paging.keyAt(index) { it.id }`, the type is `contentType`
  (an item and a placeholder have different types: the grid reuses card nodes for a card), inserting a banner at the
  needed index is `PagingListInsert` / `PagingStaggeredInsert`.
- List states are `LazyPagingItems` extensions: `isRefreshing`, `isAppending`, `refreshError`, `appendError`,
  `isEmpty`; a retry after an error is `paging.retry()`. Every list shows all of them. A failed next page
  (`appendError`) is a line with "Try again" at the end of the list: without it the list looks finished.
- Photos and covers are one mosaic from edge to edge of the window: a `photoGrid.spacing` gap both ways, no rounding and
  side margins. It has no empty space: an incomplete row of tiles divides the whole width. Only text keeps paddings: the
  grid header is `Modifier.mosaicHeaderPadding(contentPadding)`, a grid of cards with text is `isEdgeToEdge = false`.
  A header made of a photo starts at the top edge of the window, under the floating search or button:
  `HeaderPhotoGrid(isHeaderEdgeToEdge = true)` (references: `FeedHome`, `ProfileHeader`). Text over a photo is on the
  `gradient.blackOverlayGradient` gradient or on a `GlassLevel.Floating` panel. Mosaic tiles are `CoverTile` (a
  cover with any text on it), `CollectionCard`, `PhotoColorTile` (`core:presentation`), their sizes are `size.showcase`.
- Tiles over a feed do not scroll sideways: people do not expect it and miss what is past the edge
  ([NN/g](https://www.nngroup.com/articles/horizontal-scrolling/)). A short set is shown whole, what does not fit goes
  to the next row (`ColorTiles`). A longer one is one row with a last tile that unfolds the rest in place (`TopicRows`),
  an endless one has a tile that leads to its tab (`CollectionTiles`): several rows at once would push the photos of the
  feed too far down. The tile that unfolds keeps its place, so that the next press folds back.
- A photo list is `PagingPhotoGrid` (all states inside). For a grid with a header use `HeaderPhotoGrid` from
  `core:presentation`: the header stays the same element while the list under it is loading, empty or replaced; cards
  are added by `photoItems`, `collectionItems` and `statusItems` (references: `feature:profile`, `feature:topics`).
- The filters of a photo list are `PhotoFilterChips` chips in the header, they act at once. Do not put a filter where it
  disappears together with an empty list: the choice could not be undone. Many filters (search) are a sheet with a
  draft and an "Apply" button.
- A list refresh error: while there are no items, `ErrorContentLayout` in place of the list (`PagingPhotoGrid` does it
  itself); over shown items the list stays, and the failure goes to a snackbar with "Try again": the screen
  sends its `UiEvent.RefreshFailed` (`code/presentation.md` § Action failure).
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