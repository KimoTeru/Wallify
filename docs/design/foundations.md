# Дизайн-система: токены и компоненты

Как верстать экраны. Модуль — `core:design-system`; всё, что нужно экрану, доступно через `AppTheme`.

Related: `code/presentation.md`, `code/resources.md`.

## Токены

Приложение оборачивается в `AppTheme { … }` (тёмная и светлая схемы выбираются по системной теме). Внутри значения
читаются через объект `AppTheme`:

| Токен | Что |
|---|---|
| `AppTheme.color` | Цвета: `basic` (primary, background, error, white, black, dark, transparent, card, button), `text` (title, subtitle, common, fieldType, fieldHint, reversed, onReversed), `icons` (care, nav), `glass` (слои стекла) |
| `AppTheme.typography` | Стили `h1`…`h8` и `caps` (микро-подписи, текст пишем `.uppercase()`), у каждого `regular`, `medium`, `semiBold`, `bold`; шрифт — Plus Jakarta Sans из `core:resources` |
| `AppTheme.padding`, `corner`, `alpha`, `borderWidth`, `elevation`, `blur`, `scale`, `durationAnim`, `zIndex` | Универсальные шкалы: отступы, скругления, прозрачности, обводки, тени, размытие, масштабы, длительности анимаций, слои |
| `AppTheme.size` | Размеры: шкала иконок и размеры конкретных компонентов (переключатель, чекбокс, разделитель, индикаторы, шторка) |
| `AppTheme.gradient` | Градиенты общего назначения (затемнение под текстом) |
| `AppTheme.ratio` | Узкие пропорции: доля ширины карточки и соотношения сторон изображений |

Два вида токенов:

- **Универсальные шкалы** (`padding`, `corner`, `alpha`, `borderWidth`, `elevation`, `blur`, `scale`, `durationAnim`,
  `zIndex`, шкала иконок) хранятся полностью, даже если часть значений пока не используется: это словарь проекта.
- **Узкие токены** — под конкретный экран или компонент (`ratio`, размеры компонента в `AppSizes`, специальные цвета и
  градиенты). Добавляются вместе с первым использованием и убираются, когда использование исчезло. У каждой группы
  узких токенов рядом лежит KDoc с примером (образец — `AppRatios`).

Пример узкого токена:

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

## Выбор темы

Тема — «Ночь» и «День» палитры Crystalline; пользователь выбирает `ThemeMode` (`System` / `Night` / `Day`) в
настройках, значение лежит в `UserSettings.themeMode`. `RootGraphLogic` подписан на него и кладёт в состояние корня;
платформенные приложения читают `rootComponent.getUiState()` и оборачивают `RootGraphUi` в `AppTheme`,
сами `ThemeMode` не знают. `AppTheme` — единственный глобальный провайдер: приложения передают в него схему
(`isDarkTheme()` из `ThemeModeUi.kt`), язык и выбор пользователя на всё приложение (`LocalPhotoGridMode`,
`LocalPhotoGridColumns`, `LocalWindowTypeOverride`, `LocalRefreshRequests`) из `UiState` корня. Новый local на всё
приложение — параметр `AppTheme` и строка в его `CompositionLocalProvider`, а не ещё один провайдер ниже по дереву;
вложенные провайдеры — только для части дерева (`LightAppTheme` / `DarkAppTheme`, `BlurHost`,
`LocalNavigationPadding`). Значения состояния корня приложения берут из `UiState` напрямую: расширения-геттеры на
компоненте (`RootGraphComponent.xxx() = getUiState().xxx`) не заводим, вычисление над экранным enum — функция в файле `XxxUi`.
Android-приложение дополнительно переключает цвет значков системных панелей (`enableEdgeToEdge` в `MainActivity`),
потому что тема приложения может отличаться от системной.

## Нет сети

Отсутствие сети — состояние, а не событие, поэтому его не показываем модальным окном (так в Material и в гайдах по
офлайну): снекбар `error_no_internet` держит `RootGraphLogic`, пока сети нет. Модальных окон у сбоев нет вообще.
Сбой с контентом на экране — снекбар с «Повторить», без контента — лейаут ошибки на весь контент фичи
(`code/presentation.md` § Ошибка действия).

