# 0004. Favourites in their own table

Status: accepted, 2026-12-23

## Context

Each album update replaces every row of the `albums` table. Favourites belong to the user and are not in the feed, so an update must never erase them. The feed has 5,000 albums, and a tap on a heart should feel immediate.

## Decision

- A `favorites` table holds only album ids. It has no foreign key to `albums`, so a favourite survives even when its album leaves the feed for a while.
- A separate `FavoriteRepository` exposes the ids. Each ViewModel combines them with its albums.
- Room creates the table with an automatic migration, so people who update the app keep their saved albums.
- The save cannot be cancelled, so leaving the screen just after a tap does not lose it.

## Alternatives

- **A column in `albums`:** one table, but each update would have to read the favourites and write them back, and a favourite would disappear with its album.
- **One joined query:** the database would combine both, but each heart tap would read all 5,000 albums again.
- **DataStore:** enough for a small set of ids, but it adds a second storage library beside Room.

## Consequences

- A tap reads only the ids again, not the albums.
- Both ViewModels contain a small `combine`. If a third screen needs it, share it in a use case.
- The list keeps following the database while the details are open. Otherwise it would show an old heart for a moment on return.
- Ids of albums that never return stay in the table. They take almost no space.
- A failed save is logged and the heart does not change. The user gets no message.

## Update, 2026-12-24

The [redesign](../design/redesign.md) calls an item of the feed a track, so a favourite is a track. The tables are unchanged, and existing favourites remain. The Favourites tab uses a joined query, because it reads only the favourite tracks.
