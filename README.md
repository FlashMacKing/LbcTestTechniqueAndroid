# Albums

[![CI](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml)

A native Android app that displays albums from a remote JSON feed. It is my solution to the leboncoin Android technical test. The original brief is in [docs/ASSIGNMENT.md](docs/ASSIGNMENT.md).

## Status

| Feature | State |
|---|---|
| Grid of 100 albums, and a page with the 50 tracks of each | Done |
| Track details, with the other tracks of the album | Done |
| Favourites in their own tab, with Undo after a removal | Done |
| Search in all track titles | Done |
| Everything above offline and after a restart | Done |
| Pull to refresh, without a refresh button | Done |
| Feed downloaded only when it changed | Done |
| Loading, error, empty and update-failed states | Done |
| Screen, search and position kept on rotation and after Android closes the app | Done |
| Layouts for phones, landscape and tablets | Done |
| Multi-module structure with Hilt | Done |
| Continuous integration and coverage check | Done |

The feed is one list of 5,000 items. Each has an `albumId`, and they form 100 albums of 50, so the app calls an item a track.

| Albums | One album | Track details | Search | Undo | Offline |
|---|---|---|---|---|---|
| <img src="docs/screenshots/redesign/albums.png" width="150" alt="Grid of album covers under two tabs and a search field"> | <img src="docs/screenshots/redesign/album.png" width="150" alt="The tracks of one album, each with a heart"> | <img src="docs/screenshots/redesign/details.png" width="150" alt="Large image, title and numbers of one track, with other tracks of its album"> | <img src="docs/screenshots/redesign/search.png" width="150" alt="Tracks whose title contains both typed words"> | <img src="docs/screenshots/redesign/undo.png" width="150" alt="Empty favourites with a message that offers Undo"> | <img src="docs/screenshots/redesign/update-failed.png" width="150" alt="Saved albums with a notice that the update failed"> |

More screens, including [landscape](docs/screenshots/redesign/landscape.png), [tablet](docs/screenshots/redesign/tablet.png) and [large text](docs/screenshots/redesign/large-text.png), are in [docs/screenshots/redesign](docs/screenshots/redesign).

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

The app has seven modules. An arrow means "depends on".

```mermaid
graph TD
    app[":app<br/>startup, activities, analytics"]
    albums[":feature:albums<br/>albums, search and favourites"]
    album[":feature:album<br/>the tracks of one album"]
    detail[":feature:detail<br/>one track"]
    ui[":core:ui<br/>shared composables"]
    data[":data<br/>network, database and repository"]
    domain[":domain<br/>models and contracts"]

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

- **`:domain`** is pure Kotlin. It defines `Album`, `Track` and the repository contracts.
- **`:data`** implements those contracts. Its network and database classes are `internal`, so no other module can use them.
- **The three `:feature` modules** know only the contracts, not where albums come from. They do not know about each other.
- **`:core:ui`** holds what several screens share: the track row, the heart button, the full-page message and the margins.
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
    Repo->>API: GET technical-test.json, with the saved ETag
    alt Not changed (304)
        Repo-->>VM: success, nothing is written
    else Changed
        API-->>Repo: tracks
        Repo->>DB: replace all in one transaction
        DB-->>VM: new albums
        VM-->>UI: AlbumsUiState
    else Failure
        Repo-->>VM: failure, saved albums are kept
        VM-->>UI: saved albums and a notice, or an error
    end
```

The reasons are in the decision records: [Room as the source of truth](docs/adr/0001-room-as-source-of-truth.md), [no pagination](docs/adr/0002-no-paging-yet.md), [one activity with Navigation Compose](docs/adr/0003-one-activity-with-navigation-compose.md), [favourites in their own table](docs/adr/0004-favourites-in-their-own-table.md) and [downloading the feed only when it changed](docs/adr/0005-download-the-feed-only-when-it-changed.md).

## Main choices

| Choice | Reason | Cost |
|---|---|---|
| Seven modules | Boundaries are enforced by the compiler, and each part can be tested alone | More build files than a small app strictly needs |
| MVVM with `StateFlow` | The ViewModel survives rotation, and the UI always has a current value | Each screen needs explicit state |
| Navigation Compose | One activity, and Android restores the open screen | One more library |
| Hilt | Replaces hand-written containers, with errors found at compile time | Generated code adds build time |
| Albums before tracks | 100 covers are quicker to look through than 5,000 rows | One more tap to reach a track |
| Two tabs, no bottom bar | There are only two places to go, and search belongs with the albums | To revisit with a third destination |
| Favourites in their own table | An update cannot erase them, and a tap does not reload the tracks | Some ViewModels combine two sources |
| Search in memory | Results follow each letter, offline, with no index. Tracks are read only during a search, outside the main thread | To revisit with a database text search if the feed grows a lot |
| Room as the source of truth | Albums stay available offline, with one path from data to screen | A database schema to maintain |
| `ETag` saved with the tracks | An unchanged feed is not downloaded or written again | A change to what is saved from the feed must clear it |
| Separate network, database and domain models | A feed or schema change stays inside `:data` | Small mappers to maintain |
| Retrofit and Kotlin Serialization | Already in the project, suited to coroutines and Kotlin | None added |
| Coil | Already in the project, made for Compose, with image caching | None added |
| Spark | The design system already used by the project | Its components limit custom styling |
| No use-case classes yet | They would only forward calls to the repository | To revisit when logic is shared |

## Problems found and fixed

The two about an empty answer and an unreadable database were in my own first version. The final check found them.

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
| Tapping an album or track number did nothing | The numbers are tags, so the whole card opened the details. Today an album opens its tracks |
| The clock and battery were white on white when the phone was in dark mode | Orange status bar with white icons |
| Content could sit under the camera cutout in landscape | The screen respects the cutout |
| The detail screen added a second launcher icon, and other apps could open it | It is no longer a separate activity |
| An empty answer from the server would erase every saved album | It counts as a failed update |
| A database that cannot be opened would crash the app at each start | Shows the error, and reads again until it works |
| The detail screen never received the chosen album | The album id is part of the route |

## Tests

All automated tests run on the JVM and need no device or network:

- **Repository and ViewModel:** plain unit tests with small fakes, for every state, retries and cancellation
- **Database and screens:** tests on real Room, including the migration from the first version, and Compose code with Robolectric, including the columns and margins of each screen width
- **Navigation:** the real activity with fake repositories, including when it is recreated, double taps, and a favourite added in the details showing in its tab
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