1. Без контента — `ErrorContentLayout(error, onRetry)` (`ui/layout`): заголовок и описание из
   `networkErrorTitle(error)` / `networkErrorDescription(error)` (`ui/network`) и кнопка «Повторить». Заголовок по
   `ResponseErrorType`, описание с HTTP-кодом («Ошибка 404: …»), ошибка без кода — сетевой сбой. Строки типов —
   `title` / `description` экранного `ResponseErrorTypeUi` (`ui/network`, `toPresentation()`), своих строк ошибок
   экраны не заводят. Ошибка списка — `refreshError?.responseError`. Пустой список — `ContentMessageLayout(title)`, то
   же оформление без кнопки; третьего варианта не верстаем.
2. С контентом — `GlassSnackbar` корня с текстом `ResponseErrorTypeUi.description` и «Повторить» (`handleResponse`,
   `showErrorWithRetry`, `RefreshErrorEffect`). Лимит запросов — тот же снекбар без кнопки. Обычные сообщения
   (`showShort` / `showLong`, «нет интернета») рисует тот же `GlassSnackbar` без кнопки: вид снекбара в проекте один.
3. Состояние сети знает только корень (как `NiaAppState.isOffline` в Now in Android): `RootGraphLogic` держит снекбар
   «нет интернета» и, пока сети нет, не показывает снекбары экранов. В экраны сеть не передаём — ни local'ом, ни
   параметром, фичи на `ConnectivityRepository` не подписываются. Загрузку без контента повторяет пользователь
   кнопкой «Повторить».

## Заголовок окна Desktop

Заголовок окна красим под тему, а не оставляем системно-серым. На macOS заголовок прозрачный
(`apple.awt.transparentTitleBar`, `apple.awt.fullWindowContent`), текст заголовка скрыт
(`apple.awt.windowTitleVisible`), приложение рисуется под ним и начинается с отступа
`AppTheme.size.window.titleBarHeight`. Светлые или тёмные кнопки окна задаёт `apple.awt.windowAppearance` по схеме
темы. На Windows и Linux окно без системной рамки (`undecorated`): `WindowFrame` в `desktopApp` рисует свой
заголовок с кнопками (свернуть, развернуть или восстановить, закрыть), перетаскивание и разворот двойным кликом, а
края и углы окна для изменения размера (`resizeEdge`, `resizeCorner`) рисуют невидимые полосы, потому что у окна без
рамки своих краёв нет. Размеры берём из `AppTheme.size.window`, платформу определяет `desktopApp/AppWindow.kt`.

## Стекло

Вид интерфейса — «кристаллическое стекло»: полупрозрачные слои на глубоком фоне, волосяная рамка со светлым верхом,
крупные скругления. Цвета слоёв — `AppTheme.color.glass`. Скругление, которого нет шагом шкалы, складываем из
`AppTheme.corner`: карточки — `large + smallSpecial`, шторки — `large + small`, диалоги — `large + medium`, поля —
`medium`; капсулы — `CircleShape`.

