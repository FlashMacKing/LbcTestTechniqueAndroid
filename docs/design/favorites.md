# Favourites

Status: approved, 2026-12-23

> The [redesign](redesign.md) replaces the filter with a Favourites tab, and calls an item a track. The rules for the heart and for saving remain.

**Goal:** the user can mark albums as favourites and show only those, including offline and after a restart.

## Layout

- **Album card:** a heart at the bottom right, beside the numbers.
- **Album list:** a "Favourites" filter between the top bar and the albums. The columns do not change.
- **Detail screen:** a heart on the right of the top bar.

## States

| State | What the user sees |
|---|---|
| Favourite | Filled heart |
| Not a favourite | Outlined heart |
| Filter off | All albums |
| Filter on | Only favourites, in the same order |
| Filter on, no favourites | "No favourites yet", "Tap the heart on an album to find it here." and Show all albums |

Loading, error and empty feed show no hearts and no filter, because there are no albums to act on. A failed update keeps its notice, with the filter on or off. Favourites work the same offline.

A favourite that cannot be saved, for example on a full disk, leaves the heart unchanged and is logged.

## Interactions

- **Heart:** adds or removes the favourite, on both screens. It does not open the album.
- **Filter:** switches between all albums and favourites. Each list keeps its own scroll position.
- **Removing a favourite while filtering:** the album leaves the list at once.
- **Show all albums:** turns the filter off.
- **Rotation, process death and return from the details:** keep the filter.
- **Album update:** keeps favourites. A favourite missing from the feed is hidden, and is a favourite again if it returns.

## Components

| Part | Component |
|---|---|
| Heart | Spark `IconToggleButtonGhost` with `LikeFill` and `LikeOutline` |
| Filter | Spark `ChipSelectable` |
| No favourites | The existing full-page message, shared by both screens |

## Accessibility

- Each heart is read with the title of its album, and as checked or not checked.
- The filter is read as selected or not selected.
- All touch targets are at least 48 dp.
- Cards grow with large text, and the heart stays visible at font scale 1.3.

## Acceptance criteria

1. Tapping a heart fills it, and tapping it again empties it, without opening the album.
2. Both screens always show the same state for an album.
3. Favourites remain after a restart, offline, and after an album update.
4. The filter shows only favourites, and remains after rotation, process death and return from the details.
5. Removing the last favourite while filtering shows "No favourites yet". Show all albums brings the full list back.
6. Updating the app from the previous version keeps the saved albums.
7. No state shows a blank screen, and nothing crashes.

## Out of scope

Undo after removing a favourite, sorting, and synchronising favourites between devices.
