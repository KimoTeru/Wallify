# Resources: strings, icons, pictures

Where strings, icons and images live and how to get them.

Related: `setup/gradle-conventions.md` § Compose Resources, `design/foundations.md`.

## Strings

1. All resources of the project (strings, fonts, pictures) are in one module, `core:resources`,
   `src/commonMain/composeResources/`. Other modules have no `composeResources` folder.
2. All strings are one file per language: `values/strings.xml` (English, the default language). Inside, it is split by
   comment sections into areas (`Common`, `Errors`, `Legal`, `Permissions`); a new area is a new section at the end,
   not a new file. This way another language is exactly one file with the same set of keys.
3. A key is `snake_case` with an area prefix, by meaning and not by text: `error_dialog_title`,
   `permission_allow_access`. Keys are shared across the whole project and must not repeat. Every string has an English
   comment with context (where it is shown, what goes into the placeholder).
4. Access is the public `Res` from `org.kimoteru.wallify.core.resources.generated.resources`:
   `stringResource(Res.string.error_dialog_title)`. A module that needs resources depends on `core:resources`
   (features get it from `wallify.feature`).
5. There are no strings in `Logic` and repositories: data and codes arrive there, Ui does the translation.
   The exception is the shared snackbar: the root draws it, so the logic takes `getString` itself and passes it to
   `NotifierManager` (the failure text of an action by error type is `ResponseError.errorMessage()` from
   `core:presentation`, `error_no_internet` while there is no network). The text of an action's own status is a
   `StringResource` in the `XxxApiError` enum (`code/presentation.md` § Action failure), `handleResponse` takes the
   string from it.
   A string is read from the file on first display, on the main thread, so `RootGraphLogic` reads all strings in the
   background in advance (`loadStrings`), again after every change of the language (§ Language). For the same reason UI
   files have no top-level `Regex`: the first one in the app costs Android tens of milliseconds.
6. A string with a substitution is `%1$s`, `%2$s` in XML and `stringResource(Res.string.name, arg1, arg2)`; do not
   glue text from parts in code (word order depends on the language).
7. The app name for Android (manifest, launcher) is `androidApp/src/main/res/values/strings.xml` (`app_name`);
   screens use `Res.string.app_name`.
8. There are no literals like `Text("…")`, `title = "…"` in composables. The only exception is technical labels
   (`label` of animations, icon names).
9. A new language: a `values-<code>/` folder next to `values/` (`values-ru/strings.xml`, `values-de/strings.xml`) with
   the same set of keys, in the same order and with the same sections; carry the context comments over as they are. A
   key missing from the translation falls back to English. If you added a string to `values/strings.xml`, add it to all
   languages. Regional variants are `values-pt-rBR/`. The user chooses the interface language (the "Language" section
   below).

## Icons

- Simple icons are an `ImageVector` drawn in code, all in one file, `theme/icon/Icons.kt` of `core:design-system`: a
  path in a 24×24 viewport, black fill, `tint` sets the color. A new icon is a new `val` in `AppIcons` and its `IconXxx`
  function in the same file. `tint` is by default a color of the theme (`AppTheme.color.text.title`). The call of
  `AppIcon` opens its parentheses, an argument per line.
- A screen draws an icon only by its function: `IconClose(tint = …)`, another size is `Modifier.size(…)`.
  `AppIcons` is `internal`, nothing outside the design system names it.
- A component takes an icon as a slot without parameters, `icon: @Composable () -> Unit`, not as an `ImageVector`, and
  only calls it, `icon()`: no size, no color, no wrapper and no `CompositionLocal`. What the icon looks like is written
  where it is passed: `GlassIconButton(icon = { IconClose() }, …)`. The icon of a full `Solid` button is
  `appColor.text.reversed`.
- A chip with an icon and a `GlassOption` take their whole content: the icon and the `Text` stand side by side, and one
  `val contentColor = animateColor(if (isSelected) appColor.text.reversed else appColor.text.common)` is the color of
  both. A chip without an icon is `GlassChip(text = …)`.
- Two looks of one icon are a flag of its function, `IconDownload(isDone = isDone)`, not
  `if (isDone) IconCheck() else IconDownload()`: for Compose the second one is two icons, and the change plays no motion.