| Что | Как |
|---|---|
| Поверхность | `Modifier.glassSurface(level, shape, edges)`; `GlassLevel`: `Sub` (утопленные панели), `Standard` (карточки), `Elevated` (приподнятые элементы), `Floating` (кнопки, чипы и поиск поверх фото; плотный полупрозрачный тон без своего блюра), `Frosted` (тот же тон над размытым контентом: только топбар, док и рейл), `Solid` (шторки и диалоги, непрозрачные). Линия — `edges` (`GlassEdge`, по умолчанию все стороны и по форме); выбранные стороны рисуются прямыми, `ScrollGlassBar` оставляет только низ. Контейнер с содержимым — `GlassCard` |
| Кнопки | `GlassButton` (`Glass`, `Solid` для главного действия, `Ghost`), `GlassIconButton` |
| Выбор | `GlassChip` (выбранный — залитый), `GlassSegmentedControl` |
| Поиск | `GlassSearchField`: отправка клавишей поиска, крестик очистки |
| Ввод в форме | `GlassTextField`: подпись над полем, утопленная панель (`GlassLevel.Sub`); `maxLines > 1` — многострочное поле. Форма лежит в `GlassOverlay` |
| Навигация | `GlassDock` (телефон), `GlassRail` (планшет), `GlassDrawer` (большое окно); пункты — `GlassNavItem` |
| Снекбар | `GlassSnackbar(message, actionLabel, onAction)`: непрозрачное стекло (`GlassLevel.Solid`, над корнем блюра нет), не шире `dialogMaxWidth`, кнопка — `GlassButton` `Solid`. Экраны его не вызывают: рисует только `NotifierManagerUi` корня (`code/presentation.md` § Общие блоки) |
| Шторка / диалог | `GlassOverlay(isSheet, onDismiss) { close -> … }`: шторка на `Compact`, диалог на остальных. Экран кладёт её в `ScreenOverlay { … }`: `BlurHost` экрана корня рисует её над всем экраном, доком тоже, и размывает всё под ней. Стекло шторки уходит под системную панель, содержимое остаётся выше неё, нижняя линия выключена |
| Прячущийся док | `rememberHideOnScrollConnection(isVisible, onVisibilityChange)`: видимость лежит в `UiState` хоста навигации (`isNavigationVisible`), меняется событием `ChangeNavigationVisibility`; connection своего состояния не имеет и только сообщает о смене значения (не на каждом кадре). Хост вешает `nestedScroll` на контейнер своих экранов, прокрутка любого списка доходит до него сама; док скрывается при прокрутке вниз и возвращается при прокрутке вверх, переключение вкладки его возвращает, топбар экрана остаётся. Экраны про навигацию ничего не знают |
| Цифры | `GlassStat` (значение и подпись), `Sparkline` (график ряда без осей), `ShareBar` (полоса доли 0…1), `BarChart` (столбцы ряда от максимума, подсвечен последний, подписи краёв и максимума параметрами, для доступности — один `contentDescription`) |
| Фото | `PhotoCard` (карточка с автором), `PhotoGridLayout` (колонки по ширине окна), `PagingPhotoGrid<T>` (постраничная сетка со всеми состояниями), `UserAvatar`; компоновку (`PhotoGridMode`: мозаика, сетка, список) и число колонок берут из `LocalPhotoGridMode` и `LocalPhotoGridColumns`, их задаёт корень по настройкам пользователя — экран их не выбирает; выбор компоновки рисует `PhotoLayoutCard` (миниатюра раскладки вместо текстового переключателя). Выбор пользователя действует на ленту; «Кураторские», «Случайные» и профиль всегда показывают сетку одинаковых карточек: передают `mode = PhotoGridMode.Grid` в `PagingPhotoGrid` / `PhotoGridLayout` / `PhotoGridShimmer` и в `PhotoCard` / `PhotoCardPlaceholder` (по умолчанию `mode` — значение корня), local заново не провайдят |

Правила:

1. Док, рейл и drawer рисует только навигация вкладок (`feature:main`). Она кладёт в `LocalNavigationPadding`
   место, занятое плавающим элементом; экран берёт отступы через `rememberScreenPadding()` (`header`, `list(gap)`,
   `full`), чтобы список уходил под док, а не заканчивался над ним, и не считает системные панели и вырез камеры сам.
   Начальный край с вырезом входит в `LocalNavigationPadding`, конечный добавляет `rememberScreenPadding()`: `start` и
   `end` бывают разными, `PaddingValues(horizontal = screenPadding.start)` не пишем.
   Горизонтальный край контента, дока и рейла — `AppTheme.padding.medium` (16 dp). Промежуток между колонками
   сетки фото — тот же.
