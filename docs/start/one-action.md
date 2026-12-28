# The path of one action: opening a photo

How the layers work together, on one press. Read it with the code open: the names below are classes and functions. The
old screens still take shared repositories without `PhotoScreenRepository` between (`start/old-code.md`), the rest of
the path is the same.

Related: `architecture/layers.md`, `architecture/cache.md` § Cache, `code/navigation.md`.

## The whole path

```mermaid
sequenceDiagram
    actor User
    participant Feed as FeedUi / FeedLogic
    participant Root as DefaultRootGraphComponent
    participant Logic as PhotoLogic
    participant Screen as PhotoScreenRepository
    participant Repo as PhotoRepositoryImpl
    participant Room as PhotoDao (Room)
    participant Api as PhotosApi (Ktor)

    User->>Feed: presses a card
    Feed->>Root: OpenPhoto(photoId)
    Root->>Logic: Config.Photo(photoId) creates the screen
    Logic->>Screen: the photo of this screen
    Screen->>Repo: getPhotoFlow(photoId)
    Repo->>Room: observe(id)
    Room-->>Logic: the saved photo, shown at once
    Repo->>Api: getPhoto(id), if the saved one is old
    Api-->>Repo: Response of the backend
    Repo->>Room: savePhoto
    Room-->>Logic: the full photo, the screen updates
```

## Step by step

1. **The press is an event.** `FeedUi` calls `obtainEvent(UiEvent.OpenPhoto(id))` and does nothing else.
2. **The logic asks to go.** `FeedLogic` answers with `FeedNavigationEvent.OpenPhoto`. It does not know what the next
   screen is.
3. **The graph goes.** The event passes through `DefaultFeedComponent` and the tabs to the root, and the root puts
   `Config.Photo(photoId)` on the stack. Only an id travels, not the photo.
4. **The screen subscribes.** `PhotoLogic.onCreate()` collects the photo from the repository of its screen,
   `PhotoScreenRepository`. That one takes it from the shared `PhotoRepository.getPhotoFlow(photoId)`, an interface of
   `core:domain`: the feature does not see who is behind it.
5. **The saved photo comes first.** `refreshableFlow` reads the row from Room. The feed has already saved the photo, so
   the screen is not empty, even without network.
6. **The network adds the rest.** The list has no camera data and tags, so the repository asks the backend and writes
   the answer into Room. It does not give the answer to the screen.
7. **The screen updates by itself.** Room sends the changed row, `showPhoto` puts it into `UiState`, `PhotoUi` redraws.

## What if it goes wrong

| Case | What happens |
|---|---|
| No network, the photo is saved | The screen keeps the saved photo |
| No network, nothing is saved | `Resource.Error` → `UiState.error` → the error layout with "Try again" |
| The same photo was loaded a moment ago | No request: the row is younger than its lifetime (`CacheTtl.Photo`) |
| The photo was changed on another screen | Both screens read the same row, both update |

## Where it is checked

`PhotoLogicTest` (events and states on fakes), `RefreshableFlowTest` (saved, then loaded), `PhotoRepositoryImplTest`
(a real database), `AppNavigationTest` (the way between screens).