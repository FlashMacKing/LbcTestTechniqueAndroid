# 0003. One activity with Navigation Compose

Status: accepted, 2026-12-23

## Context

The original project opened the detail screen in a second activity. That activity never received the chosen album, added a second launcher icon, and could be opened by any other app.

## Decision

- `MainActivity` hosts every screen in one `NavHost`.
- Each feature exposes its own destination. `:app` connects them, so features do not know about each other.
- A route carries only the album id. The detail screen reads the album from the database.

## Alternatives

- **Keep two activities and pass the id:** no new library, but the theme and screen edges are set up twice, and each new screen needs a manifest entry.
- **Navigation 3:** newer, but it leaves more to the app, such as handling the back stack. Two screens do not need that control.

## Consequences

- Android restores the open album after rotation and process death, because its id is saved with the route.
- The list keeps its ViewModel while the details are open, so going back does not download the feed again.
- We use version 2.9.8. Version 2.10 needs Android Gradle plugin 9.1 and SDK 37, so it should come with that upgrade.
- Navigation follows its internal extras from any intent, so another app could crash the app or skip to a screen. `MainActivity` drops the extras and the link of the intent it receives. Adding deep links later means replacing this with a check of the allowed links.
- `RepositoryModule` is public, so that a test can run the real activity with a fake repository.
