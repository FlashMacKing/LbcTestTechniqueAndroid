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
| Loading and error messages, offline data | Planned |
| Detail screen | Planned (placeholder for now) |
| Favourites | Planned |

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

The app has five modules. An arrow means "depends on".

```mermaid
graph TD
    app[":app<br/>startup, activities, analytics"]
    albums[":feature:albums<br/>list screen and ViewModel"]
    detail[":feature:detail<br/>detail screen"]
    data[":data<br/>network and repository"]
    domain[":domain<br/>models and contracts"]

    app --> albums
    app --> detail
    app --> data
    app --> domain
    albums --> domain
    data --> domain
```

- **`:domain`** is pure Kotlin. It defines `Album` and the `AlbumRepository` contract.
- **`:data`** implements that contract. Its network classes are `internal`, so no other module can use them.
- **`:feature:albums`** knows only the contract, not where albums come from.
- **`:feature:detail`** is a placeholder and has no module dependency yet.
- **`:app`** brings the modules together. Hilt provides the implementation at runtime.

This is how albums reach the screen today:

```mermaid
sequenceDiagram
    participant UI as AlbumsRoute
    participant VM as AlbumsViewModel
    participant Repo as DefaultAlbumRepository
    participant API as AlbumApiService

    UI->>VM: collect albums
    VM->>Repo: getAlbums()
    Repo->>API: GET technical-test.json
    API-->>Repo: AlbumDto list
    Repo-->>VM: Album list
    VM-->>UI: StateFlow update
```

The next step is to save albums in a local database and make it the single source of truth. The screen will read from the database, and the network will only refresh it.

## Main choices

| Choice | Reason | Cost |
|---|---|---|
| Five modules | Boundaries are enforced by the compiler, and each part can be tested alone | More build files than a small app strictly needs |
| MVVM with `StateFlow` | The ViewModel survives rotation, and the UI always has a current value | Each screen needs explicit state |
| Hilt | Replaces hand-written containers, with errors found at compile time | Generated code adds build time |
| Separate network and domain models | A feed change stays inside `:data` | A small mapper to maintain |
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

Still open: failures show an empty screen, and the detail activity adds a second launcher icon. Both will be fixed with the planned features.

## Tests

Unit tests currently cover the feed address and parsing, the mapping to domain models, and the ViewModel's success and failure cases. They use small fakes and need no device or network.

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
- **Agents give an independent check of finished work:** `android-reviewer` reads the code, and `device-tester` runs the app.

Small changes skip the steps they do not need. Each change has its own branch and pull request, which I review and merge myself.
