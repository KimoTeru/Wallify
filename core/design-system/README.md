# `:core:design-system`

Theme, tokens and components: glass, blur, photo grid, animations. No business logic, repositories or screens here.

## Connections

```mermaid
flowchart LR
    features["feature:*"] --> self["core:design-system"]
    presentation["core:presentation"] --> self
    apps["androidApp, desktopApp"] --> self
    self --> resources["core:resources"]
    self --> common["core:common"]
    self -.->|"tests"| testing["core:testing"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class self self
    class features,presentation,apps ui
    class resources,common,testing base
```

## Inside

```mermaid
flowchart TB
    theme["AppTheme()"] -->|"CompositionLocal"| tokens["AppTheme.color, typography, …"]
    theme -->|"GlassLook"| surface["Modifier.glassSurface"]
    tokens --> surface
    host["BlurHost"] -->|"HazeState"| surface
    screen["FloatingBarScreen"] -->|"blurSource"| host
    buttons["GlassButton, GlassCard, GlassDock"] --> surface
    grid["PagingPhotoGrid"] --> layout["PhotoGridLayout"]
    grid --> shimmer["PhotoGridShimmer"]
    grid --> error["ErrorContentLayout"]
    card["PhotoCard"] --> image["ProgressiveAsyncImage"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    class theme,tokens,surface,host,screen,buttons,grid,layout,shimmer,error,card,image self
```

## Where to start

| Task | File |
|---|---|
| Color, spacing, size, font | [theme](src/commonMain/kotlin/org/kimoteru/wallify/core/designsystem/theme) |
| Glass surfaces and buttons | [ui/glass](src/commonMain/kotlin/org/kimoteru/wallify/core/designsystem/ui/glass) |
| Blur under sheets and docks | [ui/blur](src/commonMain/kotlin/org/kimoteru/wallify/core/designsystem/ui/blur) |
| Photo grid and card | [ui/photo](src/commonMain/kotlin/org/kimoteru/wallify/core/designsystem/ui/photo) |
| Find a ready component or `Modifier` | [ui](src/commonMain/kotlin/org/kimoteru/wallify/core/designsystem/ui) |
| Component tests | [jvmTest](src/jvmTest/kotlin/org/kimoteru/wallify/core/designsystem) |

## Rules

- [foundations.md](../../docs/design/foundations.md) § Tokens, § Rules, § Ready components
- [glass.md](../../docs/design/glass.md), [adaptivity.md](../../docs/design/adaptivity.md)
- [performance.md](../../docs/code/performance.md)