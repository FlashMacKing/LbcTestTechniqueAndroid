# Architecture

This document sums up how the app is built and why. Lasting decisions have their own record in [adr/](adr). The [README](../README.md) explains how to run the app and lists the problems that were fixed.

## In short

- **Clean Architecture layers** split the app into presentation, domain and data.
- **MVVM with one-way data flow** is used inside the presentation layer.
- **Offline first:** the screens only read from the database, and the network only refreshes it.
- **Seven Gradle modules** make the compiler enforce these boundaries.

## Modules

An arrow means "depends on".

```mermaid
graph TD
    subgraph Presentation
        albums[":feature:albums"]
        album[":feature:album"]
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
    app --> album
    app --> detail
    app --> data
    app --> domain
    albums --> ui
    album --> ui
    detail --> ui
    albums --> domain
    album --> domain
    detail --> domain
    data --> domain
```

| Module | Contains | Does not know about |
|---|---|---|
| `:app` | Startup, the single activity, navigation between features, analytics | How data is stored or downloaded |
| `:feature:albums` | The first screen: albums and search in one tab, favourites in the other, with a ViewModel for each | `:data`, the other features |
| `:feature:album` | The tracks of one album, their ViewModel and state | `:data`, the other features |
| `:feature:detail` | One track with the others of its album, its ViewModel and state | `:data`, the other features |
| `:core:ui` | The track row, heart button, full-page message and margins | Everything else |
| `:data` | Network, database, repositories, Hilt modules | The screens |
| `:domain` | `Album`, `Track` and the repository contracts, in pure Kotlin | Everything else |

`:app` is the only module that sees both the features and the data. Hilt uses it to give each ViewModel the real repositories.

**Why not one module?** For three screens, one module would work. Separate modules stop a screen from calling the network by mistake, and let each feature be built and tested alone. The cost is more build files.

## How data moves

```mermaid
graph LR
    api["JSON feed"] -->|TrackDto| repo["DefaultAlbumRepository"]
    repo -->|TrackEntity| db[("Room")]
    db -->|"Flow of Album or Track"| vm["ViewModel"]
    db -->|"Flow of favourite ids"| vm
    vm -->|"StateFlow of UiState"| screen["Screen"]
    screen -->|"events: refresh, heart, search"| vm
```

State goes down to the screen, and events go up to the ViewModel. The one exception is the search field, which owns its text so that no typed letter is lost, and reports it to the ViewModel. A screen never changes its own data: it sends an event, the database changes, and the new state comes back through the same path.

The feed is one list of 5,000 tracks. The database groups them into 100 albums with a query, so nothing is stored twice. The table is still called `albums`, its name in the first version, because a new name would need a migration and change nothing for the user.

A track has three forms, so a change on one side does not spread to the others:

| Model | Where | Role |
|---|---|---|
| `TrackDto` | `:data`, internal | The feed's format |
| `TrackEntity` | `:data`, internal | The database row |
| `Track` | `:domain` | What the rest of the app uses |

## Patterns

| Pattern | Where | Why |
|---|---|---|
| Repository | Contracts in `:domain`, implementations in `:data` | The screens do not know where data comes from, and tests replace it with a small fake |
| Single source of truth | Room | One path to the screen, online or offline |
| MVVM and one-way data flow | Features | State survives rotation, and each state can be tested without a device |
| Sealed UI state | `AlbumsContent`, `AlbumUiState`, `TrackDetailUiState` | Loading, error and content cannot be shown together by mistake |
| Route and screen split | Each feature | The route gets the ViewModel. The screen takes plain values, so previews and tests are simple |
| Dependency injection | Hilt | Classes receive what they need, and mistakes are found at compile time |

**No use cases.** Today they would only forward one call to a repository. A use case becomes useful when two ViewModels share real logic.

## When things go wrong

| Situation | What the app does |
|---|---|
| **Rotation** | The ViewModel keeps the state. Nothing is downloaded again |
| **The app stays open for days** | The first screen checks the feed when it comes back, if the last check is an hour old |
| **Process death** | The open screen, the tab, the search and the scroll position are restored, and data is read from the database |
| **Offline with saved albums** | Shows them, with a notice and Retry |
| **Offline with nothing saved** | Shows an error and Try again |
| **The server sends an empty feed** | A failed update when albums are saved, because a mistake of the server is more likely than the end of all albums |
| **A track in the feed is broken or repeated** | It is left out and logged, and the others are saved |
| **The database cannot be read** | An error instead of a crash. The app reads again after 2 seconds, then less and less often, up to every 16 seconds |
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

- The feed is downloaded only when it changed. Otherwise the server answers with no content, and nothing is written.
- The database is read and mapped away from the main thread.
- The first screen reads 100 albums. The 5,000 tracks are read only during a search, and searched away from the main thread.
- The grids only build the visible items and use stable keys.
- A heart tap in an album or in the results reads the favourite ids again, not the tracks.
- All screens share one image loader and its caches.

## Tests

Tests run on the JVM, without a device or network. They cover the repositories, the database and its migration, the ViewModels, the screens and navigation. Each commit runs them, and each pull request also runs lint and requires 85% coverage of logic. Before a feature is finished, it is also tested on an emulator for rotation, offline use, restart and large text.

## Known limits

- When one album changes, the whole feed is downloaded, because it is a single file.
- The first search of a visit reads all tracks into memory. See [why there is no pagination](adr/0002-no-paging-yet.md).
- Performance has not been measured on a real phone.

## Decision records

1. [Room is the source of truth for albums](adr/0001-room-as-source-of-truth.md)
2. [No pagination](adr/0002-no-paging-yet.md)
3. [One activity with Navigation Compose](adr/0003-one-activity-with-navigation-compose.md)
4. [Favourites in their own table](adr/0004-favourites-in-their-own-table.md)
5. [Download the feed only when it changed](adr/0005-download-the-feed-only-when-it-changed.md)
