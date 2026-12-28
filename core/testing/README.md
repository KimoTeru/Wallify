# `:core:testing`

Shared fakes and ready data for tests. It is not added to `commonMain` of other modules; the feature tests themselves
are not here.

## Connections

`androidApp` takes the module only into measurement builds (`benchmark`, `profile`); the other arrows on the left are
tests.

```mermaid
flowchart LR
    features["feature:*"] -.-> self["core:testing"]
    data["core:data"] -.-> self
    presentation["core:presentation"] -.-> self
    ds["core:design-system"] -.-> self
    android["androidApp"] -.-> self
    self --> pres["core:presentation"]
    self --> domain["core:domain"]
    self --> model["core:model"]
    self --> platform["core:platform"]
    self --> common["core:common"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class features,presentation,ds,android,pres ui
    class data data
    class domain,model domain
    class platform,common base
```

## Inside

| Folder | What is in it |
|---|---|
| `commonMain/…/testing/fake` | `Fake…` for `core:domain` repositories, `core:platform` managers and `NotifierManager` |
| `commonMain/…/testing/data` | model builders, `SampleData` and ready responses |
| `jvmMain/…/testing/ui` | helpers for Desktop screen tests |
| `commonTest` | tests of the fakes themselves |

## Where to start

| Task | File |
|---|---|
| Ready fake of a repository or manager | [fake](src/commonMain/kotlin/org/kimoteru/wallify/core/testing/fake) |
| Platform and thread fakes | [FakePlatform](src/commonMain/kotlin/org/kimoteru/wallify/core/testing/fake/FakePlatform.kt) |
| Build a model for a test | [Builders](src/commonMain/kotlin/org/kimoteru/wallify/core/testing/data/Builders.kt) |
| Ready data set | [SampleData](src/commonMain/kotlin/org/kimoteru/wallify/core/testing/data/SampleData.kt) |
| Two presses in a row in a screen test | [Presses](src/jvmMain/kotlin/org/kimoteru/wallify/core/testing/ui/Presses.kt) |

## Rules

- [testing.md](../../docs/code/testing.md) § Shared fakes and data, § How to write
- [testing.md](../../docs/code/testing.md) § TDD, § Run before handing over