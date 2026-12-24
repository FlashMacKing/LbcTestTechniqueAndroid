# Albums

[![CI](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml)

A native Android app that displays albums from a remote JSON feed. It is my solution to the leboncoin Android technical test. The original brief is in [docs/ASSIGNMENT.md](docs/ASSIGNMENT.md).

## Status

| Feature | State |
|---|---|
| Album list with images | Done |
| List kept on rotation, without a new download | Done |
| Multi-module structure with Hilt | Done |
| Continuous integration and coverage check | Done |
| Albums saved on the device, available offline and after a restart | Done |
| Loading, error, empty and update-failed states | Done |
| Two columns on wide screens | Done |
| Detail screen, also available offline | Done |
| Favourites on both screens, with a filter | Done |
| Search by title, also offline and among favourites | Done |
| Other tracks of the same album in the details | Done |

| Albums | Search | Only favourites | Details | Update failed | Nothing saved |
|---|---|---|---|---|---|
| <img src="docs/screenshots/search/list.png" width="150" alt="List of albums with hearts and a search field"> | <img src="docs/screenshots/search/results.png" width="150" alt="Albums whose title contains both typed words"> | <img src="docs/screenshots/favorites/filter.png" width="150" alt="List filtered to the favourites"> | <img src="docs/screenshots/album-tracks/detail.png" width="150" alt="Large image, title and numbers of one album, with a row of its other tracks"> | <img src="docs/screenshots/offline-albums/update-failed.png" width="150" alt="Saved albums with a notice that the update failed"> | <img src="docs/screenshots/offline-albums/error.png" width="150" alt="Error message with a Try again button"> |

## Run it

You need JDK 17 and the Android SDK 36. The app supports Android 7.0 (API 24) and later.

Open the project in Android Studio and run `app`, or use the command line:

```bash
# Install on a connected device or emulator
./gradlew :app:installDebug

# Build, run all unit tests, run lint and check coverage
./gradlew :app:assembleDebug testDebugUnitTest :domain:test lintDebug :koverVerifyLogic

# Optional, once per clone: run the unit tests before each commit
git config core.hooksPath .githooks
```

## Architecture

The full summary of architecture, patterns and libraries is in [docs/architecture.md](docs/architecture.md).

The app has six modules. An arrow means "depends on".

```mermaid
graph TD
    app[":app<br/>startup, activities, analytics"]
    albums[":feature:albums<br/>list screen and ViewModel"]
    detail[":feature:detail<br/>detail screen and ViewModel"]
    ui[":core:ui<br/>shared composables"]
    data[":data<br/>network, database and repository"]
    domain[":domain<br/>models and contracts"]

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

- **`:domain`** is pure Kotlin. It defines `Album` and the repository contracts.
- **`:data`** implements those contracts. Its network and database classes are `internal`, so no other module can use them.
- **`:feature:albums`** and **`:feature:detail`** know only the contracts, not where albums come from. They do not know about each other.
- **`:core:ui`** holds the heart button and the full-page message, which both screens use.
- **`:app`** brings the modules together and handles navigation. Hilt provides the implementation at runtime.

The app follows Clean Architecture layers, with MVVM inside the presentation layer:

| Layer | Module | Contains |
|---|---|---|
| Presentation | `:feature:*`, `:core:ui` | Screen, ViewModel, UiState |
| Domain | `:domain` | Models and repository contracts |
| Data | `:data` | Repository implementation, `remote` (Retrofit), `local` (Room) and `di` (Hilt modules) |

The database is the single source of truth. The screen only reads from it, and the network only refreshes it:

```mermaid
sequenceDiagram
    participant UI as AlbumsScreen
    participant VM as AlbumsViewModel
    participant Repo as DefaultAlbumRepository
    participant DB as Room
    participant API as AlbumApiService

    VM->>Repo: observeAlbums()
    Repo->>DB: observe saved albums
    DB-->>VM: saved albums
    VM-->>UI: AlbumsUiState
    VM->>Repo: refreshAlbums()
    Repo->>API: GET technical-test.json
    alt Success
        API-->>Repo: albums
        Repo->>DB: replace all in one transaction
        DB-->>VM: new albums
        VM-->>UI: AlbumsUiState
    else Failure
        Repo-->>VM: failure, saved albums are kept
        VM-->>UI: saved albums and a notice, or an error
    end
```

The reasons are in the decision records: [Room as the source of truth](docs/adr/0001-room-as-source-of-truth.md), [no paging library yet](docs/adr/0002-no-paging-yet.md), [one activity with Navigation Compose](docs/adr/0003-one-activity-with-navigation-compose.md) and [favourites in their own table](docs/adr/0004-favourites-in-their-own-table.md).

## Main choices

| Choice | Reason | Cost |
|---|---|---|
| Six modules | Boundaries are enforced by the compiler, and each part can be tested alone | More build files than a small app strictly needs |
| MVVM with `StateFlow` | The ViewModel survives rotation, and the UI always has a current value | Each screen needs explicit state |
| Navigation Compose | One activity, and Android restores the open screen | One more library |
| Hilt | Replaces hand-written containers, with errors found at compile time | Generated code adds build time |
| Favourites in their own table | An album update cannot erase them, and a tap does not reload the albums | Each ViewModel combines two sources |
| Search in the list already in memory | Results follow each letter, offline, with no new query or index. It runs outside the main thread | To revisit with a database text search if the list grows a lot |
| Room as the source of truth | Albums stay available offline, with one path from data to screen | A database schema to maintain |
| Separate network, database and domain models | A feed or schema change stays inside `:data` | Small mappers to maintain |
| Retrofit and Kotlin Serialization | Already in the project, suited to coroutines and Kotlin | None added |
| Coil | Already in the project, made for Compose, with image caching | None added |
| Spark | The design system already used by the project | Its components limit custom styling |
| No use-case classes yet | They would only forward calls to the repository | To revisit when logic is shared |

## Problems found and fixed

| Problem in the original project | Fix |
|---|---|
| The build failed because the libraries need SDK 36 | Compile against SDK 36 |
| The feed address pointed to a host that no longer exists | Use the address from the brief |
| The ViewModel test did not compile | Rewritten with a fake repository and a test dispatcher |
| Loading ran in `GlobalScope` | Uses `viewModelScope` |
| The list was lost and downloaded again on rotation | Loaded once and kept in a `StateFlow` |
| A singleton kept a reference to an Activity | Keeps the application context |
| Full network logging was on in release and off in debug | Basic logging, in debug only |
| The album card reused its `modifier` on the image | The image has its own `Modifier` |
| A failed download showed an empty screen | Error state with a retry, or saved albums with a notice |
| Tapping an album or track number did nothing | The numbers are tags, so the whole card opens the album |
| The clock and battery were white on white when the phone was in dark mode | Orange status bar with white icons |
| Content could sit under the camera cutout in landscape | The screen respects the cutout |
| The detail screen added a second launcher icon, and other apps could open it | It is no longer a separate activity |
| The detail screen never received the chosen album | The album id is part of the route |

## Tests

All automated tests run on the JVM and need no device or network:

- **Repository and ViewModel:** plain unit tests with small fakes, for every state, retries and cancellation
- **Database and screens:** tests on real Room, including the migration from the first version, and Compose code with Robolectric, including one and two columns
- **Navigation:** the real activity with fake repositories, including when it is recreated, and a favourite added in the details showing in the list
- **Network:** the feed address and parsing, with a canned response

| When | What must pass |
|---|---|
| Each commit that changes code (local hook) | Unit tests |
| Each pull request (GitHub Actions) | Lint, unit tests and at least 85% coverage of logic, then the build |

Coverage counts `:domain`, `:data` and the ViewModels. It leaves out Compose UI, Hilt wiring and generated code, where a percentage says little about quality.

## AI-assisted workflow

I use Claude Code as an assistant. The project rules are in [CLAUDE.md](CLAUDE.md), and the skills and agents are in [`.claude/`](.claude). I approve each design and plan before it is built.

```mermaid
graph LR
    design["Design"] --> plan["Plan"] --> build["Build and unit test"] --> verify["Verify"] --> review["Review"] --> device["Device test"]
    verify -. fails .-> build
    review -. finds a bug .-> build
    device -. finds a bug .-> build
```

- **Skills are repeatable methods:** `design-screen`, `plan-feature`, `feature-slice`, `fix-bug`, `verify-android`, `write-docs`, `submission-check`.
- **Agents give an independent check of finished work:** `android-reviewer` reads the code, `device-tester` runs the app, and `production-checker` compares the release build with the assignment before submission.

Small changes skip the steps they do not need. Each change has its own branch and pull request, which I review and merge myself.
