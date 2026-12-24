# More from this album

Status: approved, 2026-12-24

> The [redesign](redesign.md) adds "See all" and a track number under each image.

**Goal:** from one track, the user can reach the other tracks of the same album.

## Layout

- **Portrait:** a row of small images under the title and the numbers.
- **Wide screens:** the row sits under the text, beside the large image.

## States

| State | What the user sees |
|---|---|
| Other tracks saved | "More from this album" and the row, in track order, opening at the next track |
| No other track | No heading and no row |
| Offline, image never seen | A placeholder that can still be opened |

## Interactions

- **Tap a track:** opens its details. Taps are ignored for 300 ms after a screen appears, so a double tap opens one screen.
- **Back:** returns to the previous track, then to the list.
- **Back to albums**, when a track no longer exists: returns to the list.
- **Rotation and process death:** keep the open track, the way back and the position of the row.

## Components

Spark `Image`, `Surface` and `Text` in a horizontal list. Spark has no ready-made row of images.

## Accessibility

- The heading is marked as a heading.
- Each image is read with the title of its track.
- All touch targets are at least 48 dp.

## Acceptance criteria

1. The row shows the other 49 tracks of the album, and never the open one.
2. It opens at the next track.
3. Tapping a track opens the right details, and Back returns to the previous track.
4. It works offline.
5. A quick double tap opens only one screen.
6. Nothing is cut off at font scale 1.3 or in landscape.

## Out of scope

A screen for a whole album, and swiping between tracks.
