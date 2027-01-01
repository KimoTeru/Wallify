# `:core:datastore`

Key-value storage on DataStore: one file and access to it through `DataStorePrefs`.
The meaning of the fields must not be here: keys, models and mapping live in `core:data`.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> datastore
    data["core:data"] --> datastore
    datastore["core:datastore"] --> common["core:common"]
    datastore --> lib["DataStore Preferences, Okio"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class datastore self
    class apps ui
    class data data
    class common,lib base
```

## Inside

```mermaid
flowchart TB
    users["Repositories and data sources (core:data)"]
    prefs["DataStorePrefs"]
    impl["DataStorePrefsImpl"]
    module["DataStoreModule"]
    create["createPreferencesDataStore"]
    path["DataStorePathProvider"]
    store["DataStore<Preferences>"]
    file["preferences file on disk"]

    users -->|"key, value"| prefs
    impl -.->|"implements"| prefs
    impl --> store
    module --> create
    module -->|"path"| path
    create -->|"creates"| store
    store --> file

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class prefs,impl,module,create,path,store self
    class users data
    class file base
```

## Where to start

| Task | File |
|---|---|
| What you can do with preferences | [DataStorePrefs.kt][prefs] |
| File creation, corrupted file | [CreatePreferencesDataStore.kt][create] |
| Path on Android | [AndroidDataStorePathProvider.kt][path-android] |
| Path on Desktop | [JvmDataStorePathProvider.kt][path-jvm] |
| Reference usage | [DataStoreUserSettingsDataSource.kt][settings-source] |

[prefs]: src/commonMain/kotlin/org/kimoteru/wallify/core/datastore/prefs/DataStorePrefs.kt
[create]: src/commonMain/kotlin/org/kimoteru/wallify/core/datastore/storage/CreatePreferencesDataStore.kt
[path-android]: src/androidMain/kotlin/org/kimoteru/wallify/core/datastore/storage/AndroidDataStorePathProvider.kt
[path-jvm]: src/jvmMain/kotlin/org/kimoteru/wallify/core/datastore/storage/JvmDataStorePathProvider.kt
[settings-source]: ../data/src/commonMain/kotlin/org/kimoteru/wallify/core/data/settings/DataStoreUserSettingsDataSource.kt

## Rules

- [data.md § Storage](../../docs/architecture/data.md#storage)
- [code-style.md § expect / actual](../../docs/code/code-style.md#expect--actual)