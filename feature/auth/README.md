# `:feature:auth`

Sign-in screen: starts sign-in through the browser and shows the waiting state. There must be no work with the token,
the network or navigation after sign-in here: the root graph replaces the screen when a session appears.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> self["feature:auth"]
    root["feature:root"] --> self
    self --> presentation["core:presentation"]
    self --> design["core:design-system"]
    self --> resources["core:resources"]
    self --> domain["core:domain"]
    self --> model["core:model"]
    self --> common["core:common"]
    self -. tests .-> testing["core:testing"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class apps,root,presentation,design ui
    class domain,model domain
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    rootUi["RootGraphUi"] --> ui["AuthUi"]
    ui -- "SignIn, CancelSignIn" --> component["AuthDefaultComponent"]
    component --> logic["AuthLogic"]
    logic -- "isSigningIn" --> ui
    logic -- "signIn" --> screenRepository["AuthScreenRepository"]
    screenImpl["AuthScreenRepositoryImpl"] -. implements .-> screenRepository
    screenImpl --> repository["AuthRepository"]
    impl["AuthRepositoryImpl"] -. implements .-> repository
    impl -- "opens the sign-in page" --> browser["AuthBrowser"]
    impl -- "code to token" --> remote["AuthRemoteDataSource"]
    impl -- "saves the token" --> session["SessionRepository"]
    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class ui,component,logic,screenRepository,screenImpl self
    class rootUi ui
    class impl,remote data
    class repository,session domain
    class browser base
```

## Where to start

| Task | File |
|---|---|
| Look of the screen | [AuthUi.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/auth/presentation/ui/AuthUi.kt) |
| Start, cancel and retry of sign-in | [AuthComponent.kt](src/commonMain/kotlin/org/kimoteru/wallify/feature/auth/presentation/components/AuthComponent.kt) |
| The sign-in itself (outside the module) | [AuthRepositoryImpl.kt](../../core/data/src/commonMain/kotlin/org/kimoteru/wallify/core/data/repository/AuthRepositoryImpl.kt) |
| Logic tests | [commonTest](src/commonTest) |

## Rules

- [code/navigation.md](../../docs/code/navigation.md) § Screen by session
- [architecture/data.md](../../docs/architecture/data.md) § Session
- [code/presentation.md](../../docs/code/presentation.md) § Action failure