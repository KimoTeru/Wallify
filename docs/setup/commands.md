# Проверки и запуск

Что запускаем, в каком порядке и как читаем итог. Какие тесты писать — `code/testing.md`.

Related: `code/testing.md`, `setup/gradle-conventions.md`.

## Кто запускает

Агент сам запускает сборку и тесты. Пользователь просил не собирать — не запускает, проверяет чтением и в отчёте прямо
пишет, что изменение не собиралось. Идущую сборку по просьбе останавливает сразу.

Приложение запускает пользователь; агент смотрит на Desktop через MCP Hot Reload (ниже). Android проверяем на
устройстве или эмуляторе пользователя.

## Проверка чтением

Быстрее сборки и обязательна перед ней:

- Каждый импорт из проекта (`org.kimoteru.wallify.*`) указывает на существующий класс или функцию.
- Модуль, который импортирует класс из другого модуля, имеет `projects.*` на него в `build.gradle.kts` (feature-модули
  получают `common`, `model`, `domain`, `design-system`, `presentation` от плагина `wallify.feature`).
- Типы, которые видны в публичном API модуля, отдаются через `api`, иначе потребитель получит
  `Cannot access class …` (`setup/gradle-conventions.md` § api и implementation).
- Новая зависимость есть в `gradle/libs.versions.toml`, новый модуль — в `settings.gradle.kts` и `graphProjects`.
- Нет ссылок на удалённые классы и ресурсы; ключи строк совпадают в обоих языках.

Код правим только инструментами редактирования файлов. Скрипты для чтения и проверки допустимы, скрипты, которые меняют
код, — нет.

## Команды

```
./gradlew :<module>:jvmTest             # тесты одного модуля
./gradlew allTests                      # тесты всех модулей
./gradlew koverHtmlReport -Pcoverage    # покрытие тестами, отчёт в build/reports/kover/html
./gradlew detekt                        # ошибки Kotlin и Compose, форматирование; несколько секунд
./gradlew :androidApp:lintDebug         # Android Lint приложения и всех модулей
./gradlew :androidApp:assembleDebug     # Android
./gradlew :desktopApp:compileKotlin     # Desktop (macOS и Windows) без запуска
./gradlew :desktopApp:run               # запуск Desktop
./gradlew :desktopApp:hotRun --auto     # Desktop с hot reload
./gradlew checkAll                      # стиль, Lint, все тесты и снимки экранов
./gradlew buildRelease                  # то же, затем release-APK и установщик Desktop для текущей ОС
```

Запуск приложения (`androidApp`, `desktopApp`) Android Studio создаёт сама. Свои команды лежат в `.run/`, в списке
запуска это папка `Gradle` (`folderName`): туда идут только команды, которыми пользуются постоянно.

- `buildRelease` кладёт файлы в `build/release/` только после `checkAll`: упал тест — новой сборки нет, а в папке
  остаётся прежняя. `-PskipTests` собирает без проверок; такую сборку никому не отдаём.

- Во время работы — тесты затронутого модуля, перед сдачей — полный прогон (`code/testing.md` § Прогон перед сдачей).
- Итог берём из строки `BUILD SUCCESSFUL` / `BUILD FAILED` и кода выхода самого Gradle. После `| tail` или `; tail` код
  выхода принадлежит `tail`: сборка, которая не запустилась, выглядит успешной.
- `Unable to locate a Java Runtime` — в `JAVA_HOME` нужен JDK; подходит встроенный в Android Studio
  (`/Applications/Android Studio.app/Contents/jbr/Contents/Home`). Задаём его для своей команды, а не в настройках
  системы.
- Ошибки компиляции правим с первой: остальные часто её следствие.
- После правок сборки нужен Gradle sync в IDE. Если после него Gradle жалуется на модуль, которого нет, проверь
  `settings.gradle.kts` и `.idea/gradle.xml` (`.idea` в git не лежит).
- `allTests` и `buildRelease` — корневые задачи. `buildRelease` собирает release-APK и установщик Desktop и копирует их
  в `build/release/` как `Wallify-<версия>.<apk|dmg|msi|deb>` (задачи `copyReleaseApk` и `copyReleaseInstaller` в
  convention-плагинах приложений). Стандартные выходы AGP и Compose не переносим: их ищет IDE. APK берём из Artifacts
  API (`SingleArtifact.APK`), а не по пути `build/outputs`: AGP сам свяжет копирование со сборкой. Установщик
  собирается только под ОС, на которой запущена задача: DMG на macOS, MSI на Windows, DEB на Linux.
- Для установщика Desktop нужен JDK 19 или новее: он собирается с AppCDS (`AotMode.AppCdsAuto`), при первом закрытии
  приложение пишет архив классов и дальше запускается быстрее. Скорость запуска меряем на втором запуске.

## Статический анализ

**detekt** ищет частые ошибки Kotlin и Compose (Compose Rules) и проверяет форматирование (ktlint, настроен как
`.editorconfig`) по исходникам всего репозитория, без компиляции. Настройка
— корневой `build.gradle.kts` и `config/detekt/detekt.yml`, отчёт — `build/reports/detekt/detekt.html`.

- Новое замечание роняет задачу. Исправляем код; правило выключаем, только если оно спорит с правилом проекта, и
  причину пишем рядом в `detekt.yml`.
