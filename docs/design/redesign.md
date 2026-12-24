# Redesign: albums first

Status: approved, 2026-12-24

**Goal:** the user can browse 100 albums instead of scrolling through 5,000 tracks, and finds favourites in their own place.

The feed holds 100 albums of 50 tracks. The first version showed every track in one list, almost 1,000 screens long.

This spec replaces the list layout, the Favourites filter and the refresh button of `offline-albums.md`, `favorites.md` and `search.md`. Their other rules remain.

## Flow

```mermaid
flowchart LR
    albums["Albums tab"] -- tap an album --> album["Album"]
    albums -- search, tap a track --> track["Track details"]
    favourites["Favourites tab"] -- tap a track --> track
    album -- tap a track --> track
    track -- See all --> album
```

Back returns to the previous screen. While searching, it closes the keyboard, then clears the search. On either tab, it leaves the app.

## Layout

There is no top bar on the first screen: the tabs already name the page.

- **Albums tab:** the search field, then a grid of covers. Each has "Album #1" and "50 tracks". The cover is the album's first track, because the feed has no album names or covers.
- **While searching:** the number of matches, then the matching tracks instead of the grid.
- **Favourites tab:** the favourite tracks, in the order of the feed.
- **Album:** its number as the title, the number of tracks, then its tracks.
- **Track details:** as before, with "See all" beside "More from this album", and a track number under each image.
- **Track row:** a 72 dp image, the whole title in `body2`, its numbers in `caption`, and the heart. The title is never cut off.

| Window width | Side margin | Gap | Album columns | Track columns |
|---|---|---|---|---|
| Under 600 dp | 16 dp | 16 dp | 2 | 1 |
| 600 to 839 dp | 32 dp | 16 dp | 3 | 2 |
| From 840 dp | 64 dp | 24 dp | 5 | 2 |

## States

| Screen | State | What the user sees |
|---|---|---|
| Albums | First load | Placeholders in the shape of the grid |
| Albums | Automatic update at start, or on return after an hour | The saved albums, with no indicator |
| Albums | Update after a pull | The saved albums, with the refresh indicator |
| Albums | Update failed or offline | "Couldn't update. Showing saved albums." and Retry, above the saved albums |
| Albums | Failed with nothing saved | "Couldn't load albums", "Check your connection and try again." and Try again |
| Albums | Empty feed, with nothing saved | "No albums yet", "There is nothing to show for now." and Try again |
| Albums | Search without a match | "No results for “zz”", "Check the spelling or try fewer words." and Clear search |
| Favourites | None | "No favourites yet", "Tap the heart on a track to find it here." and Browse albums |
| Album | No longer in the feed | "Album not found", "It may have been removed." and Back to albums |
| Track details | No longer in the feed | "Track not found", "It may have been removed." and Back to albums |

## Interactions

- **Pull down on the Albums tab, also while searching:** downloads the feed again. Favourites and album pages follow the saved data, so they need no pull.
- **Removing a favourite on the Favourites tab:** the track leaves the list, and "Removed from favourites" offers Undo for 10 seconds. Undo puts it back in the same place. Rotation keeps the message, and opening another screen ends it.
- **Tabs:** each one keeps its position, and the search text stays on the Albums tab.
- **Browse albums:** opens the Albums tab.
- **See all:** returns to the album if the user came from it, and opens it otherwise.
- **A quick double tap:** does one thing only. It opens one screen, or removes one favourite. On the first screen, taps on albums and tracks are ignored for 300 ms after the content changes place.
- **Rotation, process death and return from another screen:** keep the tab, the search text and the position.

## Components

| Part | Component |
|---|---|
| Tabs | Spark `TabGroup` and `Tab` |
| Undo message | Spark `SnackbarHost` and `Snackbar` |
| Album cover | The shared image, with Spark's shape `medium` |
| Track row | Custom, shared in `:core:ui`: Spark's text, icons and heart. The Spark card had no room for the whole title |
| Pull to refresh | Material 3 `PullToRefreshBox` with Spark's colours, because Spark has none |
| See all | Spark `ButtonGhost` |

## Accessibility

- A pull gesture is impossible for some people. Screen readers get a "Refresh albums" action on the Albums tab, which is always reachable, and Retry is visible after a failure. The app also updates at every start.
- Tabs are read as tabs, with their selected state.
- An album is read as one button: "Album #1, 50 tracks". A track row is read with its title and numbers, and its heart separately.
- The number of matches is announced politely.
- Touch targets are at least 48 dp. At 200% text nothing is cut off.

## Acceptance criteria

1. The Albums tab shows 100 albums, and each opens its 50 tracks.
2. There is no refresh button. Pulling down updates the feed, and shows the indicator until it ends.
3. The automatic update at start shows no indicator when albums are saved.
4. Offline, a pull keeps the saved albums and shows the notice with Retry.
5. "qui est" shows 286 tracks. Clearing it, or Back, returns to the grid at the same position.
6. Undo restores a removed favourite in the same place, also after a rotation.
7. The longest title, track 653, is shown whole at 320 dp wide and at 200% text.
8. The tab, search text and position remain after rotation and process death.
9. Columns and margins follow the table at 411, 720 and 891 dp wide.
10. Favourites saved by the previous version remain after the update.

## Out of scope

Swiping between tabs, searching in favourites, sorting, a bottom bar, and an animation from the cover to the album.
