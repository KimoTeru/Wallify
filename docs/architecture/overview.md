# Архитектура: модули и платформы

Где что лежит и какой модуль от какого зависит. Что такое каждый слой и кто кого вызывает — `architecture/layers.md`.

Related: `setup/gradle-conventions.md`, `architecture/data.md`.

## Модули

| Модуль | Роль |
|---|---|
| `androidApp`, `desktopApp` | Точки входа платформ: окно или `Application`, старт Koin (`@KoinApplication`), создание корневого компонента. Список модулей графа им даёт `applyAppGraph()` в `build-logic` |
| `benchmark` | Замеры скорости Android-приложения на телефоне снаружи (`code/performance.md`); в приложения не попадает |
| `feature:root` | Корневой граф: сплэш, вход, фото и чужой профиль поверх вкладок, снекбары; `RootGraphUi(component)` — корневой экран, тему вокруг него задают приложения |
| `feature:main` | Граф вкладок вошедшего пользователя: лента, подборки, случайные, студия, настройки |
| `feature:splash`, `feature:auth` | Экраны; `feature:auth` — экран входа, показывается, пока нет сессии |
| `feature:feed`, `feature:topics`, `feature:random`, `feature:profile`, `feature:settings` | Вкладки основной навигации; `feature:profile` также открывается над навигацией как чужой профиль |
| `feature:photo` | Детали фото: EXIF, статистика, коллекции пользователя, скачивание |
| `feature:downloads` | Список загрузок: прогресс, отмена, повтор, открытие файла |
| `feature:collections` | Вкладка коллекций сервиса с созданием своей; экран одной коллекции, который корень открывает поверх навигации |
| `core:presentation` | Базовые классы экрана, общие UI-блоки с логикой (шторка, сообщение об ошибке запроса, уведомления, разрешения) |
| `core:design-system` | Тема, токены, компоненты без бизнес-логики |
| `core:resources` | Единственное место ресурсов: строки (по областям), шрифты, картинки; публичный `Res` |
| `core:domain` | Интерфейсы репозиториев, use case'ы |
| `core:data` | Реализации репозиториев, сессия, скачивание файлов |
| `core:model` | Чистые `@Serializable` модели |
| `core:network` | Ktor-клиент, `Response`-обёртка запросов, API-классы, модели запросов и ответов с мапперами в доменные модели, мониторинг сети |
| `core:database`, `core:datastore`, `core:storage` | Room (кэш данных), DataStore, каталог для скачанных файлов |
| `core:testing` | Фейки репозиториев и готовые данные: для тестов и демо-сборок `benchmark` и `profile` в `androidApp`, в релиз не попадает (`code/testing.md` § Общие фейки и данные) |
| `core:platform` | `expect`/`actual`: диспетчеры, время, язык, буфер обмена, переходы по системным ссылкам, меню «Поделиться» (`ShareManager`), кэш картинок, обои, сохранение скачанных фото, возможности системы для окна (`SystemFeatures`) |
| `core:common` | Без зависимостей на другие `core`: `Response`, `AppDispatchers`, пагинация, расширения, flow-утилиты |

## Граф зависимостей

Стрелка идёт от модуля к тому, от кого он зависит. Каждый `core`-модуль может зависеть от `core:common` (не нарисовано).
Feature-модули получают `common`, `model`, `domain`, `presentation`, `design-system`, `resources` от плагина
`wallify.feature`.

```mermaid
flowchart TB
    subgraph apps["Приложения"]
        androidApp
        desktopApp
    end

    subgraph features["Фичи"]
        root["feature:root"]
        main["feature:main"]
        splash["feature:splash"]
        auth["feature:auth"]
        photo["feature:photo, downloads"]
        profile["feature:profile"]
        collections["feature:collections"]
        feed["feature:feed"]
        tabs["feature:topics,<br/>random, settings"]
    end

    subgraph ui["UI"]
        presentation["core:presentation"]
        designSystem["core:design-system"]
        resources["core:resources"]
    end

    subgraph business["Бизнес"]
        domain["core:domain"]
        data["core:data"]
        model["core:model"]
    end

    subgraph infra["Инфраструктура"]
        network["core:network"]
        database["core:database"]
        datastore["core:datastore"]
        storage["core:storage"]
        platform["core:platform"]
    end

    common["core:common"]

    apps --> features
    apps --> data
    apps --> platform
    apps --> presentation
    apps --> domain
    apps --> designSystem
    root --> feed
    root --> splash
    root --> auth
    root --> photo
    root --> profile
    root --> main
    root --> collections
    main --> collections
    main --> profile
    main --> feed
    main --> tabs
    features --> presentation
    features --> domain
    presentation --> designSystem
    presentation --> resources
    presentation --> model
    designSystem --> resources
    features --> resources
    presentation --> platform
    domain --> model
    data --> domain
    data --> network
    network --> model
    database --> model
    data --> database
    data --> datastore
    data --> storage
    data --> platform
    platform --> model
    infra -.-> common
    business -.-> common
    ui -.-> common
```