- Take the icon path from Material Symbols (24 px, Filled) as an SVG path string (`icon("Name", "M…")`); complex
  multicolor vectors are XML in `composeResources/drawable`.
- An icon moves by itself: it plays its motion when the element around it is pressed (`debouncedClickable`), when the
  cursor hovers over it or when its look is changed. You write nothing for this on the screen. A state that a press
  cannot express is `Modifier.iconState` of the control: `isActive` (the selected tab, a field in focus) and
  `isLooping` (work is in progress).
- The motion of an icon is written in the icon itself, `icon("Name", "M…", "M…", motion = turn())`, there is no list of
  motions beside the icons. It follows the meaning: an arrow drops, a lid opens. The ready ones are in
  `ui/icon/IconMotion.kt` (`turn`, `swing`, `squash`, `narrow`), one of its own is `IconMotion { part, moment -> … }`,
  where the parts are the paths in the order they are written. The motion starts and ends in the drawn look
  (`IconMotionTest` checks every icon), otherwise the icon jumps. Without `motion` the icon gives way like a button.
  Do not use Material `Icon` directly: it stands still.
- The app font (Plus Jakarta Sans, four faces) is in `composeResources/font`; `rememberAppFontFamily()` from
  `core:design-system` assembles it into a `FontFamily`, screens do not choose the font.
- An icon that is not referenced anywhere does not stay in the project.
- The app icon is not an `AppIcons` item. The mark is a W of four colored ribbons on an almost black background.
  Geometry and colors are the same in `androidApp/.../res/drawable/ic_launcher_*`, in the system splash
  `drawable-v31/ic_splash.xml` and in `SplashMark` (`feature:splash`, colors are `AppTheme.gradient.mark`): change them
  together. On Desktop the raster is in `desktopApp/src/main/resources/icons`: `icon.png` for the window and the Dock,
  `icon.icns` and `icon.ico` for the built app. Do not put it into the title of your own window.
- There is one splash. On Android 12+ the system shows it: the animated `ic_splash`, and `keepSplashUntilContent` lets
  the animation finish and waits for the content of the first screen (`ReportContentShown`: in the feed it is the photo
  of the day), but no longer than 10 s (`CONTENT_WAIT_MILLIS`): a request failure ends the waiting by itself, the
  limit is for a hung request. The mark is visible on any launch (`icon_preferred`, Android 13+), and the background
  is in the theme chosen in the app (`keepSplashTheme`): from the second launch, the app itself asks the system for
  this. The `feature:splash` screen is empty there and gives way at once (`SystemFeatures.hasSystemSplash`). On Desktop
  and old Android it draws the mark itself: first to the end (`SplashUi`), then the same drawing lies over the first
  screen while that one loads (`SplashCover`). We do not take the `core-splashscreen` library: below Android 12 it shows
  a still icon.

## Images

- Images from the network are Coil (`AsyncImage`); local raster ones are `composeResources/drawable`,
  `painterResource`.
- Size and shape are the `AppTheme.size` / `AppTheme.corner` tokens, not numbers in the layout.

## Language

The app's languages are `SupportedLanguages` (`core:model`): English and Russian. The user chooses one of them in the
settings; the choice is in `UserSettings.languageTag` (English by default, there is no "system language" option). The
root puts it into `UiState.languageTag`, the apps pass it to `AppTheme(languageTag)`, which wraps `RootGraphUi`:
strings are read in the chosen language and change at once. The language changes by recomposition, not by
recreation: `AppTheme` sets the default locale and provides the static `LocalAppLocale` (`ui/locale`), and the whole
tree rereads the strings with its state kept. We do not use `key(language)` from the JetBrains docs: it builds the
content anew, and the interface jumps (the scroll and the screens' state are lost). `getString` of a logic reads the
default locale too, so `RootGraphLogic` sets it (`setAppLocale` of `core:platform`) as soon as the settings give the
language, before it loads the strings, and does not wait for the theme to draw. The chosen language also goes into
the `Accept-Language` header and into the `lang` parameter of photo search (we do not send English). The language
names are list data (`AppLanguage.name`, in the language itself), they are not in `strings.xml`. A new language is an
entry in `SupportedLanguages` and `values-<code>/strings.xml` (rule 9).