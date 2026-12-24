# Albums

**English** | [Français](README.fr.md)

[![CI](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml)

A native Android app to browse 100 albums and their 5,000 tracks, search them and keep favourites, **online or offline**. It is my solution to the [leboncoin Android technical test](docs/ASSIGNMENT.md).

| Albums | One album | Track details | Search |
|---|---|---|---|
| <img src="docs/screenshots/albums.png" width="200" alt="Grid of album covers under two tabs and a search field"> | <img src="docs/screenshots/album.png" width="200" alt="The tracks of one album, each with a heart"> | <img src="docs/screenshots/details.png" width="200" alt="Large image, title and numbers of one track, with other tracks of its album"> | <img src="docs/screenshots/search.png" width="200" alt="Tracks whose title contains both typed words"> |

**In short**

- **Kotlin, Jetpack Compose and Spark**, the design system of leboncoin
- **Seven modules**, with Clean Architecture layers and MVVM
- **Offline first:** Room feeds the screens, and the network only refreshes it
- **Accessible:** made for screen readers, large text and imprecise taps, and tested with TalkBack
- **More than 150 tests** that need no device, and at least 85% coverage of logic, checked on each pull request
- **A pipeline of AI skills and agents**, where a person approves each design, plan and merge

## Contents

1. [Run it](#run-it)
2. [User journey](#user-journey)
3. [Accessibility](#accessibility)
4. [Architecture](#architecture)
5. [Data](#data)
6. [Images with Coil](#images-with-coil)
7. [Dependency injection with Hilt](#dependency-injection-with-hilt)
8. [Quality](#quality)
9. [Release and production](#release-and-production)
10. [Skills and agents pipeline](#skills-and-agents-pipeline)
11. [Choices and their cost](#choices-and-their-cost)
12. [Problems found and fixed](#problems-found-and-fixed)
13. [Future plans](#future-plans)
14. [More documents](#more-documents)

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

## User journey

```mermaid
graph LR
    open(["Open the app"]) --> albums["Albums tab<br/>100 covers"]
    albums -->|tap a cover| album["One album<br/>50 tracks"]
    albums -->|type words| results["Search results"]
    albums <-->|switch tab| favourites["Favourites tab"]
    album -->|tap a track| details["Track details"]
    results -->|tap a track| details
    favourites -->|tap a track| details
    details -->|tap another track| details
    details -->|See all| album
```

| The user wants to | What the app does |
|---|---|
| **Look around** | Shows 100 covers, which are quicker to look through than 5,000 rows |
| **Find a track** | Filters all titles at each letter, in any word order, even offline |
| **Keep a track** | A heart on each track adds it to the Favourites tab |
| **Correct a mistake** | Offers Undo after a track is removed from the Favourites tab |
| **Get the latest albums** | Refreshes at start, with a pull, and on return when the last check is an hour old. There is no refresh button |
| **Use it without network** | Shows the saved albums, with a notice and Retry |
| **Come back later** | Restores the screen, tab, search and position, even after Android closed the app |

| Undo | Offline, albums saved | Offline, nothing saved | Large text |
|---|---|---|---|
| <img src="docs/screenshots/undo.png" width="200" alt="Empty favourites with a message that offers Undo"> | <img src="docs/screenshots/update-failed.png" width="200" alt="Saved albums with a notice that the update failed"> | <img src="docs/screenshots/nothing-saved.png" width="200" alt="Error message with a Try again button"> | <img src="docs/screenshots/large-text.png" width="200" alt="Search results at 200% text size"> |

The grid has two, three or five columns, depending on the width of the window:

| Landscape | Tablet |
|---|---|
| <img src="docs/screenshots/landscape.png" width="430" alt="Five columns of albums in landscape"> | <img src="docs/screenshots/tablet.png" width="200" alt="Three columns of albums on a tablet"> |

## Accessibility

An app is finished only when people with disabilities can use it too. This is what was done for them, and it was tested with **TalkBack**, the screen reader of Android.

| For people who | What the app does |
|---|---|
| **Are blind** | Reads an album as one button, "Album #1, 50 tracks", and each heart with the title of its track and its state. Pictures that only decorate are skipped |
| **Cannot see a change on the screen** | Announces loading, the number of results, a failed update, an empty or missing page, and an image that could not be loaded |
| **Cannot make a pull gesture** | Gives screen readers a "Refresh albums" action. For everyone, the app also updates by itself, at start and on return after an hour |
| **Need large text** | Shows whole titles, even at 200% text size on a narrow phone. The layout grows instead of cutting |
| **Tap with difficulty, or with a tremor** | Makes every target at least 48 dp, never opens or removes a second item after an accidental double tap, and offers Undo for 10 seconds on the Favourites tab |
| **Do not see colours well** | Never uses colour alone: a favourite is a filled heart, and the others are outlined |
| **Prefer simple words** | Says what happened and what to do next, with one clear button |

Automated tests check the labels, the announcements, the size of the tabs, the double taps and the whole titles with large text, so an update cannot break them unnoticed.

**Known limits:** the clock on the orange status bar has less contrast than advised for small text (3.5:1 instead of 4.5:1), and the app is only in English for now.

## Architecture

An arrow means "depends on". The compiler enforces these boundaries: a screen cannot call the network, even by mistake.

```mermaid
graph TD
    app[":app<br/>startup, navigation, analytics"]
    subgraph Presentation
        albums[":feature:albums<br/>albums, search, favourites"]
        album[":feature:album<br/>one album"]
        detail[":feature:detail<br/>one track"]
        ui[":core:ui<br/>shared composables"]
    end
    subgraph Domain
        domain[":domain<br/>models and contracts, pure Kotlin"]
    end
    subgraph Data
        data[":data<br/>network, database, repositories"]
    end

    app --> albums & album & detail
    app --> data
    app --> domain
    albums & album & detail --> ui
    albums & album & detail --> domain
    data --> domain
```

Inside a feature, state goes down and events go up:

```mermaid
graph LR
    db[("Room")] -->|Flow| repo["Repository"] -->|Flow| vm["ViewModel"] -->|"StateFlow of UiState"| screen["Screen"]
    screen -->|"tap, search, refresh"| vm
    vm -->|"save, refresh"| repo
    repo --> db
```

- **The ViewModel** survives rotation, so nothing is downloaded again.
- **The route** gets the ViewModel. **The screen** takes plain values and callbacks, so previews and tests are simple.
- **There are no use cases,** because they would only forward a call to a repository.

[docs/architecture.md](docs/architecture.md) sums up the architecture, patterns and libraries.

## Data

### Where it comes from

The feed is one JSON file with 5,000 items. Each has an `albumId`, and they form 100 albums of 50, so the app calls an item a **track**. A track has three forms, and a change of the feed or of the database stays inside `:data`:

```mermaid
graph LR
    feed["JSON feed"] -->|"Retrofit and<br/>Kotlin Serialization"| dto["TrackDto<br/>internal to :data"]
    dto --> entity["TrackEntity<br/>internal to :data"]
    entity --> track["Track<br/>:domain"]
```

### How it is saved with Room

```mermaid
erDiagram
    albums {
        int id PK
        int albumId
        string title
        string imageUrl
        string thumbnailUrl
    }
    favorites {
        int id PK "id of a track"
    }
    feed_version {
        int id PK "always 0"
        string etag
    }
```

- **`albums` holds the tracks.** It keeps the name it had in the first version, so saved data stays valid. The 100 albums come from a query that groups the tracks, so nothing is stored twice.
- **`favorites` is separate, without a foreign key,** so an update that replaces every track cannot erase a favourite.
- **`feed_version` holds the `ETag`** of the saved feed, in one row.
- **Migrations are automatic and tested.** The [schemas](data/schemas) are in the repository.

### How it is updated

```mermaid
graph TD
    ask["Ask for the feed, with the saved ETag"] --> answer{"Answer"}
    answer -->|"304, not changed"| same["Keep the albums<br/>Nothing is downloaded or written"]
    answer -->|"200, new feed"| replace["Replace all tracks and the ETag<br/>in one transaction"]
    answer -->|"Offline, error<br/>or empty feed"| keep["Keep the saved albums<br/>Show a notice and Retry"]
```

An error can be a server error or broken JSON. The transaction means that the user never sees half an update. An empty feed is accepted only when nothing is saved, because a mistake of the server is more likely than the end of all albums. A broken track is left out, and the others are saved.

If the database itself cannot be read, the app shows an error instead of crashing, and reads again until it works.

## Images with Coil

- **One image loader for the whole app,** created in [`AlbumsApplication`](app/src/main/java/fr/leboncoin/androidrecruitmenttestapp/AlbumsApplication.kt), so an image loaded on one screen is reused on the next.
- **Two caches,** in memory and on disk. Images that were already seen can appear offline.
- **Two sizes:** lists load the thumbnail, and only the details load the large image.
- **A fixed place for each image,** with an icon until it arrives, so nothing moves under the finger.
- **A `User-Agent` header** on each image request, which names the app to the image server.

## Dependency injection with Hilt

| Hilt module | Provides |
|---|---|
| [`NetworkModule`](data/src/main/java/fr/leboncoin/data/di/NetworkModule.kt) | JSON parser, OkHttp, Retrofit and the feed service |
| [`DatabaseModule`](data/src/main/java/fr/leboncoin/data/di/DatabaseModule.kt) | The Room database and its two DAOs |
| [`RepositoryModule`](data/src/main/java/fr/leboncoin/data/di/RepositoryModule.kt) | The real repository behind each contract of `:domain` |

Each ViewModel asks for a contract and never sees the implementation. The database, the network client and the repositories exist once for the whole app. Singletons keep the application context only, so they cannot leak an activity. The navigation tests replace `RepositoryModule` with fakes and use the real activity.

## Quality

All tests run on the JVM, without a device or network.

| Part | How it is tested |
|---|---|
| Repositories and ViewModels | Small fakes, for each state, failure, retry and cancellation |
| Database | A real Room database, with its migrations and a file that cannot be opened |
| Screens | Real Compose code with Robolectric, including double taps and the layout of each width |
| Navigation | The real activity, including when Android recreates it |
| Network | The feed address, headers and parsing, with a canned answer |

```mermaid
graph LR
    commit["Commit<br/>unit tests, local hook"] --> pr["Pull request"]
    pr --> lint["Lint"]
    pr --> test["Unit tests<br/>coverage of logic ≥ 85%"]
    lint & test --> build["Build<br/>debug and release"]
    build --> merge["Reviewed and merged by me"]
```

Coverage counts `:domain`, `:data` and the ViewModels. It leaves out Compose UI, Hilt wiring and generated code, where a percentage says little about quality.

**Performance**

- Coming back to the app asks for the feed only when the last check is an hour old.
- An unchanged feed costs one small request, with no download and no writing.
- The first screen reads 100 albums. The 5,000 tracks are read only during a search, away from the main thread.
- Lists build only what is visible, with stable keys.
- A heart tap in an album or in the results reads the favourite ids again, not the tracks.

## Release and production

### Configuration

| Setting | Value |
|---|---|
| Application id | `fr.leboncoin.androidrecruitmenttestapp` |
| Version | `1.0`, code `1` |
| Android versions | API 24 to 36 |
| Build tools | Kotlin 2.2.10, Android Gradle plugin 8.10.1, JDK 17 |
| Library versions | All in [`libs.versions.toml`](gradle/libs.versions.toml) |

| | Debug | Release |
|---|---|---|
| Network logs | One line per request | None |
| LeakCanary | Included | Left out |
| Permissions | Internet, and those of LeakCanary | Internet only |
| Minified with R8 | No | Yes, 2.7 MB instead of 16.3 MB |
| Debug logs | Kept | Removed |
| Signature | Debug key | Your key, or none |

### Build a signed release

The key stays outside the repository. Put these lines in `~/.gradle/gradle.properties`, with a full path and forward slashes:

```properties
releaseKeystore=C:/keys/albums.jks
releaseKeystorePassword=...
releaseKeyAlias=...
releaseKeyPassword=...
```

In CI, use variables such as `ORG_GRADLE_PROJECT_releaseKeystore`. Then:

```bash
# For a phone
./gradlew :app:assembleRelease

# For a store
./gradlew :app:bundleRelease
```

Without these properties, the release still builds, but it is not signed and cannot be installed.

For each published version, raise `versionCode` and keep `app/build/outputs/mapping/release/mapping.txt`. Without that file, a crash report from the minified app cannot be read.

### Production checklist

This table is the whole release setup. **Next** means that it is not built yet, and the [roadmap](docs/roadmap.md) says when and why.

| Area | What production needs | State |
|---|---|---|
| **Stability** | No crash when offline, on a broken or empty feed, or with an unreadable database | Done |
| **Broken data** | One unreadable track does not block the update of the others | Done |
| **Data** | Migrations that keep the saved albums and favourites | Done |
| **Privacy** | One permission, no tracking service, no secret in the repository | Done |
| **Security** | HTTPS addresses for the feed and its images, and data from other apps is dropped at start | Done |
| **Checks** | Lint, tests and coverage before each merge | Done |
| **Signing** | A key read from outside the repository | Done. The final key belongs to the publisher |
| **Size** | Minification with R8, and no unused resources | Done |
| **Release in CI** | Build the release version on each pull request | Done |
| **Identity** | A real app name and icon | Done |
| **Accessibility** | Usable with TalkBack and with large text | Done |
| **Backup** | Favourites that follow the user to a new phone | Done |
| **Crash reports** | A service that tells the team about crashes and slow screens | Next |
| **Real phone** | The release version used on a real phone | Done |
| **Older phones** | Tested on Android 7 (API 24), the oldest supported version | Done |
| **Analytics** | A real service instead of the log | Next |

The minified app was tested on the emulator with a test key: main path, rotation, process death, offline restart, backup and restore, and 3,000 random events, without a crash.

## Skills and agents pipeline

I use Claude Code as an assistant, with a method written in the repository. [CLAUDE.md](CLAUDE.md) holds the project rules, and [`.claude/`](.claude) holds the skills and agents.

```mermaid
graph TD
    subgraph decide["1. Decide"]
        direction LR
        design["design-screen"] --> ok1{"I approve<br/>the design"} --> plan["plan-feature"] --> ok2{"I approve<br/>the plan"}
    end
    subgraph create["2. Build"]
        direction LR
        slice["feature-slice<br/>new feature"] ~~~ fix["fix-bug<br/>failing test first"]
    end
    subgraph check["3. Check"]
        direction LR
        verify["verify-android<br/>build, tests, lint, coverage"] --> reviewer[["android-reviewer<br/>reads the code"]] --> tester[["device-tester<br/>uses the app"]]
    end
    subgraph deliver["4. Deliver"]
        direction LR
        pr{"I review and merge<br/>the pull request"} --> checker[["production-checker<br/>tests the release build"]]
    end
    idea(["Idea"]) --> decide --> create --> check --> deliver
    bug(["Bug"]) --> create
```

Rectangles are skills, double borders are agents, and diamonds are my decisions. A problem found in step 3 or 4 goes back to step 2.

**A skill is a method** that the assistant follows:

| Skill | Role |
|---|---|
| [`design-screen`](.claude/skills/design-screen/SKILL.md) | Design or review a screen with Spark and a UX checklist |
| [`plan-feature`](.claude/skills/plan-feature/SKILL.md) | Compare options, then list the changes and tests |
| [`feature-slice`](.claude/skills/feature-slice/SKILL.md) | Build from domain to data to UI, with tests at each step |
| [`fix-bug`](.claude/skills/fix-bug/SKILL.md) | Reproduce, prove with a failing test, fix the cause |
| [`verify-android`](.claude/skills/verify-android/SKILL.md) | Run every check and report the real results |
| [`write-docs`](.claude/skills/write-docs/SKILL.md) | Record decisions, and check each sentence against the code |
| [`submission-check`](.claude/skills/submission-check/SKILL.md) | Compare the repository with each requirement |

**An agent is an independent check.** It starts without the reasoning of the author, and may not edit the project:

| Agent | Role |
|---|---|
| [`android-reviewer`](.claude/agents/android-reviewer.md) | Looks for bugs, leaks, slow code and broken module rules |
| [`device-tester`](.claude/agents/device-tester.md) | Rotates, restarts and disconnects the app on an emulator |
| [`production-checker`](.claude/agents/production-checker.md) | Judges the release build before submission or release |

Not every change needs every step. A document needs none of them, and a bug needs no design. The last check was worth it: it found three bugs that the tests and earlier reviews had missed.

## Choices and their cost

| Choice | Reason | Cost |
|---|---|---|
| Seven modules | Boundaries are enforced by the compiler, and each part can be tested alone | More build files than a small app strictly needs |
| MVVM with `StateFlow` | The ViewModel survives rotation, and the UI always has a current value | Each screen needs explicit state |
| Navigation Compose | One activity, and Android restores the open screen | One more library |
| Hilt | Replaces hand-written containers, with errors found at compile time | Generated code adds build time |
| Room as the source of truth | Albums stay available offline, with one path from data to screen | A database schema to maintain |
| Favourites in their own table | An update cannot erase them, and a tap does not reload the tracks | Some ViewModels combine two sources |
| `ETag` saved with the tracks | An unchanged feed is not downloaded or written again | A change to what is saved from the feed must clear it |
| Separate network, database and domain models | A feed or schema change stays inside `:data` | Small mappers to maintain |
| Albums before tracks | 100 covers are quicker to look through than 5,000 rows | One more tap to reach a track |
| Two tabs, no bottom bar | There are only two places to go, and search belongs with the albums | To revisit with a third destination |
| Search in memory | Results follow each letter, offline, with no index | To revisit with a database text search if the feed grows a lot |
| No pagination | The feed has no pages, and no list needs them | To revisit if the feed grows a lot |
| Retrofit, Kotlin Serialization and Coil | Already in the project, made for Kotlin and coroutines | None added |
| Spark | The design system already used by the project | Its components limit custom styling |

## Problems found and fixed

In the original project:

| Problem | Fix |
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
| The detail screen never received the chosen album | The album id is part of the route |

In my own first versions, found by the final check:

| Problem | Fix |
|---|---|
| An empty answer from the server erased every saved album | It counts as a failed update |
| A database that cannot be opened crashed the app at each start | Shows the error, and reads again until it works |
| A double tap on some buttons also opened an album | The first screen ignores the second tap |
| One track without a title blocked the update of all the others | It is left out, and the others are saved |

## Future plans

The next versions are planned around what the user will be able to do. Nothing here is built yet.

```mermaid
graph LR
    now(["Today, 1.0<br/>Browse, search,<br/>keep favourites"]) --> v1["1.1<br/>Everyone can<br/>use it"]
    v1 --> v2["1.2<br/>Favourites are<br/>easy to manage"]
    v2 --> v3["1.3<br/>There is a reason<br/>to come back"]
    v3 --> v4["2.0<br/>It works on<br/>all my devices"]
```

| Version | New for the user | Why at this moment |
|---|---|---|
| **1.1 For everyone** | The app in French, with crashes reported to the team | Fix what excludes people first |
| **1.2 My favourites** | Sort, search and share favourites, and save a whole album | A lot of value for little work, because favourites already exist |
| **1.3 Discover** | A "New" badge, an optional notification, recently viewed tracks, and a swipe between tracks | Gives a reason to come back |
| **2.0 Everywhere** | The same favourites on every device, a tablet layout, and links that open the app | Needs an account and a server, so it comes last |

**The [full roadmap](docs/roadmap.md)** compares today with each version, and gives the effort, the main risk, how to know that it worked, and what is left out on purpose.

## More documents

- [Architecture, patterns and libraries](docs/architecture.md)
- [Roadmap](docs/roadmap.md): the next four versions, feature by feature
- [Decision records](docs/adr): Room, no pagination, one activity, favourites and `ETag`
- [Design](docs/design.md): layout, states, interactions and accessibility
- [All screenshots](docs/screenshots)
- [The assignment](docs/ASSIGNMENT.md)
