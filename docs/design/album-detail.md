# Album detail

Status: approved, 2026-12-23

> The [redesign](redesign.md) calls this page the track details, so its messages say "track" instead of "album".

**Goal:** the user can open an album and see its large image, full title and numbers, including offline.

## Layout

- A top bar shows a back arrow and the title "Details".
- Below 600 dp wide: the square image, then the title and the numbers.
- From 600 dp wide (landscape phones and tablets): the image on the left, the text on the right.
- The page scrolls when the content does not fit.

## States

| State | When | What the user sees |
|---|---|---|
| Loading | The saved album is being read | Placeholders for the image and the text |
| Content | The album is saved | Image, full title, album number and track number |
| Not found | The album is not saved, or an update removed it | "Album not found", "It may have been removed." and Back to albums |

The image has its own states, and the text stays visible in all of them:

| Image state | What the user sees |
|---|---|
| Loading | The small image from the list if it is on the phone, otherwise a placeholder |
| Loaded | The large image |
| Failed, small image on the phone | The small image |
| Failed, nothing on the phone | "Couldn't load the image" and Retry |

There is no separate offline state: the text comes from the database, and the image follows the table above.

## Interactions

- **Back arrow, system back, Back to albums:** return to the list at the same position.
- **Retry:** loads the image again.
- **Rotation and process death:** the same album stays open.

## Components

| Part | Component |
|---|---|
| Top bar | Spark `TopAppBar` |
| Back | Spark `IconButtonGhost` with `SparkIcons.ArrowLeft` |
| Numbers | Spark `TagTinted` |
| Loading | Spark `Placeholder` modifiers |
| Back to albums | Spark `ButtonFilled` |
| Image area | Custom, because it needs a fallback image and its own Retry |

## Accessibility

- The back arrow has a label. All touch targets are at least 48 dp.
- The large image is decorative, because the title is read next to it.
- TalkBack announces that the image could not be loaded.
- No text is cut off at font scale 1.3, including the longest title in the feed (86 characters).

## Acceptance criteria

1. Tapping an album opens its own details, with the right title, numbers and large image.
2. Offline, a saved album shows its title and numbers.
3. Offline with no saved image, the image area shows the message and Retry. After reconnecting, Retry shows the image.
4. Rotation and process death keep the same album open.
5. Every way back returns to the list at the same position, without a new feed request.
6. A screen at least 600 dp wide shows the image beside the text.
7. An unknown album shows "Album not found" and a way back.
8. The app has one launcher icon, and other apps cannot open the detail screen.
9. No state shows a blank screen, and nothing crashes.

## Out of scope

Favourites (the next feature, on the right of the top bar), sharing, and other tracks from the same album.
