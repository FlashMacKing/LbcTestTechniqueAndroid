# Architecture

This document sums up how the app is built and why. Lasting decisions have their own record in [adr/](adr). The [README](../README.md) explains how to run the app and lists the problems that were fixed.

## In short

- **Clean Architecture layers** split the app into presentation, domain and data.
- **MVVM with one-way data flow** is used inside the presentation layer.
- **Offline first:** the screens only read from the database, and the network only refreshes it.
- **Six Gradle modules** make the compiler enforce these boundaries.

## Modules

An arrow means "depends on".

```mermaid
graph TD
    subgraph Presentation
        albums[":feature:albums"]
        detail[":feature:detail"]
        ui[":core:ui"]
    end
    subgraph Domain
        domain[":domain"]
    end
    subgraph Data
        data[":data"]
    end
    app[":app"]

    app --> albums
    app --> detail
    app --> data
    app --> domain
    albums --> ui
    detail --> ui
    albums --> domain
    detail --> domain
    data --> domain
```

| Module | Contains | Does not know about |
|---|---|---|
| `:app` | Startup, the single activity, navigation between features, analytics | How data is stored or downloaded |
| `:feature:albums` | List, search, filter, their ViewModel and state | `:data`, the detail screen |
| `:feature:detail` | Detail screen with the other tracks, its ViewModel and state | `:data`, the list |
| `:core:ui` | The heart button and the full-page message | Everything else |
| `:data` | Network, database, repositories, Hilt modules | The screens |
| `:domain` | `Album` and the repository contracts, in pure Kotlin | Everything else |

`:app` is the only module that sees both the features and the data. Hilt uses it to give each ViewModel the real repositories.

**Why not one module?** For two screens, one module would work. Separate modules stop a screen from calling the network by mistake, and let each feature be built and tested alone. The cost is more build files.

## How data moves

```mermaid
graph LR
    api["JSON feed"] -->|AlbumDto| repo["DefaultAlbumRepository"]
    repo -->|AlbumEntity| db[("Room")]
    db -->|"Flow of Album"| vm["ViewModel"]
    db -->|"Flow of favourite ids"| vm
    vm -->|"StateFlow of UiState"| screen["Screen"]
    screen -->|"events: refresh, heart, filter, search"| vm
```

State goes down to the screen, and events go up to the ViewModel. The one exception is the search field, which owns its text so that no typed letter is lost, and reports it to the ViewModel. A screen never changes its own data: it sends an event, the database changes, and the new state comes back through the same path.

An album has three forms, so a change on one side does not spread to the others:

| Model | Where | Role |
|---|---|---|
| `AlbumDto` | `:data`, internal | The feed's format |
| `AlbumEntity` | `:data`, internal | The database row |
| `Album` | `:domain` | What the rest of the app uses |

## Patterns

| Pattern | Where | Why |
|---|---|---|
| Repository | Contracts in `:domain`, implementations in `:data` | The screens do not know where data comes from, and tests replace it with a small fake |
| Single source of truth | Room | One path to the screen, online or offline |
| MVVM and one-way data flow | Features | State survives rotation, and each state can be tested without a device |
| Sealed UI state | `AlbumsContent`, `AlbumDetailUiState` | Loading, error and content cannot be shown together by mistake |
| Route and screen split | Each feature | The route gets the ViewModel. The screen takes plain values, so previews and tests are simple |
| Dependency injection | Hilt | Classes receive what they need, and mistakes are found at compile time |

**No use cases.** Today they would only forward one call to a repository. A use case becomes useful when two ViewModels share real logic.

## When things go wrong

| Situation | What the app does |
|---|---|
| **Rotation** | The ViewModel keeps the state. Nothing is downloaded again |
| **Process death** | The open album, the search, the filter and the scroll position are restored, and data is read from the database |
| **Offline with saved albums** | Shows them, with a notice and Retry |
| **Offline with nothing saved** | Shows an error and Try again |
| **Refresh fails halfway** | The transaction leaves the saved albums unchanged |
| **App update that changes the database** | A migration keeps the saved albums |
| **A favourite cannot be saved** | The heart does not change, and the error is logged |

## Libraries

| Library | Used for | Why this one |
|---|---|---|
| Jetpack Compose | UI | Already in the project |
| Spark | Design system | Already in the project, with ready-made accessible components |
| Navigation Compose | Moving between screens | Typed routes, and Android restores the open screen |
| Hilt | Dependency injection | Checked at compile time, and made to work with ViewModels |
| Room | Database | Queries checked at compile time, `Flow` support and migrations |
| Retrofit, OkHttp | Network | Already in the project, with coroutine support |
| Kotlin Serialization | JSON | Already in the project, with no reflection |
| Coil | Images | Already in the project, made for Compose, with memory and disk caches |
| Coroutines and Flow | Asynchronous work | The Kotlin standard, supported by every library above |
| Robolectric | Tests | Runs Room and Compose tests without a device |
| Kover | Coverage | Made for Kotlin |
| LeakCanary | Finding leaks in debug builds | Already in the project |

## Performance

- The database is read and mapped away from the main thread.
- The list is searched in memory, also away from the main thread.
- The grid only builds the visible cards and uses stable keys.
- A heart tap reads the favourite ids again, not the 5,000 albums.
- Both screens share one image loader and its caches.

## Tests

Tests run on the JVM, without a device or network. They cover the repositories, the database and its migration, the ViewModels, the screens and navigation. Each commit runs them, and each pull request also runs lint and requires 85% coverage of logic. Before a feature is finished, it is also tested on an emulator for rotation, offline use, restart and large text.

## Known limits

- Each cold start downloads the whole feed, even when nothing changed. The feed sends an `ETag`, so this can be avoided later.
- All albums stay in memory while the list is open. See [why there is no paging](adr/0002-no-paging-yet.md).
- The release build is not minified yet, and performance has not been measured on a real phone.

## Decision records

1. [Room is the source of truth for albums](adr/0001-room-as-source-of-truth.md)
2. [No paging library yet](adr/0002-no-paging-yet.md)
3. [One activity with Navigation Compose](adr/0003-one-activity-with-navigation-compose.md)
4. [Favourites in their own table](adr/0004-favourites-in-their-own-table.md)
