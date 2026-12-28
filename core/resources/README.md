# `:core:resources`

The only place of app resources with a public `Res`. No Kotlin code or logic here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> self["core:resources"]
    presentation["core:presentation"] --> self
    ds["core:design-system"] --> self
    desktop["desktopApp"] --> self

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    class self self
    class features,presentation,ds,desktop ui
```

## Inside

| Folder in `src/commonMain/composeResources` | What is in it |
|---|---|
| `values` | strings in English (the default language) |
| `values-ru` | strings in Russian |
| `font` | theme font |

## Where to start

| Task | File |
|---|---|
| Add or change a string | [values/strings.xml](src/commonMain/composeResources/values/strings.xml) |
| Translation of a string | [values-ru/strings.xml](src/commonMain/composeResources/values-ru/strings.xml) |
| Fonts | [font](src/commonMain/composeResources/font) |
| Font license | [OFL-PlusJakartaSans.txt](OFL-PlusJakartaSans.txt) |
| `Res` generation setup | [build.gradle.kts](build.gradle.kts) |

## Rules

- [resources.md](../../docs/code/resources.md) § Strings, § Language
- [resources.md](../../docs/code/resources.md) § Icons, § Images
- [release.md](../../docs/setup/release.md): licenses