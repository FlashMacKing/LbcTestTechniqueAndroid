# Orange status bar

Status: requested, 2026-12-24

**Goal:** the bar with the clock and the battery uses the app's orange, on every screen.

## Layout and states

An orange band fills the height of the status bar, over the full width, in portrait and landscape. It is the same in every state of both screens. The rest of the app does not change.

## Components

A coloured `Box`, because Spark has no component for this. From Android 15, an app cannot give the bar a colour directly, so it draws behind it.

## Accessibility

- The icons are white, even when the phone is in dark mode. White on Spark's orange has a contrast of 3.5:1, above the 3:1 needed for icons.
- The icons of the navigation bar are dark, because the app stays light.

## Acceptance criteria

1. The status bar is orange with white icons on both screens, in portrait and landscape.
2. It looks the same when the phone is in dark mode, and the navigation bar stays readable.
3. Nothing is hidden behind the band, including while scrolling.
