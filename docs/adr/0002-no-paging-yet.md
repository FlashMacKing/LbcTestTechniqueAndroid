# 0002. No paging library yet

Status: accepted, 2026-12-23

## Context

The list has 5,000 albums. Paging 3 is the usual tool for long lists.

## Decision

Load all albums from the database as one list, and show them in a lazy grid with stable keys.

## Alternatives

- **Paging 3 over Room:** keeps fewer albums in memory, but adds a library, a second set of loading states and more complex tests. It would not reduce the download, because the feed has no pages.

## Consequences

- The code and the tests stay simple. The grid only composes the visible cards, and each album holds only two numbers and three short strings.
- Every album stays in memory while the list is open.
- Revisit this if the feed grows a lot, gains pages, or measurements on a real phone show a problem.

## Update, 2026-12-24

The [redesign](../design/redesign.md) makes this choice stronger. The first screen now shows 100 albums, and an album has 50 tracks, so no list needs pages. The 5,000 tracks are read only during a search. The code now calls an item of the feed a track, not an album.

Numbered pages were also considered. They suit a web page, but on a phone they add taps and hide the position in the list.
