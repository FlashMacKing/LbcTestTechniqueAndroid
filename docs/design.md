# Design

What the app looks like and how it behaves today. Screenshots are in [screenshots/](screenshots).

**Goal:** the user can browse 100 albums, find a track, and keep favourites in their own place, online or offline.

The feed is one list of 5,000 tracks. Shown as a list, it was almost 1,000 screens long, so the app starts with the albums.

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
- **Track details:** the large image, the whole title and the numbers, with the heart in the top bar. Below, "More from this album" shows the other tracks, opens at the next one, and has "See all". An album with a single track has no such row. From 600 dp wide, the image is beside the text.
- **Status bar:** orange with white icons, also when the phone is in dark mode. The icons of the navigation bar are dark, because the app stays light.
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

Loading, error and empty screens show no search field, because there is nothing to search. No text claims that the user is offline, because the server may be the cause.

The large image has its own states, and the text stays visible in all of them:

| Image | What the user sees |
|---|---|
| Loading | The small image if it is on the phone, otherwise a placeholder |
| Failed, small image on the phone | The small image |
| Failed, nothing on the phone | "Couldn't load the image" and Retry |

## Interactions

- **Search:** follows each letter, and shows the new results from the top. A track matches when its title contains every typed word, in any order. Case and extra spaces do not matter. The keyboard's search key closes the keyboard.
- **Heart:** adds or removes a favourite, and shows the same state on every screen. If it cannot be saved, for example on a full disk, it does not change.
- **Favourite that leaves the feed:** hidden, and back if the track returns.
- **Pull down on the Albums tab, also while searching:** asks for the feed again. Favourites and album pages follow the saved data, so they need no pull.
- **Removing a favourite on the Favourites tab:** the track leaves the list, and "Removed from favourites" offers Undo for 10 seconds. Undo puts it back in the same place. Rotation keeps the message, and opening another screen ends it.
- **Tabs:** each one keeps its position, and the search text stays on the Albums tab.
- **Browse albums:** opens the Albums tab.
- **See all:** returns to the album if the user came from it, and opens it otherwise.
- **A quick double tap:** never opens a second screen, and never removes a second favourite. Taps are ignored for 300 ms after a page opens or the content changes place.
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
| Heart | Spark `IconToggleButtonGhost` |
| Numbers in the details | Spark `TagTinted` |
| Loading | Spark `Placeholder` modifiers |
| Update notice | Custom, on Spark `Surface`. A snackbar would disappear while the problem remains |
| Large image | Custom, because it needs a fallback image and its own Retry |

## Accessibility

- **Actions without a gesture:** pulling down is impossible for some people. Screen readers get a "Refresh albums" action on the Albums tab, and Retry is visible after a failure. The app also updates by itself.
- **Reading order:** an album is read as one button, "Album #1, 50 tracks". A track is read with its title and numbers, and its heart separately, with the title and its state.
- **Tabs** are read as tabs, with their selected state.
- **Announcements:** loading, the number of matches, a failed update, the title of an empty, error or missing page, and an image that could not be loaded.
- **Decorative images** are not read, because the title is next to them.
- **Not by colour alone:** a favourite is a filled heart, and the others are outlined.
- **Touch targets** are at least 48 dp. At 200% text nothing is cut off.
- **Known limit:** white on the orange status bar has a contrast of 3.5:1. That is enough for icons (3:1), but below the 4.5:1 advised for small text such as the clock.
- **Known limit:** in phone landscape, the open keyboard leaves room for only the top of the results.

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
10. Favourites remain after a restart, an album update and an app update.
11. The app has one launcher icon, and other apps cannot open the details.
12. No state shows a blank screen, and nothing crashes.
