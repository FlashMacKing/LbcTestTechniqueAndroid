# Offline album list

Status: approved, 2026-12-23

> The [redesign](redesign.md) replaces the list layout and the refresh button. The states and the rules for offline use remain.

**Goal:** the user can browse the albums at any time, including offline and after a restart.

## Layout

- A top bar shows the title "Albums" and a refresh button.
- Below 600 dp wide: one column of album cards.
- From 600 dp wide (landscape phones and tablets): two columns.

## States

| State | When | What the user sees |
|---|---|---|
| Loading | Saved albums are being read, or nothing is saved and the first load is running | Placeholder cards |
| Content | Albums are saved | The albums, without waiting for the network. Updates run in the background |
| Update failed | Albums are saved and an update failed | The albums, with the notice "Couldn't update. Showing saved albums." and Retry |
| Error | Nothing is saved and the load failed | "Couldn't load albums", "Check your connection and try again." and Try again |
| Empty | The load succeeded with no albums | "No albums yet", "There is nothing to show for now." and Refresh |

The text does not claim that the user is offline, because the server may be the cause.

## Interactions

- **Refresh, Retry, Try again:** start an update. The refresh button shows progress and ignores more taps until the update ends.
- **Successful update:** the notice disappears.
- **Tap a card:** opens the detail screen (a placeholder until the next feature).
- **Rotation:** keeps the albums and the scroll position, and does not start a new update.

## Components

| Part | Component |
|---|---|
| Top bar | Spark `TopAppBar` |
| Refresh | Spark `IconButtonGhost` with `SparkIcons.Refresh` |
| Loading cards | Spark `Placeholder` modifiers |
| Error and empty buttons | Spark `ButtonFilled` |
| Notice | Custom, on Spark `Surface`. Spark 1.4.0 has no banner, and a snackbar would disappear while the problem remains |

## Accessibility

- The refresh button has a label. All touch targets are at least 48 dp.
- TalkBack announces the notice when it appears, and announces loading once, not once per placeholder.
- Album images are decorative, because the title is read next to them.
- Text is not cut off at font scale 1.3, except album titles, which stop at two lines.

## Acceptance criteria

1. First launch online shows placeholders, then albums.
2. First launch offline shows the error. After reconnecting, Try again shows the albums.
3. After one successful load, a relaunch offline shows the albums and the notice.
4. Retry while still offline keeps the albums and the notice. Retry online removes the notice.
5. Rotation keeps the albums and scroll position, with no new feed request.
6. A screen at least 600 dp wide shows two columns.
7. No state shows a blank screen, and nothing crashes.

## Out of scope

Detail screen content, favourites, search and pull-to-refresh.
