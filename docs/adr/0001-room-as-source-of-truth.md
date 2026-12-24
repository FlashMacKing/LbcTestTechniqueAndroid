# 0001. Room is the source of truth for albums

Status: accepted, 2026-12-23

## Context

The app must show its data offline, including after a restart. The feed has 5,000 albums and always arrives whole. It gives no way to ask only for changes.

## Decision

- The screen reads albums only from a Room database. The network only refreshes that database.
- A successful refresh replaces every row in one transaction. A failed refresh changes nothing. An empty feed counts as a failure when albums are saved.
- `AlbumRepository` exposes `observeAlbums()` to read and `refreshAlbums()` to update. A refresh returns how many albums it received, so the screen can tell an empty feed from albums that are still being saved.

## Alternatives

- **HTTP cache only:** less code, but the cache can be cleared at any time, and it cannot be observed or queried.
- **Saving the JSON file:** simple, but each start parses the whole file, and favourites could not be joined to albums.
- **DataStore:** made for small settings, not for 5,000 rows.

## Consequences

- Saved albums appear without waiting for the network, and there is one path from data to screen.
- Each cold start reads all rows before showing the first card, so placeholders appear briefly. The time should be measured on a real phone with a release build.
- It adds a database schema to maintain. Schemas are exported to `data/schemas/` so that future migrations can be tested.
- Each cold start asks the server whether the feed changed, and downloads it only then. See [0005](0005-download-the-feed-only-when-it-changed.md).
- Favourites must live in their own table, because a refresh deletes every album row.

## Update, 2026-12-24

The [redesign](../design/redesign.md) calls an item of the feed a track. `observeAlbums()` now returns the 100 albums, grouped by a query, and `observeTracks()` returns the 5,000 tracks. The table is still called `albums`.