2. Панели навигации поверх списка — топбар (`ScrollGlassBar`), док и рейл — `GlassLevel.Frosted`: матовое стекло,
   под ними размыт контент экрана (§ Блюр). Кнопки, чипы и поиск поверх списка или фото (в том числе внутри топбара,
   «назад» на фото) — `GlassLevel.Floating` (у `GlassButton`, `GlassChip`, `GlassIconButton` это параметр `level`):
   тот же плотный тон `glass.dock` без своего блюра. Каждый эффект над прокручиваемым списком пересчитывается на
   каждом кадре, поэтому блюр только у этих трёх панелей, а не у каждого элемента.
   Шапки и формы на широком окне не растягиваем: ограничиваем `AppTheme.size.panel.contentMaxWidth` и центрируем
   (образец — `ProfileHeader`).
   Список, над которым плавает панель (заголовок, чипы, поиск), начинается под ней и уходит под неё при прокрутке:
   ленту, настройки, детальное фото, подборки и случайные собираем через один `FloatingBarScreen(scrolledPx, bar)`:
   экран кладёт в `bar` свой заголовок или кнопку и передаёт, насколько прокручен список, лямбдой
   (`{ scroll.value }` или `{ gridState.scrolledPx() }`). Значение прокрутки в композиции не читаем: оно меняется на
   каждом кадре, и весь экран перекомпоновывался бы на каждый пиксель; `ScrollGlassBar` читает лямбду только при
   отрисовке (`graphicsLayer`). Фон — `ScrollGlassBar`: до прокрутки его нет совсем (стекло и блюр создаются, когда
   список сдвинулся), по мере скролла на высоту панели доходит до того же матового стекла, что у дока, с линией
   только по нижнему краю. Контент `FloatingBarScreen` сам помечает источником блюра. Док прячется при прокрутке
   вниз, топбар остаётся. Прятать навигацию экран не заботится: это делает `nestedScroll` хоста вкладок; профиль
   только помечает свою сетку `blurSource()`.
   На широком окне шапка деталей фото от прокрутки инспектора не проявляется: она лежит над фото, а не над ним.
   Размер одного элемента, от которого зависит раскладка другого (высота топбара — отступ списка), не храним в
   состоянии из `onSizeChanged`: он приходит на кадр позже, первый кадр экрана раскладывается без него, и экран
   прыгает при каждом открытии. Такой размер меряем в том же проходе — `SubcomposeLayout`, как `Scaffold`
   (`FloatingBarScreen` делает так). Размер, нужный только для отрисовки, берём в `graphicsLayer` / `drawBehind`
   (`size`).
3. Цвет основной кнопки и текст на ней — `basic.button.primary` и `text.reversed`: на ночной схеме кнопка белая, на дневной
   тёмная, поэтому белый или чёрный текст на ней не пишем.
4. Диалог и шторка не растягиваем на всё окно: диалог — не шире `AppTheme.size.panel.dialogMaxWidth` (560 dp), шторка —
   `sheetMaxWidth` (640 dp), на широком окне они по центру (так в Material 3). Новый диалог или шторка берут эти
   токены, а не `fillMaxWidth()`.
5. Цвет, которого нет в токенах (например, цвет фильтра по цвету фото), экран сам не вводит: нет токена — нет цветового
   пятна, используем текст.

## Адаптивность

Экран подстраивается под размер окна (телефон, планшет, окно десктопа) библиотеками Material 3 Adaptive от Google, портом
JetBrains для Compose Multiplatform. Они подключены в `core:design-system` как `api`, версия одна в каталоге
(`material3Adaptive`):

| Артефакт | Для чего |
|---|---|
| `adaptive` | `currentWindowAdaptiveInfo()`: класс размера окна и положение складки |
| `adaptive-layout` | Готовые раскладки: `ListDetailPaneScaffold`, `SupportingPaneScaffold` |
| `adaptive-navigation` | Навигатор по панелям для этих раскладок |
| `material3-adaptive-navigation-suite` | `NavigationSuiteScaffold`: нижняя панель, рейл или drawer по размеру окна |

Для простого ветвления есть `rememberWindowType()` (`Compact` / `Medium` / `Expanded`) из `ui/adaptive`. Выбор компоновки
показываем только там, где устройство может достичь `Expanded` (`rememberCanUseExpandedLayout()`: Desktop всегда,
Android — от ширины планшета, телефон нет). Пользователь
может принудительно выбрать компоновку экрана в настройках (`ScreenLayout`): корень кладёт её в
`LocalWindowTypeOverride`, а `rememberWindowType()` её учитывает — поэтому ветвим только через него, не читая размер
окна напрямую. Окно Desktop при смене выбора (но не при запуске) само принимает типичную ширину этой компоновки
(`AppTheme.size.window`): приложение берёт из `UiState` корня `screenLayout.windowType` и `isSettingsLoaded`. Там же
минимальные ширина и высота окна (`minWidth`, `minHeight`): окно Desktop нельзя ужать меньше. При принудительных
Medium и Expanded минимальная ширина растёт до `mediumMinWidth` и `expandedMinWidth`: навигации (рейлу, drawer) нужно
место, иначе содержимое экранов сжимается до нескольких символов в строке. Сырые
`WindowSizeClass` и числа ширины в экранах не пишем: нужна новая граница — расширяем `WindowType`.
Drawer и рейл стоят у начала окна и отступают от выреза камеры (`WindowInsets.safeDrawing`, сторона Start):
в горизонтальном положении камера на том краю, где в вертикальном была строка состояния. Короткое окно
(высота ниже средней границы, `rememberIsShortWindow()`) держит шапку в один компактный ряд: крупный
заголовок и второй ряд туда не помещаются.