- `config/detekt/baseline.xml` — старые замечания. Новых туда не добавляем; исправили старое — убираем его строку.
- Версии detekt и Compose Rules меняем вместе, по таблице совместимости (ссылка в `libs.versions.toml`). Стоит
  альфа 2.0: стабильная 1.23 не читает синтаксис Kotlin 2.4.
- Границы слоёв отдельно не проверяем: фича не зависит от `core:data`, и лишний импорт не скомпилируется.

**Android Lint** ищет ошибки платформы: вызов API новее `minSdk`, лишние ресурсы, чтение анимируемого значения вне
лямбды. Настройка — `AndroidApplicationConventionPlugin`; отчёт — `androidApp/build/reports/lint-results-debug.html`.

- Любое предупреждение роняет задачу. Ложное закрываем `@SuppressLint` на месте, с причиной в комментарии.
- Модули проверяются через приложение и только с плагином `com.android.lint`: его подключает
  `KmpLibraryConventionPlugin`.

## MCP Hot Reload

- `.mcp.json` в корне подключает MCP-сервер Compose Hot Reload: Claude Code сам запускает задачу
  `:desktopApp:hotMcpServer`. Задача приходит с плагином Compose Multiplatform (Hot Reload 1.2.0+), отдельной
  зависимости нет.
- В конфиге полный путь задачи: короткое `hotMcpServer` совпадёт и с `hotMcpServerJvm` KMP-модулей с Compose, и
  Gradle запустит несколько серверов.
- Приложение запускает пользователь (`./gradlew :desktopApp:hotRun --auto`). Сервер ждёт его и подключается сам; через
  него агент видит экран Desktop (скриншот, дерево семантики, ошибки UI, логи) и проверяет свою правку после reload.
- Сервер работает только с Desktop: вёрстку Android он не показывает.

## Android без телефона: apksim и Android CLI

На компьютере пользователя стоят обе программы (Homebrew, 27.12.2026). Нет команды — предложи установить:
`brew install --cask aglose/apksim/apksim`, `brew install --cask android-cli`.

**[apksim](https://github.com/aglose/apksim)** запускает наш APK прямо на Mac, без телефона и эмулятора. Проверено на
версии 0.107.0: демо-сборка открывается за секунду-полторы, стекло рисуется, нажатия и чтение экрана через `adb`
работают.

```
./gradlew :androidApp:assembleBenchmark
apksim --headless --no-network --adb 5599 androidApp/build/outputs/apk/benchmark/androidApp-benchmark.apk
adb connect localhost:5599                                 # дальше adb -s localhost:5599 …
```

- Берём его, чтобы посмотреть экран Android и пройти сценарий, когда телефон занят или заблокирован. Без `--headless`
  окно видит пользователь. Чистый запуск — `--fresh`; в конце закрываем свой процесс.
- Запускаем демо-сборку `benchmark`: данные в ней подставные, вход и лимит запросов не тратятся.
- Телефон он не заменяет: скорость, вибрация, оболочка производителя, настоящая галерея — только на устройстве. Там,
  где он ведёт себя иначе, прав телефон.
- `EveryFunctionTest` и `EverySettingTest` на нём пока не проходят: `pm clear` не сбрасывает настройки, а итог прогона
  обрывается ошибкой `UnsupportedEncodingException: UTF_8`. Их запускаем на телефоне.
- `apksim serve` и `apksim beam` открывают приложение другим людям: только по просьбе пользователя.

**[Android CLI](https://developer.android.com/tools/agents/android-cli)** (`android`) — инструмент Google для агентов:

- `android docs search "…"`, затем `android docs fetch kb://…` — официальная документация Android. Смотрим её до поиска в
  сети и вместо догадок по памяти.
- `android analyze <apk>` — разбор APK; `android preview` — картинки `@Preview` без устройства.
- `android layout`, `input`, `screen` — экран подключённого устройства. `layout` молча ставит на телефон свою программу
  `com.android.cli.interact.instrumentation`: спроси пользователя, а после работы удали её через `adb uninstall`.
- `android auth`, `init`, `update`, `skills add` меняют учётную запись или настройки компьютера: только по просьбе.

Подкоманда `android apksim` — другая программа, симулятор Google droidsim. К `apksim` отсюда она не относится.

## Карта кода (Graphify)

- `.mcp.json` подключает `graphify-local` — бесплатный открытый Graphify (Apache 2.0). Он работает на своём компьютере,
  без аккаунта, ключей и ИИ: код никуда не отправляется. Нужен только `uv`, сам инструмент он скачивает при первом
  запуске.
- Карта (`graphify-out/`) строится при запуске сервера за несколько секунд и в git не лежит. После больших правок в той
  же сессии обновляем её сами:
  ```
  uvx --from "graphifyy[mcp]==0.9.133" graphify update .
  ```
- Спрашиваем у неё, кто вызывает функцию, что заденет правка (`affected`) и как связаны два класса. Новый синтаксис
  Kotlin она разбирает не весь: «не найдено» перепроверяем поиском по коду.
- Ошибки в pull request карта не ищет. Их проверяет `/code-review <номер PR>` в Claude Code; облачным Graphify не
  пользуемся.
- Версия закреплена в `.mcp.json` и здесь: меняем их вместе.