## Правила зависимостей

1. `core:common`, `core:model` ни от чего не зависят (кроме библиотек). `core:model` — только данные, без логики и UI.
2. `core:domain` зависит от `core:model` и `core:common`, не знает про `core:data`, сеть, базу и UI.
   `core:presentation` зависит от `core:model`: `XxxUi` мапится в доменный enum рядом с собой (`toDomain()`,
   обратно `toPresentation()`). `core:model` про UI не знает.
3. Реализации (`core:data`) знают про `domain` и инфраструктуру; обратной зависимости нет. `core:presentation` отдаёт
   `core:platform` фичам через `api`: системное действие (`intentNavigator` базовой логики) логика фичи вызывает
   сама, без Ui.
   `core:network` зависит от `core:model`: модель ответа API мапится в доменную рядом с собой (`toDomain()`),
   `core:model` про сеть не знает. Так же `core:database` зависит от `core:model`: сущность Room мапится в доменную
   модель и обратно рядом с собой (`toEntity()` / `toDomain()`), `core:model` про базу не знает.
4. Feature-модули не зависят друг от друга, кроме двух графов: `feature:main` собирает вкладки, `feature:root`
   собирает сплэш, вход, `feature:main` и всё, что открывается поверх вкладок (фото, загрузки, коллекция, чужой
   профиль, лента).
   `core:design-system` берёт из `core:resources` шрифт темы и общие тексты своих компонентов (состояния списка
   фото); обратной зависимости нет.
5. Приложения зависят от всех модулей с Koin-привязками (список в `build-logic`, `applyAppGraph()`), чтобы собрать
   граф; в коде приложения используют только `feature:root`, `design-system` (тема), `core:resources` (строки) и
   `core:domain` (`WindowStateRepository` для геометрии окна Desktop, `data.md` § Хранилища).
6. Новая зависимость, которая добавляет стрелку против этого графа, — повод остановиться и спросить.

## Платформы

- Приложение собирается под три платформы: Android, macOS и Windows. macOS и Windows — один таргет Desktop (JVM), их
  различия (рамка окна, меню, обои, системные настройки) решаются во время работы внутри `jvmMain`. iOS-таргетов нет;
  добавлять их без просьбы не нужно. DEB для Linux сборка тоже умеет, но это не целевая платформа: отдельно под неё
  не делаем.
- Новая возможность работает на всех трёх. Где система её не даёт, экран говорит об этом прямо или ведёт в системные
  настройки (образец — `LockScreenWallpaper`). Что на какой платформе не проверено, пишем в отчёте и в pull request:
  установщик собирается только под ОС, на которой запущена задача (`setup/commands.md`).
- В `commonMain` — только мультиплатформенные API: `kotlin.*`, `kotlinx.*`, Compose Multiplatform, Ktor, Room KMP,
  Koin. Без `android.*`, `java.*`, `javax.*`.
- Платформенная реализация — `expect`/`actual` в одном модуле: интерфейс или `expect` в `commonMain`, реализации в
  `androidMain` и `jvmMain`. Такой код есть в `core:platform`, `core:storage`, `core:datastore`, `core:database`,
  `core:network`, `core:design-system` (язык приложения, признак широкого макета) и `core:presentation`
  (`PlatformBackHandler`). В `core:common` только `jvmMain`: каталог Desktop-приложения (`appDirectory`), общий для
  базы, DataStore и скачанных файлов. Новая платформенная часть в другом модуле допустима, если она нужна самому модулю; список
  выше при этом дополняется.
- Исключение — `take_permission` в `core:presentation`: он есть только в `androidMain`, на Desktop разрешений нет
  и аналога не нужно (`code/presentation.md` § Общие блоки).
- Если `androidMain` и `jvmMain` нужен один и тот же JVM-код, пока допустимо небольшое дублирование; общий
  промежуточный source set заводится только по просьбе.
- `TODO` и `return null` вместо реализации на одной из платформ не оставляем.