## Изображения фото

Качество картинок выбирает пользователь: три выбора в `UserSettings` (`listImageQuality`, `detailImageQuality`,
`downloadImageQuality`). `ImageQuality.Original` — только для скачивания: на экране это огромный файл без видимой
разницы. Адрес по качеству — одна функция `PhotoUrls.forQuality(quality)` из `core:presentation` (`photo`); поля
`urls.regular` и другие в экранах не читаем.

1. Качество — данные экрана, а не окружение дерева: `Logic` экрана берёт его из `ObserveUserSettingsUseCase` и сама
   выбирает адреса (`forQuality`). `CompositionLocal` для него не заводим: он для того, что может понадобиться
   любому потомку (тема, раскладка сетки), а качество нужно нескольким экранам и делает их зависимости неявными
   ([CompositionLocal](https://developer.android.com/develop/ui/compose/compositionlocal)).
   Ui получает готовую модель и `forQuality`, разбор цвета, пропорции и инициалы не считает:
   - карточка списка — `PhotoCardUi` (`core:presentation`, `photo.toCardUi(imageUrl, lowImageUrl, withAuthor)`): логика
     отдаёт `Flow<PagingData<PhotoCardUi>>`, качество присоединяет `combine` после `cachedIn` (`PagingData` из
     `cachedIn` можно собирать повторно, из `Pager` — нет), Ui рисует `PhotoCard(card = card, onClick)`;
   - аватар — `AvatarUi` (`user.toAvatarUi(imageUrl)` с картинкой нужного размера), Ui — `UserAvatar(avatar = …)`;
   - картинка одного экрана (адреса, цвет `colorArgb`, пропорции) и строки вроде `@jane • Oslo` (`handle()`,
     `profileSubtitle()`) — поля `UiState`, которые логика пересобирает вместе с данными и качеством.
   Компоненты дизайн-системы (`PhotoCard`, `UserAvatar`, `ProgressiveAsyncImage`) принимают готовые значения
   (`aspectRatio`, `colorArgb` / `color`, `initials`): разбор строк и `remember` по данным в них нет.
2. Фото показываем `ProgressiveAsyncImage` (`ui/image`; `PhotoCard` уже делает это): цвет фото, затем самая маленькая
   версия (`ImageQuality.Low`), затем выбранная проявляется поверх, и маленькая уходит из композиции — карточка
   не держит две картинки. Маленькая не грузится, если совпадает с выбранной или выбранная уже в памяти Coil. На экране
   фото `placeholderKey` — адрес той же картинки из списка
   ([Coil recipes](https://coil-kt.github.io/coil/recipes)).
3. Размер картинки Coil берёт у вида; `Size.ORIGINAL` и `size(...)` в запросах не задаём.

## Блюр

Матовое стекло панелей и размытый фон вместо затемнения под диалогами и шторками делает библиотека Haze (`haze` и
`haze-blur`, одна версия в каталоге). Весь код блюра живёт в `core:design-system/.../ui/blur`; вне этого пакета
`hazeSource`, `hazeBlur` и `rememberHazeState` не используем.

| Что | Для чего |
|---|---|
| `BlurHost` | Состояние блюра и место для оверлеев экрана. По одному на каждый экран корневого стека (`RootGraphUi`): `ScreenOverlay` экрана рисуется здесь, над всем экраном, доком тоже. Сам хост не источник. Хост у каждого экрана свой, иначе при переходе шторка уходящего экрана размывала бы приходящий |
| `Modifier.blurSource()` | Помечает контент экрана под панелями: список или колонку. `FloatingBarScreen` делает это сам, профиль — у своей сетки |
| `GlassLevel.Frosted` | Матовое стекло топбара, дока и рейла (`frostedBackdrop` внутри `glassSurface`) |
| `Modifier.blurBackdrop(level, alpha)` | Рисует размытую копию экрана под оверлеем. `alpha` 0…1 для появления и исчезновения |
| `BlurLevel` | `Small` / `Medium` / `Large`, значения берутся из `AppTheme.blur` |

Правила:

1. Размываем четыре вещи: топбар, док (рейл на планшете), фон диалога и фон шторки. Карточки, плашки, чипы и кнопки
   своего блюра не имеют: у них тон `GlassLevel.Floating` (§ Стекло).
2. Источник и эффект — соседи, а не предок и потомок: эффект внутри источника его не видит (Haze рисует из
   источников-предков только те, у кого `zIndex` ниже). Поэтому источник — контент под панелями, а не весь экран:
   топбар — сосед контента в `FloatingBarScreen`, док — сосед экранов вкладок в `MainGraphUi`, оверлеи — в
   `BlurHost` над всем. Оверлей экрана идёт через `ScreenOverlay { … }`, а не рисуется внутри экрана. Источник один
   на экран, вложенных нет.
   Источник размывается без прозрачности и трансформаций слоёв вокруг него (`graphicsLayer`, анимация перехода):
   экраны, которые могут быть под одной панелью одновременно, не анимируем переходом между ними. Поэтому вкладки
   под доком переключаются без анимации (`code/navigation.md` § Анимации), иначе блюр дока показывает уходящую
   вкладку до конца перехода ([Haze #1368](https://github.com/chrisbanes/haze/issues/1368)).
3. Затемнение скримом `Color.Black.copy(alpha = …)` под диалогом или шторкой не пишем: используем `blurBackdrop`.
4. Силу блюра выбираем уровнем `BlurLevel`, радиусы и цвета подкраски в экранах не пишем. Новый вид — новый уровень в
   `ui/blur`.
5. Без `BlurHost` (превью, тесты) и там, где платформа не умеет блюр (Android 11 и ниже), `blurBackdrop` сам рисует
   полупрозрачный тёмный скрим.
6. Стиль блюра задаётся только в `ui/blur` (`frostedBackdrop`, `blurBackdrop`): непрозрачная подложка цвета фона
   (`backgroundColor`), без шума (`noiseFactor(0f)`), тон поверх. Подложка нужна, потому что источник блюра лежит
   над фоном экрана: без неё размытая копия полупрозрачна, а резкий контент просвечивает «призраком».
7. Производительность ([Haze performance](https://chrisbanes.github.io/haze/latest/performance/)):
   - Значение прокрутки в композиции не читаем (§ Стекло, правило 2): перекомпоновка экрана на каждом кадре стоит
     дороже любого блюра.
   - Стекло панелей — `HazePerformanceMode.Performance`: панель перерисовывается на каждом кадре прокрутки, а при её
     радиусе разницы с `Balanced` не видно. Оверлеи остаются на режиме по умолчанию: они над неподвижным экраном.
   - Источник — `HazeInputSharing.Auto`: топбар и док читают один прокручиваемый источник, и Android рендерит его
     один раз на оба эффекта, а не по разу на каждый. На Desktop `Auto` ведёт себя как `Never` (там общий рендер не
     переиспользуется и стоил бы дороже). API экспериментальный (`ExperimentalHazeApi`), opt-in только в `ui/blur`.
   - Эффект существует, только пока поверхность видна: стекло топбара создаётся, когда список сдвинулся, док убирает
     `AnimatedVisibility`, оверлей создаётся условно (`if (…) ScreenOverlay { … }`). Источник без эффектов слой не
     пишет и ничего не стоит.
   - Блюр только на нескольких небольших панелях: площадь эффекта — главный множитель цены.
   - Прогрессивный блюр не используем: для затухания эффекта берём `mask` или `alpha`.

Пример шторки экрана:

```kotlin
if (uiState.isFiltersVisible) {
    ScreenOverlay {
        GlassOverlay(
            isSheet = isSheet,
            onDismiss = { obtainEvent(UiEvent.HideFilters) }
        ) { close ->
            // содержимое шторки
        }
    }
}
```

## Правила

1. В экранах нет `Color(0x…)`, `TextStyle(fontSize = …)`, `FontWeight`, голых `N.dp` и `N.sp`. Нужного значения нет в
   токенах — добавляем токен в `design-system/.../theme/compositions` (одно место для всех экранов), а не локальную
   константу. Скругление, которое складывается из шагов `AppTheme.corner`, новым именем не заводим: пишем сумму
   (`large + small`).
2. **Прямой `AppTheme.…` — только в значениях параметров по умолчанию в сигнатуре composable** (там локальных
   переменных ещё нет): `titleStyle: TextStyle = AppTheme.typography.h5.semiBold`. В теле composable токены берём
   полным вариантом через локальные `val` в начале функции и пишем по ним:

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

   Имена локальных значений: `appColor`, `appTypography`, `appPadding`, `appCorner`, `appSize`, `appAlpha`,
   `appElevation`; брать только те, что нужны. `@Preview` исключение: он не имеет других значений и может писать
   `AppTheme.color…` напрямую. Изменение цвета стиля — `withColor`, прозрачности цвета — `withAlpha`
   (`AppThemeExt.kt`).
3. Кратные отступы — расширения `Dp` (`half`, `times2`, …) из `designsystem.extensions`, а не пересчёт руками.
4. Готовый компонент есть — используем его, а не верстаем заново (список ниже). Нет подходящего — новый компонент
   добавляется в `design-system/.../ui/<name>/` без бизнес-логики: данные и лямбды на входе.
5. Модификатор — первый параметр composable: `modifier: Modifier = Modifier`, применяется к корневому элементу;
   обязательные параметры идут после него и вызываются по имени.
6. Клики по кнопкам и карточкам — `debouncedClickable` (защита от двойных нажатий), а не `clickable`.
   Нажимаемый элемент сообщает программе чтения с экрана роль (`role = Role.Button`, вкладка навигации — `Role.Tab`,
   вариант выбора — `Role.RadioButton`), выбираемый — ещё и `semantics { selected = … }`. У кнопки без текста есть
   `contentDescription` из ресурсов (`GlassIconButton` требует его параметром), у иконки рядом с текстом — `null`.
   Область нажатия кнопки-иконки — `AppTheme.size.control.iconButton` (48 dp).
7. Анимации включаются флагом темы (`animEnabled`); длительности — `AppTheme.durationAnim`.
8. Модификаторы дизайн-системы — без `composed {}`: он добавляет каждому элементу (каждой карточке сетки) свою
   композицию с `remember` и мешает пропуску ([Custom modifiers](https://developer.android.com/develop/ui/compose/custom-modifiers)).
   Пишем цепочку обычных модификаторов (`debouncedClickable`: `clickable(interactionSource = null,
   indication = ripple())`), а состояние, если нужно, держит composable-владелец. Рисование с объектами
   (`Brush`, `Path`, контур формы) — в `drawWithCache`: объекты строятся один раз на размер, а не на каждом кадре;
   анимированное значение читаем в `onDrawWithContent` (образцы — `ShimmerBox`, `glassSurface`). Объекты, которые
   зависят только от темы (кисть рамки), — `remember` по токенам.

## Готовые компоненты

Что искать в `core:design-system/.../ui/`, прежде чем верстать своё:

- блюр панелей и фона оверлеев (`blur`: `BlurHost`, `blurSource`, `blurBackdrop`; стекло панелей —
  `GlassLevel.Frosted`);
- стеклянные компоненты (`glass`: поверхности, кнопки, чипы, поиск, док / рейл / drawer, оверлей, `GlassStat`,
  `ScreenPadding`), карточка фото и сетка (`photo`), аватар (`avatar`), график (`chart`);
- кнопки (`button`), поля ввода (`edit_text`), переключатели и чекбоксы (`switch`, `checkbox`), табы (`tab_row`),
  выбор значения (`selection`);
- карточки (`card`), разделители (`divider`), бейдж (`badge`), нижняя панель (`bottom_bar`), верхняя панель
  (`top_bar`: `DefaultTopBar`), диалоги (`dialog`: `DefaultDialog`, `DefaultDescriptionDialog`);
- индикаторы и загрузчики (`indicator`, `full_screen_loader`), скелетон-заглушка (`shimmer`: `ShimmerBox`),
  линия обновления списка (`pull_to_refresh`: `RefreshLine`, `rememberRefreshLine`);
- изображения (`image`), иконки (`icon`: `AppIcons`, `iconContainer`), тени (`shadow`), модификаторы и анимации
  (`modifier`, `animation`, `compose`), раскладки (`layout`: ошибка и пустое состояние на весь контент —
  `ErrorContentLayout`, `ContentMessageLayout`);
- снекбар (`glass`: `GlassSnackbar`, рисует только корень), текст ошибки по типу (`network`: `networkErrorTitle`,
  `networkErrorDescription`);
- клики (`click`), тексты с ссылками (`text`), информационные блоки (`info`).

## Списки

- Постраничный список — `collectAsLazyPagingItems()` в Ui и `pagingItemsWithInsert` внутри `LazyColumn` /
  `LazyVerticalStaggeredGrid` (`ui/paging`): ключ элемента — `paging.keyAt(index) { it.id }`, тип — `contentType`
  (элемент и заглушка разными типами: сетка переиспользует узлы карточки для карточки), вставка баннера на
  нужный индекс — `PagingListInsert` / `PagingStaggeredInsert`.
- Состояния списка — расширения `LazyPagingItems`: `isRefreshing`, `isAppending`, `refreshError`, `appendError`,
  `isEmpty`; повтор после ошибки — `paging.retry()`.
- Список фото — `PagingPhotoGrid` (все состояния внутри); если сетке нужен свой заголовок или смешанные элементы,
  берём `PhotoGridLayout` и добавляем `item(span = StaggeredGridItemSpan.FullLine)` (образец — `feature:profile`).
- Ошибка обновления списка: пока элементов нет — `ErrorContentLayout` на месте списка (`PagingPhotoGrid` делает это
  сам); над показанными элементами список остаётся, а сбой идёт в снекбар с «Повторить»: `PagingPhotoGrid` делает это
  сам по параметрам `refreshRetries`, `onRefreshError` и `onRefreshRetried`, свой список подключает
  `RefreshErrorEffect(paging, retryLists, onChange, onRetried)` (`ui/paging`, без собственного состояния) (`code/presentation.md` § Ошибка действия).
  Текст из ресурсов (`stringResource`) вычисляем до лямбды `LazyStaggeredGridScope`: она не composable.
- Пока список грузится, показываем `ShimmerBox`, а не пустой экран.
- Состояние прокрутки сетки — `rememberPhotoGridState(keys…)`: в ключах всё, что заменяет список целиком (тема,
  запрос и фильтры, вкладка, новый набор). Новый список открывается сверху, тот же после поворота — на прежнем месте.
- Обновление списка (фоновое по TTL или pull-to-refresh) заменяет его начало, поэтому после успешного обновления
  прокрученная сетка возвращается наверх: `ScrollToTopOnRefreshEffect(paging, state)` (`ui/paging`). `PagingPhotoGrid`
  подключает его сам, своя сетка — сама. Следит только за обновлением `RemoteMediator` (без него ничего не делает). Ошибка, подгрузка и первый показ
  сохранённого списка не прокручивают.
- `null`-элемент списка из Room рисуем `PhotoCardPlaceholder`, а не пропускаем: элемент нулевой высоты раскладывает
  в видимую область сотни заглушек и тянет загрузку всего списка. `PagingPhotoGrid` делает это сам.
- Список с данными бэкенда обновляется жестом pull-to-refresh, а обновление показывает линия `RefreshLine`
  (`ui/pull_to_refresh`): первый элемент сетки (тонкая скруглённая полоса с бегущим бликом цвета `basic.primary`), его
  высота растёт вместе с жестом, остаётся пока идёт любое обновление (ручное или по возрасту списка) и сворачивается,
  когда оно закончилось. Жест — свой `NestedScrollConnection` над `PullTracker` (логика без Compose): тач отпускается флингом, у колеса и
  трекпада Desktop нет конца жеста, поэтому там тяга отпускается, когда новая прокрутка не приходит
  `durationAnim.smallExtra` (`isPullReleasedOnIdle`); анимации — `AppTheme.durationAnim`, для
  экранных дикторов у линии описание `common_refreshing`. `PagingPhotoGrid` подключает её сам; в своей сетке
  `PhotoGridLayout(refreshLine = rememberRefreshLine(isRefreshing, onRefresh))`. Линия — всегда первый элемент сетки
  нулевой высоты, поэтому `PhotoGridLayout` с линией уменьшает верхний отступ на шаг сетки (пустой элемент тоже
  получает промежуток после себя, а у ленивого элемента не бывает отрицательной высоты). На Desktop список обновляют и клавиши F5 и Cmd/Ctrl+R: окно создаёт
  `rememberRefreshRequests()`, передаёт в `AppTheme(refreshRequests)` и на клавишах вызывает `request()`; список сам не
  подписывается, подписку держит `rememberRefreshLine`. Без клавиш (Android) параметр `null`.
- Системные отступы и клавиатура — `WindowInsets`, а не константы. Клавиатуру под оверлеем учитывает сам
  `GlassOverlay`: содержимое сжимается до места над ней, поэтому длинная форма внутри прокручивается
  (`weight(1f, fill = false)` и `verticalScroll`). На Android для этого у `MainActivity` стоит `adjustResize